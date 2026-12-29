package app.parus;

import android.content.SharedPreferences;
import com.google.android.exoplayer2.text.ttml.TtmlNode;
import com.google.android.exoplayer2.util.MimeTypes;
import java.util.HashMap;
import java.util.Map;
import org.json.JSONObject;

/* loaded from: /tmp/w/classes.dex */
public class P {
    static final HashMap<String, Object> D = new HashMap<>();
    private static final HashMap<String, JSONObject> sites;
    static SharedPreferences sp;

    static {
        d("engine", "google", "engineUrl", TtmlNode.ANONYMOUS_REGION_ID, TtmlNode.START, "restore", "homeUrl", TtmlNode.ANONYMOUS_REGION_ID, "suggest", true, "maxTabs", "6", "newTabFront", true, "extApps", "ask", "volScroll", false);
        d("theme", "0", "accent", "blue", "amoled", false, "wall", "none", "tintBar", false, "look", "classic", "bar", "top", "barHide", false, "textZoom", "100", "darkWeb", "0", "forceZoom", true, "fullscreen", false, "homeStats", true, "splash", true, "gname", TtmlNode.ANONYMOUS_REGION_ID, "keepOn", false);
        d("shield", "mid", "ads", true, "adsHide", true, "adsJs", true, "popups", "smart", "redir", "smart", "listUpdate", "3", "customLists", TtmlNode.ANONYMOUS_REGION_ID, "yt", true, "l_easylist", true, "l_russian", true, "l_mobile", true, "l_ublock", true, "l_easyprivacy", true, "l_privacy", true, "l_badware", true, "l_cookies", true, "l_social", false);
        d("vPlayer", "auto", "vEngine", "site", "vButton", true, "vDirect", true, "vAutoplay", true, "pSeek", "10", "pLong", "2.0", "pSpeed", "1.0", "pGest", true, "pResume", true, "pPip", true, "pBg", false, "pRotate", MimeTypes.BASE_TYPE_VIDEO, "pAspect", "0", "pSubSize", "20", "pNext", true, "pKeepBr", false, "frameFix", false);
        d("dThreads", "8", "btPeers", "40", "btUp", "300", "dMax", "3", "dAsk", true, "dWifi", false, "dRetry", "5", "dLimit", "0", "dDir", "Lo Pro", "dMux", true, "dNotify", true, "dScan", true);
        d("js", true, "cookies", "auto", "dns", "auto", "relay", TtmlNode.ANONYMOUS_REGION_ID, "httpOk", TtmlNode.ANONYMOUS_REGION_ID, "https", true, "gpc", true, "nortc", false, "safe", true, "permLoc", "ask", "permCam", "ask", "permMic", "ask", "lock", false, "secure", false, "incSecure", true, "noHist", false, "clrHist", false, "clrCookies", false, "clrCache", false, "clrTabs", false, "cleanUrl", true);
        d("images", "on", "noFonts", false, "cacheMode", "0", "bgWeb", false, "pull", true, "swipeBar", true, "trOffer", true);
        d("ua", "mobile", "uaCustom", TtmlNode.ANONYMOUS_REGION_ID, "desktop", false, "userJs", TtmlNode.ANONYMOUS_REGION_ID, "userCss", TtmlNode.ANONYMOUS_REGION_ID, "mixed", true);
        sites = new HashMap<>();
    }

    static void d(Object... objArr) {
        int i = 0;
        while (true) {
            int i2 = i;
            if (i2 >= objArr.length) {
                return;
            }
            D.put((String) objArr[i2], objArr[i2 + 1]);
            i = i2 + 2;
        }
    }

    public static boolean b(String str) {
        try {
            return sp.getBoolean(str, D.containsKey(str) && ((Boolean) D.get(str)).booleanValue());
        } catch (ClassCastException e) {
            return ((Boolean) D.get(str)).booleanValue();
        }
    }

    public static String s(String str) {
        Object obj = D.get(str);
        try {
            return sp.getString(str, obj == null ? TtmlNode.ANONYMOUS_REGION_ID : obj.toString());
        } catch (ClassCastException e) {
            return obj == null ? TtmlNode.ANONYMOUS_REGION_ID : obj.toString();
        }
    }

    public static int i(String str) {
        try {
            return (int) Float.parseFloat(s(str));
        } catch (Exception e) {
            return (int) Float.parseFloat(D.get(str).toString());
        }
    }

    public static float f(String str) {
        try {
            return Float.parseFloat(s(str));
        } catch (Exception e) {
            return Float.parseFloat(D.get(str).toString());
        }
    }

    public static void set(String str, Object obj) {
        if (App.incognito) {
            return;
        }
        SharedPreferences.Editor edit = sp.edit();
        if (obj instanceof Boolean) {
            edit.putBoolean(str, ((Boolean) obj).booleanValue());
        } else {
            edit.putString(str, String.valueOf(obj));
        }
        edit.apply();
    }

    public static long l(String str) {
        return sp.getLong(str, 0L);
    }

    public static void setL(String str, long j) {
        if (App.incognito) {
            return;
        }
        sp.edit().putLong(str, j).apply();
    }

    public static synchronized int site(String str, String str2) {
        int i = -1;
        synchronized (P.class) {
            if (str != null) {
                if (!str.isEmpty()) {
                    String strip = strip(str);
                    JSONObject jSONObject = sites.get(strip);
                    if (jSONObject == null) {
                        try {
                            jSONObject = new JSONObject(sp.getString("site:" + strip, "{}"));
                        } catch (Exception e) {
                            jSONObject = new JSONObject();
                        }
                        sites.put(strip, jSONObject);
                    }
                    i = jSONObject.optInt(str2, -1);
                }
            }
        }
        return i;
    }

    public static synchronized void setSite(String str, String str2, int i) {
        synchronized (P.class) {
            site(str, str2);
            String strip = strip(str);
            JSONObject jSONObject = sites.get(strip);
            try {
                if (i < 0) {
                    jSONObject.remove(str2);
                } else {
                    jSONObject.put(str2, i);
                }
            } catch (Exception e) {
            }
            if (!App.incognito) {
                if (jSONObject.length() == 0) {
                    sp.edit().remove("site:" + strip).apply();
                } else {
                    sp.edit().putString("site:" + strip, jSONObject.toString()).apply();
                }
            }
        }
    }

    public static synchronized void resetSites() {
        synchronized (P.class) {
            SharedPreferences.Editor edit = sp.edit();
            for (String str : sp.getAll().keySet()) {
                if (str.startsWith("site:")) {
                    edit.remove(str);
                }
            }
            edit.apply();
            sites.clear();
        }
    }

    static String strip(String str) {
        return str.startsWith("www.") ? str.substring(4) : str.startsWith("m.") ? str.substring(2) : str;
    }

    public static boolean siteB(String str, String str2, boolean z) {
        int site = site(str, str2);
        return site < 0 ? z : site == 1;
    }

    public static String level(String str) {
        int site = site(str, "lvl");
        return site >= 0 ? site == 0 ? "off" : site == 1 ? "mid" : "max" : site(str, "ads") == 0 ? "off" : level();
    }

    public static String level() {
        return !b("ads") ? "off" : s("shield").equals("max") ? "max" : "mid";
    }

    public static void setLevel(String str) {
        if (!str.equals("off")) {
            set("shield", str);
        }
        set("ads", Boolean.valueOf(!str.equals("off")));
    }

    public static void setLevel(String str, String str2) {
        setSite(str, "ads", -1);
        setSite(str, "lvl", str2.equals(level()) ? -1 : str2.equals("off") ? 0 : str2.equals("mid") ? 1 : 2);
    }

    public static boolean adsOn(String str) {
        return !level(str).equals("off");
    }

    public static boolean max(String str) {
        return level(str).equals("max");
    }

    static boolean anyOn() {
        if (b("ads")) {
            return true;
        }
        for (Map.Entry<String, ?> entry : sp.getAll().entrySet()) {
            if (entry.getKey().startsWith("site:") && String.valueOf(entry.getValue()).matches(".*\"lvl\":[12].*")) {
                return true;
            }
        }
        return false;
    }

    public static String popups(String str) {
        return adsOn(str) ? s("popups") : "allow";
    }

    public static String redir(String str) {
        String s = s("redir");
        String level = level(str);
        return level.equals("off") ? "off" : (level.equals("max") && s.equals("smart")) ? "strict" : s;
    }

    public static boolean third(String str) {
        String s = s("cookies");
        return s.equals("all") || (s.equals("auto") && !level(str).equals("max"));
    }
}