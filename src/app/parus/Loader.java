package app.parus;

import java.io.*;
import java.net.HttpURLConnection;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import javax.crypto.Cipher;
import javax.crypto.spec.*;

/** Многопоточная загрузка с докачкой: обычные файлы и HLS. Чистая Java. */
public class Loader {
    public static final int WAIT = 0, RUN = 1, PAUSE = 2, DONE = 3, FAIL = 4;

    public static class Task {
        public long id, total = -1, created, done, started; public String url = "", audioUrl = "", name = "", dir = "", mime = "", error = "", etag = "", page = "";
        public volatile int state; public boolean hls, multi, secret, bt; public String want = "", work = ""; public volatile int peers; public Net.Hdr hdr = new Net.Hdr();
        public long[] start, pos, end; // части обычного файла
        public int segDone, segTotal;
        public volatile long speed; public volatile boolean stop, active, muxing;
        volatile boolean failed;
        void cancel0(Object why) { if (!stop) failed = true; cancel(); }
        final Set<HttpURLConnection> conns = Collections.synchronizedSet(new HashSet<HttpURLConnection>());
        public File file() { return new File(dir, name); } public String btKey() { return etag; }
        public File part() { return new File(dir, "." + id + ".part"); }
        public File tmp() { return new File(dir, "." + id + ".hls"); }
        public synchronized long bytes() { if (pos == null) return done; long s = 0; for (int i = 0; i < pos.length; i++) s += pos[i] - start[i]; return s; }
        public int percent() { if (state == DONE) return 100; if (hls) return segTotal > 0 ? (int) (segDone * 100L / segTotal) : 0; return total > 0 ? (int) (bytes() * 100 / total) : -1; }
        public void cancel() { stop = true; synchronized (conns) { for (final HttpURLConnection c : conns) new Thread() { public void run() { try { c.disconnect(); } catch (Exception ignored) { } } }.start(); } }
    }
    /** Склейка потоков в mp4 (на Android). Возвращает итоговый файл или null. */
    public interface Muxer { File mux(File video, File audio, File out) throws Exception; }
    public interface Saver { void save(Task t); }

    public static volatile int threads = 8, retries = 5; public static volatile long limit = 0; // байт/с
    public static volatile Muxer muxer; public static volatile Saver saver;
    private static long winStart, winBytes;
    static void throttle(int n) throws InterruptedException {
        long sleep = 0;
        synchronized (Loader.class) {
            if (limit <= 0) return; long now = System.currentTimeMillis();
            if (now - winStart > 1000) { winStart = now; winBytes = 0; }
            winBytes += n; long due = winBytes * 1000 / limit; sleep = due - (now - winStart);
        }
        if (sleep > 0) Thread.sleep(Math.min(sleep, 3000));
    }
    static class Stop extends IOException { Stop() { super("Остановлено"); } }
    static class Fatal extends IOException { Fatal(String s) { super(s); } }

    public static void run(Task t) {
        t.active = true; t.stop = false; t.failed = false; t.error = ""; t.state = RUN; t.started = System.currentTimeMillis();
        try {
            new File(t.dir).mkdirs();
            if (t.bt) torrent(t); else if (t.hls) hls(t); else plain(t);
            t.state = DONE;
        } catch (Stop e) { t.state = PAUSE; }
        catch (Throwable e) { if (t.stop && !t.failed) t.state = PAUSE; else { t.state = FAIL; t.error = e.getMessage() == null ? e.toString() : e.getMessage(); } }
        finally { t.active = false; t.muxing = false; t.speed = 0; Saver s = saver; if (s != null) s.save(t); }
    }

    static File unique(File f) {
        if (!f.exists()) return f; String n = f.getName(), e = Net.ext(n), b = e.isEmpty() ? n : n.substring(0, n.length() - e.length() - 1);
        for (int i = 1; ; i++) { File x = new File(f.getParent(), b + " (" + i + ")" + (e.isEmpty() ? "" : "." + e)); if (!x.exists()) return x; }
    }

    // ---------------------------------------------------------------- торрент

    static void torrent(Task t) throws Exception {
        Bt.Swarm s = Bt.live.get(t.btKey()); try {
            if (s == null) { File m = new File(new File(t.work, t.btKey()), "meta.torrent"); s = new Bt.Swarm(m.exists() ? Bt.torrent(Net.read(new FileInputStream(m), 32 << 20)) : Bt.magnet(t.url), new File(t.dir), new File(t.work)); } s.start();
            while (s.meta == null) { if (t.stop) throw new Stop(); if (!s.error.isEmpty()) throw new Fatal(s.error); t.peers = s.connected(); Thread.sleep(300); }
            boolean[] w = new boolean[s.meta.files.size()]; if (t.want.isEmpty()) Arrays.fill(w, true); else for (String x : t.want.split(",")) { int i = Integer.parseInt(x); if (i < w.length) w[i] = true; } s.select(w); t.name = s.meta.name; t.total = s.need(); t.done = s.done(); if (new File(t.dir).getUsableSpace() < t.total - t.done) throw new Fatal("Не хватает места: нужно " + (t.total - t.done) / (1 << 20) + " МБ"); s.save(); s.download(true); if (saver != null) saver.save(t); long sv = System.currentTimeMillis();
            while (!s.complete() && t.total > 0) { if (t.stop) throw new Stop(); if (!s.error.isEmpty()) throw new Fatal(s.error); t.done = Math.min(t.total, s.done()); t.speed = s.speed; t.peers = s.connected(); if (System.currentTimeMillis() - sv > 5000 && saver != null) { sv = System.currentTimeMillis(); saver.save(t); } Thread.sleep(400); }
            s.empties(); t.done = t.total; s.save();
        } finally { t.peers = 0; if (s != null) s.stop(); }
    }

    // ---------------------------------------------------------------- обычный файл

    static void plain(final Task t) throws Exception {
        final File part = t.part();
        if (t.pos == null || !part.exists()) {
            HttpURLConnection c = retryOpen(t, t.url, "bytes=0-0");
            int code = c.getResponseCode(); long total = -1; boolean multi = false;
            if (code == 206) { String r = c.getHeaderField("Content-Range"); if (r != null && r.contains("/")) try { total = Long.parseLong(r.substring(r.indexOf('/') + 1).trim()); multi = total > 0; } catch (NumberFormatException ignored) { } }
            else total = Net.len(c);
            t.etag = c.getHeaderField("ETag") == null ? "" : c.getHeaderField("ETag");
            if (t.mime.isEmpty() && c.getContentType() != null) t.mime = c.getContentType();
            c.disconnect(); t.conns.remove(c);
            if (code == 206 && total == 0) { total = 0; }
            t.total = total; t.multi = multi;
            int n = multi && total > 1 << 20 ? Math.max(1, Math.min(threads, (int) (total / (512 << 10)))) : 1;
            synchronized (t) { t.start = new long[n]; t.pos = new long[n]; t.end = new long[n]; for (int i = 0; i < n; i++) { t.start[i] = t.pos[i] = multi ? total * i / n : 0; t.end[i] = multi ? total * (i + 1) / n : Long.MAX_VALUE; } }
            if (total > 0 && new File(t.dir).getUsableSpace() < total) { t.pos = null; throw new Fatal("Не хватает места: нужно " + total / (1 << 20) + " МБ"); }
            RandomAccessFile f = new RandomAccessFile(part, "rw"); f.setLength(multi ? total : 0); f.close();
        } else if (!t.multi) { t.pos[0] = 0; }
        if (saver != null) saver.save(t);
        final AtomicReference<Throwable> err = new AtomicReference<Throwable>();
        Thread[] th = new Thread[t.pos.length];
        for (int i = 0; i < th.length; i++) { final int k = i; th[i] = new Thread("dl-" + t.id + "-" + i) { public void run() { try { int j = k; while (j >= 0) { piece(t, j, part); j = t.multi ? steal(t) : -1; } } catch (Throwable e) { if (err.compareAndSet(null, e)) t.cancel0(err); } } }; th[i].start(); }
        meter(t, th);
        Throwable e = err.get();
        if (e != null) { if (userStop(t, err)) throw new Stop(); throw e instanceof Exception ? (Exception) e : new IOException(e.toString()); }
        if (t.stop) throw new Stop(); if (t.multi) for (int i = 0; i < t.pos.length; i++) if (t.pos[i] < t.end[i]) throw new IOException("Файл загружен не полностью");
        if (t.total > 0 && part.length() != t.total) throw new IOException("Файл загружен не полностью");
        File out = unique(t.file()); if (!part.renameTo(out)) throw new Fatal("Не удалось сохранить файл");
        t.name = out.getName(); t.done = out.length(); t.total = t.done; t.pos = null;
    }
    private static boolean userStop(Task t, AtomicReference<Throwable> err) { return t.stop && !t.failed; }

    /** Поток освободился раньше других: забирает большую часть самого большого остатка, чтобы хвост файла не ждал один медленный поток. */
    static int steal(Task t) {
        synchronized (t) { int b = -1; long left = 384 << 10; for (int i = 0; i < t.pos.length; i++) if (t.end[i] - t.pos[i] > left) { left = t.end[i] - t.pos[i]; b = i; } if (b < 0 || t.stop) return -1; int n = t.pos.length; long mid = t.pos[b] + Math.max(128 << 10, left / 4); long[] s = Arrays.copyOf(t.start, n + 1), p = Arrays.copyOf(t.pos, n + 1), e = Arrays.copyOf(t.end, n + 1); s[n] = p[n] = mid; e[n] = e[b]; e[b] = mid; t.start = s; t.pos = p; t.end = e; return n; }
    }
    static void piece(Task t, int i, File part) throws Exception {
        int fails = 0;
        while (t.multi ? t.pos[i] < t.end[i] : true) {
            if (t.stop) throw new Stop();
            HttpURLConnection c = null; long before = t.pos[i];
            try {
                if (!t.multi) synchronized (t) { t.pos[i] = 0; }
                c = Net.open(t.url, t.hdr, t.multi ? "bytes=" + t.pos[i] + "-" + (t.end[i] - 1) : null); t.conns.add(c); if (t.stop) throw new Stop();
                int code = c.getResponseCode();
                if (code == 403 || code == 404 || code == 410 || code == 401) throw new Fatal("Ссылка не работает (код " + code + "). Откройте страницу и скачайте заново");
                if (t.multi) {
                    if (code != 206) throw new IOException("Сервер ответил " + code);
                    String et = c.getHeaderField("ETag"); if (!t.etag.isEmpty() && et != null && !et.equals(t.etag)) throw new Fatal("Файл на сервере изменился, начните загрузку заново");
                    String cr = c.getHeaderField("Content-Range"); if (cr != null && !cr.replace("bytes ", "").trim().startsWith(t.pos[i] + "-")) throw new IOException("Сервер прислал не ту часть");
                } else if (code != 200 && code != 206) throw new IOException("Сервер ответил " + code);
                InputStream in = c.getInputStream(); RandomAccessFile f = new RandomAccessFile(part, "rw");
                try {
                    f.seek(t.pos[i]); if (!t.multi) f.setLength(0); byte[] b = new byte[65536]; int n;
                    while (t.pos[i] < t.end[i] && (n = in.read(b, 0, (int) Math.min(b.length, t.end[i] - t.pos[i]))) > 0) { if (t.stop) throw new Stop(); synchronized (t) { n = (int) Math.min(n, t.end[i] - t.pos[i]); if (n <= 0) break; } f.write(b, 0, n); synchronized (t) { t.pos[i] += n; if (t.pos[i] > t.end[i]) t.pos[i] = t.end[i]; } throttle(n); }
                } finally { f.close(); }
                if (!t.multi) { if (t.total > 0 && t.pos[i] < t.total) throw new IOException("Обрыв связи"); return; }
                if (t.pos[i] < t.end[i] && t.pos[i] == before) throw new IOException("Обрыв связи");
            } catch (Stop e) { throw e; } catch (Fatal e) { throw e; }
            catch (IOException e) {
                if (t.stop) throw new Stop(); if (t.multi && t.pos[i] > before) fails = 0;
                if (++fails > retries) throw e; pause(t, fails);
            } finally { if (c != null) { t.conns.remove(c); c.disconnect(); } }
        }
    }
    static void pause(Task t, int n) throws Exception { long e = System.currentTimeMillis() + Math.min(15000, 700L * n * n); while (System.currentTimeMillis() < e) { if (t.stop) throw new Stop(); Thread.sleep(100); } }

    static HttpURLConnection retryOpen(Task t, String u, String range) throws Exception {
        for (int n = 1; ; n++) {
            if (t.stop) throw new Stop();
            try { HttpURLConnection c = Net.open(u, t.hdr, range); int k = c.getResponseCode(); if (k < 400) return c; c.disconnect(); if (k == 416 && range != null) { range = null; continue; } if (k < 500 && k != 429 && k != 408) throw new Fatal("Сервер ответил " + k); throw new IOException("Сервер ответил " + k); }
            catch (Fatal e) { throw e; } catch (IOException e) { if (n > retries) throw e; pause(t, n); }
        }
    }

    static void meter(Task t, Thread[] th) throws InterruptedException {
        long last = t.bytes(), lt = System.currentTimeMillis(), sv = lt;
        for (Thread x : th) while (x.isAlive()) {
            x.join(500); long now = System.currentTimeMillis();
            if (now - lt >= 900) { long b = t.bytes(); t.speed = (t.speed + Math.max(0, b - last) * 1000 / (now - lt)) / (t.speed == 0 ? 1 : 2); last = b; lt = now; }
            if (now - sv > 3000 && saver != null) { sv = now; saver.save(t); }
        }
    }

    // ---------------------------------------------------------------- HLS

    static void hls(final Task t) throws Exception {
        Hls v = load(t, t.url);
        if (v.segs.isEmpty() && !v.variants.isEmpty()) { Hls.Variant b = v.variants.get(0); if (b.audioUrl != null) t.audioUrl = b.audioUrl; t.url = b.url; v = load(t, t.url); }
        Hls a = t.audioUrl.isEmpty() ? null : load(t, t.audioUrl);
        if (v.drm || (a != null && a.drm)) throw new Fatal("Видео защищено DRM, скачать его нельзя");
        if (v.live) throw new Fatal("Прямой эфир скачать нельзя");
        if (v.segs.isEmpty()) throw new Fatal("В плейлисте нет видео");
        File d = t.tmp(); d.mkdirs(); t.segTotal = v.segs.size() + (a == null ? 0 : a.segs.size()); t.segDone = 0; t.done = 0;
        final ConcurrentHashMap<String, byte[]> keys = new ConcurrentHashMap<String, byte[]>();
        final ConcurrentLinkedQueue<Object[]> q = new ConcurrentLinkedQueue<Object[]>();
        queue(t, v, d, "v", q); if (a != null) queue(t, a, d, "a", q);
        final AtomicReference<Throwable> err = new AtomicReference<Throwable>();
        Thread[] th = new Thread[Math.max(1, Math.min(threads, 16))];
        for (int i = 0; i < th.length; i++) { th[i] = new Thread("hls-" + t.id + "-" + i) { public void run() { try { Object[] o; while ((o = q.poll()) != null) seg(t, (Hls.Seg) o[0], (File) o[1], keys); } catch (Throwable e) { if (err.compareAndSet(null, e)) t.cancel0(err); } } }; th[i].start(); }
        meter(t, th);
        Throwable e = err.get(); if (e != null) { if (userStop(t, err)) throw new Stop(); throw e instanceof Exception ? (Exception) e : new IOException(e.toString()); }
        if (t.stop) throw new Stop();
        t.muxing = true; t.speed = 0;
        File vf = join(v, d, "v", new File(d, "video." + (v.fmp4 ? "mp4" : "ts"))), af = a == null ? null : join(a, d, "a", new File(d, "audio." + (a.fmp4 ? "mp4" : "ts")));
        String base = Net.ext(t.name).isEmpty() ? t.name : t.name.substring(0, t.name.length() - Net.ext(t.name).length() - 1);
        File out = null; Muxer m = muxer;
        if (m != null) { File mo = new File(d, "out.mp4"); try { out = m.mux(vf, af, mo); } catch (Exception x) { mo.delete(); out = null; } }
        if (out == null) { if (af != null) throw new Fatal("Не удалось соединить видео со звуком на этом устройстве"); out = vf; }
        File fin = unique(new File(t.dir, base + "." + Net.ext(out.getName())));
        if (!out.renameTo(fin)) throw new Fatal("Не удалось сохранить файл");
        t.name = fin.getName(); t.done = t.total = fin.length(); t.mime = Net.mimeOf(t.name); wipe(d);
    }
    static Hls load(Task t, String u) throws Exception { for (int n = 1; ; n++) try { if (t.stop) throw new Stop(); return Hls.load(u, t.hdr); } catch (Stop e) { throw e; } catch (IOException e) { if (n > retries || ("" + e.getMessage()).contains("ответил 4")) throw e; pause(t, n); } }
    static void queue(Task t, Hls h, File d, String p, Queue<Object[]> q) { for (int i = 0; i < h.segs.size(); i++) { File f = new File(d, p + i); if (f.exists()) { t.segDone++; t.done += f.length(); } else q.add(new Object[]{h.segs.get(i), f}); } }
    static void seg(Task t, Hls.Seg s, File f, ConcurrentHashMap<String, byte[]> keys) throws Exception {
        for (int n = 1; ; n++) {
            if (t.stop) throw new Stop(); HttpURLConnection c = null; File tmp = new File(f.getPath() + ".t"); long got = 0;
            try {
                Cipher ci = null;
                if (s.keyUrl != null) { byte[] k = keys.get(s.keyUrl); if (k == null) { HttpURLConnection kc = Net.open(s.keyUrl, t.hdr, null); if (kc.getResponseCode() >= 400) throw new IOException("Ключ недоступен"); k = Net.read(kc.getInputStream(), 1024); if (k.length != 16) throw new Fatal("Неверный ключ шифрования"); keys.put(s.keyUrl, k); } ci = Cipher.getInstance("AES/CBC/PKCS5Padding"); ci.init(Cipher.DECRYPT_MODE, new SecretKeySpec(k, "AES"), new IvParameterSpec(s.iv)); }
                c = Net.open(s.url, t.hdr, s.len >= 0 ? "bytes=" + s.off + "-" + (s.off + s.len - 1) : null); t.conns.add(c); int code = c.getResponseCode();
                if (code >= 400) { if (code == 403 || code == 404 || code == 410) throw new Fatal("Ссылка на видео устарела (код " + code + "). Откройте страницу и скачайте заново"); throw new IOException("Сервер ответил " + code); }
                if (s.len >= 0 && code != 206) throw new Fatal("Сервер не отдаёт части файла");
                long want = Net.len(c); InputStream in = c.getInputStream(); OutputStream o = new FileOutputStream(tmp);
                try { byte[] b = new byte[65536]; int r; while ((r = in.read(b)) > 0) { if (t.stop) throw new Stop(); got += r; synchronized (t) { t.done += r; } if (ci != null) { byte[] x = ci.update(b, 0, r); if (x != null) o.write(x); } else o.write(b, 0, r); throttle(r); } if (want > 0 && got < want) throw new IOException("Обрыв связи"); if (ci != null) o.write(ci.doFinal()); } finally { o.close(); }
                if (!tmp.renameTo(f)) throw new Fatal("Ошибка записи"); synchronized (t) { t.segDone++; } return;
            } catch (Stop e) { throw e; } catch (Fatal e) { throw e; }
            catch (Exception e) { synchronized (t) { t.done -= got; } if (t.stop) throw new Stop(); if (n > retries) throw e; pause(t, n); }
            finally { if (c != null) { t.conns.remove(c); c.disconnect(); } }
        }
    }
    static File join(Hls h, File d, String p, File out) throws IOException {
        OutputStream o = new BufferedOutputStream(new FileOutputStream(out), 1 << 18); byte[] b = new byte[1 << 17];
        try { for (int i = 0; i < h.segs.size(); i++) { InputStream in = new FileInputStream(new File(d, p + i)); int n; while ((n = in.read(b)) > 0) o.write(b, 0, n); in.close(); } } finally { o.close(); }
        for (int i = 0; i < h.segs.size(); i++) new File(d, p + i).delete();
        return out;
    }
    public static void wipe(File d) { File[] l = d.listFiles(); if (l != null) for (File f : l) wipe(f); d.delete(); }
    public static void clean(Task t) { if (t.bt) { wipe(new File(t.work, t.btKey())); return; } t.part().delete(); if (t.tmp().exists()) wipe(t.tmp()); }
}
