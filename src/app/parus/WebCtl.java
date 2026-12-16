package app.parus;

import org.json.JSONObject;

/** Управляет видео самой страницы, когда прямой ссылки на него нет. Интерфейс тот же, свой. */
class WebCtl extends Ctl {
    private final Tab t; private final String id; private long p, d = -1, b, at; private boolean on = true, wait; private float rate = 1; private boolean ended;
    WebCtl(Tab t, String id) { this.t = t; this.id = id; }
    void state(JSONObject o) { p = o.optLong("p"); d = o.optLong("d", -1); b = o.optLong("b"); on = !o.optBoolean("s"); wait = o.optBoolean("w"); at = System.currentTimeMillis(); int x = o.optInt("vw"), y = o.optInt("vh"); if (l == null) return; if (x > 0 && y > 0 && (x != w || y != h)) { w = x; h = y; l.size(w, h); } boolean e = o.optBoolean("e"), now = e && !ended; ended = e; if (l != null) l.changed(); if (now && l != null) l.ended(); }
    private void cmd(String c, Object v) { t.cmd(id, c, v); }
    boolean playing() { return on; } boolean loading() { return wait; } long pos() { return on && !wait && at > 0 ? p + (long) ((System.currentTimeMillis() - at) * rate) : p; } long dur() { return d; } long buf() { return b; }
    void play() { on = true; cmd("play", 0); } void pause() { p = pos(); on = false; cmd("pause", 0); } void seek(long ms) { p = ms; at = System.currentTimeMillis(); cmd("seek", ms / 1000.0); } void speed(float f) { rate = f; cmd("rate", f); } void boost(int x) { cmd("boost", 1 + x / 50.0); } void loop(boolean x) { cmd("loop", x ? 1 : 0); }
    @Override void aspect(int a) { cmd("fit", a); } @Override boolean texture() { return false; } void release() { l = null; }
}
