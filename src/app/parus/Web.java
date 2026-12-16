package app.parus;

import android.content.Context;
import android.view.MotionEvent;
import android.webkit.WebView;

/** WebView, который знает, что страницу потянули вниз в самом верху: для обновления жестом. */
class Web extends WebView {
    interface Pull { void move(float px); void end(boolean go); }
    Pull pull; private boolean top, on; private float y0, x0;
    Web(Context c) { super(c); }
    @Override protected void onOverScrolled(int x, int y, boolean cx, boolean cy) { super.onOverScrolled(x, y, cx, cy); if (cy && y == 0 && getScrollY() == 0) top = true; }
    @Override public boolean onTouchEvent(MotionEvent e) {
        int a = e.getActionMasked(); if (a == MotionEvent.ACTION_DOWN) { top = on = false; y0 = -1; x0 = e.getX(); } else if (e.getPointerCount() > 1) { if (on && pull != null) pull.end(false); top = on = false; y0 = -2; }
        if (pull != null && a == MotionEvent.ACTION_MOVE && top && y0 != -2) { if (y0 < 0) { y0 = e.getY(); x0 = e.getX(); } float d = e.getY() - y0; if (!on && d > Ui.dp(14) && d > Math.abs(e.getX() - x0) * 1.5f) on = true; if (on) pull.move(Math.max(0, d)); }
        if (on && (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL)) { on = false; if (pull != null) pull.end(a == MotionEvent.ACTION_UP && e.getY() - y0 > Ui.dp(120)); }
        return super.onTouchEvent(e);
    }
}
