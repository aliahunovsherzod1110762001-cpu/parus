package app.parus;

import app.parus.Relay;
import com.google.android.exoplayer2.text.ttml.TtmlNode;
import java.lang.reflect.Proxy;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.concurrent.Executor;
import org.chromium.support_lib_boundary.ProxyControllerBoundaryInterface;
import org.chromium.support_lib_boundary.WebViewProviderFactoryBoundaryInterface;

/* loaded from: /tmp/w/classes.dex */
class Route {
    private static Object ctl;
    private static boolean looked;
    private static boolean rev;
    private static final Set<String> seen = Collections.synchronizedSet(new HashSet());

    interface Done {
        void done(Relay.Check check);
    }

    Route() {
    }

    static boolean off() {
        return P.s("dns").equals("off");
    }

    private static boolean find() {
        if (looked) {
            return ctl != null;
        }
        looked = true;
        if (System.getProperty("http.proxyHost") != null && !TtmlNode.ANONYMOUS_REGION_ID.equals(System.getProperty("http.proxyHost"))) {
            return false;
        }
        try {
            WebViewProviderFactoryBoundaryInterface factory = Tab.factory();
            boolean z = false;
            for (String str : factory.getSupportedFeatures()) {
                if (str.startsWith("PROXY_OVERRIDE:")) {
                    z = true;
                }
                if (str.startsWith("PROXY_OVERRIDE_REVERSE_BYPASS")) {
                    rev = true;
                }
            }
            if (z) {
                ctl = Proxy.newProxyInstance(Route.class.getClassLoader(), new Class[]{ProxyControllerBoundaryInterface.class}, factory.getProxyController());
            }
        } catch (Throwable th) {
        }
        return ctl != null;
    }

    static void init() {
        if (!off()) {
            for (String str : P.s("relay").split("\\s+")) {
                if (str.length() > 2) {
                    Relay.sites.add(str);
                }
            }
        }
        Relay.all = P.s("dns").equals("all");
        if (Relay.all || (Relay.sites.size() > 0 && !off())) {
            apply(null);
        }
    }

    static void apply(final Runnable runnable) {
        Runnable runnable2 = new Runnable() { // from class: app.parus.Route.1
            @Override // java.lang.Runnable
            public void run() {
                if (runnable != null) {
                    runnable.run();
                }
            }
        };
        try {
            if (find() && (rev || Relay.all)) {
                Executor executor = new Executor() { // from class: app.parus.Route.2
                    @Override // java.util.concurrent.Executor
                    public void execute(Runnable runnable3) {
                        App.ui.post(runnable3);
                    }
                };
                ProxyControllerBoundaryInterface proxyControllerBoundaryInterface = (ProxyControllerBoundaryInterface) ctl;
                if (!off() && (Relay.all || !Relay.sites.isEmpty())) {
                    String[][] strArr = {new String[]{"*", "http://127.0.0.1:" + Relay.start()}};
                    if (Relay.all) {
                        proxyControllerBoundaryInterface.setProxyOverride(strArr, new String[]{"<local>", "*.local"}, runnable2, executor);
                        return;
                    }
                    ArrayList arrayList = new ArrayList();
                    synchronized (Relay.sites) {
                        for (String str : Relay.sites) {
                            arrayList.add(str);
                            arrayList.add("*." + str);
                        }
                    }
                    proxyControllerBoundaryInterface.setProxyOverride(strArr, (String[]) arrayList.toArray(new String[0]), runnable2, executor, true);
                    return;
                }
                proxyControllerBoundaryInterface.clearProxyOverride(runnable2, executor);
                return;
            }
            App.ui.post(runnable2);
        } catch (Throwable th) {
            App.ui.post(runnable2);
        }
    }

    static boolean can() {
        return !off() && find() && (rev || Relay.all);
    }

    static boolean on(String str) {
        return Relay.wants(str);
    }

    static void add(String str, Runnable runnable) {
        String site = FilterEngine.site(str);
        synchronized (Relay.sites) {
            Relay.sites.remove(site);
            Relay.sites.add(site);
            while (Relay.sites.size() > 150) {
                Relay.sites.remove(Relay.sites.iterator().next());
            }
        }
        save();
        apply(runnable);
    }

    static void clear() {
        Relay.sites.clear();
        seen.clear();
        save();
        Relay.all = P.s("dns").equals("all");
        apply(null);
    }

    private static void save() {
        StringBuilder sb = new StringBuilder();
        synchronized (Relay.sites) {
            Iterator<String> it = Relay.sites.iterator();
            while (it.hasNext()) {
                sb.append(it.next()).append('\n');
            }
        }
        P.set("relay", sb.toString());
    }

    /* JADX WARN: Type inference failed for: r0v3, types: [app.parus.Route$3] */
    static void check(String str, final Done done) {
        final String host = FilterEngine.host(str);
        final boolean z = !str.startsWith("http:");
        final int i = -1;
        try {
            i = new URL(str).getPort();
        } catch (Exception e) {
        }
        if (i <= 0) {
            i = z ? 443 : 80;
        }
        new Thread("check") { // from class: app.parus.Route.3
            @Override // java.lang.Thread, java.lang.Runnable
            public void run() {
                final Relay.Check check = Relay.check(host, i, z);
                App.ui.post(new Runnable() { // from class: app.parus.Route.3.1
                    @Override // java.lang.Runnable
                    public void run() {
                        done.done(check);
                    }
                });
            }
        }.start();
    }

    static void part(String str, final Runnable runnable) {
        final String host = FilterEngine.host(str);
        if (!can() || Relay.local(host) || on(host) || seen.size() > 300 || !seen.add(FilterEngine.site(host))) {
            return;
        }
        check(str, new Done() { // from class: app.parus.Route.4
            @Override // app.parus.Route.Done
            public void done(Relay.Check check) {
                if (check.helps()) {
                    Route.add(host, runnable);
                }
            }
        });
    }
}