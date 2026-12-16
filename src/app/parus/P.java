package app.parus;

import android.content.SharedPreferences;
import java.util.*;
import org.json.JSONObject;

/** Настройки и значения по умолчанию. */
public class P {
    static SharedPreferences sp;
    static final HashMap<String, Object> D = new HashMap<String, Object>();
    static void d(Object... a) { for (int i = 0; i < a.length; i += 2) D.put((String) a[i], a[i + 1]); }
    static {
        d("engine", "google", "engineUrl", "", "start", "restore", "homeUrl", "", "suggest", true, "maxTabs", "6", "newTabFront", true, "extApps", "ask", "volScroll", false);
        d("theme", "0", "accent", "blue", "amoled", false, "wall", "none", "tintBar", false, "look", "classic", "bar", "top", "barHide", false, "textZoom", "100", "darkWeb", "0", "forceZoom", true, "fullscreen", false, "homeStats", true, "splash", true, "gname", "", "keepOn", false);
        d("ads", true, "adsHide", true, "adsJs", true, "popups", "smart", "redir", "smart", "listUpdate", "3", "customLists", "", "yt", true,
                "l_easylist", true, "l_russian", true, "l_mobile", true, "l_ublock", true, "l_easyprivacy", true, "l_privacy", true, "l_badware", true, "l_cookies", true, "l_social", false);
        d("vPlayer", "auto", "vButton", true, "vDirect", true, "vAutoplay", true, "pSeek", "10", "pLong", "2.0", "pSpeed", "1.0", "pGest", true, "pResume", true, "pPip", true, "pBg", false, "pRotate", "video", "pAspect", "0", "pSubSize", "20", "pNext", true, "pKeepBr", false, "frameFix", false);
        d("dThreads", "8", "btPeers", "40", "btUp", "300", "dMax", "3", "dAsk", true, "dWifi", false, "dRetry", "5", "dLimit", "0", "dDir", "Lo Pro", "dMux", true, "dNotify", true, "dScan", true);
        d("js", true, "cookies", "no3", "https", true, "gpc", true, "nortc", false, "safe", true, "permLoc", "ask", "permCam", "ask", "permMic", "ask", "lock", false, "secure", false, "incSecure", true, "noHist", false,
                "clrHist", false, "clrCookies", false, "clrCache", false, "clrTabs", false, "cleanUrl", true);
        d("images", "on", "noFonts", false, "cacheMode", "0", "bgWeb", false, "pull", true, "swipeBar", true, "trOffer", true);
        d("ua", "mobile", "uaCustom", "", "desktop", false, "userJs", "", "userCss", "", "mixed", true);
    }
    public static boolean b(String k) { try { return sp.getBoolean(k, D.containsKey(k) && (Boolean) D.get(k)); } catch (ClassCastException e) { return (Boolean) D.get(k); } }
    public static String s(String k) { Object v = D.get(k); try { return sp.getString(k, v == null ? "" : v.toString()); } catch (ClassCastException e) { return v == null ? "" : v.toString(); } }
    public static int i(String k) { try { return (int) Float.parseFloat(s(k)); } catch (Exception e) { return (int) Float.parseFloat(D.get(k).toString()); } }
    public static float f(String k) { try { return Float.parseFloat(s(k)); } catch (Exception e) { return Float.parseFloat(D.get(k).toString()); } }
    /* Инкогнито работает отдельным процессом и на диск ничего не пишет. */
    public static void set(String k, Object v) { if (App.incognito) return; SharedPreferences.Editor e = sp.edit(); if (v instanceof Boolean) e.putBoolean(k, (Boolean) v); else e.putString(k, String.valueOf(v)); e.apply(); }
    public static long l(String k) { return sp.getLong(k, 0); }
    public static void setL(String k, long v) { if (App.incognito) return; sp.edit().putLong(k, v).apply(); }

    // --- настройки отдельных сайтов: {"js":0,"img":0,"desk":1,"ads":0}; отсутствие ключа = общая настройка
    private static final HashMap<String, JSONObject> sites = new HashMap<String, JSONObject>();
    public static synchronized int site(String host, String k) {
        if (host == null || host.isEmpty()) return -1; host = strip(host);
        JSONObject o = sites.get(host);
        if (o == null) { try { o = new JSONObject(sp.getString("site:" + host, "{}")); } catch (Exception e) { o = new JSONObject(); } sites.put(host, o); }
        return o.optInt(k, -1);
    }
    public static synchronized void setSite(String host, String k, int v) {
        site(host, k); host = strip(host); JSONObject o = sites.get(host);
        try { if (v < 0) o.remove(k); else o.put(k, v); } catch (Exception ignored) { }
        if (App.incognito) return;
        if (o.length() == 0) sp.edit().remove("site:" + host).apply(); else sp.edit().putString("site:" + host, o.toString()).apply();
    }
    public static synchronized void resetSites() { SharedPreferences.Editor e = sp.edit(); for (String k : sp.getAll().keySet()) if (k.startsWith("site:")) e.remove(k); e.apply(); sites.clear(); }
    static String strip(String h) { return h.startsWith("www.") ? h.substring(4) : h.startsWith("m.") ? h.substring(2) : h; }
    public static boolean siteB(String host, String k, boolean def) { int v = site(host, k); return v < 0 ? def : v == 1; }
    public static boolean adsOn(String host) { return b("ads") && siteB(host, "ads", true); }
}
