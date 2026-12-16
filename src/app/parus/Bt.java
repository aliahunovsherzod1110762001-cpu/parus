package app.parus;

import java.io.*;
import java.net.*;
import java.nio.charset.Charset;
import java.security.*;
import java.util.*;
import java.util.concurrent.*;

/**
 * Клиент BitTorrent: magnet и .torrent, трекеры HTTP и UDP, DHT, обмен адресами (PEX),
 * выбор файлов и чтение файла во время загрузки. Чистая Java, без Android.
 */
public class Bt {
    static final Charset L1 = Charset.forName("ISO-8859-1"), U8 = Charset.forName("UTF-8"); static final int BLK = 16384; static final SecureRandom RND = new SecureRandom();
    public static volatile int maxPeers = 40; public static volatile long upLimit = 300 << 10; static final byte[] ID = new byte[20]; static { RND.nextBytes(ID); System.arraycopy("-LP1200-".getBytes(L1), 0, ID, 0, 8); }

    // ================================================================ bencode
    static class Dec {
        final byte[] b; int p; int infoA = -1, infoB; int depth; Dec(byte[] b, int p) { this.b = b; this.p = p; }
        Object any() throws IOException {
            if (p >= b.length || ++depth > 60) throw new IOException("Повреждённые данные"); try { int c = b[p];
                if (c == 'i') { int e = find('e'); long v; try { v = Long.parseLong(new String(b, p + 1, e - p - 1, L1)); } catch (NumberFormatException x) { throw new IOException("Повреждённые данные"); } p = e + 1; return v; }
                if (c == 'l') { p++; ArrayList<Object> l = new ArrayList<Object>(); while (peek() != 'e') l.add(any()); p++; return l; }
                if (c == 'd') { p++; LinkedHashMap<String, Object> m = new LinkedHashMap<String, Object>(); while (peek() != 'e') { String k = new String(str(), L1); int a = p; Object v = any(); if (depth == 1 && k.equals("info")) { infoA = a; infoB = p; } m.put(k, v); } p++; return m; }
                return str(); } finally { depth--; }
        }
        private int peek() throws IOException { if (p >= b.length) throw new IOException("Повреждённые данные"); return b[p]; }
        private int find(char c) throws IOException { int i = p; while (i < b.length && b[i] != c) i++; if (i >= b.length) throw new IOException("Повреждённые данные"); return i; }
        private byte[] str() throws IOException { int e = find(':'); int n; try { n = Integer.parseInt(new String(b, p, e - p, L1)); } catch (NumberFormatException x) { throw new IOException("Повреждённые данные"); } if (n < 0 || e + 1 + (long) n > b.length) throw new IOException("Повреждённые данные"); p = e + 1 + n; return Arrays.copyOfRange(b, e + 1, p); }
    }
    @SuppressWarnings("unchecked") static Map<String, Object> dict(byte[] b) throws IOException { Object o = new Dec(b, 0).any(); if (!(o instanceof Map)) throw new IOException("Повреждённые данные"); return (Map<String, Object>) o; }
    static void enc(Object o, ByteArrayOutputStream s) { if (o instanceof byte[]) { byte[] b = (byte[]) o; w(s, (b.length + ":").getBytes(L1)); w(s, b); } else if (o instanceof String) enc(((String) o).getBytes(U8), s); else if (o instanceof Number) w(s, ("i" + o + "e").getBytes(L1)); else if (o instanceof List) { s.write('l'); for (Object x : (List<?>) o) enc(x, s); s.write('e'); } else { s.write('d'); for (Map.Entry<?, ?> e : new TreeMap<Object, Object>((Map<?, ?>) o).entrySet()) { enc(((String) e.getKey()).getBytes(L1), s); enc(e.getValue(), s); } s.write('e'); } }
    static byte[] enc(Object o) { ByteArrayOutputStream s = new ByteArrayOutputStream(); enc(o, s); return s.toByteArray(); } private static void w(ByteArrayOutputStream s, byte[] b) { s.write(b, 0, b.length); }
    static Map<String, Object> map(Object... a) { LinkedHashMap<String, Object> m = new LinkedHashMap<String, Object>(); for (int i = 0; i < a.length; i += 2) m.put((String) a[i], a[i + 1]); return m; }
    static byte[] sha(byte[] b) { try { return MessageDigest.getInstance("SHA-1").digest(b); } catch (NoSuchAlgorithmException e) { throw new RuntimeException(e); } }
    public static String hex(byte[] b) { StringBuilder s = new StringBuilder(); for (byte x : b) s.append(Character.forDigit((x >> 4) & 15, 16)).append(Character.forDigit(x & 15, 16)); return s.toString(); }

    // ================================================================ описание раздачи
    public static class F { public String path; public long len, off; public boolean want = true; }
    public static class Meta {
        public byte[] hash, info; public String name = ""; public long total; public int plen; byte[] sums; public final ArrayList<F> files = new ArrayList<F>(); public final LinkedHashSet<String> trackers = new LinkedHashSet<String>(); public boolean priv;
        public int count() { return sums.length / 20; } int size(int i) { return i == count() - 1 ? (int) (total - (long) plen * i) : plen; }
        public byte[] torrent() { ByteArrayOutputStream s = new ByteArrayOutputStream(); s.write('d'); ArrayList<Object> l = new ArrayList<Object>(); for (String t : trackers) l.add(Collections.singletonList(t)); enc("announce-list", s); enc(l, s); enc("info", s); w(s, info); s.write('e'); return s.toByteArray(); }
    }
    private static String text(Object o) { if (!(o instanceof byte[])) return ""; byte[] b = (byte[]) o; String s = new String(b, U8); return s.indexOf('�') >= 0 ? new String(b, Charset.forName("windows-1251")) : s; }
    private static String part(String s) { s = Net.clean(s); return s.isEmpty() || s.equals(".") || s.equals("..") ? "_" : s; }
    public static Meta torrent(byte[] b) throws IOException { try { return torrent0(b); } catch (RuntimeException e) { throw new IOException("Повреждённый торрент"); } }
    private static Meta torrent0(byte[] b) throws IOException {
        Dec d = new Dec(b, 0); Object o = d.any(); if (!(o instanceof Map) || d.infoA < 0) throw new IOException("Это не торрент-файл"); Map<?, ?> m = (Map<?, ?>) o; Meta r = info(Arrays.copyOfRange(b, d.infoA, d.infoB)); if (m.get("announce") != null) r.trackers.add(text(m.get("announce"))); if (m.get("announce-list") instanceof List) for (Object x : (List<?>) m.get("announce-list")) if (x instanceof List) for (Object y : (List<?>) x) r.trackers.add(text(y)); return r;
    }
    static Meta info(byte[] b) throws IOException { try { return info0(b); } catch (RuntimeException e) { throw new IOException("Повреждённый торрент"); } }
    private static Meta info0(byte[] b) throws IOException {
        Map<String, Object> i = dict(b); Meta r = new Meta(); r.info = b; r.hash = sha(b); if (!(i.get("pieces") instanceof byte[]) || !(i.get("piece length") instanceof Long)) throw new IOException("Такой формат торрента (v2) не поддерживается"); r.sums = (byte[]) i.get("pieces"); long pl = (Long) i.get("piece length"); if (pl < 1024 || pl > 256 << 20) throw new IOException("Повреждённый торрент"); r.plen = (int) pl; r.priv = Long.valueOf(1).equals(i.get("private")); r.name = part(text(i.get("name.utf-8") != null ? i.get("name.utf-8") : i.get("name"))); long off = 0;
        if (i.get("files") instanceof List) { HashSet<String> seen = new HashSet<String>(); for (Object x : (List<?>) i.get("files")) { Map<?, ?> f = (Map<?, ?>) x; F q = new F(); q.len = (Long) f.get("length"); if (q.len < 0) throw new IOException("Повреждённый торрент"); q.off = off; off += q.len; StringBuilder p = new StringBuilder(); Object pa = f.get("path.utf-8") instanceof List ? f.get("path.utf-8") : f.get("path"); for (Object y : (List<?>) pa) p.append(p.length() > 0 ? "/" : "").append(part(text(y))); q.path = p.toString(); while (!seen.add(q.path.toLowerCase())) q.path = "_" + q.path; if (text(f.get("attr")).contains("p") || q.path.contains(".pad/") || q.path.startsWith("_____padding")) { q.want = false; q.path = null; } r.files.add(q); } }
        else { F q = new F(); q.len = (Long) i.get("length"); q.path = r.name; r.files.add(q); off = q.len; }
        r.total = off; if (off <= 0 || r.count() != (off + pl - 1) / pl) throw new IOException("Повреждённый торрент"); return r;
    }
    /** Разбор magnet-ссылки. meta.files пустой, пока описание не получено от участников. */
    public static Meta magnet(String u) throws IOException {
        Meta r = new Meta(); int q = u.indexOf('?'); if (!u.toLowerCase().startsWith("magnet:") || q < 0) throw new IOException("Это не magnet-ссылка"); for (String p : u.substring(q + 1).replace("&amp;", "&").split("&")) { int e = p.indexOf('='); if (e < 0) continue; String k = p.substring(0, e), v = URLDecoder.decode(p.substring(e + 1), "UTF-8"); if (k.startsWith("xt") && v.startsWith("urn:btih:")) { String h = v.substring(9); if (h.length() == 40 && h.matches("[0-9a-fA-F]+")) { r.hash = new byte[20]; for (int i = 0; i < 20; i++) r.hash[i] = (byte) Integer.parseInt(h.substring(i * 2, i * 2 + 2), 16); } else if (h.length() == 32) r.hash = b32(h); } if (k.startsWith("tr")) r.trackers.add(v); if (k.equals("dn")) r.name = part(v); } if (r.hash == null) throw new IOException("В ссылке нет кода раздачи"); return r;
    }
    private static byte[] b32(String s) throws IOException { byte[] r = new byte[20]; long a = 0; int n = 0, o = 0; for (char c : s.toUpperCase().toCharArray()) { int v = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567".indexOf(c); if (v < 0) throw new IOException("Неверная ссылка"); a = a << 5 | v; n += 5; if (n >= 8) { r[o++] = (byte) (a >> (n - 8)); n -= 8; } } return r; }

    // ================================================================ раздача
    static final ConcurrentHashMap<String, Swarm> live = new ConcurrentHashMap<String, Swarm>(), known = new ConcurrentHashMap<String, Swarm>();
    /** Одна раздача: создать, start(), ждать meta, выбрать файлы, download(true). */
    public static class Swarm {
        public final byte[] hash; public final String key; public volatile Meta meta; final LinkedHashSet<String> trackers = new LinkedHashSet<String>(); final File dir, work; private String folder; volatile boolean run, dl; public volatile String error = "";
        private BitSet have = new BitSet(), want = new BitSet(); private int[] avail; private final TreeMap<Integer, Piece> active = new TreeMap<Integer, Piece>(); final CopyOnWriteArrayList<Peer> peers = new CopyOnWriteArrayList<Peer>(); private final LinkedHashMap<String, InetSocketAddress> cand = new LinkedHashMap<String, InetSocketAddress>(); private final HashMap<String, Long> tried = new HashMap<String, Long>(); private final HashSet<String> banned = new HashSet<String>(); private final Object disk = new Object();
        public volatile long down, up, speed, upSpeed; private long d0, u0; private volatile long cursor = -1, cursorEnd, cursorT; private byte[][] mparts; private int msize; private Thread loop; private final java.util.concurrent.atomic.AtomicInteger connecting = new java.util.concurrent.atomic.AtomicInteger(); public volatile int seen; private long upWin, upT;
        static class Piece { final int i, len; final byte[] st; final long[] t; int got; final HashSet<Peer> by = new HashSet<Peer>(); Piece(int i, int len) { this.i = i; this.len = len; int n = (len + BLK - 1) / BLK; st = new byte[n]; t = new long[n]; } }

        /** @param dir куда складывать файлы; work служебная папка раздачи */
        public Swarm(Meta m, File dir, File work) { hash = m.hash; key = hex(hash); this.dir = dir; this.work = new File(work, key); trackers.addAll(m.trackers); if (m.files.size() > 0) setMeta(m); }
        private synchronized void setMeta(Meta m) { if (meta != null) return; for (String t : trackers) m.trackers.add(t); avail = new int[m.count()]; folder = m.files.size() == 1 && m.files.get(0).path.equals(m.name) ? "" : m.name + "/"; meta = m; resume(); for (Peer p : peers) p.metaReady(); notifyAll(); }
        public File file(int i) { return new File(dir, folder + meta.files.get(i).path); }
        /** Выбор файлов: i-й файл скачивать или нет. */
        public synchronized void select(boolean[] w) { want.clear(); for (int i = 0; i < meta.files.size(); i++) { F f = meta.files.get(i); f.want = w[i] && f.path != null; if (f.want && f.len > 0) want.set((int) (f.off / meta.plen), (int) ((f.off + f.len - 1) / meta.plen) + 1); } for (Peer p : peers) p.interest(); }
        public synchronized long need() { long n = 0; for (int i = want.nextSetBit(0); i >= 0; i = want.nextSetBit(i + 1)) n += meta.size(i); return n; }
        public synchronized long done() { long n = 0; if (meta == null) return 0; for (int i = want.nextSetBit(0); i >= 0; i = want.nextSetBit(i + 1)) if (have.get(i)) n += meta.size(i); else { Piece p = active.get(i); if (p != null) n += (long) p.got * BLK; } return n; }
        public synchronized boolean complete() { if (meta == null || want.isEmpty()) return false; BitSet b = (BitSet) want.clone(); b.andNot(have); return b.isEmpty(); }
        public synchronized int percent(int file) { F f = meta.files.get(file); if (f.len == 0) return 100; int a = (int) (f.off / meta.plen), b = (int) ((f.off + f.len - 1) / meta.plen), n = 0; for (int i = a; i <= b; i++) if (have.get(i)) n++; return n * 100 / (b - a + 1); }
        public int connected() { int n = 0; for (Peer p : peers) if (p.ready) n++; return n; }

        // ------------------------------------------------------------ диск
        private File hidden(int piece) { return new File(work, "p" + piece); }
        private void io(long off, byte[] b, int o, int n, boolean write) throws IOException {
            synchronized (disk) { int i = 0; while (n > 0) { while (off >= meta.files.get(i).off + meta.files.get(i).len) i++; F f = meta.files.get(i); int k = (int) Math.min(n, f.off + f.len - off); RandomAccessFile r; long at; if (f.want && f.path != null) { File x = file(i); if (write && !x.getParentFile().isDirectory()) x.getParentFile().mkdirs(); r = new RandomAccessFile(x, write ? "rw" : "r"); at = off - f.off; } else { int pc = (int) (off / meta.plen); k = (int) Math.min(k, (long) (pc + 1) * meta.plen - off); work.mkdirs(); r = new RandomAccessFile(hidden(pc), write ? "rw" : "r"); at = off - (long) pc * meta.plen; } try { r.seek(at); if (write) r.write(b, o, k); else r.readFully(b, o, k); } finally { r.close(); } off += k; o += k; n -= k; } }
        }
        private boolean check(int i) { try { byte[] b = new byte[meta.size(i)]; io((long) i * meta.plen, b, 0, b.length, false); byte[] h = sha(b); for (int k = 0; k < 20; k++) if (h[k] != meta.sums[i * 20 + k]) return false; return true; } catch (IOException e) { return false; } }
        private File state() { return new File(work, "state"); }
        private void resume() { try { byte[] b = Net.read(new FileInputStream(state()), 1 << 20); Map<String, Object> m = dict(b); byte[] h = (byte[]) m.get("have"), w = (byte[]) m.get("want"); have = BitSet.valueOf(h); for (int i = 0; i < meta.files.size(); i++) meta.files.get(i).want = i < w.length && w[i] == 1; boolean[] s = new boolean[w.length]; for (int i = 0; i < s.length; i++) s[i] = w[i] == 1; select(s); for (int i = 0; i < meta.files.size(); i++) { F f = meta.files.get(i); if (f.want && f.len > 0 && !file(i).exists()) have.clear((int) (f.off / meta.plen), (int) ((f.off + f.len - 1) / meta.plen) + 1); } } catch (Exception e) { have = new BitSet(); } }
        public synchronized void save() { if (meta == null) return; try { work.mkdirs(); byte[] w = new byte[meta.files.size()]; for (int i = 0; i < w.length; i++) w[i] = (byte) (meta.files.get(i).want ? 1 : 0); File t = new File(work, "state.t"); FileOutputStream o = new FileOutputStream(t); o.write(enc(map("have", have.toByteArray(), "want", w))); o.close(); t.renameTo(state()); File tf = new File(work, "meta.torrent"); if (!tf.exists()) { o = new FileOutputStream(tf); o.write(meta.torrent()); o.close(); } } catch (IOException ignored) { } }
        /** Пустые файлы в раздачах тоже бывают. */
        void empties() { for (int i = 0; i < meta.files.size(); i++) { F f = meta.files.get(i); if (f.len == 0 && f.want && f.path != null) try { file(i).getParentFile().mkdirs(); file(i).createNewFile(); } catch (IOException ignored) { } } }
        /** Файл сейчас смотрят. */
        boolean watched() { return cursor >= 0 && System.currentTimeMillis() - cursorT < 60000; }
        public void wipe() { File[] l = work.listFiles(); if (l != null) for (File f : l) f.delete(); work.delete(); }

        // ------------------------------------------------------------ чтение во время загрузки
        /** Читает файл раздачи, дожидаясь нужных частей. */
        public int read(int file, long pos, byte[] b, int o, int n) throws IOException {
            F f = meta.files.get(file); if (pos >= f.len) return -1; long at = f.off + pos; int i = (int) (at / meta.plen); synchronized (this) { cursor = at; cursorEnd = f.off + f.len; cursorT = System.currentTimeMillis(); long end = cursorT + 120000; if (!have.get(i)) for (Peer p : peers) p.kick(); while (!have.get(i)) { if (!run) throw new IOException("Раздача остановлена"); if (System.currentTimeMillis() > end) throw new IOException("Нет участников с этой частью файла"); cursorT = System.currentTimeMillis(); try { wait(1000); } catch (InterruptedException e) { throw new InterruptedIOException(); } } }
            n = (int) Math.min(n, Math.min(f.len - pos, (long) (i + 1) * meta.plen - at)); io(at, b, o, n, false); return n;
        }

        // ------------------------------------------------------------ работа
        public synchronized void start() { if (run) return; run = true; error = ""; live.put(key, this); known.put(key, this); loop = new Thread("bt-" + key.substring(0, 6)) { public void run() { loop(); } }; loop.setDaemon(true); loop.start(); announce(); }
        public void download(boolean on) { dl = on; for (Peer p : peers) { p.interest(); p.kick(); } }
        public void stop() { synchronized (this) { run = false; live.remove(key, this); notifyAll(); } for (Peer p : peers) p.close(); save(); }
        void found(InetSocketAddress a) { if (a == null || a.getPort() <= 0 || a.getAddress() == null || a.getAddress().isAnyLocalAddress()) return; String k = a.toString(); synchronized (cand) { if (cand.size() > 2000 || banned.contains(k)) return; if (!cand.containsKey(k)) { cand.put(k, a); seen = cand.size(); } } }
        void foundAll(byte[] b, int size) { for (int i = 0; b != null && i + size <= b.length; i += size) try { found(new InetSocketAddress(InetAddress.getByAddress(Arrays.copyOfRange(b, i, i + size - 2)), (b[i + size - 2] & 255) << 8 | b[i + size - 1] & 255)); } catch (UnknownHostException ignored) { } }

        private void loop() {
            long lastSave = System.currentTimeMillis(), lt = lastSave; while (run) {
                long now = System.currentTimeMillis(); connect(now); for (Peer p : peers) p.tick(now);
                if (now - lt >= 1000) { long d = down, u = up; long s = (d - d0) * 1000 / (now - lt); speed = speed == 0 ? s : (speed * 2 + s) / 3; upSpeed = (u - u0) * 1000 / (now - lt); d0 = d; u0 = u; lt = now; choke(); } if (now - lastSave > 15000) { lastSave = now; save(); } Fast.nap(250);
            }
        }
        private void connect(long now) {
            if (complete() && peers.size() >= 12) return; ArrayList<InetSocketAddress> go = new ArrayList<InetSocketAddress>(); HashSet<String> on = new HashSet<String>(); for (Peer p : peers) on.add(p.addr.toString()); synchronized (cand) { for (Map.Entry<String, InetSocketAddress> e : cand.entrySet()) { if (peers.size() + go.size() >= maxPeers || go.size() + connecting.get() >= 16) break; Long t = tried.get(e.getKey()); if (t != null && now - t < 90000 || on.contains(e.getKey()) || banned.contains(e.getKey())) continue; tried.put(e.getKey(), now); go.add(e.getValue()); } }
            for (InetSocketAddress a : go) { Peer p = new Peer(a); peers.add(p); p.start(); }
            if (peers.size() >= maxPeers) { Peer worst = null; for (Peer p : peers) if (p.ready && now - p.born > 40000 && p.rate < 2000 && p.peerChokes && (worst == null || p.rate < worst.rate)) worst = p; if (worst != null && cand.size() > maxPeers) worst.close(); }
        }
        private void choke() { ArrayList<Peer> l = new ArrayList<Peer>(); for (Peer p : peers) if (p.ready && p.wants) l.add(p); Collections.sort(l, new Comparator<Peer>() { public int compare(Peer a, Peer b) { return Long.compare(b.rate, a.rate); } }); int rnd = l.size() > 5 ? 4 + (int) (System.currentTimeMillis() / 20000 % (l.size() - 4)) : -1; for (int i = 0; i < l.size(); i++) l.get(i).choke(!(i < 5 || i == rnd)); }
        private synchronized boolean upload(int n) { long now = System.currentTimeMillis(); if (now - upT > 1000) { upT = now; upWin = 0; } if (upWin > upLimit) return false; upWin += n; return true; }

        /** Следующие блоки для участника. */
        private synchronized void pick(Peer p, int n, ArrayList<int[]> out) {
            if (meta == null || !dl) return; long now = System.currentTimeMillis(); boolean str = cursor >= 0 && now - cursorT < 90000;
            if (str) { int a = (int) (cursor / meta.plen), end = (int) ((cursorEnd - 1) / meta.plen), w = Math.max(4, (int) ((24L << 20) / meta.plen)); for (int i = a; i <= end && i < a + w && out.size() < n; i++) take(p, i, n, out, now, i < a + 2 ? 2500 : i < a + 4 ? 8000 : 0); }
            for (Piece q : new ArrayList<Piece>(active.values())) { if (out.size() >= n) return; take(p, q.i, n, out, now, 0); }
            while (out.size() < n) { int best = -1; if (str) { for (int i = want.nextSetBit((int) (cursor / meta.plen)); i >= 0; i = want.nextSetBit(i + 1)) if (free(p, i)) { best = i; break; } } if (best < 0) { int c = meta.count(), s = RND.nextInt(c), ba = Integer.MAX_VALUE; for (int k = 0; k < c; k++) { int i = (s + k) % c; if (want.get(i) && avail[i] < ba && free(p, i)) { ba = avail[i]; best = i; if (ba <= 1) break; } } } if (best < 0) break; int was = out.size(); take(p, best, n, out, now, 0); if (out.size() == was) break; }
            if (out.size() == 0 && p.pend.size() < 4) for (Piece q : new ArrayList<Piece>(active.values())) { if (out.size() >= 8) return; take(p, q.i, 8, out, now, 3000); }
        }
        private boolean free(Peer p, int i) { return !have.get(i) && !active.containsKey(i) && p.has.get(i); }
        private void take(Peer p, int i, int n, ArrayList<int[]> out, long now, long dup) { if (have.get(i) || !p.has.get(i) || !want.get(i)) return; Piece q = active.get(i); if (q == null) { q = new Piece(i, meta.size(i)); active.put(i, q); } for (int k = 0; k < q.st.length && out.size() < n; k++) if (q.st[k] == 0 || q.st[k] == 1 && dup > 0 && now - q.t[k] > dup && !p.pend.containsKey((long) i << 20 | k)) { q.st[k] = 1; q.t[k] = now; out.add(new int[]{i, k * BLK, Math.min(BLK, q.len - k * BLK)}); p.pend.put((long) i << 20 | k, now); } }
        private synchronized void release(Peer p) { for (Long k : p.pend.keySet()) { Piece q = active.get((int) (k >> 20)); int b = (int) (k & 0xFFFFF); if (q != null && q.st[b] == 1) q.st[b] = 0; } p.pend.clear(); }
        private void block(Peer p, int i, int off, byte[] m, int o, int n) {
            Piece q; int k = off / BLK; synchronized (this) { p.pend.remove((long) i << 20 | k); q = active.get(i); if (q == null || off % BLK != 0 || k >= q.st.length || q.st[k] == 2 || n != Math.min(BLK, q.len - off)) return; q.st[k] = 2; q.by.add(p); }
            try { io((long) i * meta.plen + off, m, o, n, true); } catch (IOException e) { error = "Не удалось записать на диск: " + e.getMessage(); synchronized (this) { q.st[k] = 0; } run = false; return; }
            boolean full; synchronized (this) { full = ++q.got == q.st.length; } for (Peer x : peers) if (x != p && x.pend.containsKey((long) i << 20 | k)) x.cancel(i, off, n);
            if (full) { boolean ok = check(i); synchronized (this) { active.remove(i); if (ok) { have.set(i); notifyAll(); } } if (ok) { for (Peer x : peers) x.sendHave(i); } else for (Peer x : q.by) if (++x.bad >= (q.by.size() == 1 ? 1 : 3)) { synchronized (cand) { banned.add(x.addr.toString()); } x.close(); } }
        }

        // ------------------------------------------------------------ трекеры и DHT
        private void announce() {
            for (final String t : trackers) new Thread("bt-tr") { { setDaemon(true); } public void run() { int fail = 0; while (run) { long w = 0; try { w = t.startsWith("udp") ? udp(t) : t.startsWith("http") ? http(t) : -1; fail = 0; } catch (Throwable e) { fail++; } if (w < 0) return; long ms = fail > 0 ? Math.min(600, 20L * fail * fail) * 1000 : Math.max(60, Math.min(1800, connected() < 5 ? 90 : w)) * 1000; long end = System.currentTimeMillis() + ms; while (run && System.currentTimeMillis() < end) Fast.nap(500); } } }.start();
            if (meta == null || !meta.priv) new Thread("bt-dht") { { setDaemon(true); } public void run() { while (run) { try { Dht.get().lookup(hash, Swarm.this); } catch (Throwable ignored) { } int s = connected() < 8 ? 25 : 240; for (int i = 0; run && i < s * 2; i++) Fast.nap(500); } } }.start();
        }
        private long left() { return meta == null ? 1 << 20 : Math.max(0, need() - done()); }
        private long http(String t) throws IOException {
            StringBuilder h = new StringBuilder(), d = new StringBuilder(); for (byte x : hash) h.append(String.format("%%%02X", x & 255)); for (byte x : ID) d.append(String.format("%%%02X", x & 255)); HttpURLConnection c = Net.open(t + (t.contains("?") ? "&" : "?") + "info_hash=" + h + "&peer_id=" + d + "&port=6881&uploaded=" + up + "&downloaded=" + down + "&left=" + left() + "&compact=1&numwant=80", null, null);
            try { Map<String, Object> m = dict(Net.read(c.getInputStream(), 1 << 20)); if (m.get("failure reason") != null) return 900; Object p = m.get("peers"); if (p instanceof byte[]) foundAll((byte[]) p, 6); else if (p instanceof List) for (Object x : (List<?>) p) { Map<?, ?> q = (Map<?, ?>) x; found(new InetSocketAddress(text(q.get("ip")), ((Long) q.get("port")).intValue())); } if (m.get("peers6") instanceof byte[]) foundAll((byte[]) m.get("peers6"), 18); return m.get("interval") instanceof Long ? (Long) m.get("interval") : 600; } finally { c.disconnect(); }
        }
        private long udp(String t) throws IOException {
            URI u = URI.create(t.trim()); InetAddress a = InetAddress.getByName(u.getHost()); DatagramSocket s = new DatagramSocket(); try { s.setSoTimeout(6000); int tx = RND.nextInt(); java.nio.ByteBuffer q = java.nio.ByteBuffer.allocate(16); q.putLong(0x41727101980L).putInt(0).putInt(tx); byte[] r = ask(s, a, u.getPort(), q.array(), tx, 0); long cid = java.nio.ByteBuffer.wrap(r).getLong(8); tx = RND.nextInt(); q = java.nio.ByteBuffer.allocate(98); q.putLong(cid).putInt(1).putInt(tx).put(hash).put(ID).putLong(down).putLong(left()).putLong(up).putInt(0).putInt(0).putInt(RND.nextInt()).putInt(100).putShort((short) 6881); r = ask(s, a, u.getPort(), q.array(), tx, 1); foundAll(Arrays.copyOfRange(r, 20, r.length), a.getAddress().length == 4 ? 6 : 18); return java.nio.ByteBuffer.wrap(r).getInt(8); } finally { s.close(); }
        }
        private byte[] ask(DatagramSocket s, InetAddress a, int port, byte[] q, int tx, int act) throws IOException { for (int n = 0; ; n++) { s.send(new DatagramPacket(q, q.length, a, port)); byte[] b = new byte[4096]; DatagramPacket p = new DatagramPacket(b, b.length); try { s.receive(p); } catch (SocketTimeoutException e) { if (n < 2) continue; throw e; } java.nio.ByteBuffer r = java.nio.ByteBuffer.wrap(b, 0, p.getLength()); if (p.getLength() < 16 || r.getInt(4) != tx) continue; if (r.getInt(0) != act) throw new IOException("Трекер отказал"); if (act == 1 && p.getLength() < 20) throw new IOException("Трекер отказал"); return Arrays.copyOf(b, p.getLength()); } }

        // ------------------------------------------------------------ участник
        class Peer extends Thread {
            final InetSocketAddress addr; private Socket s; private final LinkedBlockingQueue<byte[]> out = new LinkedBlockingQueue<byte[]>(); volatile boolean ready, closed, peerChokes = true, wants; private boolean choked = true, interested; final long born = System.currentTimeMillis(); final BitSet has = new BitSet(); private boolean all; final ConcurrentHashMap<Long, Long> pend = new ConcurrentHashMap<Long, Long>(); volatile long rate; private long got, g0, gt = born, lastData = born, lastSend = born; int bad; private int xMeta, reqq = 250; private final LinkedHashSet<Integer> upq = new LinkedHashSet<Integer>();
            Peer(InetSocketAddress a) { super("bt-peer"); addr = a; setDaemon(true); }
            private int i32(byte[] b, int o) { return (b[o] & 255) << 24 | (b[o + 1] & 255) << 16 | (b[o + 2] & 255) << 8 | b[o + 3] & 255; }
            private byte[] msg(int id, int... a) { java.nio.ByteBuffer b = java.nio.ByteBuffer.allocate(5 + a.length * 4); b.putInt(1 + a.length * 4).put((byte) id); for (int x : a) b.putInt(x); return b.array(); }
            private void send(byte[] b) { if (!closed) out.add(b); }
            private void ext(int id, byte[] d, byte[] tail) { int n = 2 + d.length + (tail == null ? 0 : tail.length); java.nio.ByteBuffer b = java.nio.ByteBuffer.allocate(4 + n); b.putInt(n).put((byte) 20).put((byte) id).put(d); if (tail != null) b.put(tail); send(b.array()); }
            public void run() {
                try {
                    connecting.incrementAndGet(); try { s = new Socket(); s.connect(addr, 7000); } finally { connecting.decrementAndGet(); } s.setSoTimeout(20000); s.setTcpNoDelay(true); DataInputStream in = new DataInputStream(new BufferedInputStream(s.getInputStream(), 1 << 16)); final OutputStream o = s.getOutputStream(); byte[] h = new byte[68]; h[0] = 19; System.arraycopy("BitTorrent protocol".getBytes(L1), 0, h, 1, 19); h[25] |= 0x10; System.arraycopy(hash, 0, h, 28, 20); System.arraycopy(ID, 0, h, 48, 20); o.write(h); byte[] r = new byte[68]; in.readFully(r); if (r[0] != 19 || !Arrays.equals(Arrays.copyOfRange(r, 28, 48), hash) || Arrays.equals(Arrays.copyOfRange(r, 48, 68), ID)) return;
                    Thread w = new Thread("bt-out") { public void run() { try { while (!closed) { byte[] b = out.poll(2, TimeUnit.SECONDS); if (b == null || b.length == 0) continue; o.write(b); } } catch (Exception e) { close(); } } }; w.setDaemon(true); w.start();
                    if ((r[25] & 0x10) != 0) { Map<String, Object> m = map("m", map("ut_metadata", 1L, "ut_pex", 2L), "v", "Parus 1.4", "reqq", 250L); if (meta != null) m.put("metadata_size", (long) meta.info.length); ext(0, enc(m), null); } if (meta != null) bitfield(); ready = true; s.setSoTimeout(150000); lastData = System.currentTimeMillis(); interest();
                    byte[] b = new byte[BLK + 64]; while (!closed && Swarm.this.run) { int n = in.readInt(); if (n == 0) continue; if (n < 0 || n > 4 << 20) return; if (b.length < n) b = new byte[n]; in.readFully(b, 0, n); on(b, n); }
                } catch (Exception ignored) { } finally { close(); }
            }
            private void bitfield() { synchronized (Swarm.this) { if (have.isEmpty()) return; int c = meta.count(); byte[] f = new byte[5 + (c + 7) / 8]; java.nio.ByteBuffer.wrap(f).putInt(f.length - 4).put((byte) 5); for (int i = have.nextSetBit(0); i >= 0 && i < c; i = have.nextSetBit(i + 1)) f[5 + i / 8] |= 128 >> i % 8; send(f); } }
            /** Описание раздачи получено: перечитать, что есть у участника. */
            void metaReady() { synchronized (Swarm.this) { if (all) has.set(0, avail.length); if (has.length() > avail.length) has.clear(avail.length, has.length()); for (int i = has.nextSetBit(0); i >= 0; i = has.nextSetBit(i + 1)) avail[i]++; } }
            void interest() { if (!ready || meta == null) return; boolean w = false; if (dl) synchronized (Swarm.this) { BitSet b = (BitSet) want.clone(); b.andNot(have); b.and(has); w = !b.isEmpty(); } if (w != interested) { interested = w; send(msg(w ? 2 : 3)); } }
            void kick() { if (!ready || closed || peerChokes || meta == null) return; int target = (int) Math.max(8, Math.min(reqq - 2, rate * 2 / BLK + 6)); ArrayList<int[]> l; synchronized (Swarm.this) { int n = target - pend.size(); if (n < 1) return; l = new ArrayList<int[]>(); pick(this, n, l); } if (l.isEmpty()) return; java.nio.ByteBuffer b = java.nio.ByteBuffer.allocate(17 * l.size()); for (int[] x : l) b.putInt(13).put((byte) 6).putInt(x[0]).putInt(x[1]).putInt(x[2]); send(b.array()); }
            void cancel(int i, int o, int n) { pend.remove((long) i << 20 | o / BLK); send(msg(8, i, o, n)); }
            void sendHave(int i) { if (ready) { if (!has.get(i)) send(msg(4, i)); interest(); } }
            void choke(boolean c) { if (c != choked) { choked = c; send(msg(c ? 0 : 1)); } }
            void tick(long now) { if (now - gt >= 1000) { long r = (got - g0) * 1000 / (now - gt); rate = rate == 0 ? r : (rate * 2 + r) / 3; g0 = got; gt = now; } if (!ready) { if (now - born > 25000) close(); return; } if (now - lastSend > 100000) { lastSend = now; send(new byte[4]); } if (pend.size() > 0 && now - lastData > 12000) { release(this); rate = 0; if (now - lastData > 45000) { close(); return; } } kick(); }
            private void on(byte[] b, int n) throws IOException {
                switch (b[0]) {
                    case 0: peerChokes = true; release(this); break; case 1: peerChokes = false; lastData = System.currentTimeMillis(); kick(); break; case 2: wants = true; if (peers.size() < 6) choke(false); break; case 3: wants = false; break;
                    case 4: { if (n < 5) break; int i = i32(b, 1); synchronized (Swarm.this) { if (i < 0 || i > 1 << 22 || avail != null && i >= avail.length) break; if (!has.get(i)) { has.set(i); if (avail != null) avail[i]++; } } interest(); if (pend.isEmpty()) kick(); break; }
                    case 5: synchronized (Swarm.this) { for (int i = 0; i < (n - 1) * 8; i++) if ((b[1 + i / 8] & 128 >> i % 8) != 0 && (avail == null || i < avail.length) && !has.get(i)) { has.set(i); if (avail != null) avail[i]++; } } interest(); break;
                    case 14: all = true; synchronized (Swarm.this) { if (avail != null) { has.set(0, avail.length); for (int i = 0; i < avail.length; i++) avail[i]++; } } interest(); break;
                    case 6: { if (n < 13 || choked || meta == null) break; int i = i32(b, 1), o = i32(b, 5), l = i32(b, 9); boolean h; synchronized (Swarm.this) { h = i >= 0 && i < meta.count() && have.get(i); } if (!h || l <= 0 || l > 131072 || o < 0 || o + l > meta.size(i) || out.size() > 64 || !upload(l)) break; java.nio.ByteBuffer m = java.nio.ByteBuffer.allocate(13 + l); m.putInt(9 + l).put((byte) 7).putInt(i).putInt(o); try { io((long) i * meta.plen + o, m.array(), 13, l, false); } catch (IOException e) { break; } send(m.array()); up += l; break; }
                    case 7: { if (n < 9 || meta == null) break; int i = i32(b, 1), o = i32(b, 5); if (i < 0 || i >= meta.count() || o < 0) break; got += n - 9; synchronized (Swarm.this) { down += n - 9; } lastData = System.currentTimeMillis(); try { Loader.throttle(n); } catch (InterruptedException e) { throw new InterruptedIOException(); } block(this, i, o, b, 9, n - 9); kick(); break; }
                    case 20: if (n > 2) extended(b[1], Arrays.copyOfRange(b, 2, n)); break; default:
                }
            }
            private void extended(int id, byte[] d) throws IOException {
                Dec q = new Dec(d, 0); Object o = q.any(); if (!(o instanceof Map)) return; Map<?, ?> m = (Map<?, ?>) o;
                if (id == 0) { if (m.get("m") instanceof Map) { Object x = ((Map<?, ?>) m.get("m")).get("ut_metadata"); if (x instanceof Long) xMeta = ((Long) x).intValue(); } if (m.get("reqq") instanceof Long) reqq = (int) Math.max(10, Math.min(500, (Long) m.get("reqq"))); if (meta == null && xMeta > 0 && m.get("metadata_size") instanceof Long) { long z = (Long) m.get("metadata_size"); if (z > 0 && z < 16 << 20) { synchronized (Swarm.this) { if (mparts == null || msize != z) { msize = (int) z; mparts = new byte[(msize + BLK - 1) / BLK][]; } } askMeta(); } } }
                else if (id == 1) { long t = (Long) m.get("msg_type"); int p = ((Long) m.get("piece")).intValue(); if (t == 0) { if (meta == null || p < 0 || p * BLK >= meta.info.length) ext(xMeta, enc(map("msg_type", 2L, "piece", (long) p)), null); else ext(xMeta, enc(map("msg_type", 1L, "piece", (long) p, "total_size", (long) meta.info.length)), Arrays.copyOfRange(meta.info, p * BLK, Math.min(meta.info.length, (p + 1) * BLK))); } else if (t == 1 && meta == null) { byte[] x = Arrays.copyOfRange(d, q.p, d.length), all = null; synchronized (Swarm.this) { if (mparts == null || p < 0 || p >= mparts.length || x.length != Math.min(BLK, msize - p * BLK)) return; mparts[p] = x; boolean f = true; for (byte[] y : mparts) if (y == null) f = false; if (f) { ByteArrayOutputStream s = new ByteArrayOutputStream(); for (byte[] y : mparts) w(s, y); all = s.toByteArray(); if (!Arrays.equals(sha(all), hash)) { mparts = new byte[mparts.length][]; all = null; } } } if (all != null) try { setMeta(info(all)); } catch (IOException e) { error = e.getMessage(); throw e; } else askMeta(); } }
                else if (id == 2 && (meta == null || !meta.priv)) { if (m.get("added") instanceof byte[]) foundAll((byte[]) m.get("added"), 6); if (m.get("added6") instanceof byte[]) foundAll((byte[]) m.get("added6"), 18); }
            }
            private void askMeta() { ArrayList<Integer> l = new ArrayList<Integer>(); synchronized (Swarm.this) { if (mparts == null) return; int s = RND.nextInt(mparts.length); for (int k = 0; k < mparts.length && l.size() < 3; k++) { int i = (s + k) % mparts.length; if (mparts[i] == null) l.add(i); } } for (int i : l) ext(xMeta, enc(map("msg_type", 0L, "piece", (long) i)), null); }
            void close() { if (closed) return; closed = true; ready = false; try { if (s != null) s.close(); } catch (IOException ignored) { } out.add(new byte[0]); release(this); synchronized (Swarm.this) { if (avail != null) for (int i = has.nextSetBit(0); i >= 0 && i < avail.length; i = has.nextSetBit(i + 1)) avail[i]--; } peers.remove(this); }
        }
    }

    // ================================================================ DHT
    /** Поиск участников без трекера. Только спрашиваем, сами узлом сети не становимся. */
    static class Dht {
        private static Dht me; static synchronized Dht get() throws IOException { if (me == null || me.s.isClosed()) me = new Dht(); return me; }
        static String[] BOOT = {"router.bittorrent.com:6881", "dht.transmissionbt.com:6881", "router.utorrent.com:6881", "dht.libtorrent.org:25401"}; private final DatagramSocket s = new DatagramSocket(); private final byte[] id = new byte[20]; private final ConcurrentHashMap<String, Look> wait = new ConcurrentHashMap<String, Look>(); private final LinkedHashMap<String, InetSocketAddress> good = new LinkedHashMap<String, InetSocketAddress>(); private int tx;
        static class Node { byte[] id; InetSocketAddress a; boolean asked; } class Look { byte[] h; Swarm w; final ArrayList<Node> n = new ArrayList<Node>(); final HashSet<String> seen = new HashSet<String>(); volatile int got; }
        Dht() throws IOException { RND.nextBytes(id); Thread t = new Thread("dht") { public void run() { byte[] b = new byte[4096]; while (!s.isClosed()) try { DatagramPacket p = new DatagramPacket(b, b.length); s.receive(p); on(Arrays.copyOf(b, p.getLength()), (InetSocketAddress) p.getSocketAddress()); } catch (IOException e) { Fast.nap(20); } catch (RuntimeException ignored) { } } }; t.setDaemon(true); t.start(); }
        private void on(byte[] b, InetSocketAddress from) throws IOException {
            Map<String, Object> m = dict(b); if (!(m.get("t") instanceof byte[]) || !(m.get("r") instanceof Map)) return; Look l = wait.remove(new String((byte[]) m.get("t"), L1)); if (l == null) return; l.got++; Map<?, ?> r = (Map<?, ?>) m.get("r"); synchronized (good) { good.put(from.toString(), from); if (good.size() > 200) { Iterator<String> i = good.keySet().iterator(); i.next(); i.remove(); } }
            if (r.get("values") instanceof List) for (Object v : (List<?>) r.get("values")) if (v instanceof byte[]) l.w.foundAll((byte[]) v, ((byte[]) v).length == 18 ? 18 : 6); if (r.get("nodes") instanceof byte[]) { byte[] n = (byte[]) r.get("nodes"); for (int i = 0; i + 26 <= n.length; i += 26) { Node x = new Node(); x.id = Arrays.copyOfRange(n, i, i + 20); x.a = new InetSocketAddress(InetAddress.getByAddress(Arrays.copyOfRange(n, i + 20, i + 24)), (n[i + 24] & 255) << 8 | n[i + 25] & 255); if (x.a.getPort() > 0) synchronized (l) { if (l.seen.add(x.a.toString())) l.n.add(x); } } }
        }
        private void ask(Look l, InetSocketAddress a) { try { String t; synchronized (this) { tx = tx + 1 & 0xFFFF; t = new String(new byte[]{(byte) (tx >> 8), (byte) tx}, L1); } if (wait.size() > 3000) wait.clear(); wait.put(t, l); byte[] q = enc(map("t", t.getBytes(L1), "y", "q", "q", "get_peers", "ro", 1L, "a", map("id", id, "info_hash", l.h))); s.send(new DatagramPacket(q, q.length, a)); } catch (Exception ignored) { } }
        void lookup(final byte[] h, Swarm w) {
            final Look l = new Look(); l.h = h; l.w = w; synchronized (good) { for (InetSocketAddress a : good.values()) ask(l, a); } for (String b : BOOT) try { int c = b.indexOf(':'); for (InetAddress a : InetAddress.getAllByName(b.substring(0, c))) if (a.getAddress().length == 4) ask(l, new InetSocketAddress(a, Integer.parseInt(b.substring(c + 1)))); } catch (Exception ignored) { }
            for (int r = 0; r < 45 && w.run; r++) { Fast.nap(r < 5 ? 350 : 250); ArrayList<Node> go = new ArrayList<Node>(); synchronized (l) { Collections.sort(l.n, new Comparator<Node>() { public int compare(Node a, Node b) { for (int i = 0; i < 20; i++) { int x = (a.id[i] ^ h[i]) & 255, y = (b.id[i] ^ h[i]) & 255; if (x != y) return x - y; } return 0; } }); int k = 0; for (Node n : l.n) { if (k++ >= 32 || go.size() >= 10) break; if (!n.asked) { n.asked = true; go.add(n); } } } for (Node n : go) ask(l, n.a); if (go.isEmpty() && r > 12) break; }
        }
    }
}
