package app.parus;

import java.util.*;

/** Сторож перезагрузок: замечает, что страница открывается по кругу, и считает перезагрузки, которые делает сам браузер. Без Android, чтобы проверять отдельно. */
class Guard {
    static final int OK = 0, LOWER = 1, STOP = 2;
    private String key = ""; private long last; private int n;
    /** Человек сам открыл или обновил страницу. */
    void user() { n = 0; key = ""; }
    /** Страница начала открываться. off - защита на сайте уже выключена, keep - человек попросил её не трогать. */
    int page(String u, long now, long touch, boolean off, boolean keep) {
        String k = key(u); boolean strictly = off || keep, same = k.equals(key) && now - last < (strictly ? 4000 : 8000); last = now;
        if (!same) { key = k; n = 0; return OK; } if (now - touch < 1500) return OK; if (++n < (strictly ? 6 : 3)) return OK; n = 0; return strictly ? STOP : LOWER;
    }
    /** Адрес без схемы, параметров и якоря: сайты часто добавляют к адресу случайное число. */
    static String key(String u) { int s = u.indexOf("://"); if (s >= 0) u = u.substring(s + 3); for (int i = 0; i < u.length(); i++) if (u.charAt(i) == '?' || u.charAt(i) == '#') { u = u.substring(0, i); break; } return u.endsWith("/") ? u.substring(0, u.length() - 1) : u; }
    static boolean same(String a, String b) { return bare(a).equals(bare(b)); }
    private static String bare(String u) { int i = u.indexOf('#'); if (i >= 0) u = u.substring(0, i); return u.endsWith("/") ? u.substring(0, u.length() - 1) : u; }

    // --- проверка «вы не робот»: какие сайты открываем без наших скриптов
    private static final String ALWAYS = "*";
    private final Map<String, String> plain = Collections.synchronizedMap(new HashMap<String, String>()); private final Map<String, Integer> tries = new HashMap<String, Integer>();
    /** Сайт показал проверку. true - страницу надо один раз обновить; больше двух раз за вкладку сами не обновляем. */
    boolean check(String host, String pass) { if (plain.containsKey(host)) return false; Integer k = tries.get(host); int c = k == null ? 1 : k + 1; tries.put(host, c); plain.put(host, c == 1 ? pass : ALWAYS); return c <= 2; }
    /** pass - нынешние cookie пройденной проверки. */
    boolean plain(String host, String pass) { String p = plain.get(host); if (p == null) return false; if (p.equals(ALWAYS) || p.equals(pass)) return true; plain.remove(host); return false; }
    void passed(String host) { if (!ALWAYS.equals(plain.get(host))) plain.remove(host); }

    // --- часть сайта нашлась через безопасный DNS: обновляем сами не больше раза на сайт
    private final Set<String> parts = new HashSet<String>();
    boolean part(String host) { return parts.add(host); }
}
