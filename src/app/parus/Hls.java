package app.parus;

import java.io.IOException;
import java.net.URL;
import java.util.*;
import java.util.regex.*;

/** Разбор плейлистов HLS (m3u8). */
public class Hls {
    public static class Variant { public String url, audioUrl, res = "", name = ""; public int height; public long bw; }
    public static class Seg { public String url, keyUrl; public byte[] iv; public long off = -1, len = -1; public double dur; public boolean init; }
    public ArrayList<Variant> variants = new ArrayList<Variant>();
    public ArrayList<Seg> segs = new ArrayList<Seg>();
    public boolean live, drm, fmp4; public double duration; public String url;

    static final Pattern ATTR = Pattern.compile("([A-Z0-9-]+)=(\"[^\"]*\"|[^,]*)");
    static Map<String, String> attrs(String s) { Map<String, String> m = new HashMap<String, String>(); Matcher x = ATTR.matcher(s); while (x.find()) { String v = x.group(2); if (v.startsWith("\"")) v = v.substring(1, v.length() - 1); m.put(x.group(1), v); } return m; }

    public static Hls load(String url, Net.Hdr h) throws IOException { String[] f = new String[1]; String t = Net.text(url, h, 8 << 20, f); return parse(t, f[0]); }

    public static Hls parse(String t, String base) throws IOException {
        if (t.startsWith("\ufeff")) t = t.substring(1);
        if (!t.trim().startsWith("#EXTM3U")) throw new IOException("Это не плейлист HLS");
        Hls o = new Hls(); o.url = base; URL b = new URL(base);
        Map<String, String> audio = new HashMap<String, String>(), inf = null; Map<String, String> vAud = new IdentityHashMap<String, String>();
        long seq = 0, off = -1, len = -1, next = 0; double dur = 0; String key = null; byte[] iv = null; boolean end = false, vod = false, isMedia = false;
        ArrayList<String> groups = new ArrayList<String>();
        for (String l : t.split("\r?\n")) {
            l = l.trim(); if (l.isEmpty()) continue;
            if (l.startsWith("#EXT-X-STREAM-INF:")) inf = attrs(l.substring(18));
            else if (l.startsWith("#EXT-X-MEDIA:")) {
                Map<String, String> a = attrs(l.substring(13));
                if ("AUDIO".equals(a.get("TYPE")) && a.get("URI") != null) { String g = a.get("GROUP-ID"); if (!audio.containsKey(g) || "YES".equals(a.get("DEFAULT"))) audio.put(g, new URL(b, a.get("URI")).toString()); }
            }
            else if (l.startsWith("#EXT-X-MEDIA-SEQUENCE:")) seq = Long.parseLong(l.substring(22).trim());
            else if (l.startsWith("#EXTINF:")) { isMedia = true; String d = l.substring(8); int c = d.indexOf(','); if (c >= 0) d = d.substring(0, c); try { dur = Double.parseDouble(d.trim()); } catch (NumberFormatException e) { dur = 0; } }
            else if (l.startsWith("#EXT-X-BYTERANGE:")) { String[] p = l.substring(17).trim().split("@"); len = Long.parseLong(p[0]); off = p.length > 1 ? Long.parseLong(p[1]) : next; }
            else if (l.startsWith("#EXT-X-KEY:")) {
                Map<String, String> a = attrs(l.substring(11)); String m = a.get("METHOD"); key = null; iv = null;
                if ("AES-128".equals(m)) {
                    String f = a.get("KEYFORMAT"); if (f != null && !f.equals("identity")) o.drm = true;
                    key = new URL(b, a.get("URI")).toString(); String v = a.get("IV"); if (v != null) iv = hex(v);
                } else if (m != null && !"NONE".equals(m)) o.drm = true;
            }
            else if (l.startsWith("#EXT-X-MAP:")) {
                Map<String, String> a = attrs(l.substring(11)); Seg s = new Seg(); s.init = true; s.url = new URL(b, a.get("URI")).toString(); o.fmp4 = true; s.keyUrl = iv != null ? key : null; s.iv = iv;
                if (a.get("BYTERANGE") != null) { String[] p = a.get("BYTERANGE").split("@"); s.len = Long.parseLong(p[0]); s.off = p.length > 1 ? Long.parseLong(p[1]) : 0; }
                o.segs.add(s);
            }
            else if (l.startsWith("#EXT-X-ENDLIST")) end = true;
            else if (l.startsWith("#EXT-X-PLAYLIST-TYPE:VOD")) vod = true;
            else if (l.charAt(0) != '#') {
                String u = new URL(b, l).toString();
                if (inf != null) {
                    Variant v = new Variant(); v.url = u; if (inf.get("RESOLUTION") != null) { v.res = inf.get("RESOLUTION"); try { String[] wh = v.res.split("x"); v.height = Math.min(Integer.parseInt(wh[0]), Integer.parseInt(wh[1])); } catch (Exception ignored) { } }
                    try { v.bw = Long.parseLong(inf.get("BANDWIDTH")); } catch (Exception ignored) { }
                    v.name = v.height > 0 ? v.height + "p" : v.bw > 0 ? v.bw / 1000 + " кбит/с" : "видео";
                    groups.add(inf.get("AUDIO")); o.variants.add(v); inf = null;
                } else if (isMedia) {
                    Seg s = new Seg(); s.url = u; s.dur = dur; o.duration += dur; s.keyUrl = key;
                    if (key != null) s.iv = iv != null ? iv : seqIv(seq);
                    if (len >= 0) { s.off = off; s.len = len; next = off + len; } off = len = -1;
                    o.segs.add(s); seq++;
                }
            }
        }
        for (int i = 0; i < o.variants.size(); i++) o.variants.get(i).audioUrl = audio.get(groups.get(i));
        Collections.sort(o.variants, new Comparator<Variant>() { public int compare(Variant a, Variant c) { return a.height != c.height ? c.height - a.height : Long.compare(c.bw, a.bw); } });
        for (int i = o.variants.size() - 1; i > 0; i--) if (o.variants.get(i).height > 0 && o.variants.get(i).height == o.variants.get(i - 1).height) o.variants.remove(i);
        o.live = !o.segs.isEmpty() && !end && !vod;
        return o;
    }
    static byte[] hex(String s) { if (s.startsWith("0x") || s.startsWith("0X")) s = s.substring(2); while (s.length() < 32) s = "0" + s; byte[] r = new byte[16]; for (int i = 0; i < 16; i++) r[i] = (byte) Integer.parseInt(s.substring(i * 2, i * 2 + 2), 16); return r; }
    static byte[] seqIv(long q) { byte[] r = new byte[16]; for (int i = 15; i > 7; i--) { r[i] = (byte) q; q >>= 8; } return r; }
}
