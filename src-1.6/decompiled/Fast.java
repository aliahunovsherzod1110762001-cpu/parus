package app.parus;

import app.parus.Hls;
import app.parus.Net;
import com.google.android.exoplayer2.text.ttml.TtmlNode;
import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.net.HttpURLConnection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicLong;

/* loaded from: /tmp/w/classes.dex */
public class Fast {
    static final int BLOCK = 524288;
    private static int act;
    private static long busy;
    private static long since;
    private volatile boolean closed;
    private final Net.Hdr h;
    public static volatile int lanes = 4;
    public static volatile int ahead = 12;
    public static volatile long cap = 25165824;
    private static final ExecutorService pool = Executors.newCachedThreadPool(new ThreadFactory() { // from class: app.parus.Fast.1
        @Override // java.util.concurrent.ThreadFactory
        public Thread newThread(Runnable runnable) {
            Thread thread = new Thread(runnable, "fast");
            thread.setDaemon(true);
            return thread;
        }
    });
    public static final AtomicLong bytes = new AtomicLong();
    private static final Set<String> solo = Collections.synchronizedSet(new HashSet());
    private final LinkedHashMap<String, Source> src = new LinkedHashMap<>();
    private final HashMap<String, List<Hls.Seg>> lists = new HashMap<>();
    private final LinkedHashMap<String, Whole> whole = new LinkedHashMap<>();

    /* JADX INFO: Access modifiers changed from: private */
    public static synchronized void begin() {
        synchronized (Fast.class) {
            int i = act;
            act = i + 1;
            if (i == 0) {
                since = System.currentTimeMillis();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static synchronized void end() {
        synchronized (Fast.class) {
            int i = act - 1;
            act = i;
            if (i == 0) {
                busy += System.currentTimeMillis() - since;
            }
        }
    }

    static synchronized long busyMs() {
        long currentTimeMillis;
        synchronized (Fast.class) {
            currentTimeMillis = (act > 0 ? System.currentTimeMillis() - since : 0L) + busy;
        }
        return currentTimeMillis;
    }

    static final class Part {
        byte[] b;
        boolean done;
        IOException err;
        int fill;
        final int len;
        boolean run;
        final long start;
        int tries;
        long used;

        Part(long j, int i) {
            this.start = j;
            this.len = i;
        }
    }

    static boolean alone(String str) {
        return solo.contains(FilterEngine.host(str));
    }

    static boolean refuse(IOException iOException) {
        return (iOException instanceof Bad) && (((Bad) iOException).code == 403 || ((Bad) iOException).code == 429 || ((Bad) iOException).code == 503 || ((Bad) iOException).code == 509 || ((Bad) iOException).code == 416 || ((Bad) iOException).code == 200);
    }

    public static class Source {
        private long at;
        volatile boolean closed;
        String finalUrl;
        final Net.Hdr h;
        private boolean orig;
        Boolean ranges;
        private int running;
        private long tick;
        String type;
        final String url;
        long total = -1;
        private final HashMap<Long, Part> parts = new HashMap<>();
        private int maxLanes = Math.min(2, Fast.lanes);
        private int top = Fast.lanes;

        Source(String str, Net.Hdr hdr) {
            this.url = str;
            this.h = hdr;
        }

        private Part first(long j) throws IOException {
            long j2;
            long j3 = (j / 524288) * 524288;
            synchronized (this) {
                if (this.ranges != null) {
                    return null;
                }
                final HttpURLConnection open = Net.open(this.url, this.h, "bytes=" + j3 + "-" + ((j3 + 524288) - 1));
                int responseCode = open.getResponseCode();
                if (responseCode == 416) {
                    open.disconnect();
                    throw new EOFException("Конец файла");
                }
                if (responseCode >= 400) {
                    open.disconnect();
                    throw new Bad(responseCode);
                }
                this.type = open.getContentType();
                this.finalUrl = open.getURL().toString();
                String headerField = open.getHeaderField("Content-Range");
                if (responseCode == 206 && headerField != null && headerField.contains("/")) {
                    try {
                        j2 = Long.parseLong(headerField.substring(headerField.indexOf(47) + 1).trim());
                    } catch (NumberFormatException e) {
                        j2 = -1;
                    }
                } else {
                    j2 = -1;
                }
                synchronized (this) {
                    if (responseCode != 206 || j2 < 0) {
                        this.ranges = false;
                        this.total = responseCode == 200 ? Net.len(open) : -1L;
                        open.disconnect();
                        notifyAll();
                        return null;
                    }
                    this.ranges = true;
                    this.total = j2;
                    final Part part = new Part(j3, (int) Math.min(524288L, j2 - j3));
                    part.b = new byte[part.len];
                    part.run = true;
                    this.running++;
                    this.parts.put(Long.valueOf(j3), part);
                    notifyAll();
                    Fast.pool.execute(new Runnable() { // from class: app.parus.Fast.Source.1
                        @Override // java.lang.Runnable
                        public void run() {
                            Source.this.pump(part, open);
                        }
                    });
                    return part;
                }
            }
        }

        boolean open(long j) throws IOException {
            if (this.ranges == null) {
                int i = 0;
                while (true) {
                    try {
                        first(j);
                        break;
                    } catch (Bad e) {
                        throw e;
                    } catch (EOFException e2) {
                        throw e2;
                    } catch (IOException e3) {
                        if (i >= 2 || this.closed) {
                            throw e3;
                        }
                        Fast.nap((i + 1) * 300);
                        i++;
                    }
                }
                throw e3;
            }
            this.at = j;
            if (this.ranges.booleanValue()) {
                plan();
            }
            return this.ranges.booleanValue();
        }

        /* JADX INFO: Access modifiers changed from: private */
        /* JADX WARN: Removed duplicated region for block: B:38:0x0063 A[EXC_TOP_SPLITTER, SYNTHETIC] */
        /*
            Code decompiled incorrectly, please refer to instructions dump.
        */
        public void pump(Part part, HttpURLConnection httpURLConnection) {
            Throwable th;
            RuntimeException runtimeException;
            HttpURLConnection httpURLConnection2;
            IOException e = null;
            int i = part.fill;
            Fast.begin();
            try {
                if (httpURLConnection == null) {
                    try {
                        httpURLConnection2 = Net.open((this.finalUrl == null || (!this.h.fixed && this.orig)) ? this.url : this.finalUrl, this.h, "bytes=" + (part.start + part.fill) + "-" + ((part.start + part.len) - 1));
                        try {
                            int responseCode = httpURLConnection2.getResponseCode();
                            if (responseCode != 206) {
                                throw new Bad(responseCode);
                            }
                        } catch (IOException e2) {
                            e = e2;
                            Fast.end();
                            if (httpURLConnection2 != null) {
                                httpURLConnection2.disconnect();
                            }
                            synchronized (this) {
                            }
                        } catch (RuntimeException e3) {
                            runtimeException = e3;
                            httpURLConnection = httpURLConnection2;
                            e = new IOException(runtimeException.toString());
                            Fast.end();
                            if (httpURLConnection != null) {
                                httpURLConnection.disconnect();
                            }
                            synchronized (this) {
                            }
                        } catch (Throwable th2) {
                            th = th2;
                            httpURLConnection = httpURLConnection2;
                            Fast.end();
                            if (httpURLConnection != null) {
                                httpURLConnection.disconnect();
                            }
                            throw th;
                        }
                    } catch (IOException e4) {
                        e = e4;
                        httpURLConnection2 = httpURLConnection;
                    } catch (RuntimeException e5) {
                        runtimeException = e5;
                    }
                } else {
                    httpURLConnection2 = httpURLConnection;
                }
                httpURLConnection2.setReadTimeout(9000);
                InputStream inputStream = httpURLConnection2.getInputStream();
                byte[] bArr = new byte[32768];
                while (part.fill < part.len && !this.closed) {
                    int read = inputStream.read(bArr, 0, Math.min(bArr.length, part.len - part.fill));
                    if (read < 0) {
                        throw new IOException("Обрыв связи");
                    }
                    Fast.bytes.addAndGet(read);
                    synchronized (this) {
                        System.arraycopy(bArr, 0, part.b, part.fill, read);
                        part.fill = read + part.fill;
                        notifyAll();
                    }
                }
                if (part.fill >= part.len && inputStream.read() < 0) {
                    inputStream.close();
                    httpURLConnection2 = null;
                }
                Fast.end();
                if (httpURLConnection2 != null) {
                    httpURLConnection2.disconnect();
                }
                synchronized (this) {
                    this.running--;
                    part.run = false;
                    if (part.fill >= part.len) {
                        part.done = true;
                        if (this.maxLanes < this.top) {
                            this.maxLanes++;
                        }
                    } else if (e != null) {
                        part.tries = part.fill > i ? 1 : part.tries + 1;
                        part.err = e;
                        if (e instanceof Bad) {
                            if (!this.orig && this.finalUrl != null && !this.finalUrl.equals(this.url)) {
                                this.orig = true;
                            } else if (Fast.refuse(e)) {
                                Fast.solo.add(FilterEngine.host(this.finalUrl == null ? this.url : this.finalUrl));
                                Fast.solo.add(FilterEngine.host(this.url));
                                part.tries = 9;
                            }
                            this.maxLanes = 1;
                            this.top = 1;
                        }
                    }
                    notifyAll();
                }
                if (this.closed) {
                    return;
                }
                plan();
            } catch (Throwable th3) {
                th = th3;
            }
        }

        private synchronized void plan() {
            long j;
            if (!this.closed && this.ranges != null && this.ranges.booleanValue()) {
                long j2 = (this.at / 524288) * 524288;
                long j3 = 0;
                for (int i = 0; i < Fast.ahead && this.running < this.maxLanes; i++) {
                    long j4 = (i * 524288) + j2;
                    if (j4 >= this.total) {
                        break;
                    }
                    final Part part = this.parts.get(Long.valueOf(j4));
                    if (part == null) {
                        part = new Part(j4, (int) Math.min(524288L, this.total - j4));
                        this.parts.put(Long.valueOf(j4), part);
                    }
                    if (!part.done && !part.run && part.tries <= 4) {
                        if (part.b == null) {
                            part.b = new byte[part.len];
                        }
                        part.run = true;
                        this.running++;
                        long j5 = this.tick + 1;
                        this.tick = j5;
                        part.used = j5;
                        Fast.pool.execute(new Runnable() { // from class: app.parus.Fast.Source.2
                            @Override // java.lang.Runnable
                            public void run() {
                                if (part.tries > 0) {
                                    Fast.nap(250 * part.tries);
                                }
                                Source.this.pump(part, null);
                            }
                        });
                    }
                }
                Iterator<Part> it = this.parts.values().iterator();
                while (it.hasNext()) {
                    j3 = it.next().b != null ? r2.len + j3 : j3;
                }
                while (true) {
                    long j6 = j3;
                    if (j6 <= Fast.cap) {
                        break;
                    }
                    Part part2 = null;
                    long j7 = -1;
                    for (Part part3 : this.parts.values()) {
                        if (part3.b != null && !part3.run) {
                            j = part3.start < j2 ? (j2 - part3.start) * 4 : part3.start - j2;
                            if (j > j7 && j > Fast.ahead * 524288) {
                                j7 = j;
                                part2 = part3;
                            }
                        }
                        j = j7;
                        part3 = part2;
                        j7 = j;
                        part2 = part3;
                    }
                    if (part2 == null) {
                        break;
                    }
                    this.parts.remove(Long.valueOf(part2.start));
                    j3 = j6 - part2.len;
                }
            }
        }

        int read(long j, byte[] bArr, int i, int i2) throws IOException {
            final Part part;
            int min;
            if (this.total >= 0 && j >= this.total) {
                return -1;
            }
            long j2 = 524288 * (j / 524288);
            int i3 = (int) (j - j2);
            boolean z = j2 != (this.at / 524288) * 524288;
            this.at = j;
            if (z) {
                plan();
            }
            synchronized (this) {
                long currentTimeMillis = 45000 + System.currentTimeMillis();
                while (!this.closed) {
                    Part part2 = this.parts.get(Long.valueOf(j2));
                    if (part2 == null) {
                        Part part3 = new Part(j2, (int) Math.min(524288L, this.total - j2));
                        this.parts.put(Long.valueOf(j2), part3);
                        part = part3;
                    } else {
                        part = part2;
                    }
                    if (part.fill > i3) {
                        min = Math.min(i2, part.fill - i3);
                        System.arraycopy(part.b, i3, bArr, i, min);
                    } else {
                        if (!part.run) {
                            if (part.tries > 4) {
                                part.tries = 0;
                                if (part.err == null) {
                                    throw new IOException("Обрыв связи");
                                }
                                throw part.err;
                            }
                            if (part.b == null) {
                                part.b = new byte[part.len];
                            }
                            part.run = true;
                            this.running++;
                            Fast.pool.execute(new Runnable() { // from class: app.parus.Fast.Source.3
                                @Override // java.lang.Runnable
                                public void run() {
                                    if (part.tries > 0) {
                                        Fast.nap(250 * part.tries);
                                    }
                                    Source.this.pump(part, null);
                                }
                            });
                        }
                        long currentTimeMillis2 = currentTimeMillis - System.currentTimeMillis();
                        if (currentTimeMillis2 <= 0) {
                            throw new IOException("Сервер не отвечает");
                        }
                        try {
                            wait(Math.min(currentTimeMillis2, 1000L));
                        } catch (InterruptedException e) {
                            throw new InterruptedIOException();
                        }
                    }
                }
                throw new IOException("Закрыто");
            }
            return min;
        }

        synchronized void close() {
            this.closed = true;
            this.parts.clear();
            notifyAll();
        }
    }

    public static class Bad extends IOException {
        public final int code;

        Bad(int i) {
            super("Сервер ответил " + i);
            this.code = i;
        }
    }

    static void nap(long j) {
        try {
            Thread.sleep(j);
        } catch (InterruptedException e) {
        }
    }

    public Fast(Net.Hdr hdr) {
        this.h = hdr;
    }

    static final class Whole {
        final Buf b = new Buf();
        boolean done;
        IOException err;

        Whole() {
        }
    }

    static final class Buf extends ByteArrayOutputStream {
        Buf() {
            super(Fast.BLOCK);
        }

        byte[] raw() {
            return this.buf;
        }
    }

    synchronized Source source(String str) {
        Source source;
        source = this.src.get(str);
        if (source == null) {
            Source source2 = new Source(str, this.h);
            this.src.put(str, source2);
            while (this.src.size() > 3) {
                Iterator<Source> it = this.src.values().iterator();
                it.next().close();
                it.remove();
            }
            source = source2;
        }
        return source;
    }

    public synchronized void playlist(Hls hls) {
        if (!hls.segs.isEmpty()) {
            Iterator<Hls.Seg> it = hls.segs.iterator();
            while (it.hasNext()) {
                Hls.Seg next = it.next();
                this.lists.put(key(next.url, next.off), hls.segs);
            }
        }
    }

    private static String key(String str, long j) {
        StringBuilder sb = new StringBuilder();
        if (j <= 0) {
            j = 0;
        }
        return sb.append(j).append("|").append(str).toString();
    }

    private void fetch(final Hls.Seg seg) {
        String key = key(seg.url, seg.off);
        synchronized (this) {
            if (!this.closed && !this.whole.containsKey(key)) {
                final Whole whole = new Whole();
                this.whole.put(key, whole);
                Iterator<Map.Entry<String, Whole>> it = this.whole.entrySet().iterator();
                while (this.whole.size() > 8 && it.hasNext()) {
                    if (it.next().getValue().done) {
                        it.remove();
                    }
                }
                pool.execute(new Runnable() { // from class: app.parus.Fast.2
                    /* JADX WARN: Code restructure failed: missing block: B:55:0x014c, code lost:
                    
                        app.parus.Fast.end();
                     */
                    /* JADX WARN: Code restructure failed: missing block: B:56:0x014f, code lost:
                    
                        if (r2 == null) goto L97;
                     */
                    /* JADX WARN: Code restructure failed: missing block: B:57:0x0151, code lost:
                    
                        r2.disconnect();
                        r3 = null;
                     */
                    /* JADX WARN: Code restructure failed: missing block: B:68:0x01aa, code lost:
                    
                        r3 = null;
                     */
                    /* JADX WARN: Removed duplicated region for block: B:103:0x00de  */
                    /* JADX WARN: Removed duplicated region for block: B:105:? A[SYNTHETIC] */
                    /* JADX WARN: Removed duplicated region for block: B:60:0x00a9 A[EXC_TOP_SPLITTER, SYNTHETIC] */
                    /* JADX WARN: Removed duplicated region for block: B:87:0x0180  */
                    @Override // java.lang.Runnable
                    /*
                        Code decompiled incorrectly, please refer to instructions dump.
                    */
                    public void run() {
                        Throwable th;
                        HttpURLConnection httpURLConnection;
                        HttpURLConnection httpURLConnection2;
                        int i = 0;
                        IOException e = null;
                        while (true) {
                            if (i >= 3 || Fast.this.closed) {
                                break;
                            }
                            Fast.begin();
                            try {
                                httpURLConnection = Net.open(seg.url, Fast.this.h, seg.len >= 0 ? "bytes=" + seg.off + "-" + ((seg.off + seg.len) - 1) : null);
                                try {
                                    int responseCode = httpURLConnection.getResponseCode();
                                    if (responseCode >= 400) {
                                        if (Fast.refuse(new Bad(responseCode))) {
                                            Fast.solo.add(FilterEngine.host(seg.url));
                                        }
                                        throw new Bad(responseCode);
                                    }
                                    if (seg.len >= 0 && responseCode != 206) {
                                        throw new IOException("Нет частей");
                                    }
                                    long len = Net.len(httpURLConnection);
                                    InputStream inputStream = httpURLConnection.getInputStream();
                                    byte[] bArr = new byte[32768];
                                    do {
                                        int read = inputStream.read(bArr);
                                        if (read <= 0) {
                                            if (read < 0) {
                                                inputStream.close();
                                                httpURLConnection2 = null;
                                            } else {
                                                httpURLConnection2 = httpURLConnection;
                                            }
                                            if (len <= 0) {
                                                break;
                                            }
                                            try {
                                                if (whole.b.size() >= len) {
                                                    break;
                                                } else {
                                                    throw new IOException("Обрыв связи");
                                                }
                                            } catch (IOException e2) {
                                                e = e2;
                                                httpURLConnection = httpURLConnection2;
                                                try {
                                                    if (whole.b.size() > 0) {
                                                        Fast.end();
                                                        if (httpURLConnection != null) {
                                                            httpURLConnection.disconnect();
                                                        }
                                                    } else if (!(e instanceof Bad) || ((Bad) e).code >= 500 || ((Bad) e).code == 429 || (((Bad) e).code == 403 && i <= 0)) {
                                                        Fast.end();
                                                        if (httpURLConnection != null) {
                                                            httpURLConnection.disconnect();
                                                        }
                                                        Fast.nap((i + 1) * 300);
                                                        i++;
                                                    } else {
                                                        Fast.end();
                                                        if (httpURLConnection != null) {
                                                        }
                                                    }
                                                    synchronized (whole) {
                                                    }
                                                } catch (Throwable th2) {
                                                    th = th2;
                                                    Fast.end();
                                                    if (httpURLConnection != null) {
                                                        throw th;
                                                    }
                                                    httpURLConnection.disconnect();
                                                    throw th;
                                                }
                                            } catch (Throwable th3) {
                                                th = th3;
                                                httpURLConnection = httpURLConnection2;
                                                Fast.end();
                                                if (httpURLConnection != null) {
                                                }
                                            }
                                        } else {
                                            Fast.bytes.addAndGet(read);
                                            synchronized (whole) {
                                                whole.b.write(bArr, 0, read);
                                                whole.notifyAll();
                                            }
                                        }
                                    } while (!Fast.this.closed);
                                    throw new IOException("Закрыто");
                                } catch (IOException e3) {
                                    e = e3;
                                }
                            } catch (IOException e4) {
                                e = e4;
                                httpURLConnection = null;
                            } catch (Throwable th4) {
                                th = th4;
                                httpURLConnection = null;
                            }
                            Fast.nap((i + 1) * 300);
                            i++;
                        }
                        Fast.end();
                        if (httpURLConnection != null) {
                            httpURLConnection.disconnect();
                        }
                        synchronized (whole) {
                            whole.err = e;
                            whole.done = true;
                            whole.notifyAll();
                        }
                    }
                });
            }
        }
    }

    public Stream open(String str, long j, long j2) throws IOException {
        List<Hls.Seg> list;
        String str2;
        Whole whole;
        String key = key(str, j);
        synchronized (this) {
            list = this.lists.get(key);
        }
        if (list != null) {
            int i = -1;
            int i2 = 0;
            while (true) {
                int i3 = i2;
                if (i3 >= list.size()) {
                    break;
                }
                if (key(list.get(i3).url, list.get(i3).off).equals(key)) {
                    i = i3;
                    break;
                }
                i2 = i3 + 1;
            }
            if (i >= 0) {
                fetch(list.get(i));
                int i4 = i + 1;
                while (true) {
                    int i5 = i4;
                    if (i5 > (alone(str) ? 1 : 3) + i || i5 >= list.size()) {
                        break;
                    }
                    fetch(list.get(i5));
                    i4 = i5 + 1;
                }
                synchronized (this) {
                    whole = this.whole.get(key);
                }
                if (whole != null) {
                    return new Stream(this, whole, key, j2);
                }
            }
        }
        if (Net.ext(path(str)).matches("ts|m4s|vtt|key|m3u8|mpd|aac") || (j2 >= 0 && j2 < 524288)) {
            Net.Hdr hdr = this.h;
            if (j > 0 || j2 >= 0) {
                str2 = "bytes=" + j + "-" + (j2 >= 0 ? Long.valueOf((j + j2) - 1) : TtmlNode.ANONYMOUS_REGION_ID);
            } else {
                str2 = null;
            }
            return new Stream(Net.open(str, hdr, str2), j, j2);
        }
        if (!alone(str)) {
            Source source = source(str);
            if (source.open(j) && !alone(str)) {
                return new Stream(source, j, j2);
            }
        }
        return new Stream(Net.open(str, this.h, j > 0 ? "bytes=" + j + "-" : null), j, j2);
    }

    static String path(String str) {
        int indexOf = str.indexOf(63);
        return indexOf < 0 ? str : str.substring(0, indexOf);
    }

    public synchronized void close() {
        this.closed = true;
        Iterator<Source> it = this.src.values().iterator();
        while (it.hasNext()) {
            it.next().close();
        }
        this.src.clear();
        this.whole.clear();
        this.lists.clear();
    }

    public static class Stream {
        private HttpURLConnection c;
        private Fast f;
        private InputStream in;
        private String k;
        private long left;
        public long length;
        private long pos;
        private Source s;
        public String type;
        public String url;
        private Whole w;

        Stream(Source source, long j, long j2) {
            this.length = -1L;
            this.s = source;
            this.pos = j;
            j2 = j2 < 0 ? source.total >= 0 ? source.total - j : -1L : j2;
            this.length = j2;
            this.left = j2;
            this.type = source.type;
            this.url = source.finalUrl;
        }

        Stream(Fast fast, Whole whole, String str, long j) throws IOException {
            this.length = -1L;
            this.f = fast;
            this.w = whole;
            this.k = str;
            this.left = -1L;
            synchronized (whole) {
                while (!whole.done && whole.b.size() == 0) {
                    try {
                        whole.wait();
                    } catch (InterruptedException e) {
                        throw new InterruptedIOException();
                    }
                }
                if (whole.err != null && whole.b.size() == 0) {
                    synchronized (fast) {
                        fast.whole.remove(str);
                    }
                    throw whole.err;
                }
            }
            this.url = str.substring(str.indexOf(124) + 1);
        }

        /* JADX WARN: Removed duplicated region for block: B:32:0x0073  */
        /*
            Code decompiled incorrectly, please refer to instructions dump.
        */
        Stream(HttpURLConnection httpURLConnection, long j, long j2) throws IOException {
            long j3;
            this.length = -1L;
            int responseCode = httpURLConnection.getResponseCode();
            if (responseCode >= 400) {
                httpURLConnection.disconnect();
                throw new Bad(responseCode);
            }
            this.c = httpURLConnection;
            this.in = httpURLConnection.getInputStream();
            Fast.begin();
            this.type = httpURLConnection.getContentType();
            this.url = httpURLConnection.getURL().toString();
            long len = Net.len(httpURLConnection);
            if (responseCode == 200 && j > 0) {
                long j4 = j;
                while (j4 > 0) {
                    long skip = this.in.skip(j4);
                    if (skip <= 0) {
                        if (this.in.read() < 0) {
                            throw new EOFException();
                        }
                        skip = 1;
                    }
                    j4 -= skip;
                }
                if (len > 0) {
                    j3 = len - j;
                    j2 = j2 < 0 ? j3 : j2;
                    this.length = j2;
                    this.left = j2;
                }
            }
            j3 = len;
            if (j2 < 0) {
            }
            this.length = j2;
            this.left = j2;
        }

        public int read(byte[] bArr, int i, int i2) throws IOException {
            if (i2 == 0) {
                return 0;
            }
            if (this.w != null) {
                synchronized (this.w) {
                    while (this.w.b.size() <= this.pos && !this.w.done) {
                        try {
                            this.w.wait(30000L);
                        } catch (InterruptedException e) {
                            throw new InterruptedIOException();
                        }
                    }
                    int size = this.w.b.size();
                    if (this.pos < size) {
                        int min = (int) Math.min(i2, size - this.pos);
                        System.arraycopy(this.w.b.raw(), (int) this.pos, bArr, i, min);
                        this.pos += min;
                        return min;
                    }
                    if (this.w.err == null) {
                        return -1;
                    }
                    synchronized (this.f) {
                        this.f.whole.remove(this.k);
                    }
                    throw this.w.err;
                }
            }
            if (this.left == 0) {
                return -1;
            }
            int min2 = this.left > 0 ? (int) Math.min(i2, this.left) : i2;
            int read = this.s != null ? this.s.read(this.pos, bArr, i, min2) : this.in.read(bArr, i, min2);
            if (read <= 0) {
                if (read >= 0 || this.left <= 0) {
                    return read;
                }
                throw new EOFException("Обрыв связи");
            }
            this.pos += read;
            if (this.left > 0) {
                this.left -= read;
            }
            if (this.s == null) {
                Fast.bytes.addAndGet(read);
                return read;
            }
            return read;
        }

        public void close() {
            if (this.c != null) {
                Fast.end();
                this.c.disconnect();
                this.c = null;
            }
            this.s = null;
            this.w = null;
        }
    }
}