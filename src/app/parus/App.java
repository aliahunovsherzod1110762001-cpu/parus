package app.parus;

import android.app.Application;
import android.content.Context;
import android.os.*;
import android.webkit.CookieManager;
import android.webkit.WebView;
import java.io.*;

public class App extends Application {
    static App me; static boolean incognito; static Handler ui;
    static final String UPD = "app.parus.CHANGED";

    @Override public void onCreate() {
        super.onCreate(); me = this; ui = new Handler(Looper.getMainLooper());
        incognito = procName().endsWith(":incognito");
        P.sp = getSharedPreferences("settings", MODE_PRIVATE);
        final Thread.UncaughtExceptionHandler old = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() { public void uncaughtException(Thread t, Throwable e) {
            try { StringWriter w = new StringWriter(); e.printStackTrace(new PrintWriter(w)); write(new File(getFilesDir(), "crash.txt"), "Парус " + ver() + ", Android " + Build.VERSION.RELEASE + " (" + Build.VERSION.SDK_INT + "), " + Build.MANUFACTURER + " " + Build.MODEL + "\n" + w); } catch (Throwable ignored) { }
            if (old != null) old.uncaughtException(t, e);
        } });
        if (incognito) {
            wipeIncognito(this);
            Ref.call(WebView.class, "setDataDirectorySuffix", new Class[]{String.class}, "incognito");
        } else {
            Dm.init(this);
        }
        Net.cookies = new Net.Cookies() { public String get(String u) { try { return CookieManager.getInstance().getCookie(u); } catch (Throwable e) { return null; } } };
        AdBlock.start(this);
    }
    static String ver() { try { return me.getPackageManager().getPackageInfo(me.getPackageName(), 0).versionName; } catch (Exception e) { return "?"; } }
    static void wipeIncognito(Context c) {
        File d = c.getFilesDir().getParentFile(); File[] l = d.listFiles(); if (l != null) for (File f : l) if (f.getName().contains("webview_incognito")) Loader.wipe(f);
        l = c.getCacheDir().listFiles(); if (l != null) for (File f : l) if (f.getName().endsWith("incognito")) Loader.wipe(f);
    }
    static String procName() { try { BufferedReader r = new BufferedReader(new FileReader("/proc/self/cmdline")); String s = r.readLine(); r.close(); return s == null ? "" : s.replace("\0", "").trim(); } catch (Exception e) { return ""; } }
    static void write(File f, String s) throws IOException { File t = new File(f.getPath() + ".tmp"); OutputStream o = new FileOutputStream(t); try { o.write(s.getBytes("UTF-8")); } finally { o.close(); } if (!t.renameTo(f)) { f.delete(); t.renameTo(f); } }
    static String read(File f) { try { return new String(Net.read(new FileInputStream(f), 64 << 20), "UTF-8"); } catch (Exception e) { return ""; } }
}
