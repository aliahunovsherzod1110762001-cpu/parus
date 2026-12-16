package app.parus;

import android.os.Build;
import android.webkit.*;
import java.io.*;
import java.net.HttpURLConnection;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.zip.*;

/** «Код сайта»: страница, вложенные окна, скрипты и журнал запросов в одном ZIP. Cookie и пароли не входят. */
class PageSave {
    interface Done { void done(File f, String err); }
    private static void put(ZipOutputStream z, String n, byte[] b) throws IOException { z.putNextEntry(new ZipEntry(n)); z.write(b); z.closeEntry(); }
    static String stamp() { return new SimpleDateFormat("yyyy-MM-dd HH-mm").format(new Date()); }

    static void archive(final MainActivity a, final Tab t, final Done d) { final File f = Loader.unique(new File(Dm.folder(a), Net.clean((t.title.isEmpty() ? t.host() : t.title) + ".mht"))); t.web.saveWebArchive(f.getPath(), false, new ValueCallback<String>() { public void onReceiveValue(String s) { d.done(s == null ? null : f, s == null ? "Страница не сохранилась" : null); } }); }

    static void code(final MainActivity a, final Tab t, final Done d) {
        final File mht = new File(a.getCacheDir(), "page.mht"); mht.delete(); final String url = t.url, ua = t.ua(), host = t.host(), title = t.title; final boolean ds = t.docStart;
        t.web.evaluateJavascript("document.documentElement.outerHTML", new ValueCallback<String>() { public void onReceiveValue(final String html) {
            t.web.saveWebArchive(mht.getPath(), false, new ValueCallback<String>() { public void onReceiveValue(String s) {
                final ArrayList<String> req = t.pageRequests(), net, con; net = t.netLog(); synchronized (t.console) { con = new ArrayList<String>(t.console); } final ArrayList<Tab.Media> vid = t.videos();
                new Thread("save") { public void run() { String er = null; File f = null; try { f = Loader.unique(new File(Dm.folder(a), Net.clean("Код " + host + " " + stamp() + ".zip"))); write(f, a, t, url, ua, title, ds, html, mht, req, net, con, vid); } catch (Exception e) { er = e.getMessage(); if (f != null) f.delete(); f = null; } mht.delete(); final File o = f; final String x = er; App.ui.post(new Runnable() { public void run() { d.done(o, x == null && o == null ? "Не получилось" : x); } }); } }.start();
            } });
        } });
    }
    private static void write(File f, MainActivity a, Tab t, String url, String ua, String title, boolean ds, String html, File mht, ArrayList<String> req, ArrayList<String> net, ArrayList<String> con, ArrayList<Tab.Media> vid) throws Exception {
        ZipOutputStream z = new ZipOutputStream(new BufferedOutputStream(new FileOutputStream(f)));
        try {
            StringBuilder i = new StringBuilder(); i.append("Адрес: ").append(url).append("\nНазвание: ").append(title).append("\nСохранено: ").append(stamp()).append("\nПарус ").append(App.ver()).append(", Android ").append(Build.VERSION.RELEASE).append(", ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append("\nUser-Agent: ").append(ua).append("\nСкрипт на старте страницы: ").append(ds ? "работает" : "НЕ работает: " + Tab.docErr).append("\nВложенных окон запрошено: ").append(t.asked.size()).append(", скрипт работает в: ").append(t.frames).append("\nЗапасная вставка: ").append(P.b("frameFix")).append("\nБлокировка рекламы: ").append(P.adsOn(FilterEngine.host(url)) ? "включена" : "выключена").append("\n\nНайденные видео: ").append(vid.size()).append('\n');
            for (Tab.Media m : vid) i.append("- [").append(m.kind).append(m.hls() ? ", HLS" : m.dash() ? ", DASH" : "").append(", тип ").append(m.master).append("] ").append(m.url).append("\n  со страницы ").append(m.page).append("\n  заголовки: ").append(names(m.hd)).append('\n');
            i.append("\nНе открылись в плеере: ").append(t.failed).append("\n\nФайлы:\npage.html - страница после работы скриптов\nsource.html - исходный код с сервера\npage.mht - страница целиком вместе с вложенными окнами (открывается в Chrome)\nfiles/ - скрипты, стили и плейлисты\nnetwork.txt - все запросы и что заблокировано\nconsole.txt - сообщения и ошибки скриптов\n\nCookie, пароли и введённый текст сюда не записываются.\n"); put(z, "info.txt", i.toString().getBytes("UTF-8"));
            if (html != null && html.startsWith("\"")) put(z, "page.html", new org.json.JSONArray("[" + html + "]").getString(0).getBytes("UTF-8"));
            Net.Hdr h = new Net.Hdr(); h.ua = ua; try { put(z, "source.html", Net.text(url, h, 8 << 20).getBytes("UTF-8")); } catch (Exception e) { put(z, "source.html.error.txt", String.valueOf(e.getMessage()).getBytes("UTF-8")); }
            if (mht.exists()) { InputStream in = new FileInputStream(mht); z.putNextEntry(new ZipEntry("page.mht")); byte[] b = new byte[65536]; int n; while ((n = in.read(b)) > 0) z.write(b, 0, n); z.closeEntry(); in.close(); }
            put(z, "network.txt", join(net)); put(z, "console.txt", join(con)); HashSet<String> names = new HashSet<String>(); StringBuilder map = new StringBuilder(); long total = 0; int n = 0;
            for (String u : req) {
                String e = Net.ext(Fast.path(u)); boolean pl = false; for (Tab.Media m : vid) if (m.url.equals(u) && (m.hls() || m.dash())) pl = true; if (!pl && !e.matches("js|mjs|css|m3u8|mpd|json") || n >= 120 || total > 25 << 20) continue;
                HttpURLConnection c = null; try { Net.Hdr x = new Net.Hdr(); x.ua = ua; String rf = t.refOf(u); x.referer = rf == null ? url : rf; c = Net.open(u, x, null); if (c.getResponseCode() >= 400) { map.append("- ").append(u).append("  ошибка ").append(c.getResponseCode()).append('\n'); continue; } byte[] b = Net.read(c.getInputStream(), 4 << 20); String nm = Net.clean(Net.fileName(u, null, null)); if (Net.ext(nm).isEmpty()) nm += pl ? ".m3u8" : ".txt"; String k = nm; for (int q = 2; !names.add(k); q++) k = q + "_" + nm; put(z, "files/" + k, b); map.append(k).append("  <-  ").append(u).append('\n'); total += b.length; n++; } catch (Exception er) { map.append("- ").append(u).append("  ").append(er.getMessage()).append('\n'); } finally { if (c != null) c.disconnect(); }
            } put(z, "files.txt", map.toString().getBytes("UTF-8"));
        } finally { z.close(); }
    }
    private static String names(Map<String, String> h) { if (h == null) return "нет"; StringBuilder b = new StringBuilder(); for (Map.Entry<String, String> e : h.entrySet()) { String k = e.getKey().toLowerCase(); b.append(b.length() > 0 ? ", " : "").append(e.getKey()); if (k.equals("origin") || k.startsWith("accept") || k.startsWith("sec-")) b.append(": ").append(e.getValue()); } return b.length() == 0 ? "нет" : b.toString(); }
    private static byte[] join(List<String> l) throws IOException { StringBuilder b = new StringBuilder(); for (String s : l) b.append(s).append('\n'); return b.toString().getBytes("UTF-8"); }
}
