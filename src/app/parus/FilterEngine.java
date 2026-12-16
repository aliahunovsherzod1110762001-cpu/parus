package app.parus;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.*;
import java.util.regex.Pattern;

/** Движок фильтров в синтаксисе EasyList / uBlock Origin. Чистая Java, без Android. */
public class FilterEngine {
    public static final int SCRIPT = 1, IMAGE = 2, CSS = 4, XHR = 8, FRAME = 16, MEDIA = 32, FONT = 64, PING = 128,
            WS = 256, OTHER = 512, OBJECT = 1024, DOC = 2048, POPUP = 4096;
    static final int NET = SCRIPT | IMAGE | CSS | XHR | FRAME | MEDIA | FONT | PING | WS | OTHER | OBJECT;
    /** когда WebView не сообщает точный тип */
    public static final int UNKNOWN = SCRIPT | XHR | OTHER;
    /** Неточный тип: types - что возможно, likely - что вероятнее всего (0 = неизвестно). Нужен для правил вида «*$ping,3p», которые без адреса, по одному типу. */
    public static int guess(int types, int likely) { return types | likely << 14; }

    static final int F_ALLOW = 1, F_3P = 2, F_1P = 4, F_IMPORTANT = 8, F_HOST = 16, F_START = 32, F_END = 64, F_REDIR_ONLY = 128,
            F_GHIDE = 256, F_EHIDE = 512, F_CASE = 1024, F_SHIDE = 2048, F_EXPLICIT = 4096, F_BROAD = 8192;

    static final class Rule {
        String pat; int types; int flags; int tri = -1; String[] inc, exc, deny, to; Pattern re; String raw;
    }

    public static final class Result {
        public final boolean block; public final String rule;
        Result(boolean b, String r) { block = b; rule = r; }
    }
    static final Result PASS = new Result(false, null);

    // --- сеть
    private final HashMap<Integer, ArrayList<Rule>> idx = new HashMap<Integer, ArrayList<Rule>>(60000);
    private final ArrayList<Rule> noToken = new ArrayList<Rule>();
    private final HashMap<String, ArrayList<Rule>> noTokenBy = new HashMap<String, ArrayList<Rule>>(); // те же, но привязанные к сайтам
    private final ArrayList<Rule> pageRules = new ArrayList<Rule>(); // ghide / ehide
    private final HashSet<String> bad = new HashSet<String>();
    private long[] hosts = new long[90000]; private int hostN;
    private long[] hosts3 = new long[90000]; private int host3N;
    public volatile int netCount, cosCount;

    // --- косметика
    private final HashMap<String, ArrayList<String>> byHost = new HashMap<String, ArrayList<String>>(40000);
    private final HashMap<String, ArrayList<String>> excHost = new HashMap<String, ArrayList<String>>();
    private final HashMap<String, ArrayList<String>> jsHost = new HashMap<String, ArrayList<String>>(12000);
    private final HashMap<String, ArrayList<String>> jsExc = new HashMap<String, ArrayList<String>>();
    private final HashMap<String, ArrayList<String>> genSimple = new HashMap<String, ArrayList<String>>(20000);
    private final ArrayList<String> genComplex = new ArrayList<String>();
    private final HashSet<String> genExc = new HashSet<String>();
    private String genComplexJoined;

    // ---------------------------------------------------------------- разбор

    /** Условные блоки !#if. */
    static final class Cond {
        final ArrayDeque<Boolean> st = new ArrayDeque<Boolean>(); int off;
        /** @return true если строку надо пропустить */
        boolean skip(String l) {
            if (l.startsWith("!#if")) { boolean v = eval(l.substring(4).trim()); st.push(v); if (!v) off++; return true; }
            if (l.startsWith("!#else")) { if (!st.isEmpty()) { boolean v = st.pop(); if (!v) off--; else off++; st.push(!v); } return true; }
            if (l.startsWith("!#endif")) { if (!st.isEmpty() && !st.pop()) off--; return true; }
            return off > 0;
        }
        static boolean eval(String e) {
            e = e.replace("(", "").replace(")", "").replace(" ", "");
            for (String or : e.split("\\|\\|")) {
                boolean all = true;
                for (String a : or.split("&&")) {
                    boolean neg = a.startsWith("!"); if (neg) a = a.substring(1);
                    boolean v = a.equals("ext_ublock") || a.equals("env_chromium") || a.equals("env_mobile") || a.equals("cap_user_stylesheet") || a.equals("true");
                    if (v == neg) all = false;
                }
                if (all) return true;
            }
            return false;
        }
    }

    public void loadNetwork(BufferedReader r) throws IOException {
        Cond c = new Cond(); String l;
        while ((l = r.readLine()) != null) {
            if (l.isEmpty()) continue;
            char ch = l.charAt(0);
            if (ch == '!') { c.skip(l); continue; }
            if (c.off > 0 || ch == '[' || (ch == '#' )) continue;
            if (cosmeticAt(l) >= 0) continue;
            try { addNetwork(l.trim()); } catch (RuntimeException ignored) { }
        }
    }

    public void loadCosmetic(BufferedReader r) throws IOException {
        Cond c = new Cond(); String l;
        while ((l = r.readLine()) != null) {
            if (l.length() < 4) continue;
            if (l.charAt(0) == '!') { c.skip(l); continue; }
            if (c.off > 0) continue;
            int i = cosmeticAt(l);
            if (i >= 0) try { addCosmetic(l.trim(), i); } catch (RuntimeException ignored) { }
        }
    }

    /** Позиция разделителя ##, #@#, #?#; -1 если это не косметическое правило. */
    static int cosmeticAt(String l) {
        int i = l.indexOf('#');
        while (i >= 0 && i + 1 < l.length()) {
            char n = l.charAt(i + 1);
            if (n == '#') return i;
            if ((n == '@' || n == '?' || n == '$') && l.indexOf('#', i + 1) > 0 && l.indexOf('#', i + 1) - i <= 4) return i;
            i = l.indexOf('#', i + 1);
        }
        return -1;
    }

    private static final Pattern RXCH = Pattern.compile("[\\\\\\[(|+^$?{]");
    void addNetwork(String l) {
        if (l.length() < 3) return;
        Rule r = new Rule(); r.raw = l;
        String s = l;
        // формат hosts
        if (s.startsWith("0.0.0.0 ") || s.startsWith("127.0.0.1 ")) { s = "||" + s.substring(s.indexOf(' ') + 1).trim() + "^"; }
        if (s.startsWith("@@")) { r.flags |= F_ALLOW; s = s.substring(2); }
        int d = -1; boolean regex = false;
        if (s.startsWith("/")) {
            int e = s.lastIndexOf('/');
            if (e > 1 && (e == s.length() - 1 || s.charAt(e + 1) == '$') && RXCH.matcher(s.substring(1, e)).find()) { regex = true; if (e + 1 < s.length()) d = e + 1; }
        }
        if (!regex) {
            d = s.lastIndexOf('$');
            if (d >= 0 && (d == s.length() - 1 || !(isTok(s.charAt(d + 1)) && s.charAt(d + 1) != '%' || s.charAt(d + 1) == '~' || s.charAt(d + 1) == '_') || s.charAt(Math.max(0, d - 1)) == '\\')) d = -1;
        }
        int pos = 0, neg = 0; boolean noOpt = d < 0;
        if (d >= 0) {
            String opts = s.substring(d + 1); s = s.substring(0, d);
            for (String o : opts.split(",")) {
                if (o.isEmpty()) continue;
                int eq = o.indexOf('='); String v = eq > 0 ? o.substring(eq + 1) : ""; if (eq > 0) o = o.substring(0, eq);
                boolean n = o.startsWith("~"); if (n) o = o.substring(1);
                int t = type(o);
                if (t != 0) { if (n) neg |= t; else pos |= t; continue; }
                switch (o) {
                    case "third-party": case "3p": case "strict3p": r.flags |= n ? F_1P : F_3P; break;
                    case "first-party": case "1p": case "strict1p": r.flags |= n ? F_3P : F_1P; break;
                    case "important": r.flags |= F_IMPORTANT; break;
                    case "match-case": r.flags |= F_CASE; break;
                    case "domain": case "from": domains(r, v); break;
                    case "denyallow": r.deny = v.split("\\|"); break;
                    case "to": r.to = v.split("\\|"); break;
                    case "all": pos |= NET | DOC | POPUP; r.flags |= F_EXPLICIT; break;
                    case "badfilter": synchronized (bad) { bad.add(l.replace(",badfilter", "").replace("$badfilter,", "$").replace("$badfilter", "")); } return;
                    case "ghide": case "generichide": r.flags |= F_GHIDE; break;
                    case "ehide": case "elemhide": r.flags |= F_GHIDE | F_EHIDE; break;
                    case "shide": case "specifichide": r.flags |= F_SHIDE; break;
                    case "redirect": case "empty": case "mp4": break;
                    case "redirect-rule": r.flags |= F_REDIR_ONLY; break;
                    case "_": break;
                    default: return; // неизвестная опция: правило пропускаем целиком
                }
            }
        }
        if ((r.flags & F_REDIR_ONLY) != 0) return;
        if ((pos & DOC) != 0) r.flags |= F_EXPLICIT;
        r.types = pos != 0 ? pos : NET & ~neg;
        if ((r.flags & (F_GHIDE | F_EHIDE | F_SHIDE)) != 0 && pos == 0) r.types = 0;
        // чистое доменное правило
        if (!regex && s.startsWith("||") && s.endsWith("^") && (r.flags & ~F_3P) == 0 && pos == 0 && neg == 0 && r.inc == null && r.exc == null && r.deny == null && r.to == null) {
            String h = s.substring(2, s.length() - 1);
            if (plainHost(h)) {
                netCount++;
                if (r.flags == 0) { if (hostN == hosts.length) hosts = Arrays.copyOf(hosts, hostN * 2); hosts[hostN++] = h64(h.toLowerCase()); }
                else { if (host3N == hosts3.length) hosts3 = Arrays.copyOf(hosts3, host3N * 2); hosts3[host3N++] = h64(h.toLowerCase()); }
                return;
            }
        }
        if (regex) { r.re = Pattern.compile(s.substring(1, s.lastIndexOf('/')), (r.flags & F_CASE) != 0 ? 0 : Pattern.CASE_INSENSITIVE); r.pat = ""; }
        else {
            if (s.startsWith("||")) { r.flags |= F_HOST; s = s.substring(2); }
            else if (s.startsWith("|")) { r.flags |= F_START; s = s.substring(1); }
            if (s.endsWith("|")) { r.flags |= F_END; s = s.substring(0, s.length() - 1); }
            while (s.startsWith("*") && (r.flags & (F_HOST | F_START)) == 0) s = s.substring(1);
            while (s.endsWith("*") && (r.flags & F_END) == 0) s = s.substring(0, s.length() - 1);
            if ((r.flags & F_CASE) == 0) s = s.toLowerCase();
            r.pat = s;
            if (s.isEmpty() && r.inc == null && r.to == null && noOpt) return;
        }
        if (!regex && (s.isEmpty() || s.equals("^") || s.equals(".") || s.equals("http") || s.equals("http:") || s.equals("https:") || s.equals("http://") || s.equals("https://"))) r.flags |= F_BROAD;
        netCount++;
        if ((r.flags & (F_GHIDE | F_EHIDE | F_SHIDE)) != 0) { pageRules.add(r); return; }
        if ((r.flags & F_ALLOW) != 0 && (pos & DOC) != 0) pageRules.add(r);
        int tok = regex ? 0 : ruleToken(r);
        if (tok == 0) { r.tri = tri(regex ? rxLiteral(s.substring(1, s.lastIndexOf('/'))) : literal(r.pat)); if (r.inc == null) { noToken.add(r); return; } for (String x : r.inc) if (x.endsWith(".*") || x.startsWith("/")) { noToken.add(r); return; } for (String x : r.inc) { ArrayList<Rule> b = noTokenBy.get(x); if (b == null) noTokenBy.put(x, b = new ArrayList<Rule>(2)); b.add(r); } return; }
        ArrayList<Rule> b = idx.get(tok);
        if (b == null) { b = new ArrayList<Rule>(2); idx.put(tok, b); }
        b.add(r);
    }

    static int type(String o) {
        switch (o) {
            case "script": return SCRIPT; case "image": case "background": return IMAGE; case "stylesheet": case "css": return CSS;
            case "xmlhttprequest": case "xhr": return XHR; case "subdocument": case "frame": return FRAME; case "media": return MEDIA;
            case "font": return FONT; case "ping": case "beacon": return PING; case "websocket": return WS; case "other": return OTHER;
            case "object": case "object-subrequest": return OBJECT; case "document": case "doc": return DOC; case "popup": case "popunder": return POPUP;
        }
        return 0;
    }

    static void domains(Rule r, String v) {
        ArrayList<String> a = new ArrayList<String>(), b = new ArrayList<String>();
        for (String x : v.toLowerCase().split("\\|")) { if (x.startsWith("~")) b.add(x.substring(1)); else if (!x.isEmpty()) a.add(x); }
        if (!a.isEmpty()) r.inc = a.toArray(new String[0]);
        if (!b.isEmpty()) r.exc = b.toArray(new String[0]);
    }

    static boolean plainHost(String h) {
        for (int i = 0; i < h.length(); i++) { char c = h.charAt(i); if (!(isTok(c) || c == '.' || c == '-' || c == '_')) return false; }
        return h.length() > 2 && h.indexOf('.') > 0;
    }
    static boolean isTok(char c) { return (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '%' || (c >= 'A' && c <= 'Z'); }

    static int ruleToken(Rule r) {
        String p = r.pat.toLowerCase(); int best = 0, bestLen = 0, n = p.length();
        for (int i = 0; i < n; ) {
            if (!isTok(p.charAt(i))) { i++; continue; }
            int j = i, h = 7; while (j < n && isTok(p.charAt(j))) h = h * 31 + p.charAt(j++);
            boolean left = i > 0 ? p.charAt(i - 1) != '*' : (r.flags & (F_HOST | F_START)) != 0;
            boolean right = j < n ? p.charAt(j) != '*' : (r.flags & F_END) != 0;
            int len = j - i;
            if (left && right && len > 1) {
                String t = p.substring(i, j);
                if (t.equals("http") || t.equals("https") || t.equals("www") || t.equals("com") || t.equals("js") || t.equals("net")) len = 1;
                if (len > bestLen) { bestLen = len; best = h == 0 ? 1 : h; }
            }
            i = j;
        }
        return best;
    }

    // --- быстрый отсев правил без токена: в адресе обязана быть тройка букв из правила
    private static int tri3(char a, char b, char c) { return (a * 961 + b * 31 + c) & 0x3FFF; }
    static int tri(String lit) { if (lit == null || lit.length() < 3) return -1; lit = lit.toLowerCase(Locale.ROOT); int m = (lit.length() - 3) / 2; return tri3(lit.charAt(m), lit.charAt(m + 1), lit.charAt(m + 2)); }
    static long[] tris(String u) { long[] b = new long[256]; for (int i = 2; i < u.length(); i++) { int t = tri3(u.charAt(i - 2), u.charAt(i - 1), u.charAt(i)); b[t >> 6] |= 1L << (t & 63); } return b; }
    private static String better(String best, String run) { if (run.startsWith("https://")) run = run.substring(8); else if (run.startsWith("http")) run = run.substring(4); if (run.startsWith("://")) run = run.substring(3); return run.length() > best.length() ? run : best; }
    static String literal(String p) { String best = ""; for (String x : p.split("[*^]+")) best = better(best, x); return best; }
    /** Самый длинный кусок регулярки, без которого совпадения быть не может; null если такого нет. */
    static String rxLiteral(String p) {
        String best = ""; StringBuilder run = new StringBuilder(); int n = p.length();
        for (int i = 0; i < n; i++) {
            char c = p.charAt(i);
            if (c == '|') return null;
            if (c == '\\') { if (++i >= n) return null; char d = p.charAt(i); if (isTok(d) && d != '%') { if (d == 'x' || d == 'u' || d == 'c' || d == 'p' || d == 'P' || d == 'Q' || d == 'k') return null; best = better(best, run.toString()); run.setLength(0); } else run.append(d); continue; }
            if (c == '[') { best = better(best, run.toString()); run.setLength(0); i = skipClass(p, i); if (i < 0) return null; continue; }
            if (c == '(') { best = better(best, run.toString()); run.setLength(0); int d = 0; for (; i < n; i++) { char e = p.charAt(i); if (e == '\\') i++; else if (e == '[') { i = skipClass(p, i); if (i < 0) return null; } else if (e == '(') d++; else if (e == ')' && --d == 0) break; } continue; }
            if (c == '*' || c == '?' || c == '{') { if (run.length() > 0) run.setLength(run.length() - 1); best = better(best, run.toString()); run.setLength(0); if (c == '{') { i = p.indexOf('}', i); if (i < 0) return null; } continue; }
            if (c == '+' || c == '.' || c == '^' || c == '$') { best = better(best, run.toString()); run.setLength(0); continue; }
            run.append(c);
        }
        return better(best, run.toString());
    }
    private static int skipClass(String p, int i) { int j = i + 1; if (j < p.length() && p.charAt(j) == '^') j++; if (j < p.length() && p.charAt(j) == ']') j++; for (; j < p.length(); j++) { char e = p.charAt(j); if (e == '\\') j++; else if (e == ']') return j; } return -1; }

    static long h64(String s) { return h64(s, 0, s.length()); }
    static long h64(String s, int a, int b) { long h = 0xcbf29ce484222325L; for (int i = a; i < b; i++) { h ^= s.charAt(i); h *= 0x100000001b3L; } return h; }

    /** Вызвать после загрузки всех сетевых правил. */
    public void finishNetwork() {
        hosts = Arrays.copyOf(hosts, hostN); Arrays.sort(hosts);
        hosts3 = Arrays.copyOf(hosts3, host3N); Arrays.sort(hosts3);
        if (!bad.isEmpty()) {
            for (ArrayList<Rule> b : idx.values()) drop(b);
            for (ArrayList<Rule> b : noTokenBy.values()) drop(b); drop(noToken); drop(pageRules);
        }
        // raw больше не нужен для быстрых проверок, но показывается в журнале
    }
    private void drop(ArrayList<Rule> b) { for (int i = b.size() - 1; i >= 0; i--) if (bad.contains(b.get(i).raw)) b.remove(i); }

    // ---------------------------------------------------------------- проверка запросов

    public Result check(String url, String pageHost, int type) {
        String lower = url.length() > 4096 ? url.substring(0, 4096).toLowerCase(Locale.ROOT) : url.toLowerCase(Locale.ROOT);
        String host = host(lower);
        if (host.isEmpty()) return PASS;
        boolean third = pageHost != null && !pageHost.isEmpty() && !site(host).equals(site(pageHost)); long[] tr = tris(lower);
        Rule block = null, allow = null; String hostRule = null;
        if ((type & NET) != 0) {
            for (int i = 0; i >= 0; ) {
                long h = h64(host, i, host.length());
                if (Arrays.binarySearch(hosts, h) >= 0 || (third && Arrays.binarySearch(hosts3, h) >= 0)) { hostRule = "||" + host.substring(i) + "^"; break; }
                i = host.indexOf('.', i); if (i >= 0) i++;
            }
        }
        int n = lower.length();
        String ps = pageHost == null ? "" : pageHost; int pi = ps.isEmpty() ? -1 : 0;
        for (int i = 0; i <= n; ) {
            ArrayList<Rule> b;
            if (i == n) { if (pi >= 0) { b = noTokenBy.get(ps.substring(pi)); pi = ps.indexOf('.', pi); if (pi >= 0) pi++; if (b == null) continue; } else { b = noToken; i++; } }
            else {
                if (!isTok(lower.charAt(i))) { i++; continue; }
                int h = 7; while (i < n && isTok(lower.charAt(i))) h = h * 31 + lower.charAt(i++);
                b = idx.get(h == 0 ? 1 : h);
                if (b == null) { continue; }
                if (i == n) { // последний токен: затем обязательно пройти noToken
                    for (int k = 0; k < b.size(); k++) { Rule r = b.get(k); if (test(r, url, lower, host, pageHost, type, third)) { if ((r.flags & F_ALLOW) != 0) allow = r; else { if (block == null || (r.flags & F_IMPORTANT) != 0) block = r; } } }
                    continue;
                }
            }
            for (int k = 0; k < b.size(); k++) {
                Rule r = b.get(k); if (r.tri >= 0 && (tr[r.tri >> 6] & 1L << (r.tri & 63)) == 0) continue;
                boolean al = (r.flags & F_ALLOW) != 0;
                if (al ? allow != null : (block != null && (r.flags & F_IMPORTANT) == 0)) continue;
                if (test(r, url, lower, host, pageHost, type, third)) { if (al) allow = r; else block = r; }
            }
        }
        if (block != null && (block.flags & F_IMPORTANT) != 0) return new Result(true, block.raw);
        if (allow != null) return new Result(false, allow.raw);
        if (block != null) return new Result(true, block.raw);
        if (hostRule != null) return new Result(true, hostRule);
        return PASS;
    }

    /** Блокировать ли переход на саму страницу (опасные сайты и рекламные перебросы). */
    public Result checkPage(String url, String fromHost, boolean popup) {
        Result r = check(url, fromHost, popup ? POPUP | DOC : DOC);
        if (r.block || r.rule != null || !popup) return r;
        return check(url, fromHost, FRAME); // всплывающее окно на рекламный домен
    }

    private static boolean test(Rule r, String url, String lower, String host, String page, int type, boolean third) {
        int likely = type >>> 14; type &= 0x3FFF; if ((r.types & type) == 0) return false;
        // правило только по типу, а тип запроса точно не известен: верим самому вероятному, иначе не трогаем
        if ((r.flags & F_BROAD) != 0 && (r.types & type) != type && (r.types & likely) == 0) return false;
        if ((r.flags & F_3P) != 0 && !third) return false;
        if ((r.flags & F_1P) != 0 && third) return false;
        if (r.inc != null && !inList(page, r.inc)) return false;
        if (r.exc != null && inList(page, r.exc)) return false;
        if (r.deny != null && inList(host, r.deny)) return false;
        if (r.to != null && !inList(host, r.to)) return false;
        return matches(r, url, lower, host);
    }

    static boolean matches(Rule r, String url, String lower, String host) {
        if (r.re != null) return r.re.matcher(url).find();
        String u = (r.flags & F_CASE) != 0 ? url : lower, p = r.pat;
        if (p.isEmpty()) return true;
        boolean end = (r.flags & F_END) != 0;
        if ((r.flags & F_START) != 0) return glob(p, 0, u, 0, end);
        if ((r.flags & F_HOST) != 0) {
            int hs = u.indexOf("://"); hs = hs < 0 ? 0 : hs + 3;
            int he = hs + host.length(); int at = u.indexOf('@', hs); if (at > 0 && at < u.indexOf('/', hs)) { hs = at + 1; he = hs + host.length(); }
            for (int i = hs; i < he && i < u.length(); ) {
                if (glob(p, 0, u, i, end)) return true;
                i = u.indexOf('.', i); if (i < 0) break; i++;
            }
            return false;
        }
        char c0 = p.charAt(0);
        for (int i = 0; i < u.length(); i++) {
            if (c0 != '^') { i = u.indexOf(c0, i); if (i < 0) return false; }
            if (glob(p, 0, u, i, end)) return true;
        }
        return false;
    }

    static boolean sep(char c) { return !((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '_' || c == '-' || c == '.' || c == '%' || c > 127); }

    static boolean glob(String p, int pi, String u, int ui, boolean end) {
        int star = -1, mark = 0, pn = p.length(), un = u.length();
        while (true) {
            if (pi == pn) { if (!end || ui == un) return true; }
            else {
                char c = p.charAt(pi);
                if (c == '*') { star = ++pi; mark = ui; continue; }
                if (ui < un) { if (c == '^' ? sep(u.charAt(ui)) : c == u.charAt(ui)) { pi++; ui++; continue; } }
                else if (c == '^' && pi == pn - 1) return true;
            }
            if (star < 0 || mark >= un) return false;
            pi = star; ui = ++mark;
        }
    }

    static boolean inList(String h, String[] l) {
        if (h == null || h.isEmpty()) return false;
        for (String d : l) {
            if (d.endsWith(".*")) {
                String b = d.substring(0, d.length() - 1);
                if (h.startsWith(b) || h.contains("." + b)) { String rest = h.substring(h.indexOf(b) + b.length()); if (rest.length() <= 7) return true; }
            } else if (d.length() > 1 && d.charAt(0) == '/') { try { if (Pattern.compile(d.substring(1, d.length() - 1)).matcher(h).find()) return true; } catch (RuntimeException ignored) { } }
            else if (h.equals(d) || (h.length() > d.length() && h.endsWith(d) && h.charAt(h.length() - d.length() - 1) == '.')) return true;
        }
        return false;
    }

    public static String host(String u) {
        int s = u.indexOf("://"); if (s < 0) return ""; s += 3;
        int e = s; while (e < u.length()) { char c = u.charAt(e); if (c == '/' || c == '?' || c == '#') break; e++; }
        String h = u.substring(s, e); int at = h.lastIndexOf('@'); if (at >= 0) h = h.substring(at + 1);
        int c = h.indexOf(':'); if (c >= 0 && !h.startsWith("[")) h = h.substring(0, c);
        return h.toLowerCase(Locale.ROOT);
    }
    private static final HashSet<String> SLD = new HashSet<String>(Arrays.asList("co", "com", "net", "org", "gov", "edu", "ac", "or", "ne", "in", "msk", "spb", "biz", "info"));
    /** Приблизительный eTLD+1. */
    public static String site(String h) {
        if (h == null) return "";
        int a = h.lastIndexOf('.'); if (a < 0) return h;
        if (a + 1 < h.length() && Character.isDigit(h.charAt(h.length() - 1))) return h;
        int b = h.lastIndexOf('.', a - 1); if (b < 0) return h;
        if (h.length() - a == 3 && SLD.contains(h.substring(b + 1, a))) { int c = h.lastIndexOf('.', b - 1); return c < 0 ? h : h.substring(c + 1); }
        return h.substring(b + 1);
    }

    // ---------------------------------------------------------------- косметика и скриптлеты

    void addCosmetic(String l, int i) {
        String dom = l.substring(0, i);
        int j = l.indexOf('#', i + 1);
        String mark = l.substring(i, j + 1), body = l.substring(j + 1).trim();
        boolean exc = mark.indexOf('@') >= 0;
        if (mark.indexOf('$') >= 0) return;
        if (body.isEmpty() || body.startsWith("^") || body.startsWith("%#")) return;
        if (body.startsWith("+js(")) {
            if (!body.endsWith(")")) return;
            String a = body.substring(4, body.length() - 1).trim();
            if (dom.isEmpty()) { if (exc) put(jsExc, "", a); return; }
            for (String d : dom.split(",")) { d = d.trim(); if (d.startsWith("~")) put(jsExc, d.substring(1), a); else put(exc ? jsExc : jsHost, d, a); }
            cosCount++; return;
        }
        if (body.contains(":matches-css") || body.contains(":others(") || body.contains(":watch-attr(") || body.contains(":matches-attr(") || body.contains(":-abp-properties(") || body.contains(":min-text-length(") || body.contains(":matches-media(")) return;
        cosCount++;
        if (dom.isEmpty()) { if (exc) genExc.add(body); else generic(body); return; }
        boolean anyPos = false;
        for (String d : dom.split(",")) {
            d = d.trim(); if (d.isEmpty() || d.charAt(0) == '/') { if (!d.isEmpty()) anyPos = true; continue; }
            if (d.startsWith("~")) put(excHost, d.substring(1), body);
            else { anyPos = true; put(exc ? excHost : byHost, d, body); }
        }
        if (!anyPos && !exc) generic(body);
    }

    private void generic(String s) {
        if (procedural(s)) return;
        char c = s.charAt(0);
        if (c == '.' || c == '#') {
            int k = 1; while (k < s.length() && (isTok(s.charAt(k)) && s.charAt(k) != '%' || s.charAt(k) == '-' || s.charAt(k) == '_')) k++;
            if (k > 1 && (k == s.length() || s.charAt(k) != '\\')) { put(genSimple, s.substring(0, k), s); return; }
        }
        genComplex.add(s);
    }
    static boolean procedural(String s) {
        return s.contains(":has-text(") || s.contains(":contains(") || s.contains(":-abp-contains(") || s.contains(":upward(") || s.contains(":style(") || s.contains(":remove()") || s.contains(":xpath(") || s.contains(":remove-attr(") || s.contains(":remove-class(") || s.contains(":matches-path(");
    }
    private static void put(HashMap<String, ArrayList<String>> m, String k, String v) {
        ArrayList<String> a = m.get(k); if (a == null) { a = new ArrayList<String>(2); m.put(k, a); } a.add(v);
    }
    private static void collect(HashMap<String, ArrayList<String>> m, String h, Collection<String> out) {
        ArrayList<String> a;
        for (int i = 0; i >= 0; ) {
            String s = h.substring(i); a = m.get(s); if (a != null) out.addAll(a);
            int dot = s.lastIndexOf('.');
            if (dot > 0) { a = m.get(s.substring(0, dot) + ".*"); if (a != null) out.addAll(a); int d2 = s.lastIndexOf('.', dot - 1); if (d2 > 0 && s.length() - d2 <= 7) { a = m.get(s.substring(0, d2) + ".*"); if (a != null) out.addAll(a); } }
            i = h.indexOf('.', i); if (i >= 0) i++;
        }
    }

    public static final class Cosmetic {
        public final ArrayList<String> css = new ArrayList<String>(), proc = new ArrayList<String>(), js = new ArrayList<String>();
        public boolean generic = true; public Set<String> exc;
    }

    /** Флаги исключений страницы: F_GHIDE, F_EHIDE, DOC(=вся страница разрешена). */
    int pageFlags(String url, String host) {
        String lower = url.toLowerCase(Locale.ROOT); int f = 0;
        for (int i = 0; i < pageRules.size(); i++) {
            Rule r = pageRules.get(i); if ((r.flags & F_ALLOW) == 0) continue;
            if (r.inc != null && !inList(host, r.inc)) continue;
            if (r.exc != null && inList(host, r.exc)) continue;
            if (matches(r, url, lower, host)) { f |= r.flags & (F_GHIDE | F_EHIDE | F_SHIDE); if ((r.types & DOC) != 0) f |= 1 << 20; }
        }
        return f;
    }
    private volatile Object[] lastPage;
    public boolean pageAllowed(String url) { Object[] l = lastPage; if (l != null && l[0].equals(url)) return (Boolean) l[1]; boolean r = (pageFlags(url, host(url)) & (1 << 20)) != 0; lastPage = new Object[]{url, r}; return r; }

    public Cosmetic cosmetic(String url, boolean hide, boolean scriptlets) {
        Cosmetic c = new Cosmetic(); String h = host(url);
        int f = pageFlags(url, h);
        HashSet<String> ex = new HashSet<String>(); collect(excHost, h, ex); c.exc = ex;
        if (scriptlets) {
            LinkedHashSet<String> js = new LinkedHashSet<String>(); collect(jsHost, h, js);
            HashSet<String> je = new HashSet<String>(); collect(jsExc, h, je); if (jsExc.containsKey("")) je.addAll(jsExc.get(""));
            if (je.contains("")) js.clear(); js.removeAll(je); c.js.addAll(js);
        }
        c.generic = hide && (f & F_GHIDE) == 0;
        if (hide && (f & F_EHIDE) == 0) {
            LinkedHashSet<String> s = new LinkedHashSet<String>(); collect(byHost, h, s); s.removeAll(ex); s.removeAll(genExc);
            for (String x : s) if (procedural(x)) c.proc.add(x); else c.css.add(x);
        } else c.generic = false;
        return c;
    }

    /** Общие сложные селекторы, которые нельзя найти по class/id. */
    public synchronized String genericComplex(Set<String> exc) {
        StringBuilder b = new StringBuilder();
        if (exc.isEmpty() && genComplexJoined != null) return genComplexJoined;
        for (String s : genComplex) if (!genExc.contains(s) && !exc.contains(s)) b.append(s).append("{display:none!important}\n");
        if (exc.isEmpty()) genComplexJoined = b.toString();
        return b.toString();
    }
    /** Селекторы для встреченных на странице .class и #id. */
    public String genericFor(String[] names, Set<String> exc) {
        StringBuilder b = new StringBuilder();
        for (String n : names) { ArrayList<String> a = genSimple.get(n); if (a != null) for (String s : a) if (!genExc.contains(s) && !exc.contains(s)) b.append(s).append("{display:none!important}\n"); }
        return b.toString();
    }
}
