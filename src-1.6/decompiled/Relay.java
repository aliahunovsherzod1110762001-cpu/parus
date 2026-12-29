package app.parus;

import com.google.android.exoplayer2.C;
import com.google.android.exoplayer2.DefaultLoadControl;
import com.google.android.exoplayer2.text.ttml.TtmlNode;
import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ConnectException;
import java.net.HttpURLConnection;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.net.URLEncoder;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.net.ssl.SSLException;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

/* loaded from: /tmp/w/classes.dex */
public class Relay {
    public static volatile boolean all;
    static volatile int port;
    private static ServerSocket ss;
    static SSLSocketFactory tls;
    public static final Set<String> sites = Collections.synchronizedSet(new LinkedHashSet());
    public static String[] DOH = {"https://8.8.8.8/resolve?name=%s&type=%s", "https://1.1.1.1/dns-query?name=%s&type=%s", "https://dns.google/resolve?name=%s&type=%s"};
    private static final ExecutorService pool = new ThreadPoolExecutor(0, 400, 20, TimeUnit.SECONDS, new SynchronousQueue(), new ThreadFactory() { // from class: app.parus.Relay.1
        @Override // java.util.concurrent.ThreadFactory
        public Thread newThread(Runnable runnable) {
            Thread thread = new Thread(runnable, "relay");
            thread.setDaemon(true);
            return thread;
        }
    });
    private static final Map<String, Ent> cache = new ConcurrentHashMap();
    private static final Pattern REC = Pattern.compile("\"type\"\\s*:\\s*(1|28)\\s*,[^{}]*?\"data\"\\s*:\\s*\"([0-9a-fA-F.:]+)\"");
    private static final Pattern STATUS = Pattern.compile("\"Status\"\\s*:\\s*(\\d+)");

    public static boolean wants(String str) {
        return port > 0 && str != null && !local(str) && (all || sites.contains(FilterEngine.site(str)));
    }

    static boolean local(String str) {
        return str.isEmpty() || str.equals("localhost") || str.endsWith(".local") || str.matches("[\\d.]+") || str.indexOf(58) >= 0 || str.indexOf(46) < 0;
    }

    public static Proxy proxy() {
        return new Proxy(Proxy.Type.HTTP, new InetSocketAddress(loop(), port));
    }

    private static InetAddress loop() {
        try {
            return InetAddress.getByAddress("localhost", new byte[]{Byte.MAX_VALUE, 0, 0, 1});
        } catch (UnknownHostException e) {
            throw new RuntimeException(e);
        }
    }

    public static synchronized int start() throws IOException {
        int i;
        synchronized (Relay.class) {
            if (ss == null || ss.isClosed()) {
                final ServerSocket serverSocket = new ServerSocket(0, 200, loop());
                ss = serverSocket;
                port = serverSocket.getLocalPort();
                Thread thread = new Thread("relay-accept") { // from class: app.parus.Relay.2
                    @Override // java.lang.Thread, java.lang.Runnable
                    public void run() {
                        while (!serverSocket.isClosed()) {
                            try {
                                final Socket accept = serverSocket.accept();
                                try {
                                    Relay.pool.execute(new Runnable() { // from class: app.parus.Relay.2.1
                                        @Override // java.lang.Runnable
                                        public void run() {
                                            Relay.serve(accept);
                                        }
                                    });
                                } catch (RejectedExecutionException e) {
                                    Relay.shut(accept);
                                }
                            } catch (IOException e2) {
                                if (serverSocket.isClosed()) {
                                    return;
                                }
                                try {
                                    Thread.sleep(50L);
                                } catch (InterruptedException e3) {
                                    return;
                                }
                            }
                        }
                    }
                };
                thread.setDaemon(true);
                thread.start();
                i = port;
            } else {
                i = port;
            }
        }
        return i;
    }

    private static class Ent {
        List<InetAddress> a;
        long till;

        private Ent() {
        }
    }

    static List<InetAddress> parse(String str, String str2) throws IOException {
        Matcher matcher = STATUS.matcher(str2);
        if (!matcher.find() || (!matcher.group(1).equals("0") && !matcher.group(1).equals("3"))) {
            StringBuilder append = new StringBuilder().append("DNS: ");
            if (str2.length() > 60) {
                str2 = str2.substring(0, 60);
            }
            throw new IOException(append.append(str2).toString());
        }
        ArrayList arrayList = new ArrayList();
        Matcher matcher2 = REC.matcher(str2);
        while (matcher2.find()) {
            InetAddress byAddress = InetAddress.getByAddress(str, InetAddress.getByName(matcher2.group(2)).getAddress());
            if (!byAddress.isLoopbackAddress() && !byAddress.isAnyLocalAddress() && !byAddress.isSiteLocalAddress() && !byAddress.isLinkLocalAddress() && !byAddress.isMulticastAddress()) {
                arrayList.add(byAddress);
            }
        }
        return arrayList;
    }

    /* JADX WARN: Code restructure failed: missing block: B:24:0x0087, code lost:
    
        r2 = new app.parus.Relay.Ent(null);
        r0 = (java.util.List) r0;
        r2.a = r0;
        r6 = java.lang.System.currentTimeMillis();
     */
    /* JADX WARN: Code restructure failed: missing block: B:25:0x0099, code lost:
    
        if (r0.isEmpty() == false) goto L32;
     */
    /* JADX WARN: Code restructure failed: missing block: B:26:0x009b, code lost:
    
        r1 = 60000;
     */
    /* JADX WARN: Code restructure failed: missing block: B:27:0x009e, code lost:
    
        r2.till = r6 + r1;
     */
    /* JADX WARN: Code restructure failed: missing block: B:28:0x00aa, code lost:
    
        if (app.parus.Relay.cache.size() <= 500) goto L27;
     */
    /* JADX WARN: Code restructure failed: missing block: B:29:0x00ac, code lost:
    
        app.parus.Relay.cache.clear();
     */
    /* JADX WARN: Code restructure failed: missing block: B:30:0x00b1, code lost:
    
        app.parus.Relay.cache.put(r4, r2);
     */
    /* JADX WARN: Code restructure failed: missing block: B:32:?, code lost:
    
        return r0;
     */
    /* JADX WARN: Code restructure failed: missing block: B:33:0x00bf, code lost:
    
        r1 = 600000;
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
    */
    static List<InetAddress> doh(final String str, final String str2) throws IOException {
        String str3 = str + "/" + str2;
        Ent ent = cache.get(str3);
        long currentTimeMillis = System.currentTimeMillis();
        if (ent != null && ent.till > currentTimeMillis) {
            return ent.a;
        }
        final LinkedBlockingQueue linkedBlockingQueue = new LinkedBlockingQueue();
        int i = 0;
        for (final String str4 : DOH) {
            i++;
            pool.execute(new Runnable() { // from class: app.parus.Relay.3
                @Override // java.lang.Runnable
                public void run() {
                    Throwable th;
                    Throwable th2;
                    HttpURLConnection httpURLConnection;
                    HttpURLConnection httpURLConnection2 = null;
                    try {
                        try {
                            httpURLConnection = (HttpURLConnection) new URL(String.format(str4, URLEncoder.encode(str, C.UTF8_NAME), str2)).openConnection(Proxy.NO_PROXY);
                        } catch (Throwable th3) {
                            th2 = th3;
                        }
                    } catch (Throwable th4) {
                        th = th4;
                    }
                    try {
                        httpURLConnection.setConnectTimeout(4000);
                        httpURLConnection.setReadTimeout(4000);
                        httpURLConnection.setRequestProperty("Accept", "application/dns-json");
                        if (httpURLConnection.getResponseCode() != 200) {
                            throw new IOException("DNS " + httpURLConnection.getResponseCode());
                        }
                        linkedBlockingQueue.add(Relay.parse(str, new String(Net.read(httpURLConnection.getInputStream(), 262144), C.UTF8_NAME)));
                        if (httpURLConnection != null) {
                            httpURLConnection.disconnect();
                        }
                    } catch (Throwable th5) {
                        th = th5;
                        httpURLConnection2 = httpURLConnection;
                        if (httpURLConnection2 == null) {
                            throw th;
                        }
                        httpURLConnection2.disconnect();
                        throw th;
                    }
                }
            });
        }
        long j = currentTimeMillis + 6000;
        String str5 = "нет ответа";
        while (true) {
            int i2 = i - 1;
            if (i <= 0) {
                break;
            }
            try {
                Object poll = linkedBlockingQueue.poll(Math.max(1L, j - System.currentTimeMillis()), TimeUnit.MILLISECONDS);
                if (poll == null) {
                    break;
                }
                if (poll instanceof List) {
                    break;
                }
                str5 = msg((Throwable) poll);
                i = i2;
            } catch (InterruptedException e) {
                throw new IOException(e);
            }
        }
        throw new IOException("безопасный DNS: " + str5);
    }

    static List<InetAddress> system(final String str) throws IOException {
        Future submit = pool.submit(new Callable<InetAddress[]>() { // from class: app.parus.Relay.4
            @Override // java.util.concurrent.Callable
            public InetAddress[] call() throws Exception {
                return InetAddress.getAllByName(str);
            }
        });
        try {
            return Arrays.asList((InetAddress[]) submit.get(6L, TimeUnit.SECONDS));
        } catch (Exception e) {
            submit.cancel(true);
            Throwable cause = e.getCause();
            Throwable th = e;
            if (cause != null) {
                th = e.getCause();
            }
            throw new IOException("DNS: " + (th instanceof UnknownHostException ? "адрес не найден" : msg(th)));
        }
    }

    static List<InetAddress> resolve(String str) throws IOException {
        IOException iOException;
        LinkedHashSet linkedHashSet = new LinkedHashSet();
        LinkedHashSet linkedHashSet2 = new LinkedHashSet();
        try {
            linkedHashSet.addAll(doh(str, "A"));
            iOException = null;
        } catch (IOException e) {
            iOException = e;
        }
        if (linkedHashSet.isEmpty()) {
            try {
                linkedHashSet2.addAll(doh(str, "AAAA"));
            } catch (IOException e2) {
            }
            try {
                for (InetAddress inetAddress : system(str)) {
                    if (!inetAddress.isLoopbackAddress() && !inetAddress.isAnyLocalAddress()) {
                        (inetAddress instanceof Inet4Address ? linkedHashSet : linkedHashSet2).add(inetAddress);
                    }
                }
            } catch (IOException e3) {
                if (iOException == null) {
                    iOException = e3;
                }
            }
        }
        linkedHashSet.addAll(linkedHashSet2);
        if (!linkedHashSet.isEmpty()) {
            return new ArrayList(linkedHashSet);
        }
        if (iOException == null) {
            throw new UnknownHostException(str);
        }
        throw iOException;
    }

    static Socket connect(List<InetAddress> list, final int i, final int i2) throws IOException {
        Object poll;
        String str;
        int i3;
        final LinkedBlockingQueue linkedBlockingQueue = new LinkedBlockingQueue();
        final boolean[] zArr = {false};
        final ArrayList arrayList = new ArrayList();
        int min = Math.min(list.size(), 6);
        int i4 = 0;
        int i5 = 0;
        String str2 = "нет ответа";
        long currentTimeMillis = i2 + System.currentTimeMillis();
        while (true) {
            try {
                try {
                    if (System.currentTimeMillis() >= currentTimeMillis) {
                        break;
                    }
                    if (i4 < min) {
                        int i6 = i4 + 1;
                        final InetAddress inetAddress = list.get(i4);
                        final Socket socket = new Socket();
                        synchronized (zArr) {
                            arrayList.add(socket);
                        }
                        pool.execute(new Runnable() { // from class: app.parus.Relay.5
                            @Override // java.lang.Runnable
                            public void run() {
                                try {
                                    socket.setTcpNoDelay(true);
                                    socket.connect(new InetSocketAddress(inetAddress, i), i2);
                                    synchronized (zArr) {
                                        if (zArr[0]) {
                                            Relay.shut(socket);
                                        } else {
                                            zArr[0] = true;
                                            arrayList.remove(socket);
                                            linkedBlockingQueue.add(socket);
                                        }
                                    }
                                } catch (Throwable th) {
                                    Relay.shut(socket);
                                    linkedBlockingQueue.add(th);
                                }
                            }
                        });
                        i4 = i6;
                    }
                    Object poll2 = linkedBlockingQueue.poll(i4 < min ? 300L : Math.max(1L, currentTimeMillis - System.currentTimeMillis()), TimeUnit.MILLISECONDS);
                    if (poll2 instanceof Socket) {
                        Socket socket2 = (Socket) poll2;
                        synchronized (zArr) {
                            zArr[0] = true;
                            Iterator it = arrayList.iterator();
                            while (it.hasNext()) {
                                shut((Socket) it.next());
                            }
                        }
                        return socket2;
                    }
                    if (poll2 != null) {
                        str = msg((Throwable) poll2);
                        i3 = i5 + 1;
                        if (i3 >= min) {
                            str2 = str;
                            break;
                        }
                    } else {
                        str = str2;
                        i3 = i5;
                    }
                    str2 = str;
                    i5 = i3;
                } catch (InterruptedException e) {
                    throw new IOException(e);
                }
            } catch (Throwable th) {
                synchronized (zArr) {
                    zArr[0] = true;
                    Iterator it2 = arrayList.iterator();
                    while (it2.hasNext()) {
                        shut((Socket) it2.next());
                    }
                    throw th;
                }
            }
        }
        synchronized (zArr) {
            zArr[0] = true;
            Iterator it3 = arrayList.iterator();
            while (it3.hasNext()) {
                shut((Socket) it3.next());
            }
        }
        do {
            poll = linkedBlockingQueue.poll();
            if (poll == null) {
                throw new ConnectException(str2);
            }
        } while (!(poll instanceof Socket));
        return (Socket) poll;
    }

    static String msg(Throwable th) {
        String lowerCase = String.valueOf(th.getMessage()).toLowerCase(Locale.ROOT);
        return ((th instanceof SocketTimeoutException) || lowerCase.contains("timed out") || lowerCase.contains("timeout")) ? "нет ответа" : lowerCase.contains("refused") ? "соединение отклонено" : (lowerCase.contains("reset") || lowerCase.contains("abort") || lowerCase.contains("closed") || lowerCase.contains("terminated") || lowerCase.contains("eof") || (th instanceof EOFException)) ? "соединение оборвано" : lowerCase.contains("unreachable") ? "сеть недоступна" : ((th instanceof SSLException) || lowerCase.contains("certificate")) ? "чужой или неверный сертификат" : th instanceof UnknownHostException ? "адрес не найден" : th.getClass().getSimpleName();
    }

    public static class Check {
        public String host = TtmlNode.ANONYMOUS_REGION_ID;
        public String sys = TtmlNode.ANONYMOUS_REGION_ID;
        public String doh = TtmlNode.ANONYMOUS_REGION_ID;
        public List<InetAddress> sysIp = Collections.emptyList();
        public List<InetAddress> dohIp = Collections.emptyList();

        public boolean helps() {
            return !this.sys.isEmpty() && this.doh.isEmpty();
        }

        public boolean dead() {
            return (this.sys.isEmpty() || this.doh.isEmpty()) ? false : true;
        }

        public String text() {
            return this.host + "\nОбычный DNS: " + ips(this.sysIp) + " · " + (this.sys.isEmpty() ? "работает" : this.sys) + "\nБезопасный DNS: " + ips(this.dohIp) + " · " + (this.doh.isEmpty() ? "работает" : this.doh);
        }

        private static String ips(List<InetAddress> list) {
            StringBuilder sb = new StringBuilder();
            int i = 0;
            while (true) {
                int i2 = i;
                if (i2 >= Math.min(3, list.size())) {
                    break;
                }
                sb.append(i2 == 0 ? TtmlNode.ANONYMOUS_REGION_ID : ", ").append(list.get(i2).getHostAddress());
                i = i2 + 1;
            }
            return sb.length() == 0 ? "нет адреса" : sb.toString();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String probe(String str, int i, boolean z, List<InetAddress> list) {
        if (list.isEmpty()) {
            return "адрес не найден";
        }
        Socket socket = null;
        try {
            socket = connect(list, i, 6000);
            if (!z) {
                return TtmlNode.ANONYMOUS_REGION_ID;
            }
            socket.setSoTimeout(6000);
            SSLSocket sSLSocket = (SSLSocket) (tls == null ? (SSLSocketFactory) SSLSocketFactory.getDefault() : tls).createSocket(socket, str, i, true);
            SSLParameters sSLParameters = sSLSocket.getSSLParameters();
            SSLParameters.class.getMethod("setEndpointIdentificationAlgorithm", String.class).invoke(sSLParameters, "HTTPS");
            sSLSocket.setSSLParameters(sSLParameters);
            sSLSocket.startHandshake();
            return TtmlNode.ANONYMOUS_REGION_ID;
        } catch (Throwable th) {
            return msg(th);
        } finally {
            shut(socket);
        }
    }

    public static Check check(final String str, final int i, final boolean z) {
        final Check check = new Check();
        check.host = str;
        final CountDownLatch countDownLatch = new CountDownLatch(2);
        final String[] strArr = {"нет ответа", "нет ответа"};
        pool.execute(new Runnable() { // from class: app.parus.Relay.6
            @Override // java.lang.Runnable
            public void run() {
                try {
                    Check.this.sysIp = Relay.system(str);
                    strArr[0] = Relay.probe(str, i, z, Check.this.sysIp);
                } catch (IOException e) {
                    strArr[0] = e.getMessage();
                } finally {
                    countDownLatch.countDown();
                }
            }
        });
        pool.execute(new Runnable() { // from class: app.parus.Relay.7
            @Override // java.lang.Runnable
            public void run() {
                try {
                    List<InetAddress> doh = Relay.doh(str, "A");
                    if (doh.isEmpty()) {
                        doh = Relay.doh(str, "AAAA");
                    }
                    check.dohIp = doh;
                    strArr[1] = Relay.probe(str, i, z, doh);
                } catch (IOException e) {
                    strArr[1] = String.valueOf(e.getMessage());
                } finally {
                    countDownLatch.countDown();
                }
            }
        });
        try {
            countDownLatch.await(14L, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
        }
        check.sys = strArr[0];
        check.doh = strArr[1];
        return check;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void serve(final Socket socket) {
        String host;
        int port2;
        try {
            socket.setTcpNoDelay(true);
            socket.setSoTimeout(DefaultLoadControl.DEFAULT_MIN_BUFFER_MS);
            String head = head(socket.getInputStream());
            if (head == null) {
                shut(socket);
                shut(null);
                return;
            }
            int indexOf = head.indexOf("\r\n");
            String[] split = head.substring(0, indexOf).split(" ");
            if (split.length < 3) {
                shut(socket);
                shut(null);
                return;
            }
            boolean equals = split[0].equals("CONNECT");
            if (equals) {
                int lastIndexOf = split[1].lastIndexOf(58);
                host = split[1].substring(0, lastIndexOf);
                port2 = Integer.parseInt(split[1].substring(lastIndexOf + 1));
            } else {
                URL url = new URL(split[1]);
                if (!url.getProtocol().equals("http")) {
                    say(socket, "400 Bad Request");
                    shut(socket);
                    shut(null);
                    return;
                }
                host = url.getHost();
                port2 = url.getPort() < 0 ? 80 : url.getPort();
                String file = url.getFile();
                StringBuilder append = new StringBuilder().append(split[0]).append(" ");
                if (file.isEmpty()) {
                    file = "/";
                }
                head = append.append(file).append(" ").append(split[2]).append(head.substring(indexOf).replaceAll("(?im)^(proxy-connection|proxy-authorization|connection):.*\\r\\n", TtmlNode.ANONYMOUS_REGION_ID)).toString().substring(0, r3.length() - 2) + "Connection: close\r\n\r\n";
            }
            String lowerCase = host.toLowerCase(Locale.ROOT);
            if (!wants(lowerCase)) {
                say(socket, "403 Forbidden");
                shut(socket);
                shut(null);
                return;
            }
            try {
                final Socket connect = connect(resolve(lowerCase), port2, 12000);
                OutputStream outputStream = connect.getOutputStream();
                if (equals) {
                    socket.getOutputStream().write("HTTP/1.1 200 OK\r\n\r\n".getBytes(C.ASCII_NAME));
                    socket.getOutputStream().flush();
                } else {
                    outputStream.write(head.getBytes("ISO-8859-1"));
                    outputStream.flush();
                }
                socket.setSoTimeout(0);
                connect.setSoTimeout(0);
                socket.setKeepAlive(true);
                connect.setKeepAlive(true);
                final CountDownLatch countDownLatch = new CountDownLatch(1);
                pool.execute(new Runnable() { // from class: app.parus.Relay.8
                    @Override // java.lang.Runnable
                    public void run() {
                        try {
                            Relay.pump(connect, socket);
                        } finally {
                            countDownLatch.countDown();
                        }
                    }
                });
                pump(socket, connect);
                countDownLatch.await();
                shut(socket);
                shut(connect);
            } catch (IOException e) {
                say(socket, "502 Bad Gateway");
                shut(socket);
                shut(null);
            }
        } catch (Throwable th) {
            shut(socket);
            shut(null);
            throw th;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void pump(Socket socket, Socket socket2) {
        try {
            InputStream inputStream = socket.getInputStream();
            OutputStream outputStream = socket2.getOutputStream();
            byte[] bArr = new byte[32768];
            while (true) {
                int read = inputStream.read(bArr);
                if (read < 0) {
                    socket2.shutdownOutput();
                    return;
                }
                outputStream.write(bArr, 0, read);
            }
        } catch (IOException e) {
            shut(socket);
            shut(socket2);
        }
    }

    private static String head(InputStream inputStream) throws IOException {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream(FilterEngine.OTHER);
        int i = 0;
        while (i < 4) {
            int read = inputStream.read();
            if (read < 0 || byteArrayOutputStream.size() > 65536) {
                return null;
            }
            byteArrayOutputStream.write(read);
            i = read == (i % 2 == 0 ? 13 : 10) ? i + 1 : read == 13 ? 1 : 0;
        }
        return byteArrayOutputStream.toString("ISO-8859-1");
    }

    private static void say(Socket socket, String str) throws IOException {
        socket.getOutputStream().write(("HTTP/1.1 " + str + "\r\nContent-Length: 0\r\nConnection: close\r\n\r\n").getBytes(C.ASCII_NAME));
        socket.getOutputStream().flush();
    }

    static void shut(Socket socket) {
        if (socket != null) {
            try {
                socket.close();
            } catch (IOException e) {
            }
        }
    }
}