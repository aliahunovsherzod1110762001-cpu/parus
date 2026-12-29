package app.parus;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.webkit.WebChromeClient;
import android.widget.AbsoluteLayout;
import android.widget.FrameLayout;
import app.parus.Net;
import app.parus.Pv;
import app.parus.Tab;
import com.google.android.exoplayer2.DefaultRenderersFactory;
import org.json.JSONObject;

/* loaded from: /tmp/w/classes.dex */
class Inl implements Pv.Host {
    final MainActivity a;
    private long beat;
    private FrameLayout box;
    private long hid;
    private String id;
    private Tab.Media m;
    private boolean over;
    private float[] r;
    private WebChromeClient.CustomViewCallback siteCb;
    private View siteV;
    private boolean skin;
    private Tab t;
    Pv v;
    private boolean wantFull;

    Inl(MainActivity mainActivity) {
        this.a = mainActivity;
    }

    boolean full() {
        return this.v != null && this.v.full;
    }

    boolean on() {
        return this.v != null;
    }

    boolean playing() {
        return this.v != null && this.v.c.playing();
    }

    private Net.Hdr hdr(Tab tab, Tab.Media media) {
        return this.a.hdr(tab, media);
    }

    private Eng eng(Tab tab, Tab.Media media, long j) {
        return new Eng(this.a, media.url, null, media.dash() ? 2 : media.hls() ? 1 : media.url.toLowerCase().contains(".ism/manifest") ? 3 : 0, hdr(tab, media), j, true);
    }

    private String key(Tab tab, Tab.Media media) {
        return Long.toHexString(FilterEngine.h64(Fast.path(tab.url) + "|" + tab.title));
    }

    void take(Tab tab, Tab.Media media, String str, long j) {
        if (tab == this.a.cur) {
            boolean z = (full() || this.wantFull) && tab == this.t;
            if (this.a.fullV != null) {
                this.a.unfull();
                z = true;
            }
            this.wantFull = false;
            drop(str);
            this.t = tab;
            this.m = media;
            this.id = str;
            this.skin = false;
            String key = key(tab, media);
            if (j < DefaultRenderersFactory.DEFAULT_ALLOWED_VIDEO_JOINING_TIME_MS) {
                j = Math.max(j, Pv.saved(this.a, key));
            }
            mk(eng(tab, media, j), z);
            this.v.key = key;
            this.v.buttons(true, true);
            tab.touch = System.currentTimeMillis();
            final Pv pv = this.v;
            App.ui.postDelayed(new Runnable() { // from class: app.parus.Inl.1
                @Override // java.lang.Runnable
                public void run() {
                    if (Inl.this.v == pv && (pv.c instanceof Eng) && !((Eng) pv.c).started && pv.c.playing()) {
                        Inl.this.error("медленно");
                    }
                }
            }, 9000L);
            return;
        }
        tab.cmd(str, "stop", Long.valueOf(j));
    }

    void skin(Tab tab, String str) {
        if (tab != this.a.cur) {
            return;
        }
        boolean z = (full() || this.wantFull) && tab == this.t;
        drop(str);
        this.t = tab;
        this.id = str;
        this.m = null;
        this.skin = true;
        mk(new WebCtl(tab, str), false);
        this.v.buttons(true, true);
        if (this.a.fullV != null) {
            this.siteV = this.a.fullV;
            this.siteCb = this.a.fullCb;
            this.a.giveFull();
            z = true;
        }
        if (z) {
            full(true);
        }
        this.wantFull = false;
    }

    void open(Tab tab, Tab.Media media) {
        drop(null);
        this.t = tab;
        this.m = media;
        this.id = null;
        this.skin = false;
        this.over = true;
        mk(eng(tab, media, Pv.saved(this.a, key(tab, media))), true);
        this.v.key = key(tab, media);
        this.v.buttons(false, true);
        full(true);
    }

    private void mk(Ctl ctl, boolean z) {
        this.r = null;
        this.v = new Pv(this.a, ctl, this, false);
        this.v.title(this.m != null ? this.a.vname(this.t, this.m) : this.t.title);
        this.v.say("Плеер Паруса");
        this.hid = 0L;
        this.beat = System.currentTimeMillis();
        if (this.id != null) {
            watch(this.v);
        }
        if (z) {
            full(true);
        } else {
            this.a.sync(this.t);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void drop(String str) {
        if (this.v == null) {
            return;
        }
        long pos = this.v.c.pos();
        Pv pv = this.v;
        this.v = null;
        if (this.id != null && this.t != null && !this.id.equals(str)) {
            this.t.cmd(this.id, "stop", Long.valueOf(pos));
        }
        pv.release();
        if (this.box != null) {
            boolean z = (str == null || this.id == null) ? false : true;
            unbox();
            if (!z) {
                this.a.setRequestedOrientation(-1);
            }
        }
        this.over = false;
        this.a.refit();
    }

    private void watch(final Pv pv) {
        App.ui.postDelayed(new Runnable() { // from class: app.parus.Inl.2
            @Override // java.lang.Runnable
            public void run() {
                if (Inl.this.v != pv) {
                    return;
                }
                long currentTimeMillis = System.currentTimeMillis();
                if (Inl.this.t != Inl.this.a.cur || !Inl.this.a.hasWindowFocus() || pv.pip) {
                    Inl.this.beat = currentTimeMillis;
                }
                if (currentTimeMillis - Inl.this.beat > 6000) {
                    Inl.this.drop(Inl.this.id);
                } else {
                    App.ui.postDelayed(this, 1000L);
                }
            }
        }, 1000L);
    }

    private void see(final Pv pv) {
        int length = new int[]{450, 1000}.length;
        for (int i = 0; i < length; i++) {
            App.ui.postDelayed(new Runnable() { // from class: app.parus.Inl.3
                @Override // java.lang.Runnable
                public void run() {
                    if (Inl.this.v != pv || pv.full || Inl.this.over || Inl.this.r == null || Inl.this.t == null || Inl.this.t.web == null || Inl.this.t != Inl.this.a.cur) {
                        return;
                    }
                    int scrollY = Inl.this.t.web.getScrollY();
                    int height = Inl.this.t.web.getHeight();
                    if (Inl.this.r[3] < 60.0f || height <= 0) {
                        return;
                    }
                    if (Inl.this.r[1] < scrollY - 2 || Inl.this.r[1] + Inl.this.r[3] > scrollY + height + 2) {
                        Inl.this.t.web.scrollBy(0, Inl.this.clamp(((int) (Inl.this.r[3] >= ((float) height) ? Inl.this.r[1] : Inl.this.r[1] - ((height - Inl.this.r[3]) / 3.0f))) - scrollY));
                    }
                }
            }, r1[i]);
        }
    }

    void rect(Tab tab, String str, float f, float f2, float f3, float f4, String str2) {
        if (this.v != null && tab == this.t && str.equals(this.id) && tab.web != null) {
            if (this.skin && str2.length() > 0) {
                try {
                    ((WebCtl) this.v.c).state(new JSONObject(str2));
                } catch (Exception e) {
                }
            }
            if (this.v != null && tab == this.t && tab.web != null) {
                this.beat = System.currentTimeMillis();
                if ((f3 >= 20.0f && f4 >= 15.0f) || this.v.full || this.skin) {
                    this.hid = 0L;
                } else if (this.hid == 0) {
                    this.hid = this.beat;
                } else if (this.beat - this.hid > 3000) {
                    tab.cmd(str, "stop", Long.valueOf(this.v.c.pos()));
                    drop(str);
                    return;
                }
                float scale = tab.web.getScale();
                float[] fArr = {f * scale, f2 * scale, f3 * scale, scale * f4};
                boolean z = this.r != null;
                if (z) {
                    for (int i = 0; i < 4; i++) {
                        if (Math.abs(this.r[i] - fArr[i]) > 1.5f) {
                            z = false;
                        }
                    }
                }
                this.r = fArr;
                if (this.v.full) {
                    return;
                }
                if (!z || this.v.getParent() == null) {
                    place();
                }
            }
        }
    }

    private void place() {
        if (this.r == null || this.t.web == null || this.v == null) {
            return;
        }
        if (this.r[2] >= 40.0f && this.r[3] >= 30.0f) {
            this.v.setVisibility(0);
            AbsoluteLayout.LayoutParams layoutParams = new AbsoluteLayout.LayoutParams(Math.round(this.r[2]), Math.round(this.r[3]), Math.round(this.r[0]), Math.round(this.r[1]));
            if (this.v.getParent() != this.t.web) {
                if (this.v.getParent() != null) {
                    ((ViewGroup) this.v.getParent()).removeView(this.v);
                }
                this.t.web.addView(this.v, layoutParams);
                return;
            }
            this.v.setLayoutParams(layoutParams);
            return;
        }
        this.v.setVisibility(4);
    }

    void gone(Tab tab, String str) {
        if (this.v != null && tab == this.t && str.equals(this.id)) {
            drop(str);
        }
    }

    void page(Tab tab) {
        if (this.v == null || tab != this.t || this.over) {
            return;
        }
        drop(this.id);
    }

    void tab(Tab tab) {
        if (this.v == null || tab == this.t) {
            return;
        }
        drop(null);
    }

    boolean site(Tab tab, View view, WebChromeClient.CustomViewCallback customViewCallback) {
        if (this.v == null || tab != this.t) {
            return false;
        }
        if (!this.skin) {
            customViewCallback.onCustomViewHidden();
            full(true);
            return true;
        }
        this.siteV = view;
        this.siteCb = customViewCallback;
        full(true);
        return true;
    }

    void unsite() {
        if (this.siteV != null) {
            if (this.siteV.getParent() != null) {
                ((ViewGroup) this.siteV.getParent()).removeView(this.siteV);
            }
            this.siteV = null;
            this.siteCb = null;
            if (this.v == null || !this.v.full) {
                return;
            }
            full(false);
        }
    }

    private void unbox() {
        if (this.siteCb != null) {
            WebChromeClient.CustomViewCallback customViewCallback = this.siteCb;
            View view = this.siteV;
            this.siteCb = null;
            this.siteV = null;
            if (view != null && view.getParent() != null) {
                ((ViewGroup) view.getParent()).removeView(view);
            }
            customViewCallback.onCustomViewHidden();
        }
        if (this.box != null) {
            this.box.removeAllViews();
            if (this.box.getParent() != null) {
                ((ViewGroup) this.box.getParent()).removeView(this.box);
            }
            this.box = null;
        }
        if (this.skin && this.id != null && this.t != null) {
            this.t.cmd(this.id, "max", 0);
        }
        this.a.webFull(false);
    }

    @Override // app.parus.Pv.Host
    public void full(boolean z) {
        if (this.v != null) {
            if (z || !this.over) {
                if (z) {
                    if (this.box == null) {
                        this.box = new Full(this.a);
                        if (!this.skin || this.siteV != null) {
                            this.box.setBackgroundColor(-16777216);
                        }
                        ((FrameLayout) this.a.getWindow().getDecorView()).addView(this.box, new FrameLayout.LayoutParams(-1, -1));
                    }
                    if (this.siteV != null && this.siteV.getParent() == null) {
                        this.box.addView(this.siteV, 0, new FrameLayout.LayoutParams(-1, -1));
                    }
                    if (this.skin && this.siteV == null) {
                        this.a.webFull(true);
                        this.t.cmd(this.id, "max", 1);
                    }
                    if (this.v.getParent() != null && this.v.getParent() != this.box) {
                        ((ViewGroup) this.v.getParent()).removeView(this.v);
                    }
                    if (this.v.getParent() == null) {
                        this.box.addView(this.v, new FrameLayout.LayoutParams(-1, -1));
                    }
                    this.v.setVisibility(0);
                    this.v.full(true);
                } else {
                    if (this.box != null) {
                        this.box.removeView(this.v);
                    }
                    unbox();
                    this.v.full(false);
                    if (this.v.c.texture()) {
                        place();
                    } else {
                        this.r = null;
                    }
                    see(this.v);
                }
                this.a.refit();
                return;
            }
            exit();
        }
    }

    @Override // app.parus.Pv.Host
    public void site() {
        if (this.v == null || this.id == null) {
            return;
        }
        Tab tab = this.t;
        String str = this.id;
        long pos = this.v.c.pos();
        drop(str);
        tab.cmd(str, "back", Long.valueOf(pos));
        Ui.toast(this.a, "Играет плеер сайта");
    }

    @Override // app.parus.Pv.Host
    public void download() {
        if (this.v == null) {
            return;
        }
        Tab.Media current = this.m != null ? this.m : this.t.current();
        if (this.v.full && !this.over) {
            full(false);
        }
        if (current != null) {
            this.a.downSheet(this.t, current);
        } else {
            this.a.videoSheet(this.t, null);
        }
    }

    @Override // app.parus.Pv.Host
    public void exit() {
        if (this.v == null) {
            return;
        }
        Tab tab = this.t;
        String str = this.id;
        long pos = this.v.c.pos();
        drop(str);
        if (str != null) {
            tab.cmd(str, "back", Long.valueOf(pos));
        }
    }

    @Override // app.parus.Pv.Host
    public boolean hasNext() {
        return false;
    }

    @Override // app.parus.Pv.Host
    public boolean next(int i) {
        return false;
    }

    @Override // app.parus.Pv.Host
    public void error(String str) {
        if (this.v != null) {
            long pos = this.v.c.pos();
            final Tab tab = this.t;
            final Tab.Media media = this.m;
            if (this.id == null || this.skin) {
                if (str != null) {
                    this.v.showError(str, new Runnable() { // from class: app.parus.Inl.4
                        @Override // java.lang.Runnable
                        public void run() {
                            Inl.this.open(tab, media);
                        }
                    });
                    return;
                } else {
                    if (this.over) {
                        open(tab, media);
                        return;
                    }
                    return;
                }
            }
            tab.failed.add(media.url);
            P.setSite(FilterEngine.host(media.page), "eng", 0);
            this.wantFull = this.v.full;
            String str2 = this.id;
            drop(str2);
            tab.cmd(str2, "retry", Long.valueOf(pos));
        }
    }

    @Override // app.parus.Pv.Host
    public void done() {
        if (this.v == null || this.over || this.skin) {
            return;
        }
        Tab tab = this.t;
        String str = this.id;
        if (this.v.full) {
            return;
        }
        drop(str);
        tab.cmd(str, "ended", 0);
    }

    @Override // app.parus.Pv.Host
    public void subs() {
        try {
            this.a.startActivityForResult(new Intent("android.intent.action.OPEN_DOCUMENT").addCategory("android.intent.category.OPENABLE").setType("*/*"), 7);
        } catch (Exception e) {
        }
    }

    @Override // app.parus.Pv.Host
    public void external() {
        if (this.v == null) {
            return;
        }
        String str = this.m != null ? this.m.url : null;
        if (str == null || !str.startsWith("http")) {
            this.v.say("Для этого видео доступен только встроенный плеер");
            return;
        }
        if (this.v.c.playing()) {
            this.v.toggle();
        }
        try {
            this.a.startActivity(Intent.createChooser(new Intent("android.intent.action.VIEW").setDataAndType(Uri.parse(str), "video/*"), "Открыть в"));
        } catch (Exception e) {
            Ui.toast(this.a, "Нет другого плеера");
        }
    }

    @Override // app.parus.Pv.Host
    public void drag(float f, float f2) {
        if (this.t == null || this.t.web == null) {
            return;
        }
        if (f2 != 0.0f) {
            this.t.web.flingScroll(0, (int) f2);
        } else {
            this.t.web.scrollBy(0, clamp((int) f));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int clamp(int i) {
        int scrollY = this.t.web.getScrollY();
        return Math.max(-scrollY, Math.min(i, Math.max(0, Math.round(this.t.web.getContentHeight() * this.t.web.getScale()) - this.t.web.getHeight()) - scrollY));
    }

    boolean back() {
        if (this.v == null || !this.v.full) {
            return false;
        }
        if (this.v.back()) {
            return true;
        }
        full(false);
        return true;
    }

    void background() {
        if (this.v == null || this.v.pip) {
            return;
        }
        this.v.save();
        if (this.v.c.playing()) {
            if (!P.b("pBg") || this.skin) {
                this.v.toggle();
            }
        }
    }

    void close() {
        drop(this.id);
    }

    static class Full extends FrameLayout {
        Full(Context context) {
            super(context);
        }

        @Override // android.view.ViewGroup, android.view.View
        public WindowInsets dispatchApplyWindowInsets(WindowInsets windowInsets) {
            return windowInsets.consumeSystemWindowInsets();
        }
    }
}