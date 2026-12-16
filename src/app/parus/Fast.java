package app.parus;

import java.io.*;
import java.net.HttpURLConnection;
import java.util.*;
import java.util.concurrent.*;

/**
 * Ускоренная подгрузка видео: файл качается кусками в несколько соединений с опережением,
 * следующие части потокового видео (HLS) берутся заранее. Чистая Java.
 */
public class Fast {
    static final int BLOCK = 512 << 10;
    public static volatile int lanes = 5, ahead = 12; public static volatile long cap = 24L << 20;
    private static final ExecutorService pool = Executors.newCachedThreadPool(new ThreadFactory() { public Thread newThread(Runnable r) { Thread t = new Thread(r, "fast"); t.setDaemon(true); return t; } });

    /** Счётчик полученных байт для индикатора скорости. */
    public static final java.util.concurrent.atomic.AtomicLong bytes = new java.util.concurrent.atomic.AtomicLong();

    private static int act; private static long since, busy;
    private static synchronized void begin() { if (act++ == 0) since = System.currentTimeMillis(); }
    private static synchronized void end() { if (--act == 0) busy += System.currentTimeMillis() - since; }
    /** Сколько миллисекунд сеть была занята. */
    static synchronized long busyMs() { return busy + (act > 0 ? System.currentTimeMillis() - since : 0); }

    static final class Part { final long start; final int len; byte[] b; int fill; boolean run, done; IOException err; int tries; long used; Part(long s, int l) { start = s; len = l; } }

    /** Один адрес: общий размер и загруженные куски. */
    public static class Source {
        final String url; final Net.Hdr h; long total = -1; Boolean ranges; String finalUrl; private final HashMap<Long, Part> parts = new HashMap<Long, Part>(); private long at, tick; private int running; volatile boolean closed; private int maxLanes = lanes; String type;
        Source(String u, Net.Hdr h) { url = u; this.h = h; }

        /** Первый запрос: узнаём размер и сразу получаем данные. */
        private Part first(long pos) throws IOException {
            long s = pos / BLOCK * BLOCK; synchronized (this) { if (ranges != null) return null; }
            HttpURLConnection c = Net.open(url, h, "bytes=" + s + "-" + (s + BLOCK - 1)); int code = c.getResponseCode();
            if (code == 416) { c.disconnect(); throw new EOFException("Конец файла"); } if (code >= 400) { c.disconnect(); throw new Bad(code); }
            type = c.getContentType(); finalUrl = c.getURL().toString(); long tot = -1; String cr = c.getHeaderField("Content-Range"); if (code == 206 && cr != null && cr.contains("/")) try { tot = Long.parseLong(cr.substring(cr.indexOf('/') + 1).trim()); } catch (NumberFormatException ignored) { }
            synchronized (this) {
                if (code != 206 || tot < 0) { ranges = false; total = code == 200 ? Net.len(c) : -1; c.disconnect(); notifyAll(); return null; }
                ranges = true; total = tot; Part p = new Part(s, (int) Math.min(BLOCK, tot - s)); p.b = new byte[p.len]; p.run = true; running++; parts.put(s, p); notifyAll(); final HttpURLConnection fc = c; final Part fp = p; pool.execute(new Runnable() { public void run() { pump(fp, fc); } }); return p;
            }
        }
        boolean open(long pos) throws IOException { if (ranges == null) for (int n = 0; ; n++) try { first(pos); break; } catch (EOFException e) { throw e; } catch (Bad e) { throw e; } catch (IOException e) { if (n >= 2 || closed) throw e; nap(300 * (n + 1)); } at = pos; if (ranges) plan(); return ranges; }

        private void pump(Part p, HttpURLConnection c) {
            IOException er = null; int f0 = p.fill; begin(); try {
                if (c == null) { c = Net.open(finalUrl != null && h.fixed ? finalUrl : url, h, "bytes=" + (p.start + p.fill) + "-" + (p.start + p.len - 1)); int k = c.getResponseCode(); if (k != 206) throw new Bad(k); }
                c.setReadTimeout(9000); InputStream in = c.getInputStream(); byte[] t = new byte[32768]; while (p.fill < p.len && !closed) { int n = in.read(t, 0, Math.min(t.length, p.len - p.fill)); if (n < 0) throw new IOException("Обрыв связи"); bytes.addAndGet(n); synchronized (this) { System.arraycopy(t, 0, p.b, p.fill, n); p.fill += n; notifyAll(); } }
            } catch (IOException e) { er = e; } catch (RuntimeException e) { er = new IOException(e.toString()); } finally { end(); if (c != null) c.disconnect(); }
            synchronized (this) { running--; p.run = false; if (p.fill >= p.len) p.done = true; else if (er != null) { p.tries = p.fill > f0 ? 1 : p.tries + 1; p.err = er; if (er instanceof Bad && maxLanes > 1) maxLanes = Math.max(1, maxLanes / 2); } notifyAll(); } if (!closed) plan();
        }
        /** Держим в работе ближайшие к позиции воспроизведения куски. */
        private synchronized void plan() {
            if (closed || ranges == null || !ranges) return; long cur = at / BLOCK * BLOCK, mem = 0;
            for (int i = 0; i < ahead && running < maxLanes; i++) { long s = cur + (long) i * BLOCK; if (s >= total) break; Part p = parts.get(s); if (p == null) { p = new Part(s, (int) Math.min(BLOCK, total - s)); parts.put(s, p); } if (p.done || p.run || p.tries > 4) continue; if (p.b == null) p.b = new byte[p.len]; p.run = true; running++; p.used = ++tick; final Part f = p; pool.execute(new Runnable() { public void run() { if (f.tries > 0) nap(250L * f.tries); pump(f, null); } }); }
            for (Part p : parts.values()) if (p.b != null) mem += p.len; while (mem > cap) { Part far = null; long best = -1; for (Part p : parts.values()) if (p.b != null && !p.run) { long d = p.start < cur ? (cur - p.start) * 4 : p.start - cur; if (d > best && d > (long) ahead * BLOCK) { best = d; far = p; } } if (far == null) break; parts.remove(far.start); mem -= far.len; }
        }
        int read(long pos, byte[] b, int off, int len) throws IOException {
            if (total >= 0 && pos >= total) return -1; long s = pos / BLOCK * BLOCK; int o = (int) (pos - s); boolean moved = s != at / BLOCK * BLOCK; at = pos; if (moved) plan();
            synchronized (this) {
                long end = System.currentTimeMillis() + 45000; while (true) {
                    if (closed) throw new IOException("Закрыто"); Part p = parts.get(s); if (p == null) { p = new Part(s, (int) Math.min(BLOCK, total - s)); parts.put(s, p); } if (p.fill > o) { int n = Math.min(len, p.fill - o); System.arraycopy(p.b, o, b, off, n); return n; }
                    if (!p.run) { if (p.tries > 4) { p.tries = 0; throw p.err == null ? new IOException("Обрыв связи") : p.err; } if (p.b == null) p.b = new byte[p.len]; p.run = true; running++; final Part f = p; pool.execute(new Runnable() { public void run() { if (f.tries > 0) nap(250L * f.tries); pump(f, null); } }); }
                    long w = end - System.currentTimeMillis(); if (w <= 0) throw new IOException("Сервер не отвечает"); try { wait(Math.min(w, 1000)); } catch (InterruptedException e) { throw new InterruptedIOException(); }
                }
            }
        }
        synchronized void close() { closed = true; parts.clear(); notifyAll(); }
    }
    public static class Bad extends IOException { public final int code; Bad(int c) { super("Сервер ответил " + c); code = c; } }
    static void nap(long ms) { try { Thread.sleep(ms); } catch (InterruptedException ignored) { } }

    // ---------------------------------------------------------------- сеанс воспроизведения
    private final Net.Hdr h; private final LinkedHashMap<String, Source> src = new LinkedHashMap<String, Source>(); private final HashMap<String, List<Hls.Seg>> lists = new HashMap<String, List<Hls.Seg>>(); private final LinkedHashMap<String, Whole> whole = new LinkedHashMap<String, Whole>(); private volatile boolean closed;
    public Fast(Net.Hdr h) { this.h = h; }

    /** Часть HLS, загруженная целиком заранее. */
    static final class Whole { final Buf b = new Buf(); boolean done; IOException err; }
    static final class Buf extends ByteArrayOutputStream { Buf() { super(1 << 19); } byte[] raw() { return buf; } }

    synchronized Source source(String u) { Source s = src.get(u); if (s == null) { s = new Source(u, h); src.put(u, s); while (src.size() > 3) { Iterator<Source> i = src.values().iterator(); i.next().close(); i.remove(); } } return s; }
    /** Запоминает порядок частей, чтобы брать следующие заранее. */
    public synchronized void playlist(Hls p) { if (p.segs.isEmpty()) return; for (Hls.Seg s : p.segs) lists.put(key(s.url, s.off), p.segs); }
    private static String key(String u, long off) { return (off > 0 ? off : 0) + "|" + u; }
    private void fetch(final Hls.Seg s) {
        final String k = key(s.url, s.off); final Whole w; synchronized (this) { if (closed || whole.containsKey(k)) return; w = new Whole(); whole.put(k, w); Iterator<Map.Entry<String, Whole>> i = whole.entrySet().iterator(); while (whole.size() > 8 && i.hasNext()) { Map.Entry<String, Whole> e = i.next(); if (e.getValue().done) i.remove(); } }
        pool.execute(new Runnable() { public void run() {
            IOException er = null; for (int n = 0; n < 3 && !closed; n++) { HttpURLConnection c = null; er = null; begin(); try { c = Net.open(s.url, h, s.len >= 0 ? "bytes=" + s.off + "-" + (s.off + s.len - 1) : null); int k = c.getResponseCode(); if (k >= 400) throw new Bad(k); if (s.len >= 0 && k != 206) throw new IOException("Нет частей"); long want = Net.len(c); InputStream in = c.getInputStream(); byte[] t = new byte[32768]; int r; while ((r = in.read(t)) > 0) { bytes.addAndGet(r); synchronized (w) { w.b.write(t, 0, r); w.notifyAll(); } if (closed) throw new IOException("Закрыто"); } if (want > 0 && w.b.size() < want) throw new IOException("Обрыв связи"); break; } catch (IOException e) { er = e; if (w.b.size() > 0) break; if (e instanceof Bad && ((Bad) e).code < 500 && ((Bad) e).code != 429) break; } finally { end(); if (c != null) c.disconnect(); } nap(300 * (n + 1)); }
            synchronized (w) { w.err = er; w.done = true; w.notifyAll(); }
        } });
    }
    /** Открывает поток с позиции. len < 0 означает «до конца». */
    public Stream open(String u, long pos, long len) throws IOException {
        String k = key(u, pos); List<Hls.Seg> l; synchronized (this) { l = lists.get(k); }
        if (l != null) { // часть HLS: отдаём заранее загруженную и запускаем следующие
            int i = -1; for (int j = 0; j < l.size(); j++) if (key(l.get(j).url, l.get(j).off).equals(k)) { i = j; break; }
            if (i >= 0) { Hls.Seg s = l.get(i); fetch(s); for (int j = i + 1; j <= i + 3 && j < l.size(); j++) fetch(l.get(j)); Whole w; synchronized (this) { w = whole.get(k); } if (w != null) return new Stream(this, w, k, len); }
        }
        if (Net.ext(path(u)).matches("ts|m4s|vtt|key|m3u8|mpd|aac") || len >= 0 && len < BLOCK) return new Stream(Net.open(u, h, pos > 0 || len >= 0 ? "bytes=" + pos + "-" + (len >= 0 ? pos + len - 1 : "") : null), pos, len);
        Source s = source(u); if (s.open(pos)) return new Stream(s, pos, len); return new Stream(Net.open(u, h, pos > 0 ? "bytes=" + pos + "-" : null), pos, len);
    }
    static String path(String u) { int q = u.indexOf('?'); return q < 0 ? u : u.substring(0, q); }
    public synchronized void close() { closed = true; for (Source s : src.values()) s.close(); src.clear(); whole.clear(); lists.clear(); }

    public static class Stream {
        private Source s; private long pos, left; private HttpURLConnection c; private InputStream in; private Whole w; private Fast f; private String k; public String type, url; public long length = -1;
        Stream(Source s, long pos, long len) { this.s = s; this.pos = pos; left = length = len >= 0 ? len : s.total >= 0 ? s.total - pos : -1; type = s.type; url = s.finalUrl; }
        Stream(Fast f, Whole w, String k, long len) throws IOException { this.f = f; this.w = w; this.k = k; left = -1; synchronized (w) { while (!w.done && w.b.size() == 0) try { w.wait(); } catch (InterruptedException e) { throw new InterruptedIOException(); } if (w.err != null && w.b.size() == 0) { synchronized (f) { f.whole.remove(k); } throw w.err; } } url = k.substring(k.indexOf('|') + 1); }
        Stream(HttpURLConnection c, long pos, long len) throws IOException { int code = c.getResponseCode(); if (code >= 400) { c.disconnect(); throw new Bad(code); } this.c = c; in = c.getInputStream(); begin(); type = c.getContentType(); url = c.getURL().toString(); long n = Net.len(c); if (code == 200 && pos > 0) { long sk = pos; while (sk > 0) { long r = in.skip(sk); if (r <= 0) { if (in.read() < 0) throw new EOFException(); r = 1; } sk -= r; } if (n > 0) n -= pos; } left = length = len >= 0 ? len : n; }
        public int read(byte[] b, int o, int n) throws IOException {
            if (n == 0) return 0; if (w != null) { synchronized (w) { while (w.b.size() <= pos && !w.done) try { w.wait(30000); } catch (InterruptedException e) { throw new InterruptedIOException(); } int z = w.b.size(); if (pos >= z) { if (w.err != null) { synchronized (f) { f.whole.remove(k); } throw w.err; } return -1; } int r = (int) Math.min(n, z - pos); System.arraycopy(w.b.raw(), (int) pos, b, o, r); pos += r; return r; } }
            if (left == 0) return -1; if (left > 0) n = (int) Math.min(n, left); int r = s != null ? s.read(pos, b, o, n) : in.read(b, o, n); if (r > 0) { pos += r; if (left > 0) left -= r; if (s == null) bytes.addAndGet(r); } else if (r < 0 && left > 0) throw new EOFException("Обрыв связи"); return r;
        }
        public void close() { if (c != null) { end(); c.disconnect(); c = null; } s = null; w = null; }
    }
}
