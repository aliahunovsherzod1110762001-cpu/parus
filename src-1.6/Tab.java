package app.parus;

import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.net.http.SslError;
import android.os.*;
import android.view.*;
import android.webkit.*;
import java.io.*;
import java.lang.reflect.*;
import java.util.*;
import org.chromium.support_lib_boundary.*;
import org.json.*;

/** Вкладка: WebView, блокировка рекламы и список найденных на странице видео. */
class Tab {
    static class Media { String url, kind, page, poster = ""; int master; LinkedHashMap<String, String> hd; boolean dash() { String p = Fast.path(url).toLowerCase(Locale.ROOT); return master == 3 || p.endsWith(".mpd"); } double dur; int h; boolean audio; long t = System.currentTimeMillis(); boolean hls() { return !dash() && (master > 0 || url.toLowerCase(Locale.ROOT).contains("m3u8") || hlsKnown); } boolean hlsKnown; }
    private static long ids = System.currentTimeMillis();
    final MainActivity a; final long id = ids++; WebView web; String url = MainActivity.HOME, title = ""; Bitmap icon, thumb; int progress; boolean loading, popup; Tab parent; long used, touch; String error; volatile String top = ""; volatile int blocked; final Guard guard = new Guard(); private boolean keep; private int shown = -1; private long partSnack;
    private final String token = Long.toHexString(new java.security.SecureRandom().nextLong()); private volatile String uaNow = ""; boolean docStart; static String docErr = ""; private static volatile boolean framesOk; final Set<String> frames = Collections.synchronizedSet(new LinkedHashSet<String>()), asked = Collections.synchronizedSet(new LinkedHashSet<String>()); private volatile long probed; private String upgraded = ""; private volatile boolean typed; 
    final ArrayList<Media> media = new ArrayList<Media>(); private volatile FilterEngine.Cosmetic lastCos; String pendingPopup;

    Tab(MainActivity a) { this.a = a; }
    boolean home() { return url.equals(MainActivity.HOME); }
    String host() { return FilterEngine.host(url); }

    // ---------------------------------------------------------------- создание WebView
    WebView make() {
        if (web != null) return web; final Web w = new Web(a); w.pull = a.pull; web = w; used = System.currentTimeMillis(); w.setBackgroundColor(Ui.dark && !P.s("darkWeb").equals("0") ? Ui.bg : Color.WHITE);
        w.addJavascriptInterface(new Bridge(), "__parus"); docStart = docStart(w, core()); w.setWebViewClient(new Client()); w.setWebChromeClient(new Chrome()); settings();
        w.setDownloadListener(new DownloadListener() { public void onDownloadStart(String u, String ua, String disp, String mime, long len) { veil(false); a.askDownload(Tab.this, u, disp, mime, len); if (popup && home()) later(); } });
        w.setOnLongClickListener(new View.OnLongClickListener() { public boolean onLongClick(View v) { return a.longPress(Tab.this); } });
        w.setOnTouchListener(new View.OnTouchListener() { public boolean onTouch(View v, MotionEvent e) { if (e.getActionMasked() == MotionEvent.ACTION_UP) touch = System.currentTimeMillis(); if (e.getActionMasked() == MotionEvent.ACTION_DOWN) a.hideSuggest(); return false; } });
        w.setOnScrollChangeListener(new View.OnScrollChangeListener() { public void onScrollChange(View v, int x, int y, int ox, int oy) { a.scrolled(Tab.this, y, y - oy); } });
        w.setFindListener(new WebView.FindListener() { public void onFindResultReceived(int i, int n, boolean d) { a.found(n == 0 ? 0 : i + 1, n); } }); return w;
    }
    private String core() { return a.asset("core.js").replace("%T%", token); }

    /** Скрипт до начала разбора страницы, во всех фреймах: тот же механизм, что у androidx.webkit. */
    private static boolean docStart(WebView w, String js) {
        try {
            ClassLoader cl = (ClassLoader) WebView.class.getMethod("getWebViewClassLoader").invoke(null); InvocationHandler f = (InvocationHandler) Class.forName("org.chromium.support_lib_glue.SupportLibReflectionUtil", false, cl).getDeclaredMethod("createWebViewProviderFactory").invoke(null);
            WebViewProviderFactoryBoundaryInterface fac = (WebViewProviderFactoryBoundaryInterface) Proxy.newProxyInstance(Tab.class.getClassLoader(), new Class[]{WebViewProviderFactoryBoundaryInterface.class}, f);
            boolean has = false; for (String s : fac.getSupportedFeatures()) if (s.startsWith("DOCUMENT_START_SCRIPT")) has = true; if (!has) return false;
            WebViewProviderBoundaryInterface p = (WebViewProviderBoundaryInterface) Proxy.newProxyInstance(Tab.class.getClassLoader(), new Class[]{WebViewProviderBoundaryInterface.class}, fac.createWebView(w)); p.addDocumentStartJavaScript(js, new String[]{"*"}); return true;
        } catch (Throwable e) { docErr = String.valueOf(e); return false; }
    }

    void settings() {
        if (web == null) return; WebSettings s = web.getSettings(); String h = host(); s.setJavaScriptEnabled(P.siteB(h, "js", P.b("js"))); s.setDomStorageEnabled(true); s.setDatabaseEnabled(true); s.setSupportMultipleWindows(true); s.setJavaScriptCanOpenWindowsAutomatically(P.s("popups").equals("allow")); s.setUseWideViewPort(true); s.setLoadWithOverviewMode(true); s.setSupportZoom(true); s.setBuiltInZoomControls(true); s.setDisplayZoomControls(false);
        s.setTextZoom(P.i("textZoom")); s.setMediaPlaybackRequiresUserGesture(false); s.setMixedContentMode(P.b("mixed") ? WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE : WebSettings.MIXED_CONTENT_NEVER_ALLOW); s.setAllowFileAccess(false); s.setAllowContentAccess(false); s.setGeolocationEnabled(!P.s("permLoc").equals("block")); s.setSaveFormData(!App.incognito);
        s.setCacheMode(App.incognito ? WebSettings.LOAD_DEFAULT : new int[]{WebSettings.LOAD_DEFAULT, WebSettings.LOAD_CACHE_ELSE_NETWORK, WebSettings.LOAD_NO_CACHE}[Math.min(2, P.i("cacheMode"))]);
        String im = P.s("images"); s.setBlockNetworkImage(!P.siteB(h, "img", im.equals("on") || (im.equals("wifi") && a.wifi()))); Ref.callOn(WebSettings.class, s, "setSafeBrowsingEnabled", new Class[]{boolean.class}, P.b("safe"));
        int dk = P.i("darkWeb"); boolean d = dk == 2 || (dk == 1 && Ui.dark); Ref.callOn(WebSettings.class, s, "setForceDark", new Class[]{int.class}, d ? 2 : 0); if (Build.VERSION.SDK_INT >= 33) Ref.callOn(WebSettings.class, s, "setAlgorithmicDarkeningAllowed", new Class[]{boolean.class}, d);
        String ua = desktop() ? MainActivity.uaDesktop(a) : MainActivity.uaFor(a); if (!ua.equals(s.getUserAgentString())) s.setUserAgentString(ua); uaNow = ua;
        CookieManager c = CookieManager.getInstance(); String ck = P.s("cookies"); c.setAcceptCookie(!ck.equals("none")); c.setAcceptThirdPartyCookies(web, !ck.equals("none") && (P.third(h) || popup || google(h))); if (web != branded || !ua.equals(brandUa)) { branded = web; brandUa = ua; brand(s, desktop()); }
    }
    /** Сервисам Google для входа нужны cookie друг друга. */
    static boolean google(String h) { String x = FilterEngine.site(h); return x.startsWith("google.") || x.startsWith("youtube.") || x.startsWith("withgoogle.") || x.startsWith("gmail."); }
    private WebView branded; private String brandUa = ""; private static Map<String, Object> meta0;
    /** Честно называем себя в списке «брендов»: движок Chromium, браузер Парус. Заголовок X-Requested-With не отправляем. */
    @SuppressWarnings("unchecked") private static void brand(WebSettings s, boolean desk) {
        try {
            WebViewProviderFactoryBoundaryInterface fac = factory(); boolean has = false, rw = false; for (String f : fac.getSupportedFeatures()) { if (f.startsWith("USER_AGENT_METADATA")) has = true; if (f.startsWith("REQUESTED_WITH_HEADER_ALLOW_LIST")) rw = true; } if (!has && !rw) return;
            WebkitToCompatConverterBoundaryInterface cv = (WebkitToCompatConverterBoundaryInterface) Proxy.newProxyInstance(Tab.class.getClassLoader(), new Class[]{WebkitToCompatConverterBoundaryInterface.class}, fac.getWebkitToCompatConverter()); WebSettingsBoundaryInterface b = (WebSettingsBoundaryInterface) Proxy.newProxyInstance(Tab.class.getClassLoader(), new Class[]{WebSettingsBoundaryInterface.class}, cv.convertSettings(s));
            if (rw) try { b.setRequestedWithHeaderOriginAllowList(new HashSet<String>()); } catch (Throwable ignored) { } if (!has) return;
            if (meta0 == null) meta0 = new HashMap<String, Object>(b.getUserAgentMetadataMap()); Map<String, Object> m = new HashMap<String, Object>(meta0); if (desk) { m.put("MOBILE", false); m.put("PLATFORM", "Linux"); m.put("PLATFORM_VERSION", ""); m.put("MODEL", ""); }
            Object l = m.get("BRAND_VERSION_LIST"); if (!(l instanceof String[][])) return; String[][] v = (String[][]) l, n = new String[v.length][]; boolean ch = false; for (int i = 0; i < v.length; i++) { n[i] = v[i].clone(); if (n[i][0].contains("WebView")) { n[i][0] = "Parus"; ch = true; } } if (!ch) return; m.put("BRAND_VERSION_LIST", n); b.setUserAgentMetadataFromMap(m);
        } catch (Throwable ignored) { }
    }
    static WebViewProviderFactoryBoundaryInterface factory() throws Exception { return factory((ClassLoader) WebView.class.getMethod("getWebViewClassLoader").invoke(null)); }
    private static WebViewProviderFactoryBoundaryInterface factory(ClassLoader cl) throws Exception { return (WebViewProviderFactoryBoundaryInterface) Proxy.newProxyInstance(Tab.class.getClassLoader(), new Class[]{WebViewProviderFactoryBoundaryInterface.class}, (InvocationHandler) Class.forName("org.chromium.support_lib_glue.SupportLibReflectionUtil", false, cl).getDeclaredMethod("createWebViewProviderFactory").invoke(null)); }
    boolean desktop() { return P.siteB(host(), "desk", P.b("desktop")); }
    String ua() { return uaNow.isEmpty() ? MainActivity.uaFor(a) : uaNow; }

    /** Пока новый адрес не отрисовался, старую страницу закрываем чистым экраном. */
    boolean veil; private String veilOld; private int veilN;
    void veil(boolean on) { if (veil == on && !on) return; veil = on; final int n = ++veilN; if (on) { veilOld = web == null ? null : web.getUrl(); App.ui.postDelayed(new Runnable() { public void run() { if (veil && n == veilN) veil(false); } }, 15000); } else a.sync(this); }
    void load(String u) {
        guard.user(); calm(); veil = false; saved = null; error = null; typed = true; if (u.equals(MainActivity.HOME)) { if (web != null) { web.stopLoading(); pauseVideo(); web.onPause(); } url = u; title = ""; icon = null; media.clear(); blocked = 0; top = ""; loading = false; a.sync(this); return; }
        boolean fromHome = home(); u = fix(u); url = u; title = ""; fresh = fromHome && web != null; make(); web.onResume(); settings(); loading = true; progress = 5; top = u; veil(true); web.loadUrl(u); a.sync(this);
    }
    private boolean fresh, failing, retry; private int tries; private String failUrl = "", why = ""; private volatile String direct = "";
    /** Обрывы, после которых страница обычно открывается со второй попытки. */
    static final java.util.regex.Pattern BREAK = java.util.regex.Pattern.compile("ERR_(CONNECTION_(ABORTED|RESET|CLOSED|TIMED_OUT|REFUSED|FAILED)|TUNNEL_CONNECTION_FAILED|PROXY_CONNECTION_FAILED|TIMED_OUT|NETWORK_(CHANGED|IO_SUSPENDED)|EMPTY_RESPONSE|HTTP2_\\w+|QUIC_\\w+|SSL_PROTOCOL_ERROR|SOCKET_NOT_CONNECTED|INCOMPLETE_CHUNKED_ENCODING|CONTENT_LENGTH_MISMATCH|INTERNET_DISCONNECTED|NAME_NOT_RESOLVED|ADDRESS_UNREACHABLE)");
    void stopRetry() { calm(); }
    private void calm() { failing = retry = false; tries = 0; failUrl = direct = ""; }
    boolean broken() { return error != null && failing && BREAK.matcher(error).find(); }
    /** Последняя попытка: берём саму страницу другим сетевым стеком Android, остальное грузит WebView. */
    private WebResourceResponse direct(String u, Map<String, String> hd) {
        java.net.HttpURLConnection c = null; try {
            Net.Hdr h = new Net.Hdr(); h.ua = ua(); if (hd != null) for (Map.Entry<String, String> e : hd.entrySet()) { String k = e.getKey().toLowerCase(Locale.ROOT); if (k.equals("referer")) h.referer = e.getValue(); else if (!k.matches("user-agent|cookie|accept-encoding|range|if-.*|host|connection")) h.extra.put(e.getKey(), e.getValue()); }
            c = Net.open(u, h, null); String ct = c.getContentType(); if (c.getResponseCode() != 200 || ct == null || !ct.toLowerCase(Locale.ROOT).startsWith("text/html") || !c.getURL().toString().equals(u)) return null; String cs = "utf-8"; java.util.regex.Matcher m = java.util.regex.Pattern.compile("charset=\"?([-\\w]+)", 2).matcher(ct); if (m.find()) cs = m.group(1); Map<String, String> out = new LinkedHashMap<String, String>();
            for (Map.Entry<String, List<String>> e : c.getHeaderFields().entrySet()) { if (e.getKey() == null) continue; String k = e.getKey().toLowerCase(Locale.ROOT); if (k.equals("set-cookie")) { for (String s : e.getValue()) CookieManager.getInstance().setCookie(u, s); } else if (!k.matches("content-(length|encoding|type)|transfer-encoding|connection")) out.put(e.getKey(), android.text.TextUtils.join(", ", e.getValue())); }
            return new WebResourceResponse("text/html", cs, 200, "OK", out, new ByteArrayInputStream(Net.read(c.getInputStream(), 12 << 20)));
        } catch (Throwable e) { return null; } finally { if (c != null) c.disconnect(); }
    }
    private String fix(String u) { if (P.level(FilterEngine.host(u)).equals("off")) return u; if (P.b("cleanUrl")) u = MainActivity.strip(u); if (P.b("https") && u.startsWith("http://") && !http(FilterEngine.host(u)) && !FilterEngine.host(u).matches("localhost|[\\d.]+|.*\\.local")) { u = "https://" + u.substring(7); upgraded = u; } return u; }
    /** Сайты, у которых нет HTTPS. */
    private static boolean http(String h) { return (" " + P.s("httpOk") + " ").contains(" " + h + " "); }
    private static void noHttps(String h) { if (http(h)) return; String s = (h + " " + P.s("httpOk")).trim(); if (s.length() > 4000) s = s.substring(0, s.lastIndexOf(' ', 4000)); P.set("httpOk", s); }
    private void plainHttp(final String u) { upgraded = ""; calm(); error = null; noHttps(FilterEngine.host(u)); App.ui.post(new Runnable() { public void run() { if (web == null) return; top = url = "http" + u.substring(5); veil(true); web.loadUrl(url); } }); }
    private volatile int navN, startN; private volatile long pageAt;
    /** Сайт долго молчит: пробуем без HTTPS или через безопасный DNS. */
    private void slow(final String u, boolean get) {
        final int n = ++navN; if (!get || home()) return; final boolean up = !upgraded.isEmpty() && FilterEngine.host(u).equals(FilterEngine.host(upgraded));
        App.ui.postDelayed(new Runnable() { public void run() {
            if (n != navN || startN >= n || web == null || failing || home()) return; if (up && !upgraded.isEmpty()) { web.stopLoading(); plainHttp(u); return; }
            final String h = FilterEngine.host(u); if (!Route.can() || Route.on(h) || Relay.local(h)) return;
            Route.check(u, new Route.Done() { public void done(Relay.Check c) { if (!c.helps() || n != navN || startN >= n || web == null || failing) return; Route.add(h, new Runnable() { public void run() { if (n != navN || startN >= n || web == null) return; web.stopLoading(); veil(true); web.loadUrl(u); } }); } });
        } }, up ? 5000 : 7000);
    }
    private void retry(String u, boolean dir) { if (web == null) return; failing = false; retry = true; if (dir) direct = u; veil(true); web.loadUrl(u); }
    /** Cookie пройденной проверки «вы не робот». */
    private static String pass(String u) { String c = CookieManager.getInstance().getCookie(u), r = ""; if (c != null) for (String x : c.split(";")) if (x.trim().startsWith("cf_clearance") || x.trim().startsWith("__ddg")) r += x.trim(); return r; }
    /** Страница сама перезагружается по кругу: обычно так сайт отвечает на блокировку рекламы. Ослабляем защиту на нём, а если не помогло, останавливаем. */
    private void loop(String u) {
        final String h = FilterEngine.host(u), lv = P.level(h); int r = guard.page(u, System.currentTimeMillis(), touch, lv.equals("off"), keep); if (r == Guard.OK) return;
        if (r == Guard.STOP) { web.stopLoading(); veil(false); loading = false; a.snack("Сайт сам перезагружался по кругу, Парус его остановил", "Обновить", new Runnable() { public void run() { reload(); } }); return; }
        final boolean soft = lv.equals("max"); P.setLevel(h, soft ? "mid" : "off"); settings();
        a.snack(soft ? "Сайт перезагружался по кругу. Защита на нём теперь средняя" : "Сайт перезагружался из-за блокировки рекламы. Защита на нём выключена", "Вернуть", new Runnable() { public void run() { keep = true; P.setLevel(h, lv); reload(); } });
    }
    private int again; private long againAt;
    void reload() {
        long now = System.currentTimeMillis(); again = now - againAt < 25000 ? again + 1 : 0; againAt = now; guard.user();
        if (again == 2 && !home() && !P.level(host()).equals("off")) { final String h = host(); a.snack("Сайт плохо работает?", "Открыть без защиты", new Runnable() { public void run() { P.setLevel(h, "off"); reload(); } }); }
        calm(); error = null; if (home()) return; if (web == null) load(url); else { settings(); typed = true; if (web.getUrl() == null) web.loadUrl(url); else web.reload(); } a.sync(this);
    }
    boolean canBack() { return !home() && web != null && web.canGoBack(); }
    void snap() { if (web == null || home() || web.getWidth() == 0) return; try { int w = Ui.dp(170); float k = w / (float) web.getWidth(); Bitmap b = Bitmap.createBitmap(w, Ui.dp(200), Bitmap.Config.RGB_565); Canvas c = new Canvas(b); c.drawColor(Color.WHITE); c.scale(k, k); c.translate(-web.getScrollX(), -web.getScrollY()); web.draw(c); thumb = b; } catch (Throwable ignored) { } }
    private Bundle saved;
    /** Освобождает память, но помнит историю вкладки. */
    void sleep() { if (web == null) return; if (!home() && error == null) { Bundle b = new Bundle(); if (web.saveState(b) != null) saved = b; } destroy(); }
    boolean wake() { if (saved == null) return false; Bundle b = saved; saved = null; make(); if (web.restoreState(b) == null) { destroy(); return false; } top = url; typed = true; loading = true; veil(true); return true; }
    void destroy() { a.inl.page(this); if (web != null) { WebView w = web; web = null; if (w.getParent() != null) ((ViewGroup) w.getParent()).removeView(w); w.stopLoading(); w.destroy(); } }
    void pauseVideo() { if (web != null) web.evaluateJavascript("document.querySelectorAll('video,audio').forEach(function(v){v.pause()});if(document.fullscreenElement)document.exitFullscreen()", null); }

    // ---------------------------------------------------------------- видео
    static final java.util.regex.Pattern VID = java.util.regex.Pattern.compile("\\.(m3u8|mpd|mp4|m4v|webm|mkv|mov|flv|avi|3gp|ogv|mp3|m4a|ogg|aac|flac)$", 2);
    static boolean isVid(String u) { int q = u.indexOf('?'); int f = u.indexOf('#'); if (q < 0) q = u.length(); if (f > 0 && f < q) q = f; return VID.matcher(u.substring(0, q)).find(); }
    void addMedia(final Media m) {
        String h = FilterEngine.host(m.url); if (h.endsWith("googlevideo.com") || h.endsWith("youtube.com")) return; String p = m.url.toLowerCase(Locale.ROOT); int q = p.indexOf('?'); if (q > 0) p = p.substring(0, q); if (p.matches(".*\\.(ts|m4s|aac|vtt|srt)$") && !m.kind.equals("play")) return;
        FilterEngine e = AdBlock.eng; if (e != null && P.adsOn(FilterEngine.host(top)) && e.check(m.url, FilterEngine.host(top), FilterEngine.MEDIA | FilterEngine.XHR, P.max(FilterEngine.host(top))).block) return;
        synchronized (media) {
            for (Media x : media) if (x.url.equals(m.url)) { if (m.kind.equals("play")) { x.kind = "play"; x.t = m.t; } if (m.dur > 0) x.dur = m.dur; if (m.h > 0) x.h = m.h; if (m.kind.equals("net") && !isVid(m.url)) x.hlsKnown = true; if (m.master > 0) x.master = m.master; if (m.kind.equals("net") && !m.page.isEmpty()) { x.t = m.t; if (m.master > 0) x.page = m.page; } if (x.hd == null) x.hd = heads(x.url); a.mediaChanged(this); return; }
            if (media.size() > 60) media.remove(media.size() - 1); if (m.kind.equals("net") && !isVid(m.url)) m.hlsKnown = true; m.hd = heads(m.url); media.add(0, m);
        } a.mediaChanged(this);
    }
    // --- журнал запросов: нужен, чтобы плеер и загрузка повторяли заголовки сайта, и для отчёта о странице
    private final LinkedHashMap<String, Map<String, String>> reqs = new LinkedHashMap<String, Map<String, String>>(); final ArrayList<String> net = new ArrayList<String>(), console = new ArrayList<String>(); final HashSet<String> failed = new HashSet<String>();
    private LinkedHashMap<String, String> heads(String u) { LinkedHashMap<String, String> r = new LinkedHashMap<String, String>(); synchronized (reqs) { Map<String, String> h = reqs.get(u); if (h == null) return null; for (Map.Entry<String, String> e : h.entrySet()) { String k = e.getKey().toLowerCase(Locale.ROOT); if (!k.matches("range|accept-encoding|cookie|user-agent|referer|if-.*|content-.*|host|connection|upgrade-insecure-requests|x-requested-with")) r.put(e.getKey(), e.getValue()); } } return r; }
    String refOf(String u) { synchronized (reqs) { Map<String, String> h = reqs.get(u); return h == null ? null : h.get("Referer"); } }
    /** Запросы только текущей страницы (для отчёта «Код сайта»). */
    private final LinkedHashSet<String> here = new LinkedHashSet<String>(); ArrayList<String> pageRequests() { synchronized (reqs) { return new ArrayList<String>(here); } }
    ArrayList<String> netLog() { synchronized (reqs) { return new ArrayList<String>(net); } }
    ArrayList<String> requested() { synchronized (reqs) { return new ArrayList<String>(reqs.keySet()); } }
    private void note(String u, Map<String, String> h, int type, String rule) { synchronized (reqs) { if (rule == null) { if (here.size() < 600) here.add(u); reqs.remove(u); reqs.put(u, h == null ? new HashMap<String, String>() : h); if (reqs.size() > 400) { Iterator<String> i = reqs.keySet().iterator(); i.next(); i.remove(); } } net.add((rule == null ? "ok     " : "BLOCK  ") + (type & 0x3FFF) + (type >>> 14 != 0 ? "~" + (type >>> 14) : "") + "  " + u + (rule == null ? "" : "   <- " + rule)); if (net.size() > 1500) net.remove(0); } }

    /** Что играть своим плеером, когда страница запускает видео. */
    private Media pickFor(String u, String page) {
        synchronized (media) {
            if (!u.isEmpty()) { for (Media x : media) if (x.url.equals(u)) return x; return null; }
            Media best = null; int bs = -1; String ph = FilterEngine.host(page); for (Media x : media) { if (!x.hls() && !x.dash()) continue; int s = (page.equals(x.page) ? 4 : FilterEngine.host(x.page).equals(ph) ? 2 : 0) + (x.master == 1 || x.master == 3 ? 1 : 0); if (s > bs || s == bs && x.t > best.t) { bs = s; best = x; } } return best;
        }
    }
    /** Последняя попытка найти плейлист: проверяем начало ответов на недавние запросы страницы. */
    void probe(final String page) {
        new Thread("probe") { public void run() {
            ArrayList<String> l = requested(); Collections.reverse(l); int n = 0; for (String u : l) { String p = Fast.path(u).toLowerCase(Locale.ROOT); if (n >= 12 || web == null) return; if (p.matches(".*\\.(js|mjs|css|png|jpe?g|gif|webp|avif|svg|ico|woff2?|ttf|ts|m4s|aac|json|html?|php|mp4|webm)$") || p.equals(top) || (type(u, null) & FilterEngine.XHR) == 0) continue; n++;
                java.net.HttpURLConnection c = null; try { Net.Hdr h = new Net.Hdr(); h.ua = ua(); String rf = refOf(u); h.referer = rf == null ? page : rf; LinkedHashMap<String, String> x = heads(u); if (x != null) h.extra.putAll(x); h.extraHost = FilterEngine.host(u); c = Net.open(u, h, null); if (c.getResponseCode() != 200) continue; byte[] b = new byte[600]; InputStream in = c.getInputStream(); int k = 0, r; while (k < b.length && (r = in.read(b, k, b.length - k)) > 0) k += r; String s = new String(b, 0, k, "UTF-8"); boolean hl = s.trim().startsWith("#EXTM3U"), da = s.contains("<MPD"); if (hl || da) { Media m = new Media(); m.url = u; m.kind = "net"; m.page = page; m.hlsKnown = hl; m.master = da ? 3 : s.contains("#EXT-X-STREAM-INF") ? 1 : 2; addMedia(m); return; } } catch (Exception ignored) { } finally { if (c != null) c.disconnect(); } }
        } }.start();
    }
    void cmd(final String id, final String c, final Object v) { if (web == null) return; final String k = "window['__p" + token + "']"; web.evaluateJavascript(k + "&&" + k + "(" + JSONObject.quote(id) + "," + JSONObject.quote(c) + "," + (v instanceof String ? JSONObject.quote((String) v) : String.valueOf(v)) + ")", null); }

    ArrayList<Media> videos() { synchronized (media) { ArrayList<Media> l = new ArrayList<Media>(media); Collections.sort(l, new Comparator<Media>() { int r(Media m) { return m.kind.equals("play") ? 0 : m.hls() ? 1 : m.kind.equals("el") ? 2 : m.kind.equals("net") ? 3 : 4; } public int compare(Media x, Media y) { return r(x) - r(y); } }); return l; } }
    private volatile long blobPlay;
    /** Видео, которое сейчас играет на странице, если его можно открыть своим плеером. */
    Media current() { ArrayList<Media> l = videos(); Media best = null; for (Media m : l) if (m.kind.equals("play") && (best == null || m.t > best.t)) best = m; if (best != null && blobPlay < best.t + 1) return best; if (blobPlay > 0) for (Media m : l) if (m.hls()) return m; return best; }
    /** Новое окно показываем сразу, как узнали адрес, а не после ответа сервера. */
    private void early(String u) { if (!popup || !home() || web == null || pendingPopup != null || tabsHave()) return; veil(true); if (a.popupUrl(this, u)) { if (web != null) web.stopLoading(); veil(false); } }
    private boolean tabsHave() { return a.tabs.contains(this); }
    private void newPage() { synchronized (reqs) { while (net.size() > 300) net.remove(0); } synchronized (console) { console.clear(); } synchronized (media) { long n = System.currentTimeMillis(); for (int i = media.size() - 1; i >= 0; i--) if (n - media.get(i).t > 1500) media.remove(i); } blobPlay = 0; blocked = 0; failed.clear(); frames.clear(); asked.clear(); a.mediaChanged(this); a.inl.page(this); }

    class Bridge {
        private boolean ok(String t) { return token.equals(t); }
        @JavascriptInterface public String cfg(String t, String u) {
            if (!ok(t)) return "null"; if (HUMAN.matcher(u).find() || guard.plain(FilterEngine.host(top), pass(top))) return "{\"plain\":true}"; if (frames.size() < 60 && frames.add(u) && asked.contains(u)) framesOk = true; JSONObject o = new JSONObject();
            try {
                String th = FilterEngine.host(top); FilterEngine e = P.adsOn(th) ? AdBlock.get() : null;
                if (e != null && !e.pageAllowed(top)) { FilterEngine.Cosmetic c = e.cosmetic(u, P.b("adsHide"), P.b("adsJs")); lastCos = c; StringBuilder s = new StringBuilder(); for (String x : c.css) s.append(x).append("{display:none!important}\n"); if (c.generic) s.append(e.genericComplex(c.exc)); o.put("css", s.toString()).put("gen", c.generic).put("proc", new JSONArray(c.proc)).put("js", new JSONArray(c.js)).put("yt", P.b("yt")); }
                o.put("speech", true).put("act", touch > pageAt).put("gpc", P.b("gpc") && P.adsOn(th)).put("nortc", P.b("nortc")).put("noauto", P.b("vAutoplay")).put("zoom", P.b("forceZoom")).put("desktop", P.siteB(th, "desk", P.b("desktop"))).put("user", P.s("userCss").trim()).put("ujs", P.s("userJs").trim());
            } catch (Throwable x) { return "{}"; } return o.toString();
        }
        @JavascriptInterface public String gen(String t, String u, String names) {
            if (!ok(t)) return ""; try { FilterEngine e = AdBlock.eng; if (e == null) return ""; JSONArray n = new JSONArray(names); String[] s = new String[Math.min(n.length(), 20000)]; for (int i = 0; i < s.length; i++) s[i] = n.getString(i); FilterEngine.Cosmetic c = lastCos; return e.genericFor(s, c == null ? Collections.<String>emptySet() : c.exc); } catch (Exception x) { return ""; }
        }
        @JavascriptInterface public void req(String t, String u, boolean ping) { if (ok(t) && u.length() < 20000) synchronized (said) { said.put(bare(u), ping ? FilterEngine.PING : FilterEngine.XHR); } }
        @JavascriptInterface public String media(String t, String js) {
            if (!ok(t)) return ""; try {
                JSONObject o = new JSONObject(js); String u = o.optString("u"), k = o.optString("k"); Media m = null; if (u.isEmpty()) blobPlay = System.currentTimeMillis(); else { if (!u.startsWith("http")) return ""; m = new Media(); m.url = u; m.kind = k; m.page = o.optString("p"); m.dur = o.optDouble("d", 0); m.h = o.optInt("h"); m.audio = o.optBoolean("a"); m.poster = o.optString("i"); if (k.equals("net")) m.master = o.optInt("m"); addMedia(m); }
                if (!k.equals("play") || o.optString("id").isEmpty() || !(P.s("vPlayer").equals("auto") || o.optInt("f") == 1 && P.s("vPlayer").equals("full"))) return ""; final String id = o.optString("id"), pg = o.optString("p"); String th = FilterEngine.site(FilterEngine.host(pg)); if (th.startsWith("youtube")) return ""; if (o.optInt("f") == 0 && o.optBoolean("mu") && System.currentTimeMillis() - touch > 8000) return "";
                final long at = (long) (o.optDouble("c", 0) * 1000); final boolean live = o.optDouble("d", 0) <= 0; boolean fast = P.s("vEngine").equals("fast") && P.site(FilterEngine.host(pg), "eng") != 0; final Media c = o.optInt("m") == 9 || !fast ? null : pickFor(u, pg); if (c != null && !c.audio && !failed.contains(c.url)) { App.ui.post(new Runnable() { public void run() { a.inl.take(Tab.this, c, id, live ? 0 : at); } }); return "take"; }
                App.ui.post(new Runnable() { public void run() { a.inl.skin(Tab.this, id); } }); if (c == null && fast) probe(pg); return "skin";
            } catch (Exception ignored) { } return "";
        }
        @JavascriptInterface public void rect(String t, final String id, final float x, final float y, final float w, final float h, final String st) { if (ok(t)) App.ui.post(new Runnable() { public void run() { a.inl.rect(Tab.this, id, x, y, w, h, st); } }); }
        @JavascriptInterface public void gone(String t, final String id) { if (ok(t)) App.ui.post(new Runnable() { public void run() { a.inl.gone(Tab.this, id); } }); }
        /** Плейлист, который сайт собрал прямо в памяти страницы. */
        @JavascriptInterface public void list(String t, String text, String page, int ms) { if (!ok(t) || text.length() > 3 << 20 || !text.trim().startsWith("#EXTM3U")) return; try { File d = new File(a.getCacheDir(), "lists"); d.mkdirs(); File f = new File(d, Long.toHexString(FilterEngine.h64(text)) + ".m3u8"); if (!f.exists()) App.write(f, text); Media m = new Media(); m.url = "file://" + f.getPath(); m.kind = "net"; m.page = page; m.master = ms; addMedia(m); } catch (Exception ignored) { } }
        @JavascriptInterface public void speech(String t, final String act, final String lang, final boolean part, final String host) { if (ok(t)) App.ui.post(new Runnable() { public void run() { a.voice.page(Tab.this, act, lang, part, host); } }); }
        @JavascriptInterface public void pick(String t, final String sel) { if (ok(t) && sel != null && sel.length() < 600 && sel.indexOf('\n') < 0) App.ui.post(new Runnable() { public void run() { a.hideRule(Tab.this, sel); } }); }
        private ByteArrayOutputStream buf;
        @JavascriptInterface public synchronized void blob(String t, String chunk, final boolean last, final String mime, final String name) {
            if (!ok(t)) return; try { if (buf == null) buf = new ByteArrayOutputStream(); buf.write(android.util.Base64.decode(chunk, 0)); if (buf.size() > 300 << 20) { buf = null; return; } if (last) { final byte[] b = buf.toByteArray(); buf = null; App.ui.post(new Runnable() { public void run() { a.saveBytes(b, mime, name); } }); } } catch (Throwable e) { buf = null; }
        }
    }
    void grabBlob(String u, String name) { web.evaluateJavascript("(function(){fetch(" + JSONObject.quote(u) + ").then(function(r){return r.blob()}).then(function(b){var p=0,S=393216;(function n(){var f=new FileReader();f.onload=function(){var s=f.result;s=s.slice(s.indexOf(',')+1);p+=S;__parus.blob('" + token + "',s,p>=b.size,b.type," + JSONObject.quote(name) + ");if(p<b.size)n()};f.readAsDataURL(b.slice(p,p+S))})()})})()", null); }
    void picker() { if (web != null) web.evaluateJavascript(a.asset("picker.js").replace("%T%", token), null); }

    // ---------------------------------------------------------------- запросы
    /** Проверки «вы не робот»: их не трогаем совсем. */
    static final java.util.regex.Pattern HUMAN = java.util.regex.Pattern.compile("^https?://([^/]+\\.)?(challenges\\.cloudflare\\.com|hcaptcha\\.com|recaptcha\\.net|arkoselabs\\.com|funcaptcha\\.com|captcha-delivery\\.com|smartcaptcha\\.yandexcloud\\.net|smartcaptcha\\.cloud\\.yandex\\.ru|captcha-api\\.yandex\\.ru|check\\.ddos-guard\\.net)([/:?]|$)|^https?://(www\\.)?(google\\.com|gstatic\\.com)/recaptcha/|^https?://[^/]+/(cdn-cgi/challenge-platform|\\.well-known/ddos-guard)/|^https?://([^/]+\\.)?yandex\\.[a-z.]+/(showcaptcha|checkcaptcha)");
    private volatile boolean httpBad;
    WebResourceResponse intercept(WebResourceRequest r, boolean worker) {
        String u = r.getUrl().toString(); if (!u.startsWith("http")) return null;
        if (r.isForMainFrame()) { top = u; synchronized (reqs) { here.clear(); net.add("\n=== страница " + u); }  final String eu = u; final boolean eg = "GET".equals(r.getMethod()); pageAt = System.currentTimeMillis(); httpBad = false; App.ui.post(new Runnable() { public void run() { early(eu); newPage(); slow(eu, eg); } }); if (u.equals(direct) && "GET".equals(r.getMethod())) { direct = ""; return direct(u, r.getRequestHeaders()); } return null; }
        if (HUMAN.matcher(u).find()) return null;
        Map<String, String> hd = r.getRequestHeaders(); boolean get = "GET".equals(r.getMethod()); int type = exact(u, type(u, hd), get, worker); String th = FilterEngine.host(top); if (get) note(u, hd, type, null);
        if (isVid(u) && (type & (FilterEngine.MEDIA | FilterEngine.XHR)) != 0) { Media m = new Media(); m.url = u; m.kind = "net"; m.page = hd != null && hd.get("Referer") != null ? hd.get("Referer") : top; addMedia(m); }
        if ((type & FilterEngine.FONT) != 0 && P.b("noFonts")) return AdBlock.stub(u, 0);
        String x0 = Fast.path(u).toLowerCase(Locale.ROOT); if ((x0.endsWith(".ts") || x0.endsWith(".m4s")) && System.currentTimeMillis() - probed > 5000 && P.s("vEngine").equals("fast")) { probed = System.currentTimeMillis(); boolean known = false; for (Media q : videos()) if (q.hls() || q.dash()) known = true; if (!known) probe(hd != null && hd.get("Referer") != null ? hd.get("Referer") : top); }
        boolean fr = get && type == FilterEngine.FRAME; FilterEngine e = P.adsOn(th) ? AdBlock.get() : null; if (e == null) return fr ? frame(u, hd) : null;
        String ref = hd == null ? null : hd.get("Referer"), ph = ref != null && !FilterEngine.host(ref).isEmpty() ? FilterEngine.host(ref) : th;
        FilterEngine.Result x = e.check(u, ph, type, P.max(th)); if (!x.block || e.pageAllowed(top)) return fr ? frame(u, hd) : null; blocked++; note(u, hd, type, x.rule); AdBlock.hit(u, x.rule); a.countChanged(this); return AdBlock.stub(u, type, origin(hd));
    }
    /** Запасной путь во вложенные окна: если WebView не пускает туда скрипт на старте, вставляем его в саму страницу фрейма. */
    private WebResourceResponse frame(String u, Map<String, String> hd) {
        asked.add(u); if (framesOk || docStart) return null; java.net.HttpURLConnection c = null;
        try {
            Net.Hdr h = new Net.Hdr(); h.ua = ua(); if (hd != null) for (Map.Entry<String, String> e : hd.entrySet()) { String k = e.getKey().toLowerCase(Locale.ROOT); if (k.equals("referer")) h.referer = e.getValue(); else if (!k.matches("user-agent|cookie|accept-encoding|range|if-.*|host|connection")) h.extra.put(e.getKey(), e.getValue()); } c = Net.open(u, h, null); String ct = c.getContentType(); int code = c.getResponseCode(); if (code != 200 || ct == null || !ct.toLowerCase(Locale.ROOT).startsWith("text/html") || !c.getURL().toString().equals(u)) return null;
            String cs = "utf-8"; java.util.regex.Matcher m = java.util.regex.Pattern.compile("charset=\"?([-\\w]+)", 2).matcher(ct); if (m.find()) cs = m.group(1); Map<String, String> out = new LinkedHashMap<String, String>();
            for (Map.Entry<String, List<String>> e : c.getHeaderFields().entrySet()) { if (e.getKey() == null) continue; String k = e.getKey().toLowerCase(Locale.ROOT); if (k.equals("set-cookie")) { for (String s : e.getValue()) CookieManager.getInstance().setCookie(u, s); continue; } if (k.startsWith("content-security-policy") && e.getValue().toString().contains("script-src") && !e.getValue().toString().contains("'unsafe-inline'")) return null; if (!k.matches("content-(length|encoding|type)|transfer-encoding|connection")) out.put(e.getKey(), android.text.TextUtils.join(", ", e.getValue())); }
            byte[] b = Net.read(c.getInputStream(), 8 << 20); byte[] js = ("<script>" + core().replace("</script", "<\\/script") + "</script>").getBytes("UTF-8"); String head = new String(b, 0, Math.min(b.length, 4096), "ISO-8859-1"); java.util.regex.Matcher d = java.util.regex.Pattern.compile("^\\s*(<!doctype[^>]*>)?\\s*(<html[^>]*>)?\\s*(<head[^>]*>)?", 2).matcher(head); int at = d.find() ? d.end() : 0; ByteArrayOutputStream o = new ByteArrayOutputStream(b.length + js.length); o.write(b, 0, at); for (byte q : js) o.write(q < 0 ? '?' : q); o.write(b, at, b.length - at); return new WebResourceResponse("text/html", cs, 200, "OK", out, new ByteArrayInputStream(o.toByteArray()));
        } catch (Throwable e) { return null; } finally { if (c != null) c.disconnect(); }
    }
    /** Что страница сама сказала про запрос перед отправкой: XHR или маячок (ping). WebView этого не сообщает. */
    private final LinkedHashMap<String, Integer> said = new LinkedHashMap<String, Integer>() { @Override protected boolean removeEldestEntry(Map.Entry<String, Integer> e) { return size() > 400; } };
    private static String bare(String u) { int i = u.indexOf('#'); return i < 0 ? u : u.substring(0, i); }
    private int exact(String u, int t, boolean get, boolean worker) {
        int m = t & 0x3FFF; if ((m & FilterEngine.XHR) == 0 || t >>> 14 != 0) return t; Integer k; synchronized (said) { k = said.get(bare(u)); } if (k != null) return k;
        if (!get) return FilterEngine.guess(FilterEngine.XHR | FilterEngine.OTHER, FilterEngine.XHR);
        // скрипт страницы промолчал, значит это почти наверняка тег script
        return (m & FilterEngine.SCRIPT) != 0 && docStart && !worker ? FilterEngine.guess(m, FilterEngine.SCRIPT) : t;
    }
    private String origin(Map<String, String> h) { String o = null, r = null; if (h != null) for (Map.Entry<String, String> e : h.entrySet()) { if (e.getKey().equalsIgnoreCase("origin")) o = e.getValue(); if (e.getKey().equalsIgnoreCase("referer")) r = e.getValue(); } if (o != null && !o.isEmpty()) return o; if (r == null) r = top; int s = r.indexOf("://"); if (s < 0) return null; int x = r.indexOf('/', s + 3); return x < 0 ? r : r.substring(0, x); }
    static int type(String u, Map<String, String> h) {
        String d = null, ac = "", rg = null; if (h != null) for (Map.Entry<String, String> e : h.entrySet()) { String k = e.getKey().toLowerCase(Locale.ROOT); if (k.equals("sec-fetch-dest")) d = e.getValue(); if (k.equals("accept")) ac = e.getValue(); if (k.equals("range")) rg = e.getValue(); }
        if (d != null) { if (d.equals("script")) return FilterEngine.SCRIPT; if (d.equals("image")) return FilterEngine.IMAGE; if (d.equals("style")) return FilterEngine.CSS; if (d.equals("iframe") || d.equals("frame")) return FilterEngine.FRAME; if (d.equals("video") || d.equals("audio")) return FilterEngine.MEDIA; if (d.equals("font")) return FilterEngine.FONT; if (d.equals("empty")) return FilterEngine.guess(FilterEngine.XHR | FilterEngine.OTHER, FilterEngine.XHR); }
        if (ac.startsWith("image/")) return FilterEngine.IMAGE; if (ac.startsWith("text/css")) return FilterEngine.CSS; if (ac.startsWith("text/html")) return FilterEngine.FRAME;
        if (ac.contains("event-stream")) return FilterEngine.XHR;
        String p = u.toLowerCase(Locale.ROOT); int q = p.indexOf('?'); if (q > 0) p = p.substring(0, q); String e = Net.ext(p.substring(p.lastIndexOf('/') + 1));
        if (e.equals("js") || e.equals("mjs")) return FilterEngine.SCRIPT | FilterEngine.XHR; if (e.equals("css")) return FilterEngine.CSS; if (e.matches("woff2?|ttf|otf|eot")) return FilterEngine.FONT; if (e.matches("png|jpe?g|gif|webp|avif|svg|ico")) return FilterEngine.IMAGE; if (rg != null || VID.matcher(p).find()) return FilterEngine.MEDIA | FilterEngine.XHR; return FilterEngine.UNKNOWN;
    }

    private class Client extends WebViewClient {
        @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) { try { return intercept(r, false); } catch (Throwable e) { return null; } }
        /* API 24 */ public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
            if (v != web) return true; String u = r.getUrl().toString(); boolean g = r.hasGesture(); if (!r.isForMainFrame()) return !u.startsWith("http") && !u.startsWith("about:") && !u.startsWith("data:") && !u.startsWith("blob:") && a.external(Tab.this, u, g);
            Object rd = Ref.callOn(WebResourceRequest.class, r, "isRedirect", new Class[0]); boolean redir = Boolean.TRUE.equals(rd);
            if (popup && home()) return pendingPopup != null || a.popupUrl(Tab.this, u);
            if (!u.startsWith("http")) { if (u.startsWith("about:") || u.startsWith("data:") || u.startsWith("blob:") || u.startsWith("javascript:")) return false; return a.external(Tab.this, u, g || redir && typed); }
            String from = FilterEngine.host(url), to = FilterEngine.host(u); boolean cross = !from.isEmpty() && !FilterEngine.site(from).equals(FilterEngine.site(to)); String rm = P.redir(from);
            if (P.adsOn(from) && !rm.equals("off") && !typed) { FilterEngine e = AdBlock.eng; if (e != null) { FilterEngine.Result x = e.checkPage(u, from, cross && !g && !redir, P.max(from)); if (x.block) { AdBlock.hit(u, x.rule); a.blockedNav(Tab.this, u, "Рекламный переход заблокирован"); return true; } } if (rm.equals("strict") && cross && !g && !redir && System.currentTimeMillis() - touch > 1500) { a.blockedNav(Tab.this, u, "Сайт хотел открыть " + to); return true; } }
            if (isVid(u) && P.b("vDirect") && !redir) { Media m = new Media(); m.url = u; m.kind = "link"; m.page = url; a.videoSheet(Tab.this, m); return true; }
            if (!redir && r.getMethod().equals("GET")) { String up = upgraded, f = fix(u); if (!f.equals(u) && Guard.same(f, url)) { /* сайт сам просит этот адрес: исправленный уже открыт, и мы бы ходили по кругу */ upgraded = up; if (u.startsWith("http://") && f.startsWith("https://")) noHttps(FilterEngine.host(u)); return false; }
                if (!f.equals(u)) { HashMap<String, String> hh = new HashMap<String, String>(); if (url.startsWith("https")) hh.put("Referer", url.substring(0, url.indexOf('/', 8) < 0 ? url.length() : url.indexOf('/', 8) + 1)); top = f; v.loadUrl(f, hh); return true; } } return false;
        }
        @Override public void onPageStarted(WebView v, String u, Bitmap b) {
            if (v != web) return; if (popup && home()) { if (u.equals("about:blank")) return; if (pendingPopup == null && a.popupUrl(Tab.this, u)) { v.stopLoading(); return; } }
            if (pendingPopup != null && home()) return; if (u.startsWith("http")) v.evaluateJavascript(core(), null);
            startN = navN; boolean sh = !FilterEngine.host(u).equals(host()); url = u; if (u.startsWith("http")) top = u; icon = sh ? null : icon; if (failing && !u.equals(failUrl)) calm(); if (!failing && !retry) error = null; loading = !failing; if (sh) { keep = false; settings(); } a.inl.page(Tab.this); if (!failing && !retry && u.startsWith("http")) loop(u); a.sync(Tab.this);
        }
        @Override public void onPageCommitVisible(WebView v, String u) { if (v == web) { if (failing && error == null) return; veil(false); typed = false; if (!failing) { shown = navN; upgraded = ""; if (error != null && retry) error = null; calm(); } a.sync(Tab.this); } }
        @Override public void onPageFinished(WebView v, String u) { if (v != web || (popup && home())) return; if (veil && !home() && u.equals(veilOld) && !u.equals(url)) return; /* это отменённая старая страница */ if (failing && error == null) return; if (!httpBad) guard.passed(FilterEngine.host(u)); veil(false); loading = false; typed = false; if (!failing && error != null) { error = null; calm(); } if (fresh && !failing) { fresh = false; v.clearHistory(); } if (!home()) { url = u; String t = v.getTitle(); if (t != null) title = t; } a.sync(Tab.this); AdBlock.flush(); a.googleName(Tab.this); if (!failing) a.offerTranslate(Tab.this); v.evaluateJavascript(core(), null); }
        @Override public void doUpdateVisitedHistory(WebView v, String u, boolean re) { if (v != web || home() || u.startsWith("about:")) return; if (failing) return; if (error != null) { error = null; calm(); a.sync(Tab.this); } if (!u.equals(url)) { if (!loading && !Fast.path(u.split("#")[0]).equals(Fast.path(url.split("#")[0]))) newPage(); url = u; top = u; a.sync(Tab.this); } if (!re) Db.get().visit(u, null); }
        /** API 23. Сайт за проверкой «вы не робот»: открываем его без наших скриптов, иначе проверка не проходит. */
        @Override public void onReceivedHttpError(WebView v, WebResourceRequest r, WebResourceResponse p) {
            if (v != web || !r.isForMainFrame()) return; httpBad = true; final String h = FilterEngine.host(r.getUrl().toString()); int c = p.getStatusCode(); if (h.isEmpty() || c != 403 && c != 429 && c != 503) return;
            String hd = String.valueOf(p.getResponseHeaders()).toLowerCase(Locale.ROOT); if (!hd.contains("cf-mitigated") && !hd.contains("ddos-guard") && (c == 429 || !hd.contains("server=cloudflare"))) return;
            if (guard.check(h, pass(top)) && "GET".equals(r.getMethod())) App.ui.post(new Runnable() { public void run() { if (web != null && h.equals(host())) web.reload(); } });
        }
        @Override public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
            if (v != web) return; final String u = r.getUrl().toString(), ds = String.valueOf(e.getDescription()), h = FilterEngine.host(u); if (ds.endsWith("ERR_ABORTED")) return; boolean br = BREAK.matcher(ds).find();
            if (!r.isForMainFrame()) {
                if (!br || !u.startsWith("http") || !AdBlock.online(a)) return; final String pg = url; final long at = pageAt;
                Route.part(u, new Runnable() { public void run() {
                    if (web == null || !pg.equals(url) || home()) return; if (touch < at && System.currentTimeMillis() - at < 15000 && guard.part(host())) { web.reload(); return; }
                    if (partSnack == at) return; partSnack = at; a.snack("Часть сайта не загрузилась", "Обновить", new Runnable() { public void run() { if (pg.equals(url)) reload(); } });
                } }); return;
            }
            if (br && shown == navN && Guard.same(u, url)) { /* страница уже на экране, оборвался только её хвост: как и Chrome, оставляем что есть */ loading = false; a.sync(Tab.this); return; }
            if (!upgraded.isEmpty() && u.startsWith("https") && h.equals(FilterEngine.host(upgraded)) && AdBlock.online(a)) { plainHttp(u); return; }
            if ("GET".equals(r.getMethod()) && br && tries < 3 && AdBlock.online(a)) {
                final int n = ++tries; failing = true; failUrl = u; url = u; loading = true; error = n == 1 ? null : "Ищу другой путь к сайту…\n"; if (n == 1) veil(true); a.sync(Tab.this);
                final Runnable go = new Runnable() { public void run() { if (web != null && failing && u.equals(failUrl) && url.equals(u) && tries == n) retry(u, n == 3); } };
                if (n != 2 || !Route.can() || Relay.local(h) || Route.on(h)) App.ui.postDelayed(go, n == 1 ? 350 : 1500); else Route.check(u, new Route.Done() { public void done(Relay.Check c) { why = c.text(); if (c.dead()) App.ui.postDelayed(go, 800); else Route.add(h, go); } }); return;
            }
            failing = true; failUrl = u; retry = false;
            int c = e.getErrorCode(); String m; switch (c) { case ERROR_HOST_LOOKUP: m = AdBlock.online(a) ? "Сайт не найден. Проверьте адрес." : "Нет подключения к интернету."; break; case ERROR_CONNECT: m = "Сайт не отвечает."; break; case ERROR_TIMEOUT: m = "Сайт слишком долго отвечает."; break; case ERROR_REDIRECT_LOOP: m = "Сайт бесконечно переадресует. Попробуйте удалить его cookie."; break; case -16: m = "Этот сайт отмечен как опасный."; break; default: m = "Страница не открылась."; } if (BREAK.matcher(ds).find() && c != ERROR_HOST_LOOKUP && c != ERROR_TIMEOUT) m = "Сайт или сеть обрывает соединение."; error = m + "\n" + e.getDescription() + (why.isEmpty() ? "" : "\n\n" + why); why = ""; veil(false); loading = false; url = u; a.sync(Tab.this);
        }
        @Override public void onReceivedSslError(WebView v, final SslErrorHandler h, final SslError e) {
            String u = e.getUrl(); if (v != web || !FilterEngine.host(u).equals(FilterEngine.host(top))) { h.cancel(); return; } if (upgraded.length() > 0 && FilterEngine.host(u).equals(FilterEngine.host(upgraded))) { h.cancel(); plainHttp(upgraded); return; }
            final String x = FilterEngine.host(u), t = top; if (!Route.can() || Route.on(x) || Relay.local(x)) { a.ssl(Tab.this, h, e); return; }
            Route.check(u, new Route.Done() { public void done(Relay.Check c) { if (!c.helps()) { a.ssl(Tab.this, h, e); return; } h.cancel(); Route.add(x, new Runnable() { public void run() { if (web != null && t.equals(top)) { veil(true); web.loadUrl(t); } } }); } });
        }
        @Override public void onReceivedHttpAuthRequest(WebView v, HttpAuthHandler h, String host, String realm) { if (v == web) a.auth(h, host); else h.cancel(); }
        @Override public void onFormResubmission(WebView v, final Message no, final Message re) { a.yesNo("Страница просит отправить форму ещё раз. Если это был заказ или платёж, он может повториться.", new Runnable() { public void run() { re.sendToTarget(); } }, new Runnable() { public void run() { no.sendToTarget(); } }); }
        /** API 26: движок упал или выгружен системой. */
        public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail d) { if (v == web) { destroy(); error = "Страница выгружена: телефону не хватило памяти или она сломалась."; loading = false; a.sync(Tab.this); } return true; }
    }

    private class Chrome extends WebChromeClient {
        @Override public void onProgressChanged(WebView v, int p) { if (v == web) { progress = p; if (p >= 100) loading = false; a.progress(Tab.this); } }
        @Override public void onReceivedTitle(WebView v, String t) { if (v != web || home()) return; title = t; if (url.startsWith("http")) Db.get().title(url, t); a.sync(Tab.this); }
        @Override public void onReceivedIcon(WebView v, Bitmap b) { if (v != web || home()) return; icon = b; a.saveIcon(host(), b); a.sync(Tab.this); }
        @Override public void onShowCustomView(View v, CustomViewCallback c) { if (a.inl.site(Tab.this, v, c)) return; a.full(v, c); if (P.s("vPlayer").equals("button") || FilterEngine.site(host()).startsWith("youtube")) return; cmd("*", "adopt", 0); final View was = v; App.ui.postDelayed(new Runnable() { public void run() { if (a.fullV != was || a.inl.on()) return; Media m = null; for (Media x : videos()) if ((x.hls() || x.dash() || x.kind.equals("play")) && !x.audio && !failed.contains(x.url)) { m = x; break; } if (m != null) { a.unfull(); pauseVideo(); a.inl.open(Tab.this, m); } } }, 900); }
        @Override public void onHideCustomView() { a.unfull(); }
        @Override public Bitmap getDefaultVideoPoster() { return Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888); }
        @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> c, FileChooserParams p) { return a.chooseFile(c, p); }
        @Override public void onPermissionRequest(PermissionRequest r) { a.webPerm(r); }
        @Override public void onGeolocationPermissionsShowPrompt(String o, GeolocationPermissions.Callback c) { a.geo(o, c); }
        @Override public boolean onCreateWindow(WebView v, boolean dlg, boolean gest, Message msg) {
            String pm = P.popups(host()); if (!gest && !pm.equals("allow") && P.adsOn(host())) { a.snack("Всплывающее окно заблокировано", null, null); return false; }
            final Tab t = new Tab(a); t.popup = true; t.parent = Tab.this; WebView.HitTestResult hr = v.getHitTestResult(); if (hr != null && (hr.getType() == WebView.HitTestResult.SRC_ANCHOR_TYPE)) t.anchor = hr.getExtra(); t.make(); ((WebView.WebViewTransport) msg.obj).setWebView(t.web); msg.sendToTarget(); a.hold(t); return true;
        }
        @Override public void onCloseWindow(WebView v) { if (v == web) later(); }
        @Override public boolean onConsoleMessage(ConsoleMessage m) { synchronized (console) { console.add(m.messageLevel() + "  " + m.message() + "  (" + m.sourceId() + ":" + m.lineNumber() + ")"); if (console.size() > 300) console.remove(0); } return true; }
    }
    String anchor;
    private void later() { App.ui.post(new Runnable() { public void run() { a.close(Tab.this); } }); }
}
