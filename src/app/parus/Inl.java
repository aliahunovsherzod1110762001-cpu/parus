package app.parus;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import org.json.JSONObject;

/** Плеер внутри браузера: поверх видео на странице, во весь экран и в плавающем окне. */
@SuppressWarnings("deprecation")
class Inl implements Pv.Host {
    final MainActivity a; Pv v; private Tab t; private Tab.Media m; private String id; private boolean skin, wantFull, over; private float[] r; private FrameLayout box; private WebChromeClient.CustomViewCallback siteCb; private View siteV;
    Inl(MainActivity a) { this.a = a; }
    boolean on() { return v != null; } boolean full() { return v != null && v.full; } boolean playing() { return v != null && v.c.playing(); }

    private Net.Hdr hdr(Tab t, Tab.Media m) { return a.hdr(t, m); }
    private Eng eng(Tab t, Tab.Media m, long at) { return new Eng(a, m.url, null, m.dash() ? Eng.DASH : m.hls() ? Eng.HLS : m.url.toLowerCase().contains(".ism/manifest") ? Eng.SS : Eng.AUTO, hdr(t, m), at, true); }
    private String key(Tab t, Tab.Media m) { return Long.toHexString(FilterEngine.h64(Fast.path(t.url) + "|" + t.title)); }

    /** Страница запустила видео, и у нас есть его адрес: играем своим движком прямо на месте. */
    void take(Tab t, Tab.Media m, String id, long at) {
        if (t != a.cur) { t.cmd(id, "stop", at); return; } boolean f = (full() || wantFull) && t == this.t; if (a.fullV != null) { a.unfull(); f = true; } wantFull = false; drop(id); this.t = t; this.m = m; this.id = id; skin = false; String k = key(t, m); if (at < 5000) at = Math.max(at, Pv.saved(a, k)); mk(eng(t, m, at), f); v.key = k; v.buttons(true, true); t.touch = System.currentTimeMillis();
    }
    /** Адреса нет: оставляем движок страницы, но управление своё. */
    void skin(Tab t, String id) { if (t != a.cur) return; boolean f = (full() || wantFull) && t == this.t; drop(id); this.t = t; this.id = id; m = null; skin = true; mk(new WebCtl(t, id), false); v.buttons(true, true); if (a.fullV != null) { siteV = a.fullV; siteCb = a.fullCb; a.giveFull(); f = true; } if (f) full(true); wantFull = false; }
    /** «Смотреть» из списка видео или по ссылке: сразу во весь экран, но внутри браузера. */
    void open(Tab t, Tab.Media m) { drop(null); this.t = t; this.m = m; id = null; skin = false; over = true; mk(eng(t, m, Pv.saved(a, key(t, m))), true); v.key = key(t, m); v.buttons(false, true); full(true); }
    private void mk(Ctl c, boolean full) { r = null; v = new Pv(a, c, this, false); v.title(m != null ? a.vname(t, m) : t.title); v.say("Плеер Паруса"); hid = 0; beat = System.currentTimeMillis(); if (id != null) watch(v); if (full) full(true); else a.sync(t); }
    /** Убирает текущий плеер; страницу предупреждаем, если запускается другое видео. */
    private void drop(String next) { if (v == null) return; long p = v.c.pos(); Pv x = v; v = null; if (id != null && t != null && !id.equals(next)) t.cmd(id, "stop", p); x.release(); if (box != null) { boolean keep = next != null && id != null; unbox(); if (!keep) a.setRequestedOrientation(-1); } over = false; a.refit(); }

    /** Страница присылает место видео четыре раза в секунду. Замолчала: её больше нет, плеер убираем. */
    private long beat, hid; private void watch(final Pv p) { App.ui.postDelayed(new Runnable() { public void run() { if (v != p) return; long n = System.currentTimeMillis(); if (t != a.cur || !a.hasWindowFocus() || p.pip) beat = n; if (n - beat > 6000) { drop(id); return; } App.ui.postDelayed(this, 1000); } }, 1000); }
    /** После полного экрана страница могла сдвинуться при повороте: возвращаем видео в кадр. */
    private void see(final Pv p) { for (int d : new int[]{450, 1000}) App.ui.postDelayed(new Runnable() { public void run() { if (v != p || p.full || over || r == null || t == null || t.web == null || t != a.cur) return; int y = t.web.getScrollY(), H = t.web.getHeight(); if (r[3] < 60 || H <= 0) return; if (r[1] >= y - 2 && r[1] + r[3] <= y + H + 2) return; float at = r[3] >= H ? r[1] : r[1] - (H - r[3]) / 3; t.web.scrollBy(0, clamp((int) at - y)); } }, d); }

    void rect(Tab t, String id, float x, float y, float w, float h, String st) {
        if (v == null || t != this.t || !id.equals(this.id) || t.web == null) return; if (skin && st.length() > 0) try { ((WebCtl) v.c).state(new JSONObject(st)); } catch (Exception ignored) { } if (v == null || t != this.t || t.web == null) return;
        beat = System.currentTimeMillis(); if (w >= 20 && h >= 15 || v.full || skin) hid = 0; else if (hid == 0) hid = beat; else if (beat - hid > 3000) { t.cmd(id, "stop", v.c.pos()); drop(id); return; }
        float s = t.web.getScale(); float[] n = {x * s, y * s, w * s, h * s}; boolean same = r != null; if (same) for (int i = 0; i < 4; i++) if (Math.abs(r[i] - n[i]) > 1.5f) same = false; r = n; if (!v.full && (!same || v.getParent() == null)) place();
    }
    private void place() {
        if (r == null || t.web == null || v == null) return; if (r[2] < 40 || r[3] < 30) { v.setVisibility(View.INVISIBLE); return; } v.setVisibility(View.VISIBLE); AbsoluteLayout.LayoutParams p = new AbsoluteLayout.LayoutParams(Math.round(r[2]), Math.round(r[3]), Math.round(r[0]), Math.round(r[1]));
        if (v.getParent() != t.web) { if (v.getParent() != null) ((ViewGroup) v.getParent()).removeView(v); t.web.addView(v, p); } else v.setLayoutParams(p);
    }
    void gone(Tab t, String id) { if (v != null && t == this.t && id.equals(this.id)) drop(id); }
    void page(Tab t) { if (v != null && t == this.t && !over) drop(id); }
    void tab(Tab n) { if (v != null && n != t) drop(null); }

    /** Сайт сам развернул плеер. @return true, если обработано здесь */
    boolean site(Tab t, View view, WebChromeClient.CustomViewCallback c) {
        if (v == null || t != this.t) { return false; } if (!skin) { c.onCustomViewHidden(); full(true); return true; }
        siteV = view; siteCb = c; full(true); return true;
    }
    void unsite() { if (siteV != null) { if (siteV.getParent() != null) ((ViewGroup) siteV.getParent()).removeView(siteV); siteV = null; siteCb = null; if (v != null && v.full) full(false); } }

    private void unbox() { if (siteCb != null) { WebChromeClient.CustomViewCallback c = siteCb; View s = siteV; siteCb = null; siteV = null; if (s != null && s.getParent() != null) ((ViewGroup) s.getParent()).removeView(s); c.onCustomViewHidden(); } if (box != null) { box.removeAllViews(); if (box.getParent() != null) ((ViewGroup) box.getParent()).removeView(box); box = null; } if (skin && id != null && t != null) t.cmd(id, "max", 0); a.webFull(false); }
    @Override public void full(boolean on) {
        if (v == null) return; if (!on && over) { exit(); return; }
        if (on) {
            if (box == null) { box = new Full(a); if (!skin || siteV != null) box.setBackgroundColor(Color.BLACK); ((FrameLayout) a.getWindow().getDecorView()).addView(box, new FrameLayout.LayoutParams(-1, -1)); } if (siteV != null && siteV.getParent() == null) box.addView(siteV, 0, new FrameLayout.LayoutParams(-1, -1)); if (skin && siteV == null) { a.webFull(true); t.cmd(id, "max", 1); }
            if (v.getParent() != null && v.getParent() != box) ((ViewGroup) v.getParent()).removeView(v); if (v.getParent() == null) box.addView(v, new FrameLayout.LayoutParams(-1, -1)); v.setVisibility(View.VISIBLE); v.full(true);
        } else { if (box != null) box.removeView(v); unbox(); v.full(false); if (v.c.texture()) place(); else { r = null; } see(v); }
        a.refit();
    }
    @Override public void site() { if (v == null || id == null) return; Tab x = t; String i = id; long p = v.c.pos(); drop(i); x.cmd(i, "back", p); Ui.toast(a, "Играет плеер сайта"); }
    @Override public void download() { if (v == null) return; final Tab.Media d = m != null ? m : t.current(); final boolean f = v.full && !over; if (f) full(false); if (d != null) a.downSheet(t, d); else a.videoSheet(t, null); }
    @Override public void exit() { if (v == null) return; Tab x = t; String i = id; long p = v.c.pos(); drop(i); if (i != null) x.cmd(i, "back", p); }
    @Override public boolean next(int d) { return false; } @Override public boolean hasNext() { return false; }
    @Override public void error(String msg) {
        if (v == null) return; final long p = v.c.pos(); final Tab x = t; final Tab.Media y = m;
        if (id != null && !skin) { x.failed.add(y.url); wantFull = v.full; String i = id; drop(i); x.cmd(i, "retry", p); return; }
        if (msg == null) { boolean o = over; if (o) open(x, y); return; } v.showError(msg, new Runnable() { public void run() { open(x, y); } });
    }
    @Override public void done() { if (v == null || over || skin) return; Tab x = t; String i = id; if (v.full) return; drop(i); x.cmd(i, "ended", 0); }
    @Override public void subs() { try { a.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), 7); } catch (Exception ignored) { } }
    @Override public void external() { if (v == null) return; String u = m != null ? m.url : null; if (u == null || !u.startsWith("http")) { v.say("Для этого видео доступен только встроенный плеер"); return; } if (v.c.playing()) v.toggle(); try { a.startActivity(Intent.createChooser(new Intent(Intent.ACTION_VIEW).setDataAndType(android.net.Uri.parse(u), "video/*"), "Открыть в")); } catch (Exception e) { Ui.toast(a, "Нет другого плеера"); } }
    /** Палец ведёт страницу, даже если начал с плеера. */
    @Override public void drag(float dy, float vy) { if (t == null || t.web == null) return; if (vy != 0) t.web.flingScroll(0, (int) vy); else t.web.scrollBy(0, clamp((int) dy)); }
    private int clamp(int d) { int y = t.web.getScrollY(), max = Math.max(0, Math.round(t.web.getContentHeight() * t.web.getScale()) - t.web.getHeight()); return Math.max(-y, Math.min(d, max - y)); }
    boolean back() { if (v == null || !v.full) return false; if (v.back()) return true; full(false); return true; }
    void background() { if (v == null || v.pip) return; v.save(); if (v.c.playing() && !(P.b("pBg") && !skin)) v.toggle(); }
    void close() { drop(id); }
    /** Слой на весь экран: отступы под вырез и панели дальше не передаёт, иначе страница сдвигает видео вбок. */
    static class Full extends FrameLayout { Full(android.content.Context c) { super(c); } @Override public WindowInsets dispatchApplyWindowInsets(WindowInsets i) { return i.consumeSystemWindowInsets(); } }
}
