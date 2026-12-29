package app.parus;

import com.google.android.exoplayer2.C;
import com.google.android.exoplayer2.RendererCapabilities;
import com.google.android.exoplayer2.extractor.ts.TsExtractor;
import com.google.android.exoplayer2.source.ExtractorMediaSource;
import com.google.android.exoplayer2.text.ttml.TtmlNode;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/* loaded from: /tmp/w/classes.dex */
public class FilterEngine {
    public static final int CSS = 4;
    public static final int DOC = 2048;
    public static final int FONT = 64;
    public static final int FRAME = 16;
    static final int F_1P = 4;
    static final int F_3P = 2;
    static final int F_ALLOW = 1;
    static final int F_BROAD = 8192;
    static final int F_CASE = 1024;
    static final int F_EHIDE = 512;
    static final int F_END = 64;
    static final int F_EXPLICIT = 4096;
    static final int F_GHIDE = 256;
    static final int F_HARD = 16384;
    static final int F_HOST = 16;
    static final int F_IMPORTANT = 8;
    static final int F_REDIR_ONLY = 128;
    static final int F_SHIDE = 2048;
    static final int F_START = 32;
    public static final int IMAGE = 2;
    public static final int MEDIA = 32;
    static final int NET = 2047;
    public static final int OBJECT = 1024;
    public static final int OTHER = 512;
    public static final int PING = 128;
    public static final int POPUP = 4096;
    public static final int SCRIPT = 1;
    public static final int UNKNOWN = 521;
    public static final int WS = 256;
    public static final int XHR = 8;
    public volatile int cosCount;
    private String genComplexJoined;
    private int hard3N;
    private int hardN;
    private int host3N;
    private int hostN;
    private volatile Object[] lastPage;
    public volatile int netCount;
    private boolean strict;
    static final Result PASS = new Result(false, null);
    private static final Pattern RXCH = Pattern.compile("[\\\\\\[(|+^$?{]");
    private static final HashSet<String> SLD = new HashSet<>(Arrays.asList("co", "com", "net", "org", "gov", "edu", "ac", "or", "ne", "in", "msk", "spb", "biz", "info"));
    private final HashMap<Integer, ArrayList<Rule>> idx = new HashMap<>(60000);
    private final ArrayList<Rule> noToken = new ArrayList<>();
    private final HashMap<String, ArrayList<Rule>> noTokenBy = new HashMap<>();
    private final ArrayList<Rule> pageRules = new ArrayList<>();
    private final HashSet<String> bad = new HashSet<>();
    private long[] hosts = new long[90000];
    private long[] hosts3 = new long[90000];
    private long[] hard = new long[60000];
    private long[] hard3 = new long[60000];
    private final HashMap<String, ArrayList<String>> byHost = new HashMap<>(40000);
    private final HashMap<String, ArrayList<String>> excHost = new HashMap<>();
    private final HashMap<String, ArrayList<String>> jsHost = new HashMap<>(12000);
    private final HashMap<String, ArrayList<String>> jsExc = new HashMap<>();
    private final HashMap<String, ArrayList<String>> genSimple = new HashMap<>(20000);
    private final ArrayList<String> genComplex = new ArrayList<>();
    private final HashSet<String> genExc = new HashSet<>();

    public static final class Cosmetic {
        public Set<String> exc;
        public final ArrayList<String> css = new ArrayList<>();
        public final ArrayList<String> proc = new ArrayList<>();
        public final ArrayList<String> js = new ArrayList<>();
        public boolean generic = true;
    }

    public static int guess(int i, int i2) {
        return (i2 << 14) | i;
    }

    static final class Rule {
        String[] deny;
        String[] exc;
        int flags;
        String[] inc;
        String pat;
        String raw;
        Pattern re;
        String[] to;
        int tri = -1;
        int types;

        Rule() {
        }
    }

    public static final class Result {
        public final boolean block;
        public final String rule;

        Result(boolean z, String str) {
            this.block = z;
            this.rule = str;
        }
    }

    static final class Cond {
        int off;
        final ArrayDeque<Boolean> st = new ArrayDeque<>();

        Cond() {
        }

        boolean skip(String str) {
            if (str.startsWith("!#if")) {
                boolean eval = eval(str.substring(4).trim());
                this.st.push(Boolean.valueOf(eval));
                if (eval) {
                    return true;
                }
                this.off++;
                return true;
            }
            if (!str.startsWith("!#else")) {
                if (!str.startsWith("!#endif")) {
                    return this.off > 0;
                }
                if (this.st.isEmpty() || this.st.pop().booleanValue()) {
                    return true;
                }
                this.off--;
                return true;
            }
            if (this.st.isEmpty()) {
                return true;
            }
            boolean booleanValue = this.st.pop().booleanValue();
            if (booleanValue) {
                this.off++;
            } else {
                this.off--;
            }
            this.st.push(Boolean.valueOf(!booleanValue));
            return true;
        }

        static boolean eval(String str) {
            for (String str2 : str.replace("(", TtmlNode.ANONYMOUS_REGION_ID).replace(")", TtmlNode.ANONYMOUS_REGION_ID).replace(" ", TtmlNode.ANONYMOUS_REGION_ID).split("\\|\\|")) {
                String[] split = str2.split("&&");
                int length = split.length;
                int i = 0;
                boolean z = true;
                while (i < length) {
                    String str3 = split[i];
                    boolean startsWith = str3.startsWith("!");
                    if (startsWith) {
                        str3 = str3.substring(1);
                    }
                    i++;
                    z = (str3.equals("ext_ublock") || str3.equals("env_chromium") || str3.equals("env_mobile") || str3.equals("cap_user_stylesheet") || str3.equals("true")) == startsWith ? false : z;
                }
                if (z) {
                    return true;
                }
            }
            return false;
        }
    }

    public void loadNetwork(BufferedReader bufferedReader, boolean z) throws IOException {
        this.strict = z;
        try {
            loadNetwork(bufferedReader);
        } finally {
            this.strict = false;
        }
    }

    public void loadNetwork(BufferedReader bufferedReader) throws IOException {
        Cond cond = new Cond();
        while (true) {
            String readLine = bufferedReader.readLine();
            if (readLine != null) {
                if (!readLine.isEmpty()) {
                    char charAt = readLine.charAt(0);
                    if (charAt == '!') {
                        cond.skip(readLine);
                    } else if (cond.off <= 0 && charAt != '[' && charAt != '#' && cosmeticAt(readLine) < 0) {
                        try {
                            addNetwork(readLine.trim());
                        } catch (RuntimeException e) {
                        }
                    }
                }
            } else {
                return;
            }
        }
    }

    public void loadCosmetic(BufferedReader bufferedReader) throws IOException {
        int cosmeticAt;
        Cond cond = new Cond();
        while (true) {
            String readLine = bufferedReader.readLine();
            if (readLine != null) {
                if (readLine.length() >= 4) {
                    if (readLine.charAt(0) == '!') {
                        cond.skip(readLine);
                    } else if (cond.off <= 0 && (cosmeticAt = cosmeticAt(readLine)) >= 0) {
                        try {
                            addCosmetic(readLine.trim(), cosmeticAt);
                        } catch (RuntimeException e) {
                        }
                    }
                }
            } else {
                return;
            }
        }
    }

    static int cosmeticAt(String str) {
        int indexOf = str.indexOf(35);
        while (indexOf >= 0 && indexOf + 1 < str.length()) {
            char charAt = str.charAt(indexOf + 1);
            if (charAt != '#') {
                if ((charAt != '@' && charAt != '?' && charAt != '$') || str.indexOf(35, indexOf + 1) <= 0 || str.indexOf(35, indexOf + 1) - indexOf > 4) {
                    indexOf = str.indexOf(35, indexOf + 1);
                } else {
                    return indexOf;
                }
            } else {
                return indexOf;
            }
        }
        return -1;
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:202:0x031f  */
    /* JADX WARN: Removed duplicated region for block: B:377:? A[RETURN, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:378:0x0116  */
    /* JADX WARN: Removed duplicated region for block: B:44:0x00ee  */
    /* JADX WARN: Removed duplicated region for block: B:46:0x00f2  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
    */
    void addNetwork(String str) {
        boolean z;
        int i;
        String str2;
        char c;
        int i2;
        int lastIndexOf;
        if (str.length() >= 3) {
            Rule rule = new Rule();
            rule.raw = str;
            String str3 = (str.startsWith("0.0.0.0 ") || str.startsWith("127.0.0.1 ")) ? "||" + str.substring(str.indexOf(32) + 1).trim() + "^" : str;
            if (str3.startsWith("@@")) {
                rule.flags |= 1;
                str3 = str3.substring(2);
            }
            int i3 = -1;
            boolean z2 = false;
            if (str3.startsWith("/") && (lastIndexOf = str3.lastIndexOf(47)) > 1 && ((lastIndexOf == str3.length() - 1 || str3.charAt(lastIndexOf + 1) == '$') && RXCH.matcher(str3.substring(1, lastIndexOf)).find())) {
                z2 = true;
                if (lastIndexOf + 1 < str3.length()) {
                    i3 = lastIndexOf + 1;
                    z = true;
                    i = (!z || (i3 = str3.lastIndexOf(36)) < 0 || (i3 != str3.length() + (-1) && (((isTok(str3.charAt(i3 + 1)) && str3.charAt(i3 + 1) != '%') || str3.charAt(i3 + 1) == '~' || str3.charAt(i3 + 1) == '_') && str3.charAt(Math.max(0, i3 + (-1))) != '\\'))) ? i3 : -1;
                    int i4 = 0;
                    int i5 = 0;
                    boolean z3 = i >= 0;
                    if (i >= 0) {
                        String substring = str3.substring(i + 1);
                        String substring2 = str3.substring(0, i);
                        String[] split = substring.split(",");
                        int length = split.length;
                        int i6 = 0;
                        while (i6 < length) {
                            String str4 = split[i6];
                            if (str4.isEmpty()) {
                                i2 = i5;
                            } else {
                                int indexOf = str4.indexOf(61);
                                String substring3 = indexOf > 0 ? str4.substring(indexOf + 1) : TtmlNode.ANONYMOUS_REGION_ID;
                                if (indexOf > 0) {
                                    str4 = str4.substring(0, indexOf);
                                }
                                boolean startsWith = str4.startsWith("~");
                                if (startsWith) {
                                    str4 = str4.substring(1);
                                }
                                int type = type(str4);
                                if (type == 0) {
                                    switch (str4.hashCode()) {
                                        case -2125185655:
                                            if (str4.equals("first-party")) {
                                                c = 3;
                                                break;
                                            }
                                            c = 65535;
                                            break;
                                        case -1326197564:
                                            if (str4.equals("domain")) {
                                                c = '\b';
                                                break;
                                            }
                                            c = 65535;
                                            break;
                                        case -1204560524:
                                            if (str4.equals("specifichide")) {
                                                c = 19;
                                                break;
                                            }
                                            c = 65535;
                                            break;
                                        case -991966464:
                                            if (str4.equals("third-party")) {
                                                c = 0;
                                                break;
                                            }
                                            c = 65535;
                                            break;
                                        case -776144932:
                                            if (str4.equals("redirect")) {
                                                c = 20;
                                                break;
                                            }
                                            c = 65535;
                                            break;
                                        case -622900659:
                                            if (str4.equals("redirect-rule")) {
                                                c = 23;
                                                break;
                                            }
                                            c = 65535;
                                            break;
                                        case -208525278:
                                            if (str4.equals("important")) {
                                                c = 6;
                                                break;
                                            }
                                            c = 65535;
                                            break;
                                        case -8255151:
                                            if (str4.equals("elemhide")) {
                                                c = 17;
                                                break;
                                            }
                                            c = 65535;
                                            break;
                                        case 95:
                                            if (str4.equals("_")) {
                                                c = 24;
                                                break;
                                            }
                                            c = 65535;
                                            break;
                                        case 1631:
                                            if (str4.equals("1p")) {
                                                c = 4;
                                                break;
                                            }
                                            c = 65535;
                                            break;
                                        case 1693:
                                            if (str4.equals("3p")) {
                                                c = 1;
                                                break;
                                            }
                                            c = 65535;
                                            break;
                                        case 3707:
                                            if (str4.equals("to")) {
                                                c = 11;
                                                break;
                                            }
                                            c = 65535;
                                            break;
                                        case 96673:
                                            if (str4.equals("all")) {
                                                c = '\f';
                                                break;
                                            }
                                            c = 65535;
                                            break;
                                        case 108273:
                                            if (str4.equals("mp4")) {
                                                c = 22;
                                                break;
                                            }
                                            c = 65535;
                                            break;
                                        case 3151786:
                                            if (str4.equals("from")) {
                                                c = '\t';
                                                break;
                                            }
                                            c = 65535;
                                            break;
                                        case 96477991:
                                            if (str4.equals("ehide")) {
                                                c = 16;
                                                break;
                                            }
                                            c = 65535;
                                            break;
                                        case 96634189:
                                            if (str4.equals("empty")) {
                                                c = 21;
                                                break;
                                            }
                                            c = 65535;
                                            break;
                                        case 98325033:
                                            if (str4.equals("ghide")) {
                                                c = 14;
                                                break;
                                            }
                                            c = 65535;
                                            break;
                                        case 109407285:
                                            if (str4.equals("shide")) {
                                                c = 18;
                                                break;
                                            }
                                            c = 65535;
                                            break;
                                        case 1100161945:
                                            if (str4.equals("generichide")) {
                                                c = 15;
                                                break;
                                            }
                                            c = 65535;
                                            break;
                                        case 1794692840:
                                            if (str4.equals("strict1p")) {
                                                c = 5;
                                                break;
                                            }
                                            c = 65535;
                                            break;
                                        case 1794692902:
                                            if (str4.equals("strict3p")) {
                                                c = 2;
                                                break;
                                            }
                                            c = 65535;
                                            break;
                                        case 1818564152:
                                            if (str4.equals("match-case")) {
                                                c = 7;
                                                break;
                                            }
                                            c = 65535;
                                            break;
                                        case 1971555517:
                                            if (str4.equals("denyallow")) {
                                                c = '\n';
                                                break;
                                            }
                                            c = 65535;
                                            break;
                                        case 2088529853:
                                            if (str4.equals("badfilter")) {
                                                c = '\r';
                                                break;
                                            }
                                            c = 65535;
                                            break;
                                        default:
                                            c = 65535;
                                            break;
                                    }
                                    switch (c) {
                                        case 0:
                                        case 1:
                                        case 2:
                                            rule.flags = (startsWith ? 4 : 2) | rule.flags;
                                            i2 = i5;
                                            break;
                                        case 3:
                                        case 4:
                                        case 5:
                                            rule.flags = (startsWith ? 2 : 4) | rule.flags;
                                            i2 = i5;
                                            break;
                                        case 6:
                                            rule.flags |= 8;
                                            i2 = i5;
                                            break;
                                        case 7:
                                            rule.flags |= 1024;
                                            i2 = i5;
                                            break;
                                        case '\b':
                                        case C.USAGE_NOTIFICATION_COMMUNICATION_DELAYED /* 9 */:
                                            domains(rule, substring3);
                                            i2 = i5;
                                            break;
                                        case '\n':
                                            rule.deny = substring3.split("\\|");
                                            i2 = i5;
                                            break;
                                        case C.USAGE_ASSISTANCE_ACCESSIBILITY /* 11 */:
                                            rule.to = substring3.split("\\|");
                                            i2 = i5;
                                            break;
                                        case '\f':
                                            i4 |= 8191;
                                            rule.flags |= 4096;
                                            i2 = i5;
                                            break;
                                        case C.USAGE_ASSISTANCE_SONIFICATION /* 13 */:
                                            synchronized (this.bad) {
                                                this.bad.add(str.replace(",badfilter", TtmlNode.ANONYMOUS_REGION_ID).replace("$badfilter,", "$").replace("$badfilter", TtmlNode.ANONYMOUS_REGION_ID));
                                            }
                                            return;
                                        case 14:
                                        case TsExtractor.TS_STREAM_TYPE_AAC_ADTS /* 15 */:
                                            rule.flags |= 256;
                                            i2 = i5;
                                            break;
                                        case 16:
                                        case TsExtractor.TS_STREAM_TYPE_AAC_LATM /* 17 */:
                                            rule.flags |= 768;
                                            i2 = i5;
                                            break;
                                        case 18:
                                        case 19:
                                            rule.flags |= 2048;
                                            i2 = i5;
                                            break;
                                        case 20:
                                        case TsExtractor.TS_STREAM_TYPE_ID3 /* 21 */:
                                        case 22:
                                            i2 = i5;
                                            break;
                                        case 23:
                                            rule.flags |= 128;
                                            i2 = i5;
                                            break;
                                        case RendererCapabilities.ADAPTIVE_SUPPORT_MASK /* 24 */:
                                            i2 = i5;
                                            break;
                                        default:
                                            return;
                                    }
                                } else if (startsWith) {
                                    i2 = i5 | type;
                                } else {
                                    i4 |= type;
                                    i2 = i5;
                                }
                            }
                            i6++;
                            i5 = i2;
                        }
                        str3 = substring2;
                    }
                    if ((rule.flags & 128) != 0) {
                        if ((i4 & 2048) != 0) {
                            rule.flags |= 4096;
                        }
                        rule.types = i4 != 0 ? i4 : (i5 ^ (-1)) & NET;
                        if ((rule.flags & 2816) != 0 && i4 == 0) {
                            rule.types = 0;
                        }
                        if (!z && str3.startsWith("||") && str3.endsWith("^") && (rule.flags & (-3)) == 0 && i4 == 0 && i5 == 0 && rule.inc == null && rule.exc == null && rule.deny == null && rule.to == null) {
                            String substring4 = str3.substring(2, str3.length() - 1);
                            if (plainHost(substring4)) {
                                this.netCount++;
                                if (this.strict && (rule.flags & (-3)) == 0) {
                                    if (rule.flags != 0) {
                                        if (this.hard3N == this.hard3.length) {
                                            this.hard3 = Arrays.copyOf(this.hard3, this.hard3N * 2);
                                        }
                                        long[] jArr = this.hard3;
                                        int i7 = this.hard3N;
                                        this.hard3N = i7 + 1;
                                        jArr[i7] = h64(substring4.toLowerCase());
                                        return;
                                    }
                                    if (this.hardN == this.hard.length) {
                                        this.hard = Arrays.copyOf(this.hard, this.hardN * 2);
                                    }
                                    long[] jArr2 = this.hard;
                                    int i8 = this.hardN;
                                    this.hardN = i8 + 1;
                                    jArr2[i8] = h64(substring4.toLowerCase());
                                    return;
                                }
                                if (rule.flags != 0) {
                                    if (this.host3N == this.hosts3.length) {
                                        this.hosts3 = Arrays.copyOf(this.hosts3, this.host3N * 2);
                                    }
                                    long[] jArr3 = this.hosts3;
                                    int i9 = this.host3N;
                                    this.host3N = i9 + 1;
                                    jArr3[i9] = h64(substring4.toLowerCase());
                                    return;
                                }
                                if (this.hostN == this.hosts.length) {
                                    this.hosts = Arrays.copyOf(this.hosts, this.hostN * 2);
                                }
                                long[] jArr4 = this.hosts;
                                int i10 = this.hostN;
                                this.hostN = i10 + 1;
                                jArr4[i10] = h64(substring4.toLowerCase());
                                return;
                            }
                        }
                        if (z) {
                            rule.re = Pattern.compile(str3.substring(1, str3.lastIndexOf(47)), (rule.flags & 1024) != 0 ? 0 : 2);
                            rule.pat = TtmlNode.ANONYMOUS_REGION_ID;
                            str2 = str3;
                        } else {
                            if (str3.startsWith("||")) {
                                rule.flags |= 16;
                                str3 = str3.substring(2);
                            } else if (str3.startsWith("|")) {
                                rule.flags |= 32;
                                str3 = str3.substring(1);
                            }
                            if (str3.endsWith("|")) {
                                rule.flags |= 64;
                                str3 = str3.substring(0, str3.length() - 1);
                            }
                            while (str3.startsWith("*") && (rule.flags & 48) == 0) {
                                str3 = str3.substring(1);
                            }
                            while (str3.endsWith("*") && (rule.flags & 64) == 0) {
                                str3 = str3.substring(0, str3.length() - 1);
                            }
                            if ((rule.flags & 1024) == 0) {
                                str3 = str3.toLowerCase();
                            }
                            rule.pat = str3;
                            if (str3.isEmpty() && rule.inc == null && rule.to == null && z3) {
                                return;
                            } else {
                                str2 = str3;
                            }
                        }
                        if (!z && (str2.isEmpty() || str2.equals("^") || str2.equals(".") || str2.equals("http") || str2.equals("http:") || str2.equals("https:") || str2.equals("http://") || str2.equals("https://"))) {
                            rule.flags |= F_BROAD;
                        }
                        if ((rule.flags & 1) == 0 && (this.strict || (rule.flags & F_BROAD) != 0 || (z && str2.startsWith("/^(?!")))) {
                            rule.flags |= F_HARD;
                        }
                        this.netCount++;
                        if ((rule.flags & 2816) == 0) {
                            if ((rule.flags & 1) != 0 && (i4 & 2048) != 0) {
                                this.pageRules.add(rule);
                            }
                            int ruleToken = z ? 0 : ruleToken(rule);
                            if (ruleToken != 0) {
                                ArrayList<Rule> arrayList = this.idx.get(Integer.valueOf(ruleToken));
                                if (arrayList == null) {
                                    arrayList = new ArrayList<>(2);
                                    this.idx.put(Integer.valueOf(ruleToken), arrayList);
                                }
                                arrayList.add(rule);
                                return;
                            }
                            rule.tri = tri(z ? rxLiteral(str2.substring(1, str2.lastIndexOf(47))) : literal(rule.pat));
                            if (rule.inc == null) {
                                this.noToken.add(rule);
                                return;
                            }
                            for (String str5 : rule.inc) {
                                if (str5.endsWith(".*") || str5.startsWith("/")) {
                                    this.noToken.add(rule);
                                    return;
                                }
                            }
                            for (String str6 : rule.inc) {
                                ArrayList<Rule> arrayList2 = this.noTokenBy.get(str6);
                                if (arrayList2 == null) {
                                    HashMap<String, ArrayList<Rule>> hashMap = this.noTokenBy;
                                    arrayList2 = new ArrayList<>(2);
                                    hashMap.put(str6, arrayList2);
                                }
                                arrayList2.add(rule);
                            }
                            return;
                        }
                        this.pageRules.add(rule);
                        return;
                    }
                    return;
                }
            }
            z = z2;
            if (z) {
            }
            int i42 = 0;
            int i52 = 0;
            if (i >= 0) {
            }
            if (i >= 0) {
            }
            if ((rule.flags & 128) != 0) {
            }
        }
    }

    static int type(String str) {
        switch (str) {
            case "script":
                return 1;
            case "image":
            case "background":
                return 2;
            case "stylesheet":
            case "css":
                return 4;
            case "xmlhttprequest":
            case "xhr":
                return 8;
            case "subdocument":
            case "frame":
                return 16;
            case "media":
                return 32;
            case "font":
                return 64;
            case "ping":
            case "beacon":
                return 128;
            case "websocket":
                return 256;
            case "other":
                return 512;
            case "object":
            case "object-subrequest":
                return 1024;
            case "document":
            case "doc":
                return 2048;
            case "popup":
            case "popunder":
                return 4096;
            default:
                return 0;
        }
    }

    static void domains(Rule rule, String str) {
        ArrayList arrayList = new ArrayList();
        ArrayList arrayList2 = new ArrayList();
        for (String str2 : str.toLowerCase().split("\\|")) {
            if (str2.startsWith("~")) {
                arrayList2.add(str2.substring(1));
            } else if (!str2.isEmpty()) {
                arrayList.add(str2);
            }
        }
        if (!arrayList.isEmpty()) {
            rule.inc = (String[]) arrayList.toArray(new String[0]);
        }
        if (!arrayList2.isEmpty()) {
            rule.exc = (String[]) arrayList2.toArray(new String[0]);
        }
    }

    static boolean plainHost(String str) {
        for (int i = 0; i < str.length(); i++) {
            char charAt = str.charAt(i);
            if (!isTok(charAt) && charAt != '.' && charAt != '-' && charAt != '_') {
                return false;
            }
        }
        return str.length() > 2 && str.indexOf(46) > 0;
    }

    static boolean isTok(char c) {
        return (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '%' || (c >= 'A' && c <= 'Z');
    }

    static int ruleToken(Rule rule) {
        String lowerCase = rule.pat.toLowerCase();
        int length = lowerCase.length();
        int i = 0;
        int i2 = 0;
        int i3 = 0;
        while (i < length) {
            if (isTok(lowerCase.charAt(i))) {
                int i4 = 7;
                int i5 = i;
                while (i5 < length && isTok(lowerCase.charAt(i5))) {
                    i4 = (i4 * 31) + lowerCase.charAt(i5);
                    i5++;
                }
                boolean z = i > 0 ? lowerCase.charAt(i + (-1)) != '*' : (rule.flags & 48) != 0;
                boolean z2 = i5 < length ? lowerCase.charAt(i5) != '*' : (rule.flags & 64) != 0;
                int i6 = i5 - i;
                if (z && z2 && i6 > 1) {
                    String substring = lowerCase.substring(i, i5);
                    if (substring.equals("http") || substring.equals("https") || substring.equals("www") || substring.equals("com") || substring.equals("js") || substring.equals("net")) {
                        i6 = 1;
                    }
                    if (i6 > i2) {
                        if (i4 == 0) {
                            i4 = 1;
                        }
                        i = i5;
                        i2 = i6;
                        i3 = i4;
                    }
                }
                i6 = i2;
                i4 = i3;
                i = i5;
                i2 = i6;
                i3 = i4;
            } else {
                i++;
            }
        }
        return i3;
    }

    private static int tri3(char c, char c2, char c3) {
        return ((c * 961) + (c2 * 31) + c3) & 16383;
    }

    static int tri(String str) {
        if (str == null || str.length() < 3) {
            return -1;
        }
        String lowerCase = str.toLowerCase(Locale.ROOT);
        int length = (lowerCase.length() - 3) / 2;
        return tri3(lowerCase.charAt(length), lowerCase.charAt(length + 1), lowerCase.charAt(length + 2));
    }

    static long[] tris(String str) {
        long[] jArr = new long[256];
        for (int i = 2; i < str.length(); i++) {
            int tri3 = tri3(str.charAt(i - 2), str.charAt(i - 1), str.charAt(i));
            int i2 = tri3 >> 6;
            jArr[i2] = jArr[i2] | (1 << (tri3 & 63));
        }
        return jArr;
    }

    private static String better(String str, String str2) {
        if (str2.startsWith("https://")) {
            str2 = str2.substring(8);
        } else if (str2.startsWith("http")) {
            str2 = str2.substring(4);
        }
        if (str2.startsWith("://")) {
            str2 = str2.substring(3);
        }
        return str2.length() > str.length() ? str2 : str;
    }

    static String literal(String str) {
        String str2 = TtmlNode.ANONYMOUS_REGION_ID;
        for (String str3 : str.split("[*^]+")) {
            str2 = better(str2, str3);
        }
        return str2;
    }

    static String rxLiteral(String str) {
        String str2 = TtmlNode.ANONYMOUS_REGION_ID;
        StringBuilder sb = new StringBuilder();
        int length = str.length();
        int i = 0;
        while (i < length) {
            char charAt = str.charAt(i);
            if (charAt == '|') {
                return null;
            }
            if (charAt == '\\') {
                i++;
                if (i >= length) {
                    return null;
                }
                char charAt2 = str.charAt(i);
                if (!isTok(charAt2) || charAt2 == '%') {
                    sb.append(charAt2);
                } else {
                    if (charAt2 == 'x' || charAt2 == 'u' || charAt2 == 'c' || charAt2 == 'p' || charAt2 == 'P' || charAt2 == 'Q' || charAt2 == 'k') {
                        return null;
                    }
                    str2 = better(str2, sb.toString());
                    sb.setLength(0);
                }
            } else if (charAt == '[') {
                str2 = better(str2, sb.toString());
                sb.setLength(0);
                i = skipClass(str, i);
                if (i < 0) {
                    return null;
                }
            } else if (charAt == '(') {
                String better = better(str2, sb.toString());
                sb.setLength(0);
                int i2 = 0;
                while (true) {
                    if (i >= length) {
                        str2 = better;
                        break;
                    }
                    char charAt3 = str.charAt(i);
                    if (charAt3 != '\\') {
                        if (charAt3 != '[') {
                            if (charAt3 != '(') {
                                if (charAt3 == ')' && i2 - 1 == 0) {
                                    str2 = better;
                                    break;
                                }
                            } else {
                                i2++;
                            }
                        } else {
                            i = skipClass(str, i);
                            if (i < 0) {
                                return null;
                            }
                        }
                    } else {
                        i++;
                    }
                    i++;
                }
            } else if (charAt == '*' || charAt == '?' || charAt == '{') {
                if (sb.length() > 0) {
                    sb.setLength(sb.length() - 1);
                }
                str2 = better(str2, sb.toString());
                sb.setLength(0);
                if (charAt == '{' && (i = str.indexOf(125, i)) < 0) {
                    return null;
                }
            } else if (charAt == '+' || charAt == '.' || charAt == '^' || charAt == '$') {
                str2 = better(str2, sb.toString());
                sb.setLength(0);
            } else {
                sb.append(charAt);
            }
            i++;
        }
        return better(str2, sb.toString());
    }

    private static int skipClass(String str, int i) {
        int i2 = i + 1;
        if (i2 < str.length() && str.charAt(i2) == '^') {
            i2++;
        }
        if (i2 < str.length() && str.charAt(i2) == ']') {
            i2++;
        }
        while (i2 < str.length()) {
            char charAt = str.charAt(i2);
            if (charAt == '\\') {
                i2++;
            } else if (charAt == ']') {
                return i2;
            }
            i2++;
        }
        return -1;
    }

    static long h64(String str) {
        return h64(str, 0, str.length());
    }

    static long h64(String str, int i, int i2) {
        long j = -3750763034362895579L;
        while (i < i2) {
            j = (j ^ str.charAt(i)) * 1099511628211L;
            i++;
        }
        return j;
    }

    public void finishNetwork() {
        this.hosts = Arrays.copyOf(this.hosts, this.hostN);
        Arrays.sort(this.hosts);
        this.hosts3 = Arrays.copyOf(this.hosts3, this.host3N);
        Arrays.sort(this.hosts3);
        this.hard = Arrays.copyOf(this.hard, this.hardN);
        Arrays.sort(this.hard);
        this.hard3 = Arrays.copyOf(this.hard3, this.hard3N);
        Arrays.sort(this.hard3);
        if (!this.bad.isEmpty()) {
            Iterator<ArrayList<Rule>> it = this.idx.values().iterator();
            while (it.hasNext()) {
                drop(it.next());
            }
            Iterator<ArrayList<Rule>> it2 = this.noTokenBy.values().iterator();
            while (it2.hasNext()) {
                drop(it2.next());
            }
            drop(this.noToken);
            drop(this.pageRules);
        }
    }

    private void drop(ArrayList<Rule> arrayList) {
        for (int size = arrayList.size() - 1; size >= 0; size--) {
            if (this.bad.contains(arrayList.get(size).raw)) {
                arrayList.remove(size);
            }
        }
    }

    public Result check(String str, String str2, int i) {
        return check(str, str2, i, true);
    }

    /* JADX WARN: Removed duplicated region for block: B:113:0x01d3  */
    /* JADX WARN: Removed duplicated region for block: B:118:0x0118 A[SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:125:0x01e9 A[EDGE_INSN: B:125:0x01e9->B:126:0x01e9 BREAK  A[LOOP:4: B:93:0x0104->B:100:0x0118], SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:95:0x010a  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
    */
    public Result check(String str, String str2, int i, boolean z) {
        String str3;
        ArrayList<Rule> arrayList;
        int i2;
        int i3;
        int i4;
        int i5;
        Rule rule;
        Rule rule2;
        String lowerCase = str.length() > 4096 ? str.substring(0, 4096).toLowerCase(Locale.ROOT) : str.toLowerCase(Locale.ROOT);
        String host = host(lowerCase);
        if (host.isEmpty()) {
            return PASS;
        }
        boolean z2 = (str2 == null || str2.isEmpty() || site(host).equals(site(str2))) ? false : true;
        long[] tris = tris(lowerCase);
        Rule rule3 = null;
        Rule rule4 = null;
        if ((i & NET) != 0) {
            int i6 = 0;
            while (i6 >= 0) {
                long h64 = h64(host, i6, host.length());
                if (Arrays.binarySearch(this.hosts, h64) >= 0 || ((z2 && Arrays.binarySearch(this.hosts3, h64) >= 0) || (z && (Arrays.binarySearch(this.hard, h64) >= 0 || (z2 && Arrays.binarySearch(this.hard3, h64) >= 0))))) {
                    str3 = "||" + host.substring(i6) + "^";
                    break;
                }
                i6 = host.indexOf(46, i6);
                if (i6 >= 0) {
                    i6++;
                }
            }
        }
        str3 = null;
        int length = lowerCase.length();
        String str4 = str2 == null ? TtmlNode.ANONYMOUS_REGION_ID : str2;
        int i7 = 0;
        int i8 = str4.isEmpty() ? -1 : 0;
        while (i7 <= length) {
            if (i7 != length) {
                if (isTok(lowerCase.charAt(i7))) {
                    int i9 = 7;
                    while (true) {
                        i5 = i7;
                        if (i5 >= length || !isTok(lowerCase.charAt(i5))) {
                            break;
                        }
                        i7 = i5 + 1;
                        i9 = (i9 * 31) + lowerCase.charAt(i5);
                    }
                    HashMap<Integer, ArrayList<Rule>> hashMap = this.idx;
                    if (i9 == 0) {
                        i9 = 1;
                    }
                    arrayList = hashMap.get(Integer.valueOf(i9));
                    if (arrayList == null) {
                        i7 = i5;
                    } else if (i5 == length) {
                        int i10 = 0;
                        while (i10 < arrayList.size()) {
                            Rule rule5 = arrayList.get(i10);
                            if (z || (rule5.flags & F_HARD) == 0) {
                                if (test(rule5, str, lowerCase, host, str2, i, z2)) {
                                    if ((rule5.flags & 1) != 0) {
                                        rule = rule5;
                                        rule2 = rule3;
                                    } else if (rule3 == null || (rule5.flags & 8) != 0) {
                                        rule = rule4;
                                        rule2 = rule5;
                                    }
                                }
                                rule = rule4;
                                rule2 = rule3;
                            } else {
                                rule = rule4;
                                rule2 = rule3;
                            }
                            i10++;
                            rule4 = rule;
                            rule3 = rule2;
                        }
                        i7 = i5;
                    } else {
                        i2 = i5;
                        i3 = 0;
                        while (true) {
                            i4 = i3;
                            if (i4 < arrayList.size()) {
                            }
                            i3 = i4 + 1;
                        }
                        i7 = i2;
                    }
                } else {
                    i7++;
                }
            } else {
                if (i8 >= 0) {
                    ArrayList<Rule> arrayList2 = this.noTokenBy.get(str4.substring(i8));
                    int indexOf = str4.indexOf(46, i8);
                    if (indexOf >= 0) {
                        indexOf++;
                    }
                    if (arrayList2 == null) {
                        i8 = indexOf;
                    } else {
                        arrayList = arrayList2;
                        i2 = i7;
                        i8 = indexOf;
                    }
                } else {
                    arrayList = this.noToken;
                    i2 = i7 + 1;
                }
                i3 = 0;
                while (true) {
                    i4 = i3;
                    if (i4 < arrayList.size()) {
                        break;
                    }
                    Rule rule6 = arrayList.get(i4);
                    if ((z || (rule6.flags & F_HARD) == 0) && (rule6.tri < 0 || (tris[rule6.tri >> 6] & (1 << (rule6.tri & 63))) != 0)) {
                        boolean z3 = (rule6.flags & 1) != 0;
                        if (!z3) {
                            if (rule3 != null && (rule6.flags & 8) == 0) {
                            }
                            if (test(rule6, str, lowerCase, host, str2, i, z2)) {
                            }
                        } else {
                            if (rule4 != null) {
                            }
                            if (test(rule6, str, lowerCase, host, str2, i, z2)) {
                                if (z3) {
                                    rule4 = rule6;
                                } else {
                                    rule3 = rule6;
                                }
                            }
                        }
                    }
                    i3 = i4 + 1;
                }
                i7 = i2;
            }
        }
        return (rule3 == null || (rule3.flags & 8) == 0) ? rule4 != null ? new Result(false, rule4.raw) : rule3 != null ? new Result(true, rule3.raw) : str3 != null ? new Result(true, str3) : PASS : new Result(true, rule3.raw);
    }

    public Result checkPage(String str, String str2, boolean z) {
        return checkPage(str, str2, z, true);
    }

    public Result checkPage(String str, String str2, boolean z, boolean z2) {
        Result check = check(str, str2, z ? 6144 : 2048, z2);
        return (!check.block && check.rule == null && z) ? check(str, str2, 16, z2) : check;
    }

    private static boolean test(Rule rule, String str, String str2, String str3, String str4, int i, boolean z) {
        int i2 = i >>> 14;
        int i3 = i & 16383;
        if ((rule.types & i3) == 0) {
            return false;
        }
        if ((rule.flags & F_BROAD) != 0 && (rule.types & i3) != i3 && (i2 & rule.types) == 0) {
            return false;
        }
        if ((rule.flags & 2) != 0 && !z) {
            return false;
        }
        if ((rule.flags & 4) != 0 && z) {
            return false;
        }
        if (rule.inc != null && !inList(str4, rule.inc)) {
            return false;
        }
        if (rule.exc != null && inList(str4, rule.exc)) {
            return false;
        }
        if (rule.deny != null && inList(str3, rule.deny)) {
            return false;
        }
        if (rule.to == null || inList(str3, rule.to)) {
            return matches(rule, str, str2, str3);
        }
        return false;
    }

    static boolean matches(Rule rule, String str, String str2, String str3) {
        int i;
        if (rule.re != null) {
            return rule.re.matcher(str).find();
        }
        if ((rule.flags & 1024) == 0) {
            str = str2;
        }
        String str4 = rule.pat;
        if (str4.isEmpty()) {
            return true;
        }
        boolean z = (rule.flags & 64) != 0;
        if ((rule.flags & 32) != 0) {
            return glob(str4, 0, str, 0, z);
        }
        if ((rule.flags & 16) != 0) {
            int indexOf = str.indexOf("://");
            int i2 = indexOf < 0 ? 0 : indexOf + 3;
            int length = str3.length() + i2;
            int indexOf2 = str.indexOf(64, i2);
            if (indexOf2 <= 0 || indexOf2 >= str.indexOf(47, i2)) {
                i = i2;
            } else {
                i = indexOf2 + 1;
                length = str3.length() + i;
            }
            while (i < length && i < str.length()) {
                if (glob(str4, 0, str, i, z)) {
                    return true;
                }
                int indexOf3 = str.indexOf(46, i);
                if (indexOf3 < 0) {
                    break;
                }
                i = indexOf3 + 1;
            }
            return false;
        }
        char charAt = str4.charAt(0);
        int i3 = 0;
        while (i3 < str.length()) {
            if (charAt != '^' && (i3 = str.indexOf(charAt, i3)) < 0) {
                return false;
            }
            if (glob(str4, 0, str, i3, z)) {
                return true;
            }
            i3++;
        }
        return false;
    }

    static boolean sep(char c) {
        return (c < 'a' || c > 'z') && (c < 'A' || c > 'Z') && !((c >= '0' && c <= '9') || c == '_' || c == '-' || c == '.' || c == '%' || c > 127);
    }

    static boolean glob(String str, int i, String str2, int i2, boolean z) {
        int length = str.length();
        int length2 = str2.length();
        int i3 = 0;
        int i4 = -1;
        int i5 = i2;
        while (true) {
            if (i != length) {
                char charAt = str.charAt(i);
                if (charAt == '*') {
                    int i6 = i + 1;
                    i3 = i5;
                    i4 = i6;
                    i = i6;
                } else if (i5 < length2) {
                    if (charAt == '^') {
                        if (sep(str2.charAt(i5))) {
                            i++;
                            i5++;
                        }
                    } else if (charAt == str2.charAt(i5)) {
                        i++;
                        i5++;
                    }
                } else if (charAt == '^' && i == length - 1) {
                    return true;
                }
            } else if (!z || i5 == length2) {
                return true;
            }
            if (i4 < 0 || i3 >= length2) {
                break;
            }
            int i7 = i3 + 1;
            i3 = i7;
            i5 = i7;
            i = i4;
        }
        return false;
    }

    static boolean inList(String str, String[] strArr) {
        if (str == null || str.isEmpty()) {
            return false;
        }
        for (String str2 : strArr) {
            if (str2.endsWith(".*")) {
                String substring = str2.substring(0, str2.length() - 1);
                if (str.startsWith(substring) || str.contains("." + substring)) {
                    if (str.substring(substring.length() + str.indexOf(substring)).length() <= 7) {
                        return true;
                    }
                }
            } else if (str2.length() > 1 && str2.charAt(0) == '/') {
                try {
                    if (Pattern.compile(str2.substring(1, str2.length() - 1)).matcher(str).find()) {
                        return true;
                    }
                } catch (RuntimeException e) {
                }
            } else {
                if (str.equals(str2)) {
                    return true;
                }
                if (str.length() > str2.length() && str.endsWith(str2) && str.charAt((str.length() - str2.length()) - 1) == '.') {
                    return true;
                }
            }
        }
        return false;
    }

    public static String host(String str) {
        char charAt;
        int indexOf = str.indexOf("://");
        if (indexOf < 0) {
            return TtmlNode.ANONYMOUS_REGION_ID;
        }
        int i = indexOf + 3;
        int i2 = i;
        while (i2 < str.length() && (charAt = str.charAt(i2)) != '/' && charAt != '?' && charAt != '#') {
            i2++;
        }
        String substring = str.substring(i, i2);
        int lastIndexOf = substring.lastIndexOf(64);
        if (lastIndexOf >= 0) {
            substring = substring.substring(lastIndexOf + 1);
        }
        int indexOf2 = substring.indexOf(58);
        if (indexOf2 >= 0 && !substring.startsWith("[")) {
            substring = substring.substring(0, indexOf2);
        }
        return substring.toLowerCase(Locale.ROOT);
    }

    public static String site(String str) {
        int lastIndexOf;
        if (str == null) {
            return TtmlNode.ANONYMOUS_REGION_ID;
        }
        int lastIndexOf2 = str.lastIndexOf(46);
        if (lastIndexOf2 >= 0) {
            if ((lastIndexOf2 + 1 >= str.length() || !Character.isDigit(str.charAt(str.length() - 1))) && (lastIndexOf = str.lastIndexOf(46, lastIndexOf2 - 1)) >= 0) {
                if (str.length() - lastIndexOf2 != 3 || !SLD.contains(str.substring(lastIndexOf + 1, lastIndexOf2))) {
                    return str.substring(lastIndexOf + 1);
                }
                int lastIndexOf3 = str.lastIndexOf(46, lastIndexOf - 1);
                return lastIndexOf3 >= 0 ? str.substring(lastIndexOf3 + 1) : str;
            }
            return str;
        }
        return str;
    }

    void addCosmetic(String str, int i) {
        String substring = str.substring(0, i);
        int indexOf = str.indexOf(35, i + 1);
        String substring2 = str.substring(i, indexOf + 1);
        String trim = str.substring(indexOf + 1).trim();
        boolean z = substring2.indexOf(64) >= 0;
        if (substring2.indexOf(36) < 0 && !trim.isEmpty() && !trim.startsWith("^") && !trim.startsWith("%#")) {
            if (trim.startsWith("+js(")) {
                if (trim.endsWith(")")) {
                    String trim2 = trim.substring(4, trim.length() - 1).trim();
                    if (substring.isEmpty()) {
                        if (z) {
                            put(this.jsExc, TtmlNode.ANONYMOUS_REGION_ID, trim2);
                            return;
                        }
                        return;
                    }
                    String[] split = substring.split(",");
                    for (String str2 : split) {
                        String trim3 = str2.trim();
                        if (trim3.startsWith("~")) {
                            put(this.jsExc, trim3.substring(1), trim2);
                        } else {
                            put(z ? this.jsExc : this.jsHost, trim3, trim2);
                        }
                    }
                    this.cosCount++;
                    return;
                }
                return;
            }
            if (!trim.contains(":matches-css") && !trim.contains(":others(") && !trim.contains(":watch-attr(") && !trim.contains(":matches-attr(") && !trim.contains(":-abp-properties(") && !trim.contains(":min-text-length(") && !trim.contains(":matches-media(")) {
                this.cosCount++;
                if (substring.isEmpty()) {
                    if (z) {
                        this.genExc.add(trim);
                        return;
                    } else {
                        generic(trim);
                        return;
                    }
                }
                String[] split2 = substring.split(",");
                boolean z2 = false;
                for (String str3 : split2) {
                    String trim4 = str3.trim();
                    if (trim4.isEmpty() || trim4.charAt(0) == '/') {
                        if (!trim4.isEmpty()) {
                            z2 = true;
                        }
                    } else if (trim4.startsWith("~")) {
                        put(this.excHost, trim4.substring(1), trim);
                    } else {
                        put(z ? this.excHost : this.byHost, trim4, trim);
                        z2 = true;
                    }
                }
                if (z2 || z) {
                    return;
                }
                generic(trim);
            }
        }
    }

    private void generic(String str) {
        if (!procedural(str)) {
            char charAt = str.charAt(0);
            if (charAt == '.' || charAt == '#') {
                int i = 1;
                while (i < str.length() && ((isTok(str.charAt(i)) && str.charAt(i) != '%') || str.charAt(i) == '-' || str.charAt(i) == '_')) {
                    i++;
                }
                if (i > 1 && (i == str.length() || str.charAt(i) != '\\')) {
                    put(this.genSimple, str.substring(0, i), str);
                    return;
                }
            }
            this.genComplex.add(str);
        }
    }

    static boolean procedural(String str) {
        return str.contains(":has-text(") || str.contains(":contains(") || str.contains(":-abp-contains(") || str.contains(":upward(") || str.contains(":style(") || str.contains(":remove()") || str.contains(":xpath(") || str.contains(":remove-attr(") || str.contains(":remove-class(") || str.contains(":matches-path(");
    }

    private static void put(HashMap<String, ArrayList<String>> hashMap, String str, String str2) {
        ArrayList<String> arrayList = hashMap.get(str);
        if (arrayList == null) {
            arrayList = new ArrayList<>(2);
            hashMap.put(str, arrayList);
        }
        arrayList.add(str2);
    }

    private static void collect(HashMap<String, ArrayList<String>> hashMap, String str, Collection<String> collection) {
        ArrayList<String> arrayList;
        int i = 0;
        while (i >= 0) {
            String substring = str.substring(i);
            ArrayList<String> arrayList2 = hashMap.get(substring);
            if (arrayList2 != null) {
                collection.addAll(arrayList2);
            }
            int lastIndexOf = substring.lastIndexOf(46);
            if (lastIndexOf > 0) {
                ArrayList<String> arrayList3 = hashMap.get(substring.substring(0, lastIndexOf) + ".*");
                if (arrayList3 != null) {
                    collection.addAll(arrayList3);
                }
                int lastIndexOf2 = substring.lastIndexOf(46, lastIndexOf - 1);
                if (lastIndexOf2 > 0 && substring.length() - lastIndexOf2 <= 7 && (arrayList = hashMap.get(substring.substring(0, lastIndexOf2) + ".*")) != null) {
                    collection.addAll(arrayList);
                }
            }
            int indexOf = str.indexOf(46, i);
            if (indexOf >= 0) {
                indexOf++;
            }
            i = indexOf;
        }
    }

    int pageFlags(String str, String str2) {
        String lowerCase = str.toLowerCase(Locale.ROOT);
        int i = 0;
        for (int i2 = 0; i2 < this.pageRules.size(); i2++) {
            Rule rule = this.pageRules.get(i2);
            if ((rule.flags & 1) != 0 && ((rule.inc == null || inList(str2, rule.inc)) && ((rule.exc == null || !inList(str2, rule.exc)) && matches(rule, str, lowerCase, str2)))) {
                i |= rule.flags & 2816;
                if ((rule.types & 2048) != 0) {
                    i |= ExtractorMediaSource.DEFAULT_LOADING_CHECK_INTERVAL_BYTES;
                }
            }
        }
        return i;
    }

    public boolean pageAllowed(String str) {
        Object[] objArr = this.lastPage;
        if (objArr != null && objArr[0].equals(str)) {
            return ((Boolean) objArr[1]).booleanValue();
        }
        boolean z = (pageFlags(str, host(str)) & ExtractorMediaSource.DEFAULT_LOADING_CHECK_INTERVAL_BYTES) != 0;
        this.lastPage = new Object[]{str, Boolean.valueOf(z)};
        return z;
    }

    public Cosmetic cosmetic(String str, boolean z, boolean z2) {
        Cosmetic cosmetic = new Cosmetic();
        String host = host(str);
        int pageFlags = pageFlags(str, host);
        HashSet hashSet = new HashSet();
        collect(this.excHost, host, hashSet);
        cosmetic.exc = hashSet;
        if (z2) {
            LinkedHashSet linkedHashSet = new LinkedHashSet();
            collect(this.jsHost, host, linkedHashSet);
            HashSet hashSet2 = new HashSet();
            collect(this.jsExc, host, hashSet2);
            if (this.jsExc.containsKey(TtmlNode.ANONYMOUS_REGION_ID)) {
                hashSet2.addAll(this.jsExc.get(TtmlNode.ANONYMOUS_REGION_ID));
            }
            if (hashSet2.contains(TtmlNode.ANONYMOUS_REGION_ID)) {
                linkedHashSet.clear();
            }
            linkedHashSet.removeAll(hashSet2);
            cosmetic.js.addAll(linkedHashSet);
        }
        cosmetic.generic = z && (pageFlags & 256) == 0;
        if (z && (pageFlags & 512) == 0) {
            LinkedHashSet linkedHashSet2 = new LinkedHashSet();
            collect(this.byHost, host, linkedHashSet2);
            linkedHashSet2.removeAll(hashSet);
            linkedHashSet2.removeAll(this.genExc);
            Iterator it = linkedHashSet2.iterator();
            while (it.hasNext()) {
                String str2 = (String) it.next();
                if (procedural(str2)) {
                    cosmetic.proc.add(str2);
                } else {
                    cosmetic.css.add(str2);
                }
            }
        } else {
            cosmetic.generic = false;
        }
        return cosmetic;
    }

    public synchronized String genericComplex(Set<String> set) {
        String sb;
        StringBuilder sb2 = new StringBuilder();
        if (!set.isEmpty() || this.genComplexJoined == null) {
            Iterator<String> it = this.genComplex.iterator();
            while (it.hasNext()) {
                String next = it.next();
                if (!this.genExc.contains(next) && !set.contains(next)) {
                    sb2.append(next).append("{display:none!important}\n");
                }
            }
            if (set.isEmpty()) {
                this.genComplexJoined = sb2.toString();
            }
            sb = sb2.toString();
        } else {
            sb = this.genComplexJoined;
        }
        return sb;
    }

    public String genericFor(String[] strArr, Set<String> set) {
        StringBuilder sb = new StringBuilder();
        for (String str : strArr) {
            ArrayList<String> arrayList = this.genSimple.get(str);
            if (arrayList != null) {
                Iterator<String> it = arrayList.iterator();
                while (it.hasNext()) {
                    String next = it.next();
                    if (!this.genExc.contains(next) && !set.contains(next)) {
                        sb.append(next).append("{display:none!important}\n");
                    }
                }
            }
        }
        return sb.toString();
    }
}