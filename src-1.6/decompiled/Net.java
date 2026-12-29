package app.parus;

import com.google.android.exoplayer2.C;
import com.google.android.exoplayer2.text.ttml.TtmlNode;
import com.google.android.exoplayer2.util.MimeTypes;
import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLDecoder;
import java.nio.charset.Charset;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/* loaded from: /tmp/w/classes.dex */
public class Net {
    static final Map<String, String> EXT = new HashMap();
    public static volatile Cookies cookies;

    public interface Cookies {
        String get(String str);
    }

    public static class Hdr {
        public boolean fixed;
        public String ua = TtmlNode.ANONYMOUS_REGION_ID;
        public String referer = TtmlNode.ANONYMOUS_REGION_ID;
        public String cookie = TtmlNode.ANONYMOUS_REGION_ID;
        public String cookieHost = TtmlNode.ANONYMOUS_REGION_ID;
        public String extraHost = TtmlNode.ANONYMOUS_REGION_ID;
        public final LinkedHashMap<String, String> extra = new LinkedHashMap<>();

        String cookieFor(String str) {
            if (!this.cookie.isEmpty()) {
                if (FilterEngine.host(str).equals(this.cookieHost)) {
                    return this.cookie;
                }
                return null;
            }
            Cookies cookies = Net.cookies;
            if (cookies != null) {
                return cookies.get(str);
            }
            return null;
        }
    }

    public static HttpURLConnection open(String str, Hdr hdr, String str2) throws IOException {
        for (int i = 0; i < 12; i++) {
            URL url = new URL(str);
            if (!url.getProtocol().startsWith("http")) {
                throw new IOException("Неподдерживаемый адрес");
            }
            HttpURLConnection httpURLConnection = (HttpURLConnection) (Relay.wants(url.getHost()) ? url.openConnection(Relay.proxy()) : url.openConnection());
            httpURLConnection.setInstanceFollowRedirects(false);
            httpURLConnection.setConnectTimeout(20000);
            httpURLConnection.setReadTimeout(30000);
            httpURLConnection.setRequestProperty("Accept", "*/*");
            httpURLConnection.setRequestProperty("Accept-Encoding", "identity");
            httpURLConnection.setRequestProperty("Accept-Language", "ru-RU,ru;q=0.9,en-US;q=0.8,en;q=0.7");
            if (hdr != null) {
                if (hdr.extra.size() > 0) {
                    for (Map.Entry<String, String> entry : hdr.extra.entrySet()) {
                        if (!entry.getKey().equalsIgnoreCase("Authorization") || FilterEngine.host(str).equals(hdr.extraHost)) {
                            httpURLConnection.setRequestProperty(entry.getKey(), entry.getValue());
                        }
                    }
                }
                if (!hdr.ua.isEmpty()) {
                    httpURLConnection.setRequestProperty("User-Agent", hdr.ua);
                }
                if (!hdr.referer.isEmpty()) {
                    httpURLConnection.setRequestProperty("Referer", hdr.referer);
                }
                String cookieFor = hdr.cookieFor(str);
                if (cookieFor != null && !cookieFor.isEmpty()) {
                    httpURLConnection.setRequestProperty("Cookie", cookieFor);
                }
            }
            if (str2 != null) {
                httpURLConnection.setRequestProperty("Range", str2);
            }
            int responseCode = httpURLConnection.getResponseCode();
            if (responseCode == 301 || responseCode == 302 || responseCode == 303 || responseCode == 307 || responseCode == 308) {
                String headerField = httpURLConnection.getHeaderField("Location");
                httpURLConnection.disconnect();
                if (headerField == null) {
                    throw new IOException("Пустая переадресация");
                }
                str = new URL(url, headerField).toString();
            } else {
                return httpURLConnection;
            }
        }
        throw new IOException("Слишком много переадресаций");
    }

    public static String text(String str, Hdr hdr, int i) throws IOException {
        return text(str, hdr, i, null);
    }

    public static String text(String str, Hdr hdr, int i, String[] strArr) throws IOException {
        if (str.startsWith("file:")) {
            if (strArr != null) {
                strArr[0] = str;
            }
            return new String(read(new FileInputStream(new URL(str).getPath()), i), C.UTF8_NAME);
        }
        HttpURLConnection open = open(str, hdr, null);
        try {
            if (open.getResponseCode() >= 400) {
                throw new IOException("Сервер ответил " + open.getResponseCode());
            }
            if (strArr != null) {
                strArr[0] = open.getURL().toString();
            }
            return new String(read(open.getInputStream(), i), C.UTF8_NAME);
        } finally {
            open.disconnect();
        }
    }

    static long len(HttpURLConnection httpURLConnection) {
        try {
            return Long.parseLong(httpURLConnection.getHeaderField("Content-Length").trim());
        } catch (Exception e) {
            return -1L;
        }
    }

    public static byte[] read(InputStream inputStream, int i) throws IOException {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        byte[] bArr = new byte[16384];
        do {
            int read = inputStream.read(bArr);
            if (read <= 0) {
                inputStream.close();
                return byteArrayOutputStream.toByteArray();
            }
            byteArrayOutputStream.write(bArr, 0, read);
        } while (byteArrayOutputStream.size() <= i);
        throw new IOException("Слишком большой ответ");
    }

    static {
        String[] strArr = {MimeTypes.VIDEO_MP4, "mp4", MimeTypes.VIDEO_WEBM, "webm", "video/x-matroska", "mkv", "video/quicktime", "mov", MimeTypes.VIDEO_H263, "3gp", "video/mp2t", "ts", "video/x-flv", "flv", "video/x-msvideo", "avi", MimeTypes.AUDIO_MPEG, "mp3", MimeTypes.AUDIO_MP4, "m4a", "audio/ogg", "ogg", "audio/aac", "aac", MimeTypes.AUDIO_FLAC, "flac", "audio/wav", "wav", "image/jpeg", "jpg", "image/png", "png", "image/webp", "webp", "image/gif", "gif", "image/svg+xml", "svg", "application/pdf", "pdf", "application/zip", "zip", "application/vnd.android.package-archive", "apk", "text/plain", "txt", "text/html", "html", "application/json", "json", "application/x-rar-compressed", "rar", "application/x-7z-compressed", "7z", "application/epub+zip", "epub", "multipart/related", "mht", "application/x-bittorrent", "torrent", "application/x-iso9660-image", "iso", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "docx", "application/msword", "doc", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "xlsx", "application/vnd.openxmlformats-officedocument.presentationml.presentation", "pptx", "application/x-fictionbook+xml", "fb2"};
        for (int i = 0; i < strArr.length; i += 2) {
            EXT.put(strArr[i], strArr[i + 1]);
        }
    }

    public static String mimeOf(String str) {
        String ext = ext(str);
        for (Map.Entry<String, String> entry : EXT.entrySet()) {
            if (entry.getValue().equals(ext)) {
                return entry.getKey();
            }
        }
        return ext.equals("m4v") ? MimeTypes.VIDEO_MP4 : ext.equals("jpeg") ? "image/jpeg" : "application/octet-stream";
    }

    public static String ext(String str) {
        int lastIndexOf = str.lastIndexOf(46);
        return (lastIndexOf < 0 || str.length() - lastIndexOf > 6) ? TtmlNode.ANONYMOUS_REGION_ID : str.substring(lastIndexOf + 1).toLowerCase(Locale.ROOT);
    }

    public static String clean(String str) {
        String trim = str.replaceAll("[\\\\/:*?\"<>|\\x00-\\x1f\\u200e\\u200f\\u202a-\\u202e]", " ").replaceAll("\\s+", " ").trim();
        while (trim.startsWith(".")) {
            trim = trim.substring(1);
        }
        String ext = ext(trim);
        if (!ext.isEmpty()) {
            trim = trim.substring(0, (trim.length() - ext.length()) - 1);
        }
        while (true) {
            if (trim.getBytes(Charset.forName(C.UTF8_NAME)).length <= 220 && trim.length() <= 110) {
                break;
            }
            trim = trim.substring(0, trim.length() - 1);
        }
        String trim2 = trim.trim();
        if (trim2.isEmpty()) {
            trim2 = "file";
        }
        return ext.isEmpty() ? trim2 : trim2 + "." + ext;
    }

    public static String fileName(String str, String str2, String str3) {
        String str4 = null;
        if (str2 != null) {
            Matcher matcher = Pattern.compile("filename\\*\\s*=\\s*([-\\w]+)''([^;]+)", 2).matcher(str2);
            if (matcher.find()) {
                try {
                    str4 = URLDecoder.decode(matcher.group(2).trim().replace("+", "%2B"), matcher.group(1));
                } catch (Exception e) {
                }
            }
            if (str4 == null) {
                Matcher matcher2 = Pattern.compile("filename\\s*=\\s*(\"([^\"]*)\"|[^;]+)", 2).matcher(str2);
                if (matcher2.find()) {
                    str4 = matcher2.group(2) != null ? matcher2.group(2) : matcher2.group(1).trim();
                    try {
                        String str5 = new String(str4.getBytes("ISO-8859-1"), C.UTF8_NAME);
                        if (str5.indexOf(65533) < 0) {
                            str4 = str5;
                        }
                    } catch (Exception e2) {
                    }
                    if (str4.contains("%")) {
                        try {
                            str4 = URLDecoder.decode(str4.replace("+", "%2B"), C.UTF8_NAME);
                        } catch (Exception e3) {
                        }
                    }
                }
            }
        }
        if (str4 == null || str4.trim().isEmpty()) {
            try {
                String path = new URL(str).getPath();
                str4 = URLDecoder.decode(path.substring(path.lastIndexOf(47) + 1).replace("+", "%2B"), C.UTF8_NAME);
            } catch (Exception e4) {
                str4 = TtmlNode.ANONYMOUS_REGION_ID;
            }
        }
        if (str4.trim().isEmpty()) {
            str4 = "file";
        }
        String clean = clean(str4);
        if (str3 == null) {
            return clean;
        }
        int indexOf = str3.indexOf(59);
        if (indexOf > 0) {
            str3 = str3.substring(0, indexOf);
        }
        String str6 = EXT.get(str3.trim().toLowerCase(Locale.ROOT));
        if (str6 == null) {
            return clean;
        }
        if (!ext(clean).isEmpty() && (!ext(clean).matches("php|aspx?|jsp|html?|bin") || str6.equals("html"))) {
            return clean;
        }
        StringBuilder sb = new StringBuilder();
        if (!ext(clean).isEmpty()) {
            clean = clean.substring(0, (clean.length() - ext(clean).length()) - 1);
        }
        return sb.append(clean).append(".").append(str6).toString();
    }
}