package app.parus;

import android.content.Context;
import android.webkit.WebResourceResponse;
import java.io.*;
import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/** Обёртка над FilterEngine: списки, обновление, ответы-заглушки, счётчик. */
public class AdBlock {
    // код, название, адрес обновления
    static final String[][] LISTS = {
            {"easylist", "EasyList", "Основной список рекламы", "https://easylist.to/easylist/easylist.txt"},
            {"russian", "AdGuard Русский", "Реклама на русскоязычных сайтах", "https://filters.adtidy.org/extension/ublock/filters/1.txt"},
            {"mobile", "AdGuard Mobile", "Мобильная реклама", "https://filters.adtidy.org/extension/ublock/filters/11.txt"},
            {"ublock", "uBlock filters", "Сложная реклама, обход антиблокировщиков", "https://raw.githubusercontent.com/uBlockOrigin/uAssets/master/filters/filters.txt"},
            {"easyprivacy", "EasyPrivacy", "Слежка и счётчики", "https://easylist.to/easylist/easyprivacy.txt"},
            {"privacy", "uBlock Privacy", "Дополнительная защита от слежки", "https://raw.githubusercontent.com/uBlockOrigin/uAssets/master/filters/privacy.txt"},
            {"badware", "uBlock Badware", "Мошеннические и опасные сайты", "https://raw.githubusercontent.com/uBlockOrigin/uAssets/master/filters/badware.txt"},
            {"cookies", "AdGuard Cookie", "Окна «Мы используем cookie»", "https://filters.adtidy.org/extension/ublock/filters/18.txt"},
            {"social", "AdGuard Social", "Кнопки соцсетей и виджеты", "https://filters.adtidy.org/extension/ublock/filters/4.txt"}};
    static volatile FilterEngine eng; static volatile CountDownLatch ready = new CountDownLatch(1);
    static final AtomicInteger session = new AtomicInteger(); static volatile boolean updating;
    static final LinkedList<String> log = new LinkedList<String>();

    static File dir(Context c) { File d = new File(c.getFilesDir(), "filters"); d.mkdirs(); return d; }

    static void start(final Context c) {
        reload(c, new Runnable() { public void run() {
            int days = P.i("listUpdate");
            if (!App.incognito && P.b("ads") && days > 0 && System.currentTimeMillis() - P.l("listTime") > days * 86400000L && online(c)) update(c, null);
        } });
    }
    static boolean online(Context c) { try { android.net.NetworkInfo n = ((android.net.ConnectivityManager) c.getSystemService("connectivity")).getActiveNetworkInfo(); return n != null && n.isConnected(); } catch (Exception e) { return false; } }

    static void reload(final Context c, final Runnable done) {
        new Thread("filters") { public void run() {
            final FilterEngine e = new FilterEngine();
            Thread cos = new Thread("filters-css") { public void run() { for (BufferedReader r : open(c)) try { e.loadCosmetic(r); r.close(); } catch (Throwable ignored) { } } };
            if (P.b("ads")) {
                cos.start();
                for (BufferedReader r : open(c)) try { e.loadNetwork(r); r.close(); } catch (Throwable ignored) { }
            }
            e.finishNetwork();
            try { cos.join(); } catch (InterruptedException ignored) { }
            eng = e; ready.countDown(); if (done != null) done.run();
        } }.start();
    }
    private static ArrayList<BufferedReader> open(Context c) {
        ArrayList<BufferedReader> l = new ArrayList<BufferedReader>();
        for (String[] x : LISTS) if (P.b("l_" + x[0])) try { File f = new File(dir(c), x[0] + ".txt"); l.add(new BufferedReader(new InputStreamReader(f.exists() ? new FileInputStream(f) : c.getAssets().open("filters/" + x[0] + ".txt"), "UTF-8"), 1 << 16)); } catch (Exception ignored) { }
        for (String u : custom()) { File f = new File(dir(c), "c" + Long.toHexString(FilterEngine.h64(u)) + ".txt"); if (f.exists()) try { l.add(new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"))); } catch (Exception ignored) { } }
        l.add(new BufferedReader(new StringReader(userRules(c)))); return l;
    }
    static ArrayList<String> custom() { ArrayList<String> l = new ArrayList<String>(); for (String s : P.s("customLists").split("\\s+")) if (s.startsWith("http")) l.add(s); return l; }
    static String userRules(Context c) { return App.read(new File(dir(c), "user.rules")); }
    static void setUserRules(Context c, String s) { try { App.write(new File(dir(c), "user.rules"), s); } catch (IOException ignored) { } }

    static FilterEngine get() { if (eng == null) try { ready.await(5, TimeUnit.SECONDS); } catch (InterruptedException ignored) { } return eng; }

    interface Done { void done(int ok, int fail); }
    static void update(final Context c, final Done cb) {
        if (updating) return; updating = true;
        new Thread("filters-upd") { public void run() {
            int ok = 0, bad = 0; Net.Hdr h = new Net.Hdr(); h.ua = "Parus/" + App.ver();
            h.cookie = "x"; h.cookieHost = "-"; // никаких cookie при обновлении списков
            for (String[] x : LISTS) if (P.b("l_" + x[0])) { if (fetch(c, x[3], new File(dir(c), x[0] + ".txt"), h, 60000)) ok++; else bad++; }
            for (String u : custom()) { if (fetch(c, u, new File(dir(c), "c" + Long.toHexString(FilterEngine.h64(u)) + ".txt"), h, 20)) ok++; else bad++; }
            final int o = ok, b = bad; if (ok > 0) P.setL("listTime", System.currentTimeMillis());
            reload(c, new Runnable() { public void run() { updating = false; if (cb != null) App.ui.post(new Runnable() { public void run() { cb.done(o, b); } }); } });
        } }.start();
    }
    private static boolean fetch(Context c, String u, File f, Net.Hdr h, int min) {
        try {
            String t = include(u, h, 0); if (t.length() < min || !(t.contains("||") || t.contains("##") || t.contains("0.0.0.0")) || t.trim().startsWith("<")) return false;
            App.write(f, t); return true;
        } catch (Exception e) { return false; }
    }
    private static String include(String u, Net.Hdr h, int d) throws IOException {
        String t = Net.text(u, h, 24 << 20); if (d > 1 || !t.contains("!#include")) return t;
        StringBuilder b = new StringBuilder();
        for (String l : t.split("\n")) { if (l.startsWith("!#include ")) { String p = l.substring(10).trim(); if (!p.contains("..") && !p.contains("://")) b.append(include(u.substring(0, u.lastIndexOf('/') + 1) + p, h, d + 1)); } else b.append(l); b.append('\n'); }
        return b.toString();
    }

    static void hit(String url, String rule) {
        session.incrementAndGet();
        synchronized (log) { log.addFirst(FilterEngine.host(url) + "\n" + rule); if (log.size() > 300) log.removeLast(); }
    }
    static void flush() { int n = session.getAndSet(0); if (n > 0 && !App.incognito) P.setL("blocked", P.l("blocked") + n); }
    static long total() { return P.l("blocked") + (App.incognito ? 0 : session.get()); }

    static final byte[] GIF = {71, 73, 70, 56, 57, 97, 1, 0, 1, 0, (byte) 128, 0, 0, 0, 0, 0, 0, 0, 0, 33, (byte) 249, 4, 1, 0, 0, 0, 0, 44, 0, 0, 0, 0, 1, 0, 1, 0, 0, 2, 2, 68, 1, 0, 59};
    static WebResourceResponse stub(String url, int type) { return stub(url, type, null); }
    static WebResourceResponse stub(String url, int type, String origin) {
        String mime = "text/plain", body = ""; byte[] raw = null;
        String p = url.toLowerCase(Locale.ROOT); int q = p.indexOf('?'); if (q > 0) p = p.substring(0, q);
        if ((type & FilterEngine.IMAGE) != 0 || p.matches(".*\\.(gif|png|jpe?g|webp|svg|avif)$")) { mime = "image/gif"; raw = GIF; }
        else if ((type & FilterEngine.FRAME) != 0) { mime = "text/html"; body = "<!doctype html><title></title>"; }
        else if ((type & FilterEngine.CSS) != 0) mime = "text/css";
        else if ((type & FilterEngine.SCRIPT) != 0) {
            mime = "application/javascript";
            // заглушки, чтобы сайт не ломался без рекламного скрипта
            if (p.contains("adsbygoogle")) body = "window.adsbygoogle={loaded:true,push:function(){}};";
            else if (p.contains("/gpt.js")) body = "(function(){var n=function(){},t=function(){return p},p=new Proxy(n,{get:function(a,k){return k==='then'?undefined:k===Symbol.toPrimitive?function(){return''}:t},apply:t});window.googletag=window.googletag||{};var q=googletag.cmd||[];googletag.pubads=t;googletag.companionAds=t;googletag.defineSlot=t;googletag.defineOutOfPageSlot=t;googletag.sizeMapping=t;googletag.enableServices=n;googletag.display=n;googletag.destroySlots=n;googletag.apiReady=true;googletag.cmd={push:function(f){try{f()}catch(e){}}};for(var i=0;i<q.length;i++)googletag.cmd.push(q[i])})();";
            else if (p.contains("google-analytics") || p.contains("googletagmanager")) body = "window.ga=window.ga||function(){var a=arguments,c=a[a.length-1];if(c&&typeof c.hitCallback==='function')setTimeout(c.hitCallback,1);if(typeof a[0]==='function')a[0]({get:function(){return''},send:function(){},set:function(){}})};ga.loaded=true;ga.create=ga.getByName=function(){return{get:function(){},set:function(){},send:function(){}}};ga.getAll=function(){return[]};window.dataLayer=window.dataLayer||[];";
            else if (p.contains("mc.yandex") || p.contains("/metrika/")) body = "(function(){function Y(){}['hit','reachGoal','params','notBounce','extLink','file','userParams','setUserID','addFileExtension','destruct','trackLinks','clickmap','accurateTrackBounce'].forEach(function(k){Y.prototype[k]=function(){var c=arguments[arguments.length-1];if(typeof c==='function')setTimeout(c,1)}});Y.prototype.getClientID=function(){return''};window.Ya=window.Ya||{};Ya.Metrika=Ya.Metrika||Y;Ya.Metrika2=Ya.Metrika2||Y})();";
        }
        Map<String, String> h = new HashMap<String, String>(); h.put("Access-Control-Allow-Origin", origin == null ? "*" : origin); if (origin != null) { h.put("Access-Control-Allow-Credentials", "true"); h.put("Vary", "Origin"); } h.put("Cache-Control", "no-store");
        try { return new WebResourceResponse(mime, "utf-8", 200, "OK", h, new ByteArrayInputStream(raw != null ? raw : body.getBytes("UTF-8"))); } catch (UnsupportedEncodingException e) { return null; }
    }
}
