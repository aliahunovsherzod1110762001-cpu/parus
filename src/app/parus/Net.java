package app.parus;

import java.io.*;
import java.net.*;
import java.util.*;

/** HTTP с ручными переадресациями: cookie не уходят на чужой домен. */
public class Net {
    public interface Cookies { String get(String url); }
    public static volatile Cookies cookies;

    public static class Hdr {
        public String ua = "", referer = "", cookie = "", cookieHost = ""; public boolean fixed; public String extraHost = "";
        /** Дополнительные заголовки, с которыми запрос отправлял сам сайт. */
        public final LinkedHashMap<String, String> extra = new LinkedHashMap<String, String>();
        String cookieFor(String url) {
            if (!cookie.isEmpty()) return FilterEngine.host(url).equals(cookieHost) ? cookie : null;
            Cookies c = cookies; return c == null ? null : c.get(url);
        }
    }

    public static HttpURLConnection open(String url, Hdr h, String range) throws IOException {
        String u = url;
        for (int i = 0; i < 12; i++) {
            URL x = new URL(u);
            if (!x.getProtocol().startsWith("http")) throw new IOException("Неподдерживаемый адрес");
            HttpURLConnection c = (HttpURLConnection) x.openConnection();
            c.setInstanceFollowRedirects(false); c.setConnectTimeout(20000); c.setReadTimeout(30000);
            c.setRequestProperty("Accept", "*/*"); c.setRequestProperty("Accept-Encoding", "identity");
            if (h != null) {
                if (h.extra.size() > 0) for (Map.Entry<String, String> e : h.extra.entrySet()) if (!e.getKey().equalsIgnoreCase("Authorization") || FilterEngine.host(u).equals(h.extraHost)) c.setRequestProperty(e.getKey(), e.getValue());
                if (!h.ua.isEmpty()) c.setRequestProperty("User-Agent", h.ua);
                if (!h.referer.isEmpty()) c.setRequestProperty("Referer", h.referer);
                String ck = h.cookieFor(u); if (ck != null && !ck.isEmpty()) c.setRequestProperty("Cookie", ck);
            }
            if (range != null) c.setRequestProperty("Range", range);
            int code = c.getResponseCode();
            if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                String l = c.getHeaderField("Location"); c.disconnect();
                if (l == null) throw new IOException("Пустая переадресация");
                u = new URL(x, l).toString(); continue;
            }
            return c;
        }
        throw new IOException("Слишком много переадресаций");
    }

    public static String text(String url, Hdr h, int max) throws IOException { return text(url, h, max, null); }
    public static String text(String url, Hdr h, int max, String[] finalUrl) throws IOException {
        if (url.startsWith("file:")) { if (finalUrl != null) finalUrl[0] = url; return new String(read(new FileInputStream(new URL(url).getPath()), max), "UTF-8"); }
        HttpURLConnection c = open(url, h, null);
        try {
            if (c.getResponseCode() >= 400) throw new IOException("Сервер ответил " + c.getResponseCode());
            if (finalUrl != null) finalUrl[0] = c.getURL().toString();
            return new String(read(c.getInputStream(), max), "UTF-8");
        } finally { c.disconnect(); }
    }
    static long len(HttpURLConnection c) { try { return Long.parseLong(c.getHeaderField("Content-Length").trim()); } catch (Exception e) { return -1; } }
    public static byte[] read(InputStream in, int max) throws IOException {
        ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[16384]; int n;
        while ((n = in.read(b)) > 0) { o.write(b, 0, n); if (o.size() > max) throw new IOException("Слишком большой ответ"); }
        in.close(); return o.toByteArray();
    }

    // ---------------------------------------------------------------- имена файлов

    static final Map<String, String> EXT = new HashMap<String, String>();
    static {
        String[] m = {"video/mp4", "mp4", "video/webm", "webm", "video/x-matroska", "mkv", "video/quicktime", "mov", "video/3gpp", "3gp", "video/mp2t", "ts", "video/x-flv", "flv",
                "video/x-msvideo", "avi", "audio/mpeg", "mp3", "audio/mp4", "m4a", "audio/ogg", "ogg", "audio/aac", "aac", "audio/flac", "flac", "audio/wav", "wav", "image/jpeg", "jpg", "image/png", "png", "image/webp", "webp",
                "image/gif", "gif", "image/svg+xml", "svg", "application/pdf", "pdf", "application/zip", "zip", "application/vnd.android.package-archive", "apk", "text/plain", "txt", "text/html", "html",
                "application/json", "json", "application/x-rar-compressed", "rar", "application/x-7z-compressed", "7z", "application/epub+zip", "epub", "multipart/related", "mht", "application/x-bittorrent", "torrent", "application/x-iso9660-image", "iso", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "docx", "application/msword", "doc", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "xlsx", "application/vnd.openxmlformats-officedocument.presentationml.presentation", "pptx", "application/x-fictionbook+xml", "fb2"};
        for (int i = 0; i < m.length; i += 2) EXT.put(m[i], m[i + 1]);
    }
    public static String mimeOf(String name) {
        String e = ext(name); for (Map.Entry<String, String> x : EXT.entrySet()) if (x.getValue().equals(e)) return x.getKey();
        if (e.equals("m4v")) return "video/mp4"; if (e.equals("jpeg")) return "image/jpeg"; return "application/octet-stream";
    }
    public static String ext(String n) { int d = n.lastIndexOf('.'); return d < 0 || n.length() - d > 6 ? "" : n.substring(d + 1).toLowerCase(Locale.ROOT); }
    public static String clean(String n) {
        n = n.replaceAll("[\\\\/:*?\"<>|\\x00-\\x1f\\u200e\\u200f\\u202a-\\u202e]", " ").replaceAll("\\s+", " ").trim();
        while (n.startsWith(".")) n = n.substring(1);
        String e = ext(n); String b = e.isEmpty() ? n : n.substring(0, n.length() - e.length() - 1);
        int max = 110; while (b.getBytes(java.nio.charset.Charset.forName("UTF-8")).length > 220 || b.length() > max) b = b.substring(0, b.length() - 1);
        b = b.trim(); if (b.isEmpty()) b = "file";
        return e.isEmpty() ? b : b + "." + e;
    }
    public static String fileName(String url, String disp, String mime) {
        String n = null;
        if (disp != null) {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("filename\\*\\s*=\\s*([-\\w]+)''([^;]+)", 2).matcher(disp);
            if (m.find()) try { n = URLDecoder.decode(m.group(2).trim().replace("+", "%2B"), m.group(1)); } catch (Exception ignored) { }
            if (n == null) {
                m = java.util.regex.Pattern.compile("filename\\s*=\\s*(\"([^\"]*)\"|[^;]+)", 2).matcher(disp);
                if (m.find()) { n = m.group(2) != null ? m.group(2) : m.group(1).trim(); try { String t = new String(n.getBytes("ISO-8859-1"), "UTF-8"); if (t.indexOf('\ufffd') < 0) n = t; } catch (Exception ignored) { }
                    if (n.contains("%")) try { n = URLDecoder.decode(n.replace("+", "%2B"), "UTF-8"); } catch (Exception ignored) { } }
            }
        }
        if (n == null || n.trim().isEmpty()) {
            try { String p = new URL(url).getPath(); n = URLDecoder.decode(p.substring(p.lastIndexOf('/') + 1).replace("+", "%2B"), "UTF-8"); } catch (Exception e) { n = ""; }
        }
        if (n.trim().isEmpty()) n = "file";
        n = clean(n);
        if (mime != null) { int s = mime.indexOf(';'); if (s > 0) mime = mime.substring(0, s); String e = EXT.get(mime.trim().toLowerCase(Locale.ROOT)); if (e != null && (ext(n).isEmpty() || ext(n).matches("php|aspx?|jsp|html?|bin") && !e.equals("html"))) n = (ext(n).isEmpty() ? n : n.substring(0, n.length() - ext(n).length() - 1)) + "." + e; }
        return n;
    }
}
