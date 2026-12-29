package app.parus;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.webkit.WebResourceResponse;
import app.parus.Net;
import com.google.android.exoplayer2.C;
import com.google.android.exoplayer2.text.ttml.TtmlNode;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/* loaded from: /tmp/w/classes.dex */
public class AdBlock {
    static volatile FilterEngine eng;
    static volatile boolean updating;
    static final String[][] LISTS = {new String[]{"easylist", "EasyList", "Основной список рекламы", "https://easylist.to/easylist/easylist.txt"}, new String[]{"russian", "AdGuard Русский", "Реклама на русскоязычных сайтах", "https://filters.adtidy.org/extension/ublock/filters/1.txt"}, new String[]{"mobile", "AdGuard Mobile", "Мобильная реклама", "https://filters.adtidy.org/extension/ublock/filters/11.txt"}, new String[]{"ublock", "uBlock filters", "Сложная реклама, обход антиблокировщиков", "https://raw.githubusercontent.com/uBlockOrigin/uAssets/master/filters/filters.txt"}, new String[]{"easyprivacy", "EasyPrivacy", "Слежка и счётчики", "https://easylist.to/easylist/easyprivacy.txt"}, new String[]{"privacy", "uBlock Privacy", "Дополнительная защита от слежки", "https://raw.githubusercontent.com/uBlockOrigin/uAssets/master/filters/privacy.txt"}, new String[]{"badware", "uBlock Badware", "Мошеннические и опасные сайты", "https://raw.githubusercontent.com/uBlockOrigin/uAssets/master/filters/badware.txt"}, new String[]{"cookies", "AdGuard Cookie", "Окна «Мы используем cookie»", "https://filters.adtidy.org/extension/ublock/filters/18.txt"}, new String[]{"social", "AdGuard Social", "Кнопки соцсетей и виджеты", "https://filters.adtidy.org/extension/ublock/filters/4.txt"}};
    static volatile CountDownLatch ready = new CountDownLatch(1);
    static final AtomicInteger session = new AtomicInteger();
    static final LinkedList<String> log = new LinkedList<>();
    static final byte[] GIF = {71, 73, 70, 56, 57, 97, 1, 0, 1, 0, Byte.MIN_VALUE, 0, 0, 0, 0, 0, 0, 0, 0, 33, -7, 4, 1, 0, 0, 0, 0, 44, 0, 0, 0, 0, 1, 0, 1, 0, 0, 2, 2, 68, 1, 0, 59};

    interface Done {
        void done(int i, int i2);
    }

    static File dir(Context context) {
        File file = new File(context.getFilesDir(), "filters");
        file.mkdirs();
        return file;
    }

    static void start(final Context context) {
        reload(context, new Runnable() { // from class: app.parus.AdBlock.1
            @Override // java.lang.Runnable
            public void run() {
                int i = P.i("listUpdate");
                if (App.incognito || !P.b("ads") || i <= 0 || System.currentTimeMillis() - P.l("listTime") <= i * 86400000 || !AdBlock.online(context)) {
                    return;
                }
                AdBlock.update(context, null);
            }
        });
    }

    static boolean online(Context context) {
        try {
            NetworkInfo activeNetworkInfo = ((ConnectivityManager) context.getSystemService("connectivity")).getActiveNetworkInfo();
            if (activeNetworkInfo != null) {
                if (activeNetworkInfo.isConnected()) {
                    return true;
                }
            }
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    /* JADX WARN: Type inference failed for: r0v0, types: [app.parus.AdBlock$2] */
    static void reload(final Context context, final Runnable runnable) {
        new Thread("filters") { // from class: app.parus.AdBlock.2
            @Override // java.lang.Thread, java.lang.Runnable
            public void run() {
                final FilterEngine filterEngine = new FilterEngine();
                Thread thread = new Thread("filters-css") { // from class: app.parus.AdBlock.2.1
                    @Override // java.lang.Thread, java.lang.Runnable
                    public void run() {
                        Iterator it = AdBlock.open(context, new ArrayList()).iterator();
                        while (it.hasNext()) {
                            BufferedReader bufferedReader = (BufferedReader) it.next();
                            try {
                                filterEngine.loadCosmetic(bufferedReader);
                                bufferedReader.close();
                            } catch (Throwable th) {
                            }
                        }
                    }
                };
                if (P.anyOn()) {
                    thread.start();
                    ArrayList arrayList = new ArrayList();
                    Iterator it = AdBlock.open(context, arrayList).iterator();
                    int i = 0;
                    while (it.hasNext()) {
                        BufferedReader bufferedReader = (BufferedReader) it.next();
                        int i2 = i + 1;
                        try {
                            String str = (String) arrayList.get(i);
                            filterEngine.loadNetwork(bufferedReader, str.equals("easyprivacy") || str.equals("privacy") || str.equals("social"));
                            bufferedReader.close();
                        } catch (Throwable th) {
                        }
                        i = i2;
                    }
                }
                filterEngine.finishNetwork();
                try {
                    thread.join();
                } catch (InterruptedException e) {
                }
                AdBlock.eng = filterEngine;
                AdBlock.ready.countDown();
                if (runnable != null) {
                    runnable.run();
                }
            }
        }.start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static ArrayList<BufferedReader> open(Context context, ArrayList<String> arrayList) {
        ArrayList<BufferedReader> arrayList2 = new ArrayList<>();
        for (String[] strArr : LISTS) {
            if (P.b("l_" + strArr[0])) {
                try {
                    File file = new File(dir(context), strArr[0] + ".txt");
                    arrayList2.add(new BufferedReader(new InputStreamReader(file.exists() ? new FileInputStream(file) : context.getAssets().open("filters/" + strArr[0] + ".txt"), C.UTF8_NAME), C.DEFAULT_BUFFER_SEGMENT_SIZE));
                    arrayList.add(strArr[0]);
                } catch (Exception e) {
                }
            }
        }
        Iterator<String> it = custom().iterator();
        while (it.hasNext()) {
            File file2 = new File(dir(context), "c" + Long.toHexString(FilterEngine.h64(it.next())) + ".txt");
            if (file2.exists()) {
                try {
                    arrayList2.add(new BufferedReader(new InputStreamReader(new FileInputStream(file2), C.UTF8_NAME)));
                    arrayList.add("custom");
                } catch (Exception e2) {
                }
            }
        }
        arrayList2.add(new BufferedReader(new StringReader(userRules(context))));
        arrayList.add("user");
        return arrayList2;
    }

    static ArrayList<String> custom() {
        ArrayList<String> arrayList = new ArrayList<>();
        for (String str : P.s("customLists").split("\\s+")) {
            if (str.startsWith("http")) {
                arrayList.add(str);
            }
        }
        return arrayList;
    }

    static String userRules(Context context) {
        return App.read(new File(dir(context), "user.rules"));
    }

    static void setUserRules(Context context, String str) {
        try {
            App.write(new File(dir(context), "user.rules"), str);
        } catch (IOException e) {
        }
    }

    static FilterEngine get() {
        if (eng == null) {
            try {
                ready.await(5L, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
            }
        }
        return eng;
    }

    /* renamed from: app.parus.AdBlock$3, reason: invalid class name */
    class AnonymousClass3 extends Thread {
        final /* synthetic */ Context val$c;
        final /* synthetic */ Done val$cb;

        /* JADX WARN: 'super' call moved to the top of the method (can break code semantics) */
        AnonymousClass3(String str, Context context, Done done) {
            super(str);
            this.val$c = context;
            this.val$cb = done;
        }

        @Override // java.lang.Thread, java.lang.Runnable
        public void run() {
            final int i;
            Net.Hdr hdr = new Net.Hdr();
            hdr.ua = "Parus/" + App.ver();
            hdr.cookie = "x";
            hdr.cookieHost = "-";
            int i2 = 0;
            final int i3 = 0;
            for (String[] strArr : AdBlock.LISTS) {
                if (P.b("l_" + strArr[0])) {
                    if (AdBlock.fetch(this.val$c, strArr[3], new File(AdBlock.dir(this.val$c), strArr[0] + ".txt"), hdr, 60000)) {
                        i3++;
                    } else {
                        i2++;
                    }
                }
            }
            Iterator<String> it = AdBlock.custom().iterator();
            while (true) {
                i = i2;
                if (!it.hasNext()) {
                    break;
                }
                String next = it.next();
                if (AdBlock.fetch(this.val$c, next, new File(AdBlock.dir(this.val$c), "c" + Long.toHexString(FilterEngine.h64(next)) + ".txt"), hdr, 20)) {
                    i3++;
                    i2 = i;
                } else {
                    i2 = i + 1;
                }
            }
            if (i3 > 0) {
                P.setL("listTime", System.currentTimeMillis());
            }
            AdBlock.reload(this.val$c, new Runnable() { // from class: app.parus.AdBlock.3.1
                @Override // java.lang.Runnable
                public void run() {
                    AdBlock.updating = false;
                    if (AnonymousClass3.this.val$cb != null) {
                        App.ui.post(new Runnable() { // from class: app.parus.AdBlock.3.1.1
                            @Override // java.lang.Runnable
                            public void run() {
                                AnonymousClass3.this.val$cb.done(i3, i);
                            }
                        });
                    }
                }
            });
        }
    }

    static void update(Context context, Done done) {
        if (!updating) {
            updating = true;
            new AnonymousClass3("filters-upd", context, done).start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static boolean fetch(Context context, String str, File file, Net.Hdr hdr, int i) {
        try {
            String include = include(str, hdr, 0);
            if (include.length() < i) {
                return false;
            }
            if ((!include.contains("||") && !include.contains("##") && !include.contains("0.0.0.0")) || include.trim().startsWith("<")) {
                return false;
            }
            App.write(file, include);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static String include(String str, Net.Hdr hdr, int i) throws IOException {
        String text = Net.text(str, hdr, 25165824);
        if (i <= 1 && text.contains("!#include")) {
            StringBuilder sb = new StringBuilder();
            String[] split = text.split("\n");
            for (String str2 : split) {
                if (str2.startsWith("!#include ")) {
                    String trim = str2.substring(10).trim();
                    if (!trim.contains("..") && !trim.contains("://")) {
                        sb.append(include(str.substring(0, str.lastIndexOf(47) + 1) + trim, hdr, i + 1));
                    }
                } else {
                    sb.append(str2);
                }
                sb.append('\n');
            }
            return sb.toString();
        }
        return text;
    }

    static void hit(String str, String str2) {
        session.incrementAndGet();
        synchronized (log) {
            log.addFirst(FilterEngine.host(str) + "\n" + str2);
            if (log.size() > 300) {
                log.removeLast();
            }
        }
    }

    static void flush() {
        int andSet = session.getAndSet(0);
        if (andSet <= 0 || App.incognito) {
            return;
        }
        P.setL("blocked", P.l("blocked") + andSet);
    }

    static long total() {
        return (App.incognito ? 0 : session.get()) + P.l("blocked");
    }

    static WebResourceResponse stub(String str, int i) {
        return stub(str, i, null);
    }

    static WebResourceResponse stub(String str, int i, String str2) {
        byte[] bArr;
        String str3;
        String str4 = "text/plain";
        String lowerCase = str.toLowerCase(Locale.ROOT);
        int indexOf = lowerCase.indexOf(63);
        if (indexOf > 0) {
            lowerCase = lowerCase.substring(0, indexOf);
        }
        if ((i & 2) != 0 || lowerCase.matches(".*\\.(gif|png|jpe?g|webp|svg|avif)$")) {
            str4 = "image/gif";
            bArr = GIF;
            str3 = TtmlNode.ANONYMOUS_REGION_ID;
        } else if ((i & 16) != 0) {
            str4 = "text/html";
            bArr = null;
            str3 = "<!doctype html><title></title>";
        } else if ((i & 4) != 0) {
            str4 = "text/css";
            bArr = null;
            str3 = TtmlNode.ANONYMOUS_REGION_ID;
        } else {
            if ((i & 1) != 0) {
                str4 = "application/javascript";
                if (lowerCase.contains("adsbygoogle")) {
                    bArr = null;
                    str3 = "window.adsbygoogle={loaded:true,push:function(){}};";
                } else if (lowerCase.contains("/gpt.js")) {
                    bArr = null;
                    str3 = "(function(){var n=function(){},t=function(){return p},p=new Proxy(n,{get:function(a,k){return k==='then'?undefined:k===Symbol.toPrimitive?function(){return''}:t},apply:t});window.googletag=window.googletag||{};var q=googletag.cmd||[];googletag.pubads=t;googletag.companionAds=t;googletag.defineSlot=t;googletag.defineOutOfPageSlot=t;googletag.sizeMapping=t;googletag.enableServices=n;googletag.display=n;googletag.destroySlots=n;googletag.apiReady=true;googletag.cmd={push:function(f){try{f()}catch(e){}}};for(var i=0;i<q.length;i++)googletag.cmd.push(q[i])})();";
                } else if (lowerCase.contains("google-analytics") || lowerCase.contains("googletagmanager")) {
                    bArr = null;
                    str3 = "window.ga=window.ga||function(){var a=arguments,c=a[a.length-1];if(c&&typeof c.hitCallback==='function')setTimeout(c.hitCallback,1);if(typeof a[0]==='function')a[0]({get:function(){return''},send:function(){},set:function(){}})};ga.loaded=true;ga.create=ga.getByName=function(){return{get:function(){},set:function(){},send:function(){}}};ga.getAll=function(){return[]};window.dataLayer=window.dataLayer||[];";
                } else if (lowerCase.contains("mc.yandex") || lowerCase.contains("/metrika/")) {
                    bArr = null;
                    str3 = "(function(){function Y(){}['hit','reachGoal','params','notBounce','extLink','file','userParams','setUserID','addFileExtension','destruct','trackLinks','clickmap','accurateTrackBounce'].forEach(function(k){Y.prototype[k]=function(){var c=arguments[arguments.length-1];if(typeof c==='function')setTimeout(c,1)}});Y.prototype.getClientID=function(){return''};window.Ya=window.Ya||{};Ya.Metrika=Ya.Metrika||Y;Ya.Metrika2=Ya.Metrika2||Y})();";
                }
            }
            bArr = null;
            str3 = TtmlNode.ANONYMOUS_REGION_ID;
        }
        HashMap hashMap = new HashMap();
        hashMap.put("Access-Control-Allow-Origin", str2 == null ? "*" : str2);
        if (str2 != null) {
            hashMap.put("Access-Control-Allow-Credentials", "true");
            hashMap.put("Vary", "Origin");
        }
        hashMap.put("Cache-Control", "no-store");
        try {
            if (bArr == null) {
                bArr = str3.getBytes(C.UTF8_NAME);
            }
            return new WebResourceResponse(str4, "utf-8", 200, "OK", hashMap, new ByteArrayInputStream(bArr));
        } catch (UnsupportedEncodingException e) {
            return null;
        }
    }
}