package app.parus;

import android.Manifest;
import android.content.*;
import android.content.pm.PackageManager;
import android.media.MediaScannerConnection;
import android.net.*;
import android.os.*;
import java.io.File;
import java.util.*;
import org.json.*;

/** Список загрузок. Живёт только в основном процессе. */
class Dm {
    static final ArrayList<Loader.Task> list = new ArrayList<Loader.Task>(); static Context c; private static boolean saving;
    static File db() { return new File(c.getFilesDir(), "downloads.json"); }

    static void init(Context x) {
        c = x; Loader.muxer = new Mux(); conf();
        Loader.saver = new Loader.Saver() { public void save(Loader.Task t) { Dm.save(); if (t.state == Loader.DONE && !t.active) finished(t); } };
        try { JSONArray a = new JSONArray(App.read(db())); for (int i = 0; i < a.length(); i++) list.add(from(a.getJSONObject(i))); } catch (Exception ignored) { }
    }
    static void conf() { Loader.threads = Math.max(1, P.i("dThreads")); Loader.retries = P.i("dRetry"); Loader.limit = P.i("dLimit") * 1024L; Bt.maxPeers = P.i("btPeers"); Bt.upLimit = P.i("btUp") * 1024L; }

    static File folder(Context x) { if (c == null) c = x.getApplicationContext(); return folder(); }
    static File folder() {
        boolean ok = c.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED; String n = Net.clean(P.s("dDir").isEmpty() ? "Lo Pro" : P.s("dDir"));
        if (ok) { File d = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), n); if ((d.isDirectory() || d.mkdirs()) && d.canWrite()) return d; }
        File e = c.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS); return e != null ? e : new File(c.getFilesDir(), "dl");
    }
    static synchronized Loader.Task add(Intent i) {
        Loader.Task t = new Loader.Task(); t.id = System.currentTimeMillis(); while (find(t.id) != null) t.id++; t.created = System.currentTimeMillis();
        t.url = s(i, "url"); t.audioUrl = s(i, "audio"); t.name = Net.clean(s(i, "name")); t.mime = s(i, "mime"); t.hls = i.getBooleanExtra("hls", false); t.page = s(i, "page"); t.secret = i.getBooleanExtra("secret", false); t.dir = folder().getPath();
        t.hdr.ua = s(i, "ua"); t.hdr.referer = s(i, "referer"); t.hdr.cookie = s(i, "cookie"); t.hdr.cookieHost = FilterEngine.host(t.url); if (t.secret && t.hdr.cookie.isEmpty()) { t.hdr.cookie = "x"; t.hdr.cookieHost = "-"; }
        extra(t, s(i, "hd")); t.hdr.extraHost = t.hdr.cookieHost.equals("-") ? FilterEngine.host(t.url) : t.hdr.cookieHost; list.add(0, t); save(); return t;
    }
    private static void extra(Loader.Task t, String js) { if (js == null || js.isEmpty()) return; try { JSONObject o = new JSONObject(js); for (Iterator<String> i = o.keys(); i.hasNext(); ) { String k = i.next(); t.hdr.extra.put(k, o.getString(k)); } } catch (JSONException ignored) { } }
    static File btDir(Context x) { return new File(x.getFilesDir(), "torrents"); }
    static Loader.Task torrent(String key) { for (Loader.Task t : all()) if (t.bt && t.btKey().equals(key)) return t; return null; }
    /** Торрент в очередь загрузок. */
    static Loader.Task addTorrent(String key, String name, String url, String want, File dir) { Loader.Task t = torrent(key); if (t == null) { t = new Loader.Task(); t.id = t.created = System.currentTimeMillis(); t.bt = true; t.etag = key; t.name = name; t.url = url; t.dir = dir.getPath(); t.work = btDir(c).getPath(); synchronized (Dm.class) { list.add(0, t); } } t.want = want; if (!t.active) { t.state = Loader.WAIT; t.error = ""; } save(); WorkService.start(c); return t; }
    /** Готовый файл, созданный самим браузером. */
    static void ready(File f, String page) { Loader.Task t = new Loader.Task(); t.id = t.created = System.currentTimeMillis(); t.name = f.getName(); t.dir = f.getParent(); t.done = t.total = f.length(); t.mime = Net.mimeOf(t.name); t.page = page; t.state = Loader.DONE; synchronized (Dm.class) { list.add(0, t); } save(); }
    static String s(Intent i, String k) { String v = i.getStringExtra(k); return v == null ? "" : v; }
    static Loader.Task find(long id) { for (Loader.Task t : list) if (t.id == id) return t; return null; }
    static synchronized ArrayList<Loader.Task> all() { return new ArrayList<Loader.Task>(list); }

    static boolean wifiOk() {
        if (!P.b("dWifi")) return true; try { ConnectivityManager m = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE); NetworkInfo n = m.getActiveNetworkInfo(); return n != null && n.isConnected() && !m.isActiveNetworkMetered(); } catch (Exception e) { return true; }
    }
    /** Запустить очередь. @return число активных */
    static synchronized int pump() {
        conf(); int run = 0; for (Loader.Task t : list) if (t.active) run++; int max = Math.max(1, P.i("dMax")); if (!wifiOk()) { for (Loader.Task t : list) if (t.active && !t.stop) { t.cancel(); requeue(t); } return run; }
        for (int i = list.size() - 1; i >= 0 && run < max; i--) { final Loader.Task t = list.get(i); if (t.state == Loader.WAIT && !t.active) { t.active = true; run++; new Thread("task-" + t.id) { public void run() { Loader.run(t); WorkService.kick(); } }.start(); } }
        return run;
    }
    private static void requeue(final Loader.Task t) { new Thread() { public void run() { while (t.active) SystemClock.sleep(100); if (t.state == Loader.PAUSE) t.state = Loader.WAIT; WorkService.kick(); } }.start(); }
    static int waiting() { int n = 0; for (Loader.Task t : all()) if (t.state == Loader.WAIT) n++; return n; }
    static void resume(Loader.Task t) { if (t.active) return; t.state = Loader.WAIT; t.error = ""; save(); WorkService.start(c); }
    static void pause(Loader.Task t) { if (t.active) t.cancel(); else if (t.state == Loader.WAIT) t.state = Loader.PAUSE; save(); }
    static void remove(final Loader.Task t, final boolean file) {
        synchronized (Dm.class) { list.remove(t); } t.cancel(); save();
        new Thread() { public void run() { for (int i = 0; t.active && i < 100; i++) SystemClock.sleep(100); Loader.clean(t); if (file && (t.state == Loader.DONE || t.bt)) { File f = t.file(); if (t.bt) Loader.wipe(f); else f.delete(); scan(f, null); } } }.start();
    }
    private static void finished(Loader.Task t) { if (P.b("dScan") && !t.file().isDirectory()) scan(t.file(), t.mime); WorkService.done(t); }
    static void scan(File f, String m) { try { MediaScannerConnection.scanFile(c, new String[]{f.getPath()}, null, null); } catch (Exception ignored) { } }

    static synchronized void save() {
        try { JSONArray a = new JSONArray(); for (Loader.Task t : list) a.put(to(t)); App.write(db(), a.toString()); } catch (Exception ignored) { }
    }
    private static JSONObject to(Loader.Task t) throws JSONException {
        JSONObject o = new JSONObject(); synchronized (t) {
            o.put("id", t.id).put("url", t.url).put("au", t.audioUrl).put("name", t.name).put("dir", t.dir).put("mime", t.mime).put("err", t.error).put("etag", t.etag).put("page", t.page).put("total", t.total).put("done", t.done).put("cr", t.created).put("st", t.state).put("hls", t.hls).put("multi", t.multi).put("sec", t.secret).put("bt", t.bt).put("want", t.want).put("work", t.work).put("sd", t.segDone).put("sn", t.segTotal)
                    .put("ua", t.hdr.ua).put("ref", t.hdr.referer).put("ck", t.state == Loader.DONE ? "" : t.hdr.cookie).put("ch", t.hdr.cookieHost).put("hd", t.state == Loader.DONE ? "" : new JSONObject(t.hdr.extra).toString());
            if (t.pos != null) { JSONArray p = new JSONArray(); for (int i = 0; i < t.pos.length; i++) p.put(t.start[i]).put(t.pos[i]).put(t.end[i]); o.put("p", p); }
        } return o;
    }
    private static Loader.Task from(JSONObject o) {
        Loader.Task t = new Loader.Task(); t.id = o.optLong("id"); t.url = o.optString("url"); t.audioUrl = o.optString("au"); t.name = o.optString("name"); t.dir = o.optString("dir"); t.mime = o.optString("mime"); t.error = o.optString("err"); t.etag = o.optString("etag"); t.page = o.optString("page");
        t.total = o.optLong("total", -1); t.done = o.optLong("done"); t.created = o.optLong("cr"); t.state = o.optInt("st"); if (t.state == Loader.RUN || t.state == Loader.WAIT) t.state = Loader.PAUSE; t.hls = o.optBoolean("hls"); t.multi = o.optBoolean("multi"); t.secret = o.optBoolean("sec"); t.segDone = o.optInt("sd"); t.bt = o.optBoolean("bt"); t.want = o.optString("want"); t.work = o.optString("work"); t.segTotal = o.optInt("sn");
        t.hdr.ua = o.optString("ua"); t.hdr.referer = o.optString("ref"); t.hdr.cookie = o.optString("ck"); t.hdr.cookieHost = o.optString("ch"); extra(t, o.optString("hd")); t.hdr.extraHost = FilterEngine.host(t.url);
        JSONArray p = o.optJSONArray("p"); if (p != null) { int n = p.length() / 3; t.start = new long[n]; t.pos = new long[n]; t.end = new long[n]; for (int i = 0; i < n; i++) { t.start[i] = p.optLong(i * 3); t.pos[i] = p.optLong(i * 3 + 1); t.end[i] = p.optLong(i * 3 + 2); } }
        return t;
    }

    static boolean isMedia(String name, String mime) { return (mime != null && (mime.startsWith("video/") || mime.startsWith("audio/"))) || Net.ext(name).matches("mp4|m4v|webm|mkv|mov|3gp|ts|avi|flv|ogv|mp3|m4a|ogg|opus|aac|flac|wav"); }
    static Uri uri(File f) { return new Uri.Builder().scheme("content").authority("app.parus.browser.files").appendPath(android.util.Base64.encodeToString(f.getPath().getBytes(), android.util.Base64.URL_SAFE | android.util.Base64.NO_WRAP | android.util.Base64.NO_PADDING)).appendPath(f.getName()).build(); }
    static void openFile(Context a, Loader.Task t, boolean other) {
        if (t.bt && t.file().isDirectory()) { a.startActivity(new Intent(a, TorrentActivity.class).putExtra("key", t.btKey()).addFlags(a instanceof android.app.Activity ? 0 : Intent.FLAG_ACTIVITY_NEW_TASK)); return; }
        File f = t.file(); if (!f.exists()) { Ui.toast(a, "Файл удалён или перемещён"); return; } String m = Net.mimeOf(t.name);
        if (!other && isMedia(t.name, m)) {
            ArrayList<String> q = new ArrayList<String>(); for (Loader.Task x : all()) if (x.state == Loader.DONE && isMedia(x.name, "") && x.file().exists()) q.add(x.file().getPath());
            a.startActivity(new Intent(a, PlayerActivity.class).putExtra("url", f.getPath()).putExtra("title", t.name).putStringArrayListExtra("queue", q).addFlags(a instanceof android.app.Activity ? 0 : Intent.FLAG_ACTIVITY_NEW_TASK)); return;
        }
        try { a.startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(uri(f), m).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (Exception e) { Ui.toast(a, "Нет приложения для такого файла"); }
    }
    /** Бесплатно, через приложение «Google Диск» на телефоне: вход и ключи не нужны. */
    static void toDrive(Context a, File f) {
        Intent i = new Intent(Intent.ACTION_SEND).setType(Net.mimeOf(f.getName())).putExtra(Intent.EXTRA_STREAM, uri(f)).putExtra(Intent.EXTRA_SUBJECT, f.getName()).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION); i.setClipData(ClipData.newRawUri("", uri(f)));
        try { a.startActivity(new Intent(i).setPackage("com.google.android.apps.docs")); } catch (Exception e) { Ui.toast(a, "Приложение «Google Диск» не найдено"); try { a.startActivity(Intent.createChooser(i, "Отправить файл")); } catch (Exception ignored) { } }
    }
}
