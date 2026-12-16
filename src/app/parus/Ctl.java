package app.parus;

import android.view.TextureView;
import java.util.ArrayList;

/** Управление видео. Реализации: Eng (свой движок) и WebCtl (видео самой страницы). */
abstract class Ctl {
    static class Opt { String label; Object tag; boolean on; Opt(String l, Object t, boolean o) { label = l; tag = t; on = o; } }
    interface L { void changed(); void size(int w, int h); void error(String m); void ended(); void cues(String s); }
    L l; int w, h; static final int VIDEO = 0, AUDIO = 1, TEXT = 2;
    abstract boolean playing(); abstract boolean loading(); abstract long pos(); abstract long dur(); abstract long buf();
    abstract void play(); abstract void pause(); abstract void seek(long ms); abstract void speed(float f); abstract void boost(int pct); abstract void loop(boolean b);
    void aspect(int a) { } boolean texture() { return true; } void attach(TextureView v) { }
    ArrayList<Opt> opts(int kind) { return new ArrayList<Opt>(); } void choose(int kind, Opt o) { } abstract void release();
}
