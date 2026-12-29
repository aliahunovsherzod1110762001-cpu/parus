package app.parus;

import android.os.Build;
import android.webkit.ValueCallback;
import app.parus.Net;
import app.parus.Tab;
import com.google.android.exoplayer2.C;
import com.google.android.exoplayer2.text.ttml.TtmlNode;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.json.JSONArray;

/* loaded from: /tmp/w/classes.dex */
class PageSave {

    interface Done {
        void done(File file, String str);
    }

    PageSave() {
    }

    private static void put(ZipOutputStream zipOutputStream, String str, byte[] bArr) throws IOException {
        zipOutputStream.putNextEntry(new ZipEntry(str));
        zipOutputStream.write(bArr);
        zipOutputStream.closeEntry();
    }

    static String stamp() {
        return new SimpleDateFormat("yyyy-MM-dd HH-mm").format(new Date());
    }

    static void archive(MainActivity mainActivity, Tab tab, final Done done) {
        final File unique = Loader.unique(new File(Dm.folder(mainActivity), Net.clean((tab.title.isEmpty() ? tab.host() : tab.title) + ".mht")));
        tab.web.saveWebArchive(unique.getPath(), false, new ValueCallback<String>() { // from class: app.parus.PageSave.1
            @Override // android.webkit.ValueCallback
            public void onReceiveValue(String str) {
                Done.this.done(str == null ? null : unique, str == null ? "Страница не сохранилась" : null);
            }
        });
    }

    /* renamed from: app.parus.PageSave$2, reason: invalid class name */
    class AnonymousClass2 implements ValueCallback<String> {
        final /* synthetic */ MainActivity val$a;
        final /* synthetic */ Done val$d;
        final /* synthetic */ boolean val$ds;
        final /* synthetic */ String val$host;
        final /* synthetic */ File val$mht;
        final /* synthetic */ Tab val$t;
        final /* synthetic */ String val$title;
        final /* synthetic */ String val$ua;
        final /* synthetic */ String val$url;

        /* renamed from: app.parus.PageSave$2$1, reason: invalid class name */
        class AnonymousClass1 implements ValueCallback<String> {
            final /* synthetic */ String val$html;

            AnonymousClass1(String str) {
                this.val$html = str;
            }

            /* JADX WARN: Type inference failed for: r0v12, types: [app.parus.PageSave$2$1$1] */
            @Override // android.webkit.ValueCallback
            public void onReceiveValue(String str) {
                final ArrayList arrayList;
                final ArrayList<String> pageRequests = AnonymousClass2.this.val$t.pageRequests();
                final ArrayList<String> netLog = AnonymousClass2.this.val$t.netLog();
                synchronized (AnonymousClass2.this.val$t.console) {
                    arrayList = new ArrayList(AnonymousClass2.this.val$t.console);
                }
                final ArrayList<Tab.Media> videos = AnonymousClass2.this.val$t.videos();
                new Thread("save") { // from class: app.parus.PageSave.2.1.1
                    @Override // java.lang.Thread, java.lang.Runnable
                    public void run() {
                        Exception e;
                        File file;
                        final String message;
                        final File file2;
                        try {
                            file2 = Loader.unique(new File(Dm.folder(AnonymousClass2.this.val$a), Net.clean("Код " + AnonymousClass2.this.val$host + " " + PageSave.stamp() + ".zip")));
                        } catch (Exception e2) {
                            e = e2;
                            file = null;
                        }
                        try {
                            PageSave.write(file2, AnonymousClass2.this.val$a, AnonymousClass2.this.val$t, AnonymousClass2.this.val$url, AnonymousClass2.this.val$ua, AnonymousClass2.this.val$title, AnonymousClass2.this.val$ds, AnonymousClass1.this.val$html, AnonymousClass2.this.val$mht, pageRequests, netLog, arrayList, videos);
                            message = null;
                        } catch (Exception e3) {
                            e = e3;
                            file = file2;
                            message = e.getMessage();
                            if (file != null) {
                                file.delete();
                            }
                            file2 = null;
                            AnonymousClass2.this.val$mht.delete();
                            App.ui.post(new Runnable() { // from class: app.parus.PageSave.2.1.1.1
                                @Override // java.lang.Runnable
                                public void run() {
                                    AnonymousClass2.this.val$d.done(file2, (message == null && file2 == null) ? "Не получилось" : message);
                                }
                            });
                        }
                        AnonymousClass2.this.val$mht.delete();
                        App.ui.post(new Runnable() { // from class: app.parus.PageSave.2.1.1.1
                            @Override // java.lang.Runnable
                            public void run() {
                                AnonymousClass2.this.val$d.done(file2, (message == null && file2 == null) ? "Не получилось" : message);
                            }
                        });
                    }
                }.start();
            }
        }

        AnonymousClass2(Tab tab, File file, MainActivity mainActivity, String str, String str2, String str3, String str4, boolean z, Done done) {
            this.val$t = tab;
            this.val$mht = file;
            this.val$a = mainActivity;
            this.val$host = str;
            this.val$url = str2;
            this.val$ua = str3;
            this.val$title = str4;
            this.val$ds = z;
            this.val$d = done;
        }

        @Override // android.webkit.ValueCallback
        public void onReceiveValue(String str) {
            this.val$t.web.saveWebArchive(this.val$mht.getPath(), false, new AnonymousClass1(str));
        }
    }

    static void code(MainActivity mainActivity, Tab tab, Done done) {
        File file = new File(mainActivity.getCacheDir(), "page.mht");
        file.delete();
        String str = tab.url;
        String ua = tab.ua();
        tab.web.evaluateJavascript("document.documentElement.outerHTML", new AnonymousClass2(tab, file, mainActivity, tab.host(), str, ua, tab.title, tab.docStart, done));
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Removed duplicated region for block: B:122:0x03f0 A[Catch: all -> 0x018f, TryCatch #5 {all -> 0x018f, blocks: (B:3:0x0011, B:6:0x0084, B:9:0x00ed, B:12:0x00f8, B:15:0x0116, B:16:0x0131, B:18:0x0137, B:22:0x0151, B:23:0x01b7, B:30:0x01c3, B:32:0x01e7, B:34:0x01f1, B:35:0x0221, B:37:0x022a, B:38:0x023d, B:40:0x0243, B:41:0x0258, B:43:0x025e, B:45:0x0278, B:46:0x027e, B:47:0x02a1, B:49:0x02a7, B:50:0x02ba, B:52:0x02c0, B:54:0x02ce, B:56:0x02d4, B:65:0x02df, B:107:0x0334, B:99:0x03c1, B:116:0x03e8, B:122:0x03f0, B:123:0x03f3, B:134:0x03f4, B:139:0x0264, B:143:0x0194), top: B:2:0x0011, inners: #4 }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
    */
    public static void write(File file, MainActivity mainActivity, Tab tab, String str, String str2, String str3, boolean z, String str4, File file2, ArrayList<String> arrayList, ArrayList<String> arrayList2, ArrayList<String> arrayList3, ArrayList<Tab.Media> arrayList4) throws Exception {
        HttpURLConnection httpURLConnection;
        int i;
        HttpURLConnection open;
        String str5;
        ZipOutputStream zipOutputStream = new ZipOutputStream(new BufferedOutputStream(new FileOutputStream(file)));
        try {
            StringBuilder sb = new StringBuilder();
            sb.append("Адрес: ").append(str).append("\nНазвание: ").append(str3).append("\nСохранено: ").append(stamp()).append("\nПарус ").append(App.ver()).append(", Android ").append(Build.VERSION.RELEASE).append(", ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append("\nUser-Agent: ").append(str2).append("\nСкрипт на старте страницы: ").append(z ? "работает" : "НЕ работает: " + Tab.docErr).append("\nВложенных окон запрошено: ").append(tab.asked.size()).append(", скрипт работает в: ").append(tab.frames).append("\nРежим защиты: ").append(P.level(FilterEngine.host(str))).append("\nЗагрузка видео: ").append(P.s("vEngine")).append("\nЗапасной путь: ").append(Relay.sites).append("\nПроверка сети: ").append(Relay.check(FilterEngine.host(str), str.startsWith("http:") ? 80 : 443, !str.startsWith("http:")).text()).append("\nБлокировка рекламы: ").append(P.adsOn(FilterEngine.host(str)) ? "включена" : "выключена").append("\n\nНайденные видео: ").append(arrayList4.size()).append('\n');
            Iterator<Tab.Media> it = arrayList4.iterator();
            while (it.hasNext()) {
                Tab.Media next = it.next();
                StringBuilder append = sb.append("- [").append(next.kind);
                if (next.hls()) {
                    str5 = ", HLS";
                } else {
                    str5 = next.dash() ? ", DASH" : TtmlNode.ANONYMOUS_REGION_ID;
                }
                append.append(str5).append(", тип ").append(next.master).append("] ").append(next.url).append("\n  со страницы ").append(next.page).append("\n  заголовки: ").append(names(next.hd)).append('\n');
            }
            sb.append("\nНе открылись в плеере: ").append(tab.failed).append("\n\nФайлы:\npage.html - страница после работы скриптов\nsource.html - исходный код с сервера\npage.mht - страница целиком вместе с вложенными окнами (открывается в Chrome)\nfiles/ - скрипты, стили и плейлисты\nnetwork.txt - все запросы и что заблокировано\nconsole.txt - сообщения и ошибки скриптов\n\nCookie, пароли и введённый текст сюда не записываются.\n");
            put(zipOutputStream, "info.txt", sb.toString().getBytes(C.UTF8_NAME));
            if (str4 != null && str4.startsWith("\"")) {
                put(zipOutputStream, "page.html", new JSONArray("[" + str4 + "]").getString(0).getBytes(C.UTF8_NAME));
            }
            Net.Hdr hdr = new Net.Hdr();
            hdr.ua = str2;
            try {
                put(zipOutputStream, "source.html", Net.text(str, hdr, 8388608).getBytes(C.UTF8_NAME));
            } catch (Exception e) {
                put(zipOutputStream, "source.html.error.txt", String.valueOf(e.getMessage()).getBytes(C.UTF8_NAME));
            }
            if (file2.exists()) {
                FileInputStream fileInputStream = new FileInputStream(file2);
                zipOutputStream.putNextEntry(new ZipEntry("page.mht"));
                byte[] bArr = new byte[C.DEFAULT_BUFFER_SEGMENT_SIZE];
                while (true) {
                    int read = fileInputStream.read(bArr);
                    if (read <= 0) {
                        break;
                    } else {
                        zipOutputStream.write(bArr, 0, read);
                    }
                }
                zipOutputStream.closeEntry();
                fileInputStream.close();
            }
            put(zipOutputStream, "network.txt", join(arrayList2));
            put(zipOutputStream, "console.txt", join(arrayList3));
            HashSet hashSet = new HashSet();
            StringBuilder sb2 = new StringBuilder();
            long j = 0;
            int i2 = 0;
            Iterator<String> it2 = arrayList.iterator();
            while (it2.hasNext()) {
                String next2 = it2.next();
                String ext = Net.ext(Fast.path(next2));
                boolean z2 = false;
                Iterator<Tab.Media> it3 = arrayList4.iterator();
                while (it3.hasNext()) {
                    Tab.Media next3 = it3.next();
                    z2 = (next3.url.equals(next2) && (next3.hls() || next3.dash())) ? true : z2;
                }
                if (z2 || ext.matches("js|mjs|css|m3u8|mpd|json")) {
                    if (i2 < 120 && j <= 26214400) {
                        HttpURLConnection httpURLConnection2 = null;
                        try {
                            try {
                                Net.Hdr hdr2 = new Net.Hdr();
                                hdr2.ua = str2;
                                String refOf = tab.refOf(next2);
                                if (refOf == null) {
                                    refOf = str;
                                }
                                hdr2.referer = refOf;
                                open = Net.open(next2, hdr2, null);
                                try {
                                } catch (Exception e2) {
                                    e = e2;
                                    httpURLConnection = open;
                                    try {
                                        sb2.append("- ").append(next2).append("  ").append(e.getMessage()).append('\n');
                                        if (httpURLConnection != null) {
                                            httpURLConnection.disconnect();
                                            i = i2;
                                        } else {
                                            i = i2;
                                        }
                                        i2 = i;
                                    } catch (Throwable th) {
                                        th = th;
                                        httpURLConnection2 = httpURLConnection;
                                        if (httpURLConnection2 != null) {
                                            httpURLConnection2.disconnect();
                                        }
                                        throw th;
                                    }
                                }
                            } catch (Exception e3) {
                                e = e3;
                                httpURLConnection = null;
                            }
                            if (open.getResponseCode() >= 400) {
                                sb2.append("- ").append(next2).append("  ошибка ").append(open.getResponseCode()).append('\n');
                                if (open != null) {
                                    open.disconnect();
                                }
                            } else {
                                byte[] read2 = Net.read(open.getInputStream(), 4194304);
                                String clean = Net.clean(Net.fileName(next2, null, null));
                                if (Net.ext(clean).isEmpty()) {
                                    clean = clean + (z2 ? ".m3u8" : ".txt");
                                }
                                int i3 = 2;
                                String str6 = clean;
                                while (!hashSet.add(str6)) {
                                    str6 = i3 + "_" + clean;
                                    i3++;
                                }
                                put(zipOutputStream, "files/" + str6, read2);
                                sb2.append(str6).append("  <-  ").append(next2).append('\n');
                                j += read2.length;
                                i = i2 + 1;
                                if (open != null) {
                                    open.disconnect();
                                }
                                i2 = i;
                            }
                        } catch (Throwable th2) {
                            th = th2;
                            if (httpURLConnection2 != null) {
                            }
                            throw th;
                        }
                    }
                }
            }
            put(zipOutputStream, "files.txt", sb2.toString().getBytes(C.UTF8_NAME));
        } finally {
            zipOutputStream.close();
        }
    }

    private static String names(Map<String, String> map) {
        if (map == null) {
            return "нет";
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : map.entrySet()) {
            String lowerCase = entry.getKey().toLowerCase();
            sb.append(sb.length() > 0 ? ", " : TtmlNode.ANONYMOUS_REGION_ID).append(entry.getKey());
            if (lowerCase.equals(TtmlNode.ATTR_TTS_ORIGIN) || lowerCase.startsWith("accept") || lowerCase.startsWith("sec-")) {
                sb.append(": ").append(entry.getValue());
            }
        }
        return sb.length() == 0 ? "нет" : sb.toString();
    }

    private static byte[] join(List<String> list) throws IOException {
        StringBuilder sb = new StringBuilder();
        Iterator<String> it = list.iterator();
        while (it.hasNext()) {
            sb.append(it.next()).append('\n');
        }
        return sb.toString().getBytes(C.UTF8_NAME);
    }
}