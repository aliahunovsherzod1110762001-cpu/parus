package app.parus;

import android.app.Activity;
import android.app.Dialog;
import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.ClipDescription;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Icon;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkRequest;
import android.net.Uri;
import android.net.http.SslCertificate;
import android.net.http.SslError;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.Process;
import android.print.PrintManager;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Base64;
import android.util.Patterns;
import android.util.SparseArray;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.inputmethod.InputMethodManager;
import android.webkit.CookieManager;
import android.webkit.GeolocationPermissions;
import android.webkit.HttpAuthHandler;
import android.webkit.MimeTypeMap;
import android.webkit.PermissionRequest;
import android.webkit.ServiceWorkerClient;
import android.webkit.ServiceWorkerController;
import android.webkit.SslErrorHandler;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebStorage;
import android.webkit.WebView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.GridView;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.PopupWindow;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import app.parus.Db;
import app.parus.FilterEngine;
import app.parus.Hls;
import app.parus.Inl;
import app.parus.Net;
import app.parus.PageSave;
import app.parus.Tab;
import app.parus.Ui;
import app.parus.Web;
import com.google.android.exoplayer2.C;
import com.google.android.exoplayer2.extractor.ts.TsExtractor;
import com.google.android.exoplayer2.text.ttml.TtmlNode;
import com.google.android.exoplayer2.upstream.DefaultLoadErrorHandlingPolicy;
import com.google.android.exoplayer2.util.MimeTypes;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.IDN;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

/* loaded from: /tmp/w/classes.dex */
public class MainActivity extends Activity {
    static final String HOME = "about:home";
    static final String LOGIN = ".*(accounts\\.google\\.|appleid\\.apple|login\\.|oauth|/auth|signin|id\\.vk\\.|facebook\\.com/.*dialog|passport\\.yandex|telegram\\.org).*";
    private static final String SIGN = "https://accounts.google.com/ServiceLogin?continue=https%3A%2F%2Fmyaccount.google.com%2F";
    private static final Pattern TRACK = Pattern.compile("(?i)^(utm_\\w+|gclid|gbraid|wbraid|fbclid|yclid|ysclid|_openstat|mc_eid|mc_cid|igshid|msclkid|dclid|twclid|ttclid|vero_id|_hsenc|_hsmi|mkt_tok|erid)$");
    private static String base;
    static MainActivity me;
    private int acc;
    private long away;
    private TextView badge;
    private LinearLayout bar;
    private ConnectivityManager cm;
    private FrameLayout content;
    private TextView count;
    volatile Tab cur;
    private String errKey;
    private View errView;
    private ValueCallback<Uri[]> fileCb;
    private LinearLayout find;
    private TextView fnum;
    private EditText fq;
    private FrameLayout fullBox;
    WebChromeClient.CustomViewCallback fullCb;
    View fullV;
    private View grid;
    private ScrollView home;
    private long inner;
    private boolean locked;
    private LinearLayout main;
    private ConnectivityManager.NetworkCallback netCb;
    private ProgressBar pb;
    private LinearLayout pill;
    private boolean pipOn;
    private PopupWindow pop;
    private ImageView ptr;
    private BroadcastReceiver rec;
    private ImageView reload;
    private FrameLayout root;
    private Dialog sh;
    private ImageView shield;
    private TextView snack;
    private LinearLayout snackBox;
    private TextView snackBtn;
    private TextView stat;
    private ListView sug;
    private int sugN;
    private EditText url;
    private TextView vbtn;
    private String veilK;
    private boolean veilOn;
    private LinearLayout veilV;
    private boolean webFull;
    final ArrayList<Tab> tabs = new ArrayList<>();
    private final ArrayList<Tab> held = new ArrayList<>();
    final HashSet<String> httpOk = new HashSet<>();
    private final HashMap<String, String> assets = new HashMap<>();
    private final Handler h = new Handler(Looper.getMainLooper());
    private final SparseArray<Runnable[]> perms = new SparseArray<>();
    private int permN = 100;
    private String uiKey = TtmlNode.ANONYMOUS_REGION_ID;
    final Inl inl = new Inl(this);
    final Voice voice = new Voice(this);
    final Web.Pull pull = new Web.Pull() { // from class: app.parus.MainActivity.25
        @Override // app.parus.Web.Pull
        public void move(float f) {
            if (!P.b("pull") || MainActivity.this.inl.full()) {
                return;
            }
            float dp = Ui.dp(120.0f);
            float min = Math.min(1.0f, f / dp);
            MainActivity.this.ptr.animate().cancel();
            MainActivity.this.ptr.setVisibility(0);
            MainActivity.this.ptr.setTranslationY((Math.min(f, dp + ((f - dp) * 0.25f)) * 0.85f) + (-Ui.dp(44.0f)));
            MainActivity.this.ptr.setRotation(270.0f * min);
            MainActivity.this.ptr.setAlpha(0.35f + (0.65f * min));
            MainActivity.this.ptr.setScaleX((0.3f * min) + 0.7f);
            MainActivity.this.ptr.setScaleY((min * 0.3f) + 0.7f);
        }

        @Override // app.parus.Web.Pull
        public void end(boolean z) {
            if (MainActivity.this.ptr.getVisibility() != 0) {
                return;
            }
            if (!z || MainActivity.this.cur == null) {
                gone();
            } else {
                MainActivity.this.ptr.animate().translationY(Ui.dp(20.0f)).rotationBy(1080.0f).setDuration(1100L).withEndAction(new Runnable() { // from class: app.parus.MainActivity.25.1
                    @Override // java.lang.Runnable
                    public void run() {
                        gone();
                    }
                }).start();
                MainActivity.this.cur.reload();
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void gone() {
            MainActivity.this.ptr.animate().alpha(0.0f).scaleX(0.5f).scaleY(0.5f).setDuration(160L).withEndAction(new Runnable() { // from class: app.parus.MainActivity.25.2
                @Override // java.lang.Runnable
                public void run() {
                    MainActivity.this.ptr.setVisibility(8);
                }
            }).start();
        }
    };
    private final Runnable lazy = new Runnable() { // from class: app.parus.MainActivity.40
        @Override // java.lang.Runnable
        public void run() {
            MainActivity.this.sync(MainActivity.this.cur);
        }
    };
    private final Runnable unsnack = new Runnable() { // from class: app.parus.MainActivity.41
        @Override // java.lang.Runnable
        public void run() {
            MainActivity.this.snackBox.setVisibility(8);
        }
    };
    private final ArrayList<String> closed = new ArrayList<>();
    private final HashSet<String> offered = new HashSet<>();

    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        boolean z = (App.incognito || getIntent() == null || !getIntent().hasCategory("android.intent.category.LAUNCHER")) ? false : true;
        Ui.apply(this);
        super.onCreate(null);
        this.cm = (ConnectivityManager) getSystemService("connectivity");
        secure();
        Ui.cutout(this, true);
        me = this;
        this.rec = Pv.receiver(this);
        this.netCb = new ConnectivityManager.NetworkCallback() { // from class: app.parus.MainActivity.1
            @Override // android.net.ConnectivityManager.NetworkCallback
            public void onAvailable(Network network) {
                MainActivity.this.h.postDelayed(new Runnable() { // from class: app.parus.MainActivity.1.1
                    @Override // java.lang.Runnable
                    public void run() {
                        if (MainActivity.this.cur != null && MainActivity.this.cur.broken() && AdBlock.online(MainActivity.this)) {
                            MainActivity.this.cur.reload();
                        }
                    }
                }, 800L);
            }
        };
        try {
            this.cm.registerNetworkCallback(new NetworkRequest.Builder().addCapability(12).build(), this.netCb);
        } catch (Exception e) {
            this.netCb = null;
        }
        try {
            if (!App.incognito) {
                clearOnExit();
            }
            build();
            Route.init();
            if (!App.incognito && P.s(TtmlNode.START).equals("restore")) {
                restore();
            }
            boolean handle = handle(getIntent());
            if (this.tabs.isEmpty()) {
                Tab add = add(null, true);
                if (P.s(TtmlNode.START).equals("url") && !P.s("homeUrl").isEmpty()) {
                    add.load(input(P.s("homeUrl")));
                }
            } else if (!handle && this.cur == null) {
                select(this.tabs.get(this.tabs.size() - 1));
            }
            try {
                ServiceWorkerController.getInstance().setServiceWorkerClient(new ServiceWorkerClient() { // from class: app.parus.MainActivity.2
                    @Override // android.webkit.ServiceWorkerClient
                    public WebResourceResponse shouldInterceptRequest(WebResourceRequest webResourceRequest) {
                        Tab tab = MainActivity.this.cur;
                        if (tab == null) {
                            return null;
                        }
                        try {
                            if (webResourceRequest.isForMainFrame()) {
                                return null;
                            }
                            return tab.intercept(webResourceRequest, true);
                        } catch (Throwable th) {
                            return null;
                        }
                    }
                });
            } catch (Throwable th) {
            }
            if (z && P.b("splash")) {
                splash();
            }
            if (!App.incognito) {
                lock();
                crash();
            }
        } catch (Throwable th2) {
            if (!String.valueOf(th2).contains("WebView")) {
                throw new RuntimeException(th2);
            }
            Ui.dlg(this).setTitle("Не найден Android System WebView").setMessage("Обновите «Android System WebView» в Google Play и откройте браузер снова.").setPositiveButton("ОК", (DialogInterface.OnClickListener) null).show();
        }
    }

    private void splash() {
        if (this.root != null) {
            final FrameLayout frameLayout = new FrameLayout(this);
            frameLayout.setBackgroundColor(Ui.bg);
            frameLayout.setElevation(Ui.dp(40.0f));
            LinearLayout col = Ui.col(this);
            col.setGravity(1);
            ImageView imageView = new ImageView(this);
            imageView.setImageResource(R.drawable.lopro);
            col.addView(imageView, Ui.lp(Ui.dp(148.0f), Ui.dp(148.0f), 0.0f));
            TextView tv = Ui.tv(this, "Lo Pro Program", 18.0f, Ui.sub);
            tv.setTypeface(Typeface.create("sans-serif-medium", 0));
            tv.setGravity(17);
            col.addView(tv, Ui.lpm(-2, -2, 0.0f, 0, 20, 0, 0));
            frameLayout.addView(col, new FrameLayout.LayoutParams(-2, -2, 17));
            final FrameLayout frameLayout2 = this.root;
            frameLayout2.addView(frameLayout, new FrameLayout.LayoutParams(-1, -1));
            col.setAlpha(0.0f);
            col.setScaleX(0.86f);
            col.setScaleY(0.86f);
            col.animate().alpha(1.0f).scaleX(1.0f).scaleY(1.0f).setDuration(320L).start();
            final Runnable runnable = new Runnable() { // from class: app.parus.MainActivity.3
                boolean done;

                @Override // java.lang.Runnable
                public void run() {
                    if (this.done) {
                        return;
                    }
                    this.done = true;
                    frameLayout.setClickable(false);
                    frameLayout.animate().alpha(0.0f).setDuration(220L).withEndAction(new Runnable() { // from class: app.parus.MainActivity.3.1
                        @Override // java.lang.Runnable
                        public void run() {
                            frameLayout2.removeView(frameLayout);
                        }
                    }).start();
                }
            };
            frameLayout.setOnClickListener(new View.OnClickListener() { // from class: app.parus.MainActivity.4
                @Override // android.view.View.OnClickListener
                public void onClick(View view) {
                    runnable.run();
                }
            });
            this.h.postDelayed(runnable, 1200L);
        }
    }

    private void secure() {
        if (P.b("secure") || (App.incognito && P.b("incSecure"))) {
            getWindow().addFlags(8192);
        } else {
            getWindow().clearFlags(8192);
        }
    }

    private void crash() {
        File file = new File(getFilesDir(), "crash.txt");
        if (file.exists()) {
            final String read = App.read(file);
            file.delete();
            Ui.dlg(this).setTitle("В прошлый раз браузер закрылся с ошибкой").setMessage("Скопируйте отчёт и отправьте его разработчику, чтобы исправить.\n\n" + read.substring(0, Math.min(700, read.length()))).setPositiveButton("Скопировать", new DialogInterface.OnClickListener() { // from class: app.parus.MainActivity.5
                @Override // android.content.DialogInterface.OnClickListener
                public void onClick(DialogInterface dialogInterface, int i) {
                    Ui.copy(MainActivity.this, read);
                }
            }).setNegativeButton("Закрыть", (DialogInterface.OnClickListener) null).show();
        }
    }

    @Override // android.app.Activity
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handle(intent);
    }

    private boolean handle(Intent intent) {
        String dataString;
        if (intent == null) {
            return false;
        }
        String action = intent.getAction();
        if ("android.intent.action.VIEW".equals(action) || intent.hasExtra("url")) {
            dataString = intent.getDataString() != null ? intent.getDataString() : intent.getStringExtra("url");
        } else {
            dataString = "android.intent.action.WEB_SEARCH".equals(action) ? intent.getStringExtra("query") : "android.intent.action.SEND".equals(action) ? intent.getStringExtra("android.intent.extra.TEXT") : null;
        }
        intent.setAction("android.intent.action.MAIN");
        intent.setData(null);
        intent.removeExtra("url");
        if (dataString == null || dataString.trim().isEmpty()) {
            return false;
        }
        if ("android.intent.action.SEND".equals(action)) {
            Matcher matcher = Patterns.WEB_URL.matcher(dataString);
            if (matcher.find() && matcher.group().startsWith("http")) {
                dataString = matcher.group();
            }
        }
        if (this.grid != null) {
            closeGrid();
        }
        ((this.cur == null || !this.cur.home()) ? add(null, true) : this.cur).load(input(dataString.trim()));
        return true;
    }

    @Override // android.app.Activity
    protected void onResume() {
        super.onResume();
        if (!uiKey().equals(this.uiKey) && this.root != null) {
            rebuild();
        }
        secure();
        Iterator<Tab> it = this.tabs.iterator();
        while (it.hasNext()) {
            it.next().settings();
        }
        if (WorkService.playing && WorkService.main) {
            WorkService.playing = false;
            WorkService.kick();
        }
        if (this.cur != null && this.cur.web != null) {
            this.cur.web.onResume();
        }
        if (this.cur != null && this.cur.home()) {
            sync(this.cur);
        }
        if (!App.incognito && this.away > 0 && System.currentTimeMillis() - this.away > DefaultLoadErrorHandlingPolicy.DEFAULT_TRACK_BLACKLIST_MS) {
            lock();
        }
        this.away = 0L;
        if (!P.b("keepOn")) {
            getWindow().clearFlags(FilterEngine.PING);
        } else {
            getWindow().addFlags(FilterEngine.PING);
        }
    }

    @Override // android.app.Activity
    protected void onPause() {
        super.onPause();
        if (!this.locked) {
            this.away = System.currentTimeMillis();
        }
        if (this.cur != null && this.cur.web != null && !P.b("bgWeb") && !this.pipOn && !pipNow()) {
            this.cur.web.onPause();
        }
        this.voice.stop();
        save();
        AdBlock.flush();
        CookieManager.getInstance().flush();
    }

    private boolean pipNow() {
        return Boolean.TRUE.equals(Ref.callOn(Activity.class, this, "isInPictureInPictureMode", new Class[0], new Object[0]));
    }

    @Override // android.app.Activity
    public void startActivityForResult(Intent intent, int i, Bundle bundle) {
        this.inner = System.currentTimeMillis();
        super.startActivityForResult(intent, i, bundle);
    }

    @Override // android.app.Activity
    protected void onUserLeaveHint() {
        if (System.currentTimeMillis() - this.inner <= 1200 || !this.inl.playing() || !P.b("pPip") || P.b("pBg") || this.inl.v.c.w <= 0) {
            return;
        }
        this.pipOn = this.inl.v.goPip();
    }

    @Override // android.app.Activity
    public void onPictureInPictureModeChanged(boolean z, Configuration configuration) {
        this.pipOn = z;
        if (this.inl.on()) {
            this.inl.v.pip(z);
        }
    }

    @Override // android.app.Activity
    protected void onStop() {
        super.onStop();
        if (this.inl.on()) {
            if (P.b("pBg") && this.inl.playing() && !App.incognito && this.inl.v.c.texture() && !this.pipOn) {
                WorkService.playTitle = this.inl.v.title;
                WorkService.main = true;
                WorkService.playing = true;
                WorkService.start(this);
                return;
            }
            boolean z = this.inl.v.pip;
            this.inl.v.pip = false;
            this.inl.background();
            this.inl.v.pip = z;
        }
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        super.onDestroy();
        this.inl.close();
        this.voice.stop();
        if (this.netCb != null) {
            try {
                this.cm.unregisterNetworkCallback(this.netCb);
            } catch (Exception e) {
            }
        }
        try {
            unregisterReceiver(this.rec);
        } catch (Exception e2) {
        }
        if (me == this) {
            me = null;
        }
        Iterator it = new ArrayList(this.tabs).iterator();
        while (it.hasNext()) {
            ((Tab) it.next()).destroy();
        }
        Iterator<Tab> it2 = this.held.iterator();
        while (it2.hasNext()) {
            it2.next().destroy();
        }
        this.tabs.clear();
        if (App.incognito && isFinishing()) {
            App.wipeIncognito(this);
            Process.killProcess(Process.myPid());
        }
    }

    @Override // android.app.Activity, android.content.ComponentCallbacks
    public void onConfigurationChanged(Configuration configuration) {
        super.onConfigurationChanged(configuration);
        refit();
        if (this.root == null || uiKey().equals(this.uiKey)) {
            return;
        }
        rebuild();
    }

    @Override // android.app.Activity, android.content.ComponentCallbacks2
    public void onTrimMemory(int i) {
        super.onTrimMemory(i);
        if (i < 15 || i == 20) {
            return;
        }
        Iterator<Tab> it = this.tabs.iterator();
        while (it.hasNext()) {
            Tab next = it.next();
            if (next != this.cur) {
                next.sleep();
            }
        }
    }

    @Override // android.app.Activity, android.view.Window.Callback
    public void onWindowFocusChanged(boolean z) {
        super.onWindowFocusChanged(z);
        if (z) {
            sysUi();
        }
    }

    void webFull(boolean z) {
        if (this.webFull == z || this.bar == null) {
            return;
        }
        this.webFull = z;
        this.bar.setVisibility(z ? 8 : 0);
        this.pb.setVisibility(4);
        this.root.requestApplyInsets();
        sysUi();
    }

    void sysUi() {
        boolean z = this.fullV != null || this.inl.full();
        boolean z2 = z || P.b("fullscreen");
        if (z) {
            getWindow().setNavigationBarColor(-16777216);
        } else {
            getWindow().setNavigationBarColor(Ui.bg);
        }
        View decorView = getWindow().getDecorView();
        int systemUiVisibility = decorView.getSystemUiVisibility() | 1792;
        decorView.setSystemUiVisibility(z2 ? systemUiVisibility | 4102 : systemUiVisibility & (-4103));
        if (this.root != null) {
            this.root.requestApplyInsets();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public WindowInsets insets(WindowInsets windowInsets) {
        int i;
        int i2;
        int i3;
        int i4;
        int i5;
        int systemWindowInsetLeft = windowInsets.getSystemWindowInsetLeft();
        int systemWindowInsetTop = windowInsets.getSystemWindowInsetTop();
        int systemWindowInsetRight = windowInsets.getSystemWindowInsetRight();
        int systemWindowInsetBottom = windowInsets.getSystemWindowInsetBottom();
        Object callOn = Build.VERSION.SDK_INT >= 28 ? Ref.callOn(WindowInsets.class, windowInsets, "getDisplayCutout", new Class[0], new Object[0]) : null;
        if (callOn != null) {
            Integer num = (Integer) Ref.call(callOn, "getSafeInsetLeft", new Class[0], new Object[0]);
            Integer num2 = (Integer) Ref.call(callOn, "getSafeInsetTop", new Class[0], new Object[0]);
            Integer num3 = (Integer) Ref.call(callOn, "getSafeInsetRight", new Class[0], new Object[0]);
            int intValue = num == null ? 0 : num.intValue();
            i2 = num2 == null ? 0 : num2.intValue();
            i = num3 == null ? 0 : num3.intValue();
            i3 = intValue;
        } else {
            i = 0;
            i2 = 0;
            i3 = 0;
        }
        boolean z = getResources().getConfiguration().orientation == 2;
        if (this.fullV != null || this.inl.full() || this.webFull) {
            i4 = 0;
            i = 0;
            i2 = 0;
            i3 = 0;
        } else if (P.b("fullscreen")) {
            i4 = systemWindowInsetBottom < Ui.dp(120.0f) ? 0 : systemWindowInsetBottom;
        } else {
            if (z) {
                systemWindowInsetLeft = Math.max(systemWindowInsetLeft, i3);
                i5 = Math.max(systemWindowInsetRight, i);
            } else if (systemWindowInsetLeft <= i3) {
                i5 = systemWindowInsetRight;
                systemWindowInsetLeft = 0;
            } else {
                i5 = systemWindowInsetRight;
            }
            int i6 = (z || i5 > i) ? i5 : 0;
            i2 = Math.max(systemWindowInsetTop, i2);
            i4 = systemWindowInsetBottom;
            i = i6;
            i3 = systemWindowInsetLeft;
        }
        if (this.root.getPaddingLeft() != i3 || this.root.getPaddingTop() != i2 || this.root.getPaddingRight() != i || this.root.getPaddingBottom() != i4) {
            this.root.setPadding(i3, i2, i, i4);
        }
        return windowInsets.consumeSystemWindowInsets();
    }

    void refit() {
        int length = new int[]{0, 250, 700}.length;
        for (int i = 0; i < length; i++) {
            this.h.postDelayed(new Runnable() { // from class: app.parus.MainActivity.6
                @Override // java.lang.Runnable
                public void run() {
                    if (MainActivity.this.root != null) {
                        MainActivity.this.sysUi();
                        MainActivity.this.sync(MainActivity.this.cur);
                        MainActivity.this.getWindow().getDecorView().requestApplyInsets();
                    }
                }
            }, r1[i]);
        }
    }

    private String uiKey() {
        Ui.init(this);
        return Ui.dark + P.s("accent") + P.s("bar") + P.b("homeStats") + P.b("vButton") + P.s("wall") + P.b("tintBar") + P.l("wallT") + P.b("amoled");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void rebuild() {
        this.inl.close();
        setTheme(Ui.dark ? android.R.style.Theme.Material.NoActionBar : android.R.style.Theme.Material.Light.NoActionBar);
        closeGrid();
        Iterator<Tab> it = this.tabs.iterator();
        while (it.hasNext()) {
            Tab next = it.next();
            if (next.web != null && next.web.getParent() != null) {
                ((ViewGroup) next.web.getParent()).removeView(next.web);
            }
        }
        build();
        if (this.cur != null) {
            select(this.cur);
        }
    }

    private void lock() {
        Intent createConfirmDeviceCredentialIntent;
        if (P.b("lock") && (createConfirmDeviceCredentialIntent = ((KeyguardManager) getSystemService("keyguard")).createConfirmDeviceCredentialIntent("Парус", "Подтвердите, что это вы")) != null) {
            this.locked = true;
            this.root.setVisibility(4);
            startActivityForResult(createConfirmDeviceCredentialIntent, 9);
        }
    }

    private void clearOnExit() {
        if (P.b("clrHist")) {
            Db.get().clearHistory(0L);
        }
        if (P.b("clrCookies")) {
            CookieManager.getInstance().removeAllCookies(null);
            WebStorage.getInstance().deleteAllData();
        }
        if (P.b("clrCache")) {
            WebView webView = new WebView(this);
            webView.clearCache(true);
            webView.destroy();
        }
        if (P.b("clrTabs")) {
            new File(getFilesDir(), "session.json").delete();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void exit() {
        this.inl.close();
        if (P.b("clrTabs")) {
            Iterator<Tab> it = this.tabs.iterator();
            while (it.hasNext()) {
                it.next().destroy();
            }
            this.tabs.clear();
            this.cur = null;
        }
        save();
        if (!App.incognito) {
            clearOnExit();
        }
        finishAndRemoveTask();
    }

    private void build() {
        int i;
        this.uiKey = uiKey();
        Ui.bars(this, Ui.toolbar());
        boolean equals = P.s("bar").equals("bottom");
        this.root = new FrameLayout(this) { // from class: app.parus.MainActivity.7
            @Override // android.view.ViewGroup, android.view.View
            public WindowInsets dispatchApplyWindowInsets(WindowInsets windowInsets) {
                return MainActivity.this.insets(windowInsets);
            }
        };
        this.root.setBackgroundColor(Ui.bg);
        this.main = Ui.col(this);
        this.root.addView(this.main, new FrameLayout.LayoutParams(-1, -1));
        this.bar = new Bar();
        this.bar.setGravity(16);
        this.bar.setBackgroundColor(Ui.toolbar());
        this.bar.setPadding(Ui.dp(4.0f), 0, Ui.dp(4.0f), 0);
        this.bar.addView(Ui.btn(this, R.drawable.i_home, "Домой", new Runnable() { // from class: app.parus.MainActivity.8
            @Override // java.lang.Runnable
            public void run() {
                MainActivity.this.hideSuggest();
                MainActivity.this.goHome();
            }
        }), Ui.lp(Ui.dp(44.0f), Ui.dp(48.0f), 0.0f));
        this.pill = Ui.row(this);
        LinearLayout linearLayout = this.pill;
        if (!P.b("tintBar") || App.incognito) {
            i = Ui.pill;
        } else {
            i = Ui.mix(Ui.bg, Ui.dark ? Ui.pill : -1, Ui.dark ? 0.55f : 0.7f);
        }
        linearLayout.setBackground(Ui.ripple(Ui.round(i, 24.0f), 24.0f));
        this.pill.setClipToOutline(true);
        this.shield = Ui.btn(this, R.drawable.i_shield, "Защита и настройки сайта", new Runnable() { // from class: app.parus.MainActivity.9
            @Override // java.lang.Runnable
            public void run() {
                if (MainActivity.this.cur == null || MainActivity.this.cur.home()) {
                    return;
                }
                MainActivity.this.siteSheet();
            }
        });
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.addView(this.shield, new FrameLayout.LayoutParams(-1, -1));
        this.badge = Ui.tv(this, TtmlNode.ANONYMOUS_REGION_ID, 9.0f, Ui.onAccent);
        this.badge.setGravity(17);
        this.badge.setBackground(Ui.round(Ui.accent, 7.0f));
        this.badge.setPadding(Ui.dp(4.0f), 0, Ui.dp(4.0f), 0);
        FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(-2, Ui.dp(14.0f), 53);
        layoutParams.topMargin = Ui.dp(5.0f);
        frameLayout.addView(this.badge, layoutParams);
        this.pill.addView(frameLayout, Ui.lp(Ui.dp(42.0f), Ui.dp(44.0f), 0.0f));
        this.url = new EditText(this);
        this.url.setBackground(null);
        this.url.setSingleLine(true);
        this.url.setTextSize(15.5f);
        this.url.setTextColor(Ui.text);
        this.url.setHintTextColor(Ui.sub);
        this.url.setHint(App.incognito ? "Поиск без следов" : "Введите запрос или адрес");
        this.url.setInputType(17);
        this.url.setImeOptions((App.incognito ? C.DEFAULT_MUXED_BUFFER_SIZE : 0) | 268435458);
        this.url.setPadding(0, 0, 0, 0);
        Ui.soft(this.url);
        this.url.setSelectAllOnFocus(true);
        this.pill.addView(this.url, Ui.lp(0, Ui.dp(44.0f), 1.0f));
        this.reload = Ui.btn(this, R.drawable.i_refresh, "Обновить", new Runnable() { // from class: app.parus.MainActivity.10
            @Override // java.lang.Runnable
            public void run() {
                if (MainActivity.this.url.hasFocus()) {
                    if (MainActivity.this.url.length() != 0) {
                        MainActivity.this.url.setText(TtmlNode.ANONYMOUS_REGION_ID);
                        return;
                    } else {
                        MainActivity.this.hideSuggest();
                        MainActivity.this.voice.search();
                        return;
                    }
                }
                if (MainActivity.this.cur != null) {
                    if (!MainActivity.this.cur.loading || MainActivity.this.cur.web == null) {
                        MainActivity.this.cur.reload();
                        return;
                    }
                    MainActivity.this.cur.web.stopLoading();
                    MainActivity.this.cur.loading = false;
                    MainActivity.this.cur.veil(false);
                    MainActivity.this.sync(MainActivity.this.cur);
                }
            }
        });
        this.pill.addView(this.reload, Ui.lp(Ui.dp(40.0f), Ui.dp(44.0f), 0.0f));
        this.bar.addView(this.pill, Ui.lpm(0, Ui.dp(44.0f), 1.0f, 2, 6, 2, 6));
        FrameLayout frameLayout2 = new FrameLayout(this);
        frameLayout2.setBackground(Ui.circle());
        frameLayout2.setContentDescription("Вкладки");
        this.count = Ui.bold(Ui.tv(this, "1", 12.0f, Ui.text));
        this.count.setGravity(17);
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setStroke(Ui.dp(1.8f), Ui.text);
        gradientDrawable.setCornerRadius(Ui.dp(7.0f));
        this.count.setBackground(gradientDrawable);
        frameLayout2.addView(this.count, new FrameLayout.LayoutParams(Ui.dp(22.0f), Ui.dp(22.0f), 17));
        frameLayout2.setOnClickListener(Ui.on(new Runnable() { // from class: app.parus.MainActivity.11
            @Override // java.lang.Runnable
            public void run() {
                MainActivity.this.hideSuggest();
                MainActivity.this.openGrid();
            }
        }));
        frameLayout2.setOnLongClickListener(new View.OnLongClickListener() { // from class: app.parus.MainActivity.12
            @Override // android.view.View.OnLongClickListener
            public boolean onLongClick(View view) {
                MainActivity.this.add(null, true);
                return true;
            }
        });
        this.bar.addView(frameLayout2, Ui.lp(Ui.dp(42.0f), Ui.dp(48.0f), 0.0f));
        this.bar.addView(Ui.btn(this, R.drawable.i_more_vert, "Меню", new Runnable() { // from class: app.parus.MainActivity.13
            @Override // java.lang.Runnable
            public void run() {
                MainActivity.this.hideSuggest();
                MainActivity.this.menu();
            }
        }), Ui.lp(Ui.dp(40.0f), Ui.dp(48.0f), 0.0f));
        this.pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        this.pb.setProgressTintList(ColorStateList.valueOf(Ui.accent));
        this.pb.setProgressBackgroundTintList(ColorStateList.valueOf(0));
        this.content = new FrameLayout(this);
        this.find = Ui.row(this);
        this.find.setBackgroundColor(Ui.toolbar());
        this.find.setPadding(Ui.dp(16.0f), 0, Ui.dp(4.0f), 0);
        this.fq = new EditText(this);
        this.fq.setBackground(null);
        this.fq.setHint("Найти на странице");
        this.fq.setSingleLine(true);
        this.fq.setTextColor(Ui.text);
        this.fq.setHintTextColor(Ui.sub);
        this.fq.setTextSize(16.0f);
        Ui.soft(this.fq);
        this.find.addView(this.fq, Ui.lp(0, Ui.dp(56.0f), 1.0f));
        this.fnum = Ui.tv(this, TtmlNode.ANONYMOUS_REGION_ID, 13.0f, Ui.sub);
        this.find.addView(this.fnum);
        ImageView btn = Ui.btn(this, R.drawable.i_expand_more, "Назад", new Runnable() { // from class: app.parus.MainActivity.14
            @Override // java.lang.Runnable
            public void run() {
                if (MainActivity.this.cur == null || MainActivity.this.cur.web == null) {
                    return;
                }
                MainActivity.this.cur.web.findNext(false);
            }
        });
        btn.setRotation(180.0f);
        this.find.addView(btn, Ui.lp(Ui.dp(44.0f), Ui.dp(48.0f), 0.0f));
        this.find.addView(Ui.btn(this, R.drawable.i_expand_more, "Дальше", new Runnable() { // from class: app.parus.MainActivity.15
            @Override // java.lang.Runnable
            public void run() {
                if (MainActivity.this.cur == null || MainActivity.this.cur.web == null) {
                    return;
                }
                MainActivity.this.cur.web.findNext(true);
            }
        }), Ui.lp(Ui.dp(44.0f), Ui.dp(48.0f), 0.0f));
        this.find.addView(Ui.btn(this, R.drawable.i_close, "Закрыть", new Runnable() { // from class: app.parus.MainActivity.16
            @Override // java.lang.Runnable
            public void run() {
                MainActivity.this.endFind();
            }
        }), Ui.lp(Ui.dp(44.0f), Ui.dp(48.0f), 0.0f));
        this.find.setVisibility(8);
        this.fq.addTextChangedListener(new W() { // from class: app.parus.MainActivity.17
            @Override // app.parus.MainActivity.W
            void ch(String str) {
                if (MainActivity.this.cur != null && MainActivity.this.cur.web != null) {
                    MainActivity.this.cur.web.findAllAsync(str);
                }
                if (str.isEmpty()) {
                    MainActivity.this.fnum.setText(TtmlNode.ANONYMOUS_REGION_ID);
                }
            }
        });
        LinearLayout.LayoutParams lpm = Ui.lpm(-1, Ui.dp(3.0f), 0.0f, 0, equals ? 0 : -3, 0, equals ? -3 : 0);
        if (equals) {
            this.main.addView(this.content, Ui.lp(-1, 0, 1.0f));
            this.main.addView(this.pb, lpm);
            this.main.addView(this.find);
            this.main.addView(this.bar);
        } else {
            this.main.addView(this.bar);
            this.main.addView(this.find);
            this.main.addView(this.pb, lpm);
            this.main.addView(this.content, Ui.lp(-1, 0, 1.0f));
            this.pb.setTranslationZ(4.0f);
        }
        this.sug = new ListView(this);
        this.sug.setBackgroundColor(Ui.bg);
        this.sug.setDivider(null);
        this.sug.setVisibility(8);
        if (equals) {
            this.sug.setStackFromBottom(false);
        }
        FrameLayout.LayoutParams layoutParams2 = new FrameLayout.LayoutParams(-1, -1);
        if (equals) {
            layoutParams2.bottomMargin = Ui.dp(56.0f);
        } else {
            layoutParams2.topMargin = Ui.dp(56.0f);
        }
        this.root.addView(this.sug, layoutParams2);
        this.vbtn = Ui.bold(Ui.tv(this, TtmlNode.ANONYMOUS_REGION_ID, 14.5f, Ui.onAccent));
        this.vbtn.setBackground(Ui.ripple(Ui.round(Ui.accent, 18.0f), 18.0f));
        this.vbtn.setElevation(Ui.dp(6.0f));
        this.vbtn.setGravity(16);
        this.vbtn.setPadding(Ui.dp(16.0f), 0, Ui.dp(20.0f), 0);
        this.vbtn.setCompoundDrawablesWithIntrinsicBounds(Ui.icon(this, R.drawable.i_play_arrow, Ui.onAccent), (Drawable) null, (Drawable) null, (Drawable) null);
        this.vbtn.setCompoundDrawablePadding(Ui.dp(4.0f));
        this.vbtn.setVisibility(8);
        this.vbtn.setOnClickListener(Ui.on(new Runnable() { // from class: app.parus.MainActivity.18
            @Override // java.lang.Runnable
            public void run() {
                MainActivity.this.videoSheet(MainActivity.this.cur, null);
            }
        }));
        this.vbtn.setOnLongClickListener(new View.OnLongClickListener() { // from class: app.parus.MainActivity.19
            @Override // android.view.View.OnLongClickListener
            public boolean onLongClick(View view) {
                view.setVisibility(8);
                return true;
            }
        });
        FrameLayout.LayoutParams layoutParams3 = new FrameLayout.LayoutParams(-2, Ui.dp(54.0f), 85);
        layoutParams3.setMargins(0, 0, Ui.dp(16.0f), Ui.dp(equals ? 80.0f : 24.0f));
        this.root.addView(this.vbtn, layoutParams3);
        this.ptr = new ImageView(this);
        this.ptr.setImageDrawable(Ui.icon(this, R.drawable.i_refresh, Ui.accent));
        this.ptr.setScaleType(ImageView.ScaleType.CENTER);
        this.ptr.setBackground(Ui.round(Ui.dark ? Ui.pill : -1, 22.0f));
        this.ptr.setElevation(Ui.dp(5.0f));
        this.ptr.setVisibility(8);
        FrameLayout.LayoutParams layoutParams4 = new FrameLayout.LayoutParams(Ui.dp(44.0f), Ui.dp(44.0f), 49);
        layoutParams4.topMargin = Ui.dp(equals ? 0.0f : 56.0f);
        this.root.addView(this.ptr, layoutParams4);
        this.snackBox = Ui.row(this);
        this.snackBox.setBackground(Ui.round(-13749962, 18.0f));
        this.snackBox.setPadding(Ui.dp(16.0f), Ui.dp(6.0f), Ui.dp(6.0f), Ui.dp(6.0f));
        this.snackBox.setElevation(Ui.dp(16.0f));
        this.snackBox.setMinimumHeight(Ui.dp(48.0f));
        this.snack = Ui.tv(this, TtmlNode.ANONYMOUS_REGION_ID, 14.0f, -1);
        this.snack.setMaxLines(3);
        this.snackBox.addView(this.snack, Ui.lp(0, -2, 1.0f));
        this.snackBtn = Ui.bold(Ui.tv(this, TtmlNode.ANONYMOUS_REGION_ID, 14.0f, -5715974));
        this.snackBtn.setPadding(Ui.dp(14.0f), Ui.dp(10.0f), Ui.dp(14.0f), Ui.dp(10.0f));
        this.snackBtn.setBackground(Ui.ripple(null, 18.0f));
        this.snackBox.addView(this.snackBtn);
        this.snackBox.setVisibility(8);
        FrameLayout.LayoutParams layoutParams5 = new FrameLayout.LayoutParams(-1, -2, 80);
        layoutParams5.setMargins(Ui.dp(12.0f), 0, Ui.dp(12.0f), Ui.dp(equals ? 68.0f : 14.0f));
        this.root.addView(this.snackBox, layoutParams5);
        setContentView(this.root);
        sysUi();
        homeView();
        this.url.setOnFocusChangeListener(new View.OnFocusChangeListener() { // from class: app.parus.MainActivity.20
            @Override // android.view.View.OnFocusChangeListener
            public void onFocusChange(View view, boolean z) {
                if (z) {
                    MainActivity.this.url.setText((MainActivity.this.cur == null || MainActivity.this.cur.home()) ? TtmlNode.ANONYMOUS_REGION_ID : MainActivity.this.cur.url);
                    MainActivity.this.url.selectAll();
                    MainActivity.this.suggest(TtmlNode.ANONYMOUS_REGION_ID);
                    MainActivity.this.sug.setVisibility(0);
                } else {
                    MainActivity.this.sug.setVisibility(8);
                    MainActivity.this.url.post(new Runnable() { // from class: app.parus.MainActivity.20.1
                        @Override // java.lang.Runnable
                        public void run() {
                            if (MainActivity.this.url.hasFocus()) {
                                return;
                            }
                            MainActivity.this.url.setFocusable(false);
                        }
                    });
                }
                MainActivity.this.sync(MainActivity.this.cur);
            }
        });
        this.url.setFocusable(false);
        this.url.setOnTouchListener(new View.OnTouchListener() { // from class: app.parus.MainActivity.21
            @Override // android.view.View.OnTouchListener
            public boolean onTouch(View view, MotionEvent motionEvent) {
                if (MainActivity.this.url.hasFocus()) {
                    return false;
                }
                if (motionEvent.getActionMasked() != 1 || motionEvent.getX() < 0.0f || motionEvent.getX() > view.getWidth() || motionEvent.getY() < 0.0f || motionEvent.getY() > view.getHeight()) {
                    return true;
                }
                MainActivity.this.focusUrl();
                return true;
            }
        });
        this.url.setOnClickListener(new View.OnClickListener() { // from class: app.parus.MainActivity.22
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                if (MainActivity.this.url.hasFocus()) {
                    return;
                }
                MainActivity.this.focusUrl();
            }
        });
        this.url.setOnEditorActionListener(new TextView.OnEditorActionListener() { // from class: app.parus.MainActivity.23
            @Override // android.widget.TextView.OnEditorActionListener
            public boolean onEditorAction(TextView textView, int i2, KeyEvent keyEvent) {
                if (keyEvent == null || keyEvent.getAction() != 1) {
                    MainActivity.this.go(MainActivity.this.url.getText().toString());
                }
                return true;
            }
        });
        this.url.addTextChangedListener(new W() { // from class: app.parus.MainActivity.24
            @Override // app.parus.MainActivity.W
            void ch(String str) {
                if (MainActivity.this.url.hasFocus()) {
                    MainActivity.this.reload.setImageDrawable(Ui.icon(MainActivity.this, str.isEmpty() ? R.drawable.i_mic : R.drawable.i_close, Ui.text));
                    MainActivity mainActivity = MainActivity.this;
                    if (MainActivity.this.cur != null && str.equals(MainActivity.this.cur.url)) {
                        str = TtmlNode.ANONYMOUS_REGION_ID;
                    }
                    mainActivity.suggest(str);
                }
            }
        });
        this.content.setFocusableInTouchMode(true);
        this.content.requestFocus();
    }

    private class Bar extends LinearLayout {
        private int m;
        private final int slop;
        private float x0;
        private float y0;

        Bar() {
            super(MainActivity.this);
            this.slop = Ui.dp(18.0f);
        }

        @Override // android.view.ViewGroup
        public boolean onInterceptTouchEvent(MotionEvent motionEvent) {
            if (MainActivity.this.url.hasFocus() || !P.b("swipeBar")) {
                return false;
            }
            if (motionEvent.getActionMasked() == 0) {
                this.x0 = motionEvent.getX();
                this.y0 = motionEvent.getY();
                this.m = 0;
            } else if (motionEvent.getActionMasked() == 2 && this.m == 0) {
                float abs = Math.abs(motionEvent.getX() - this.x0);
                float y = motionEvent.getY() - this.y0;
                if (abs <= this.slop || abs <= Math.abs(y) * 1.6f) {
                    if ((P.s("bar").equals("bottom") ? -y : y) > this.slop && Math.abs(y) > abs * 1.6f) {
                        this.m = 2;
                    }
                } else {
                    this.m = 1;
                }
            }
            return this.m != 0;
        }

        @Override // android.view.View
        public boolean onTouchEvent(MotionEvent motionEvent) {
            int actionMasked = motionEvent.getActionMasked();
            float x = motionEvent.getX() - this.x0;
            if (actionMasked == 0) {
                this.x0 = motionEvent.getX();
                this.y0 = motionEvent.getY();
            } else {
                if (this.m == 1 && actionMasked == 2) {
                    int indexOf = (x < 0.0f ? 1 : -1) + MainActivity.this.tabs.indexOf(MainActivity.this.cur);
                    MainActivity.this.content.setTranslationX(((indexOf < 0 || indexOf >= MainActivity.this.tabs.size()) ? 0.18f : 0.55f) * x);
                }
                if (actionMasked == 1 || actionMasked == 3) {
                    if (this.m == 2 && actionMasked == 1) {
                        if (Math.abs(motionEvent.getY() - this.y0) > Ui.dp(28.0f)) {
                            MainActivity.this.openGrid();
                        }
                    } else if (this.m == 1) {
                        int indexOf2 = MainActivity.this.tabs.indexOf(MainActivity.this.cur) + (x < 0.0f ? 1 : -1);
                        if (actionMasked != 1 || Math.abs(x) <= Ui.dp(70.0f) || indexOf2 < 0 || indexOf2 >= MainActivity.this.tabs.size()) {
                            MainActivity.this.content.animate().translationX(0.0f).setDuration(150L).start();
                        } else {
                            final float width = (x < 0.0f ? 1 : -1) * getWidth();
                            final Tab tab = MainActivity.this.tabs.get(indexOf2);
                            MainActivity.this.content.animate().translationX(-width).setDuration(130L).withEndAction(new Runnable() { // from class: app.parus.MainActivity.Bar.1
                                @Override // java.lang.Runnable
                                public void run() {
                                    if (MainActivity.this.tabs.contains(tab)) {
                                        MainActivity.this.select(tab);
                                    }
                                    MainActivity.this.content.setTranslationX(width);
                                    MainActivity.this.content.animate().translationX(0.0f).setDuration(170L).start();
                                }
                            }).start();
                        }
                    }
                    this.m = 0;
                }
            }
            return true;
        }
    }

    static abstract class W implements TextWatcher {
        abstract void ch(String str);

        W() {
        }

        @Override // android.text.TextWatcher
        public void afterTextChanged(Editable editable) {
            ch(editable.toString());
        }

        @Override // android.text.TextWatcher
        public void beforeTextChanged(CharSequence charSequence, int i, int i2, int i3) {
        }

        @Override // android.text.TextWatcher
        public void onTextChanged(CharSequence charSequence, int i, int i2, int i3) {
        }
    }

    /* JADX WARN: Multi-variable type inference failed */
    private void homeView() {
        ImageView imageView;
        this.home = new ScrollView(this);
        this.home.setBackgroundColor(Ui.bg);
        this.home.setFillViewport(true);
        LinearLayout col = Ui.col(this);
        col.setGravity(1);
        col.setPadding(Ui.dp(20.0f), Ui.dp(48.0f), Ui.dp(20.0f), Ui.dp(40.0f));
        this.home.addView(col);
        if (App.incognito) {
            ImageView imageView2 = new ImageView(this);
            imageView2.setImageDrawable(Ui.icon(this, R.drawable.i_visibility_off, Ui.text));
            col.addView(imageView2, Ui.lp(Ui.dp(72.0f), Ui.dp(72.0f), 0.0f));
            col.addView(Ui.bold(Ui.tv(this, "Режим инкогнито", 24.0f, Ui.text)), Ui.lpm(-2, -2, 0.0f, 0, 16, 0, 12));
            TextView tv = Ui.tv(this, "История, cookie и данные сайтов сотрутся, когда вы закроете этот режим. Скачанные файлы и закладки останутся.\n\nСайты, провайдер и администратор сети всё равно могут видеть, что вы заходили.", 15.0f, Ui.sub);
            tv.setGravity(17);
            col.addView(tv);
        } else {
            boolean wall = Ui.wall();
            int i = wall ? -1 : Ui.text;
            int i2 = wall ? -419430401 : Ui.sub;
            int i3 = wall ? 872415231 : Ui.card;
            int i4 = wall ? Ui.dark ? -434299101 : -218103809 : Ui.pill;
            if (wall) {
                this.home.setBackground(new Ui.Wall(P.s("wall"), 0.0f));
            }
            col.setPadding(Ui.dp(20.0f), Ui.dp(56.0f), Ui.dp(20.0f), Ui.dp(40.0f));
            col.setPadding(Ui.dp(20.0f), Ui.dp(10.0f), Ui.dp(20.0f), Ui.dp(40.0f));
            LinearLayout row = Ui.row(this);
            ImageView btn = Ui.btn(this, R.drawable.i_palette, "Темы", new Runnable() { // from class: app.parus.MainActivity.26
                @Override // java.lang.Runnable
                public void run() {
                    MainActivity.this.settings("look");
                }
            });
            btn.setImageDrawable(Ui.icon(this, R.drawable.i_palette, wall ? -1 : Ui.sub));
            row.addView(btn, Ui.lp(Ui.dp(42.0f), Ui.dp(42.0f), 0.0f));
            row.addView(new View(this), Ui.lp(0, 1, 1.0f));
            String s = P.s("gname");
            if (!signed() || s.isEmpty()) {
                ImageView imageView3 = new ImageView(this);
                imageView3.setImageDrawable(Ui.icon(this, R.drawable.i_account_circle, wall ? -1 : Ui.sub));
                imageView3.setScaleType(ImageView.ScaleType.FIT_CENTER);
                imageView3.setPadding(Ui.dp(3.0f), Ui.dp(3.0f), Ui.dp(3.0f), Ui.dp(3.0f));
                imageView3.setBackground(Ui.circle());
                imageView = imageView3;
            } else {
                TextView bold = Ui.bold(Ui.tv(this, s.substring(0, 1).toUpperCase(), 16.0f, Ui.onAccent));
                bold.setGravity(17);
                bold.setBackground(Ui.ripple(Ui.round(Ui.accent, 18.0f), 18.0f));
                imageView = bold;
            }
            imageView.setContentDescription("Аккаунт Google");
            imageView.setOnClickListener(Ui.on(new Runnable() { // from class: app.parus.MainActivity.27
                @Override // java.lang.Runnable
                public void run() {
                    MainActivity.this.google();
                }
            }));
            row.addView(imageView, Ui.lp(Ui.dp(36.0f), Ui.dp(36.0f), 0.0f));
            col.addView(row, Ui.lpm(-1, -2, 0.0f, 0, 0, 0, 18));
            ImageView imageView4 = new ImageView(this);
            imageView4.setImageResource(R.mipmap.ic);
            col.addView(imageView4, Ui.lp(Ui.dp(76.0f), Ui.dp(76.0f), 0.0f));
            TextView tv2 = Ui.tv(this, "Парус", 30.0f, i);
            tv2.setTypeface(Typeface.create("sans-serif-medium", 0));
            tv2.setLetterSpacing(-0.01f);
            if (wall) {
                tv2.setShadowLayer(10.0f, 0.0f, 2.0f, 1426063360);
            }
            col.addView(tv2, Ui.lpm(-2, -2, 0.0f, 0, 10, 0, 26));
            LinearLayout row2 = Ui.row(this);
            row2.setBackground(Ui.ripple(Ui.round(i4, 28.0f), 28.0f));
            row2.setPadding(Ui.dp(20.0f), 0, Ui.dp(6.0f), 0);
            row2.setElevation(wall ? Ui.dp(3.0f) : 0.0f);
            ImageView imageView5 = new ImageView(this);
            imageView5.setImageDrawable(Ui.icon(this, R.drawable.i_search, Ui.sub));
            row2.addView(imageView5, Ui.lpm(Ui.dp(22.0f), Ui.dp(22.0f), 0.0f, 0, 0, 14, 0));
            row2.addView(Ui.tv(this, "Поиск или адрес сайта", 16.0f, Ui.sub), Ui.lp(0, -2, 1.0f));
            ImageView btn2 = Ui.btn(this, R.drawable.i_mic, "Голосовой поиск", new Runnable() { // from class: app.parus.MainActivity.28
                @Override // java.lang.Runnable
                public void run() {
                    MainActivity.this.voice.search();
                }
            });
            btn2.setImageDrawable(Ui.icon(this, R.drawable.i_mic, Ui.accent));
            row2.addView(btn2, Ui.lp(Ui.dp(46.0f), Ui.dp(46.0f), 0.0f));
            row2.setOnClickListener(Ui.on(new Runnable() { // from class: app.parus.MainActivity.29
                @Override // java.lang.Runnable
                public void run() {
                    MainActivity.this.focusUrl();
                }
            }));
            col.addView(row2, Ui.lp(-1, Ui.dp(56.0f), 0.0f));
            GridLayout gridLayout = new GridLayout(this);
            gridLayout.setColumnCount(4);
            int min = (Math.min(getResources().getDisplayMetrics().widthPixels, Ui.dp(560.0f)) - Ui.dp(40.0f)) / 4;
            JSONArray tiles = tiles();
            for (final int i5 = 0; i5 < tiles.length(); i5++) {
                final JSONObject optJSONObject = tiles.optJSONObject(i5);
                View tile = tile(optJSONObject.optString("t"), optJSONObject.optString("u"), 0, wall);
                tile.setOnClickListener(Ui.on(new Runnable() { // from class: app.parus.MainActivity.30
                    @Override // java.lang.Runnable
                    public void run() {
                        MainActivity.this.cur.load(optJSONObject.optString("u"));
                    }
                }));
                tile.setOnLongClickListener(new View.OnLongClickListener() { // from class: app.parus.MainActivity.31
                    @Override // android.view.View.OnLongClickListener
                    public boolean onLongClick(View view) {
                        MainActivity.this.tileMenu(i5);
                        return true;
                    }
                });
                gridLayout.addView(tile, new ViewGroup.LayoutParams(min, Ui.dp(98.0f)));
            }
            View tile2 = tile("Добавить", TtmlNode.ANONYMOUS_REGION_ID, R.drawable.i_add, wall);
            tile2.setOnClickListener(Ui.on(new Runnable() { // from class: app.parus.MainActivity.32
                @Override // java.lang.Runnable
                public void run() {
                    Ui.input(MainActivity.this, "Адрес сайта", TtmlNode.ANONYMOUS_REGION_ID, "example.com", false, new Ui.Str() { // from class: app.parus.MainActivity.32.1
                        @Override // app.parus.Ui.Str
                        public void str(String str) {
                            if (str.trim().isEmpty()) {
                                return;
                            }
                            MainActivity.this.addTile(MainActivity.input(str.trim()), null);
                        }
                    });
                }
            }));
            gridLayout.addView(tile2, new ViewGroup.LayoutParams(min, Ui.dp(98.0f)));
            col.addView(gridLayout, Ui.lpm(-2, -2, 0.0f, 0, 22, 0, 14));
            if (P.b("homeStats") && P.b("ads")) {
                LinearLayout row3 = Ui.row(this);
                row3.setBackground(Ui.ripple(Ui.round(i3, 24.0f), 24.0f));
                row3.setPadding(Ui.dp(18.0f), Ui.dp(14.0f), Ui.dp(18.0f), Ui.dp(14.0f));
                ImageView imageView6 = new ImageView(this);
                imageView6.setScaleType(ImageView.ScaleType.CENTER);
                imageView6.setBackground(Ui.round(wall ? 872415231 : Ui.pill, 22.0f));
                imageView6.setImageDrawable(Ui.icon(this, R.drawable.i_shield, wall ? -1 : Ui.accent));
                row3.addView(imageView6, Ui.lpm(Ui.dp(44.0f), Ui.dp(44.0f), 0.0f, 0, 0, 14, 0));
                LinearLayout col2 = Ui.col(this);
                this.stat = Ui.bold(Ui.tv(this, TtmlNode.ANONYMOUS_REGION_ID, 19.0f, i));
                col2.addView(this.stat);
                col2.addView(Ui.tv(this, "заблокировано рекламы и слежки", 13.0f, i2));
                row3.addView(col2);
                row3.setOnClickListener(Ui.on(new Runnable() { // from class: app.parus.MainActivity.33
                    @Override // java.lang.Runnable
                    public void run() {
                        MainActivity.this.settings("ads");
                    }
                }));
                col.addView(row3, Ui.lp(-1, -2, 0.0f));
            } else {
                this.stat = null;
            }
            LinearLayout row4 = Ui.row(this);
            Object[][] objArr = {new Object[]{Integer.valueOf(R.drawable.i_download), "Загрузки", 0}, new Object[]{Integer.valueOf(R.drawable.i_bookmarks), "Закладки", 1}, new Object[]{Integer.valueOf(R.drawable.i_history), "История", 2}, new Object[]{Integer.valueOf(R.drawable.i_palette), "Темы", 3}};
            int length = objArr.length;
            int i6 = 0;
            while (true) {
                int i7 = i6;
                if (i7 >= length) {
                    col.addView(row4, Ui.lp(-1, -2, 0.0f));
                    return;
                }
                final Object[] objArr2 = objArr[i7];
                LinearLayout col3 = Ui.col(this);
                col3.setGravity(17);
                col3.setBackground(Ui.ripple(Ui.round(i3, 24.0f), 24.0f));
                ImageView imageView7 = new ImageView(this);
                imageView7.setImageDrawable(Ui.icon(this, ((Integer) objArr2[0]).intValue(), wall ? -1 : Ui.accent));
                col3.addView(imageView7, Ui.lpm(Ui.dp(24.0f), Ui.dp(24.0f), 0.0f, 0, 0, 0, 5));
                col3.addView(Ui.tv(this, (String) objArr2[1], 12.5f, i));
                col3.setOnClickListener(Ui.on(new Runnable() { // from class: app.parus.MainActivity.34
                    @Override // java.lang.Runnable
                    public void run() {
                        int k = MainActivity.k(objArr2);
                        if (k == 0) {
                            MainActivity.this.downloads();
                        } else if (k == 3) {
                            MainActivity.this.settings("look");
                        } else {
                            MainActivity.this.library(k == 1);
                        }
                    }
                }));
                row4.addView(col3, Ui.lpm(0, Ui.dp(76.0f), 1.0f, k(objArr2) == 0 ? 0 : 5, 10, k(objArr2) == 3 ? 0 : 5, 0));
                i6 = i7 + 1;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static int k(Object[] objArr) {
        return ((Integer) objArr[2]).intValue();
    }

    /* JADX WARN: Multi-variable type inference failed */
    private View tile(String str, String str2, int i, boolean z) {
        ImageView imageView;
        int i2;
        LinearLayout col = Ui.col(this);
        col.setGravity(17);
        col.setBackground(Ui.ripple(null, 16.0f));
        Bitmap loadIcon = i == 0 ? loadIcon(FilterEngine.host(str2)) : null;
        if (i == 0 && loadIcon == null) {
            TextView bold = Ui.bold(Ui.tv(this, letter(str2), 20.0f, Ui.accent));
            bold.setGravity(17);
            imageView = bold;
        } else {
            imageView = new ImageView(this);
            imageView.setScaleType(loadIcon != null ? ImageView.ScaleType.FIT_CENTER : ImageView.ScaleType.CENTER);
            if (loadIcon != null) {
                imageView.setImageBitmap(loadIcon);
                imageView.setPadding(Ui.dp(12.0f), Ui.dp(12.0f), Ui.dp(12.0f), Ui.dp(12.0f));
            } else {
                imageView.setImageDrawable(Ui.icon(this, i, Ui.text));
            }
        }
        if (z) {
            i2 = Ui.dark ? -434299101 : -218103809;
        } else {
            i2 = Ui.pill;
        }
        imageView.setBackground(Ui.round(i2, 27.0f));
        col.addView(imageView, Ui.lp(Ui.dp(54.0f), Ui.dp(54.0f), 0.0f));
        TextView one = Ui.one(Ui.tv(this, str, 12.5f, z ? -1 : Ui.text));
        if (z) {
            one.setShadowLayer(6.0f, 0.0f, 1.0f, 1711276032);
        }
        one.setGravity(17);
        one.setPadding(Ui.dp(4.0f), Ui.dp(6.0f), Ui.dp(4.0f), 0);
        col.addView(one);
        return col;
    }

    static String letter(String str) {
        String strip = P.strip(FilterEngine.host(str));
        return strip.isEmpty() ? "•" : strip.substring(0, 1).toUpperCase(Locale.ROOT);
    }

    private JSONArray tiles() {
        try {
            String string = P.sp.getString("tiles", null);
            return string != null ? new JSONArray(string) : new JSONArray("[{\"t\":\"Google\",\"u\":\"https://www.google.com\"},{\"t\":\"YouTube\",\"u\":\"https://m.youtube.com\"},{\"t\":\"Википедия\",\"u\":\"https://ru.wikipedia.org\"},{\"t\":\"Telegram\",\"u\":\"https://web.telegram.org\"},{\"t\":\"GitHub\",\"u\":\"https://github.com\"},{\"t\":\"Переводчик\",\"u\":\"https://translate.google.com\"},{\"t\":\"Диск\",\"u\":\"https://drive.google.com\"}]");
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void addTile(String str, String str2) {
        try {
            JSONArray tiles = tiles();
            if (str2 == null || str2.isEmpty()) {
                str2 = P.strip(FilterEngine.host(str));
            }
            tiles.put(new JSONObject().put("t", str2).put("u", str));
            P.set("tiles", tiles.toString());
            refreshHome();
            Ui.toast(this, "Добавлено на главную");
        } catch (Exception e) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void tileMenu(final int i) {
        final JSONArray tiles = tiles();
        final JSONObject optJSONObject = tiles.optJSONObject(i);
        Ui.choose(this, optJSONObject.optString("t"), new String[]{"Открыть в новой вкладке", "Переименовать", "В начало", "Убрать"}, new Ui.Pick() { // from class: app.parus.MainActivity.35
            @Override // app.parus.Ui.Pick
            public void pick(int i2) {
                if (i2 == 0) {
                    MainActivity.this.add(null, true).load(optJSONObject.optString("u"));
                }
                if (i2 == 1) {
                    Ui.input(MainActivity.this, "Название", optJSONObject.optString("t"), TtmlNode.ANONYMOUS_REGION_ID, false, new Ui.Str() { // from class: app.parus.MainActivity.35.1
                        @Override // app.parus.Ui.Str
                        public void str(String str) {
                            try {
                                optJSONObject.put("t", str);
                                P.set("tiles", tiles.toString());
                                MainActivity.this.refreshHome();
                            } catch (Exception e) {
                            }
                        }
                    });
                }
                if (i2 == 2 || i2 == 3) {
                    JSONArray jSONArray = new JSONArray();
                    if (i2 == 2) {
                        jSONArray.put(optJSONObject);
                    }
                    for (int i3 = 0; i3 < tiles.length(); i3++) {
                        if (i3 != i) {
                            jSONArray.put(tiles.opt(i3));
                        }
                    }
                    P.set("tiles", jSONArray.toString());
                    MainActivity.this.refreshHome();
                }
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshHome() {
        ScrollView scrollView = this.home;
        homeView();
        if (scrollView.getParent() != null) {
            this.content.removeView(scrollView);
            this.content.addView(this.home, 0, new FrameLayout.LayoutParams(-1, -1));
        }
        sync(this.cur);
    }

    void saveIcon(String str, Bitmap bitmap) {
        if (App.incognito || bitmap == null || str.isEmpty()) {
            return;
        }
        try {
            File file = new File(getFilesDir(), "icons");
            file.mkdirs();
            File file2 = new File(file, str + ".png");
            if (!file2.exists() || file2.length() <= 0 || System.currentTimeMillis() - file2.lastModified() >= 604800000) {
                FileOutputStream fileOutputStream = new FileOutputStream(file2);
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, fileOutputStream);
                fileOutputStream.close();
            }
        } catch (Exception e) {
        }
    }

    private Bitmap loadIcon(String str) {
        File file = new File(getFilesDir(), "icons/" + str + ".png");
        if (file.exists()) {
            return BitmapFactory.decodeFile(file.getPath());
        }
        return null;
    }

    String asset(String str) {
        String str2 = this.assets.get(str);
        if (str2 == null) {
            try {
                str2 = new String(Net.read(getAssets().open(str), 4194304), C.UTF8_NAME);
            } catch (IOException e) {
                str2 = TtmlNode.ANONYMOUS_REGION_ID;
            }
            this.assets.put(str, str2);
        }
        return str2;
    }

    void sync(Tab tab) {
        if (tab != null && tab == this.cur && this.root != null) {
            boolean home = tab.home();
            boolean hasFocus = this.url.hasFocus();
            show(tab);
            this.count.setText(this.tabs.size() > 99 ? ":D" : TtmlNode.ANONYMOUS_REGION_ID + this.tabs.size());
            boolean adsOn = P.adsOn(tab.host());
            if (!hasFocus) {
                this.url.setText(home ? TtmlNode.ANONYMOUS_REGION_ID : disp(tab.url));
                this.shield.setImageDrawable(Ui.icon(this, home ? 2130837572 : !tab.url.startsWith("https") ? 2130837593 : adsOn ? 2130837576 : 2130837550, (home || tab.url.startsWith("https")) ? (home || !adsOn) ? Ui.sub : Ui.accent : -2061824));
            }
            int i = tab.blocked;
            this.badge.setVisibility((home || i <= 0 || !adsOn) ? 8 : 0);
            this.badge.setText(i > 99 ? "99+" : TtmlNode.ANONYMOUS_REGION_ID + i);
            this.reload.setImageDrawable(Ui.icon(this, (hasFocus && this.url.length() == 0) ? R.drawable.i_mic : (hasFocus || tab.loading) ? R.drawable.i_close : R.drawable.i_refresh, Ui.text));
            this.reload.setVisibility((!home || hasFocus) ? 0 : 8);
            this.pb.setVisibility((!tab.loading || home) ? 4 : 0);
            this.pb.setProgress(tab.progress);
            int size = (!P.b("vButton") || home || hasFocus || this.inl.on()) ? 0 : tab.videos().size();
            if ((size > 0) != (this.vbtn.getVisibility() == 0) || size > 0) {
                this.vbtn.setVisibility(size > 0 ? 0 : 8);
                this.vbtn.setText(size > 1 ? "Видео · " + size : "Видео");
            }
            if (this.stat == null || !home) {
                return;
            }
            this.stat.setText(String.format(Ui.Locale(), "%,d", Long.valueOf(AdBlock.total())));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String disp(String str) {
        String replaceFirst = str.replaceFirst("^https?://(www\\.|m\\.)?", TtmlNode.ANONYMOUS_REGION_ID);
        int indexOf = replaceFirst.indexOf(47);
        return indexOf > 0 ? replaceFirst.substring(0, indexOf) : replaceFirst;
    }

    /* JADX WARN: Multi-variable type inference failed */
    private void cover(Tab tab, boolean z) {
        TextView textView;
        if (!z) {
            if (this.veilOn) {
                this.veilOn = false;
                final LinearLayout linearLayout = this.veilV;
                linearLayout.animate().alpha(0.0f).setDuration(130L).withEndAction(new Runnable() { // from class: app.parus.MainActivity.36
                    @Override // java.lang.Runnable
                    public void run() {
                        if (linearLayout.getParent() != null) {
                            if (MainActivity.this.veilOn && linearLayout == MainActivity.this.veilV) {
                                return;
                            }
                            ((ViewGroup) linearLayout.getParent()).removeView(linearLayout);
                        }
                    }
                }).start();
                return;
            }
            return;
        }
        String host = tab.host();
        String str = host + Ui.dark + Ui.bg + this.content.hashCode();
        if (this.veilV != null) {
            this.veilV.animate().cancel();
        }
        if (this.veilV == null || !str.equals(this.veilK)) {
            if (this.veilV != null && this.veilV.getParent() != null) {
                ((ViewGroup) this.veilV.getParent()).removeView(this.veilV);
            }
            this.veilK = str;
            LinearLayout col = Ui.col(this);
            col.setGravity(17);
            col.setBackgroundColor(Ui.bg);
            col.setClickable(true);
            col.setPadding(Ui.dp(30.0f), 0, Ui.dp(30.0f), Ui.dp(70.0f));
            Bitmap loadIcon = loadIcon(host);
            if (loadIcon != null) {
                ImageView imageView = new ImageView(this);
                imageView.setImageBitmap(loadIcon);
                imageView.setPadding(Ui.dp(14.0f), Ui.dp(14.0f), Ui.dp(14.0f), Ui.dp(14.0f));
                textView = imageView;
            } else {
                TextView bold = Ui.bold(Ui.tv(this, letter(tab.url), 24.0f, Ui.accent));
                bold.setGravity(17);
                textView = bold;
            }
            textView.setBackground(Ui.round(Ui.pill, 32.0f));
            col.addView(textView, Ui.lp(Ui.dp(64.0f), Ui.dp(64.0f), 0.0f));
            TextView one = Ui.one(Ui.tv(this, P.strip(host), 15.0f, Ui.sub));
            one.setGravity(17);
            col.addView(one, Ui.lpm(-2, -2, 0.0f, 0, 14, 0, 0));
            this.veilV = col;
        }
        this.veilOn = true;
        this.veilV.setAlpha(1.0f);
        if (this.veilV.getParent() != this.content) {
            if (this.veilV.getParent() != null) {
                ((ViewGroup) this.veilV.getParent()).removeView(this.veilV);
            }
            this.content.addView(this.veilV, new FrameLayout.LayoutParams(-1, -1));
        }
    }

    private void show(Tab tab) {
        View view;
        if (tab.home()) {
            view = this.home;
        } else if (tab.error != null) {
            view = error(tab);
        } else {
            if (tab.web == null && !tab.wake()) {
                tab.load(tab.url);
                return;
            }
            view = tab.web;
        }
        cover(tab, tab.veil && tab.web != null && view == tab.web && tab.error == null);
        if (this.content.getChildAt(0) != view) {
            boolean z = this.veilV != null && this.veilV.getParent() == this.content;
            this.content.removeAllViews();
            if (view.getParent() != null) {
                ((ViewGroup) view.getParent()).removeView(view);
            }
            this.content.addView(view, new FrameLayout.LayoutParams(-1, -1));
            if (z) {
                this.content.addView(this.veilV, new FrameLayout.LayoutParams(-1, -1));
            }
            if (this.bar.getVisibility() == 0 || this.fullV != null) {
                return;
            }
            this.bar.setVisibility(0);
        }
    }

    private View error(final Tab tab) {
        String str = tab.id + tab.error + tab.loading;
        if (this.errView != null && str.equals(this.errKey) && this.errView.getParent() == this.content) {
            return this.errView;
        }
        this.errKey = str;
        LinearLayout col = Ui.col(this);
        col.setBackgroundColor(Ui.bg);
        col.setGravity(17);
        col.setPadding(Ui.dp(36.0f), 0, Ui.dp(36.0f), Ui.dp(60.0f));
        ImageView imageView = new ImageView(this);
        imageView.setImageDrawable(Ui.icon(this, R.drawable.i_public, Ui.sub));
        col.addView(imageView, Ui.lp(Ui.dp(64.0f), Ui.dp(64.0f), 0.0f));
        int indexOf = tab.error.indexOf(10);
        TextView bold = Ui.bold(Ui.tv(this, indexOf > 0 ? tab.error.substring(0, indexOf) : tab.error, 18.0f, Ui.text));
        bold.setGravity(17);
        col.addView(bold, Ui.lpm(-2, -2, 0.0f, 0, 18, 0, 8));
        TextView tv = Ui.tv(this, disp(tab.url) + (indexOf > 0 ? "\n" + tab.error.substring(indexOf + 1) : TtmlNode.ANONYMOUS_REGION_ID), 13.0f, Ui.sub);
        tv.setGravity(17);
        col.addView(tv);
        col.addView(Ui.button(this, "Обновить", true, new Runnable() { // from class: app.parus.MainActivity.37
            @Override // java.lang.Runnable
            public void run() {
                tab.reload();
            }
        }), Ui.lpm(-2, -2, 0.0f, 0, 22, 0, 0));
        if (!tab.loading) {
            if (!P.level(tab.host()).equals("off")) {
                col.addView(Ui.button(this, "Открыть без защиты", false, new Runnable() { // from class: app.parus.MainActivity.38
                    @Override // java.lang.Runnable
                    public void run() {
                        P.setLevel(tab.host(), "off");
                        tab.reload();
                    }
                }), Ui.lpm(-2, -2, 0.0f, 0, 10, 0, 0));
            }
            final String str2 = "Парус " + App.ver() + ", Android " + Build.VERSION.RELEASE + "\n" + tab.url + "\n" + tab.error;
            col.addView(Ui.button(this, "Скопировать отчёт", false, new Runnable() { // from class: app.parus.MainActivity.39
                @Override // java.lang.Runnable
                public void run() {
                    Ui.copy(MainActivity.this, str2);
                }
            }), Ui.lpm(-2, -2, 0.0f, 0, 10, 0, 0));
        }
        this.errView = col;
        return col;
    }

    private void later(Tab tab) {
        if (tab == this.cur) {
            this.h.removeCallbacks(this.lazy);
            this.h.postDelayed(this.lazy, 250L);
        }
    }

    void countChanged(Tab tab) {
        later(tab);
    }

    void mediaChanged(Tab tab) {
        later(tab);
    }

    void progress(Tab tab) {
        if (tab == this.cur) {
            this.pb.setProgress(tab.progress);
            if (tab.loading) {
                return;
            }
            sync(tab);
        }
    }

    void scrolled(Tab tab, int i, int i2) {
        if (tab == this.cur && P.b("barHide") && this.fullV == null && !this.url.hasFocus()) {
            if (Integer.signum(i2) != Integer.signum(this.acc)) {
                this.acc = 0;
            }
            this.acc += i2;
            if (i < Ui.dp(10.0f) || this.acc < (-Ui.dp(60.0f))) {
                this.bar.setVisibility(0);
            } else if (this.acc > Ui.dp(90.0f)) {
                this.bar.setVisibility(8);
            }
        }
    }

    void snack(String str, String str2, final Runnable runnable) {
        this.snack.setText(str);
        this.snackBtn.setVisibility(str2 == null ? 8 : 0);
        this.snackBtn.setText(str2);
        this.snackBtn.setOnClickListener(Ui.on(new Runnable() { // from class: app.parus.MainActivity.42
            @Override // java.lang.Runnable
            public void run() {
                MainActivity.this.unsnack.run();
                if (runnable != null) {
                    runnable.run();
                }
            }
        }));
        if (this.snackBox.getVisibility() != 0) {
            this.snackBox.setVisibility(0);
            this.snackBox.setAlpha(0.0f);
            this.snackBox.setTranslationY(Ui.dp(24.0f));
            this.snackBox.animate().alpha(1.0f).translationY(0.0f).setDuration(180L).start();
        }
        this.h.removeCallbacks(this.unsnack);
        this.h.postDelayed(this.unsnack, str2 == null ? 3000L : 7000L);
    }

    Tab add(Tab tab, boolean z) {
        Tab tab2 = new Tab(this);
        tab2.parent = tab;
        this.tabs.add(Math.max(0, Math.min(tab == null ? this.tabs.size() : this.tabs.indexOf(tab) + 1, this.tabs.size())), tab2);
        if (z || this.cur == null) {
            select(tab2);
        } else {
            sync(this.cur);
        }
        trim();
        return tab2;
    }

    void select(Tab tab) {
        this.inl.tab(tab);
        if (this.cur != null && this.cur != tab) {
            if (this.cur.web != null) {
                this.cur.snap();
                this.cur.web.onPause();
            }
            endFind();
        }
        this.cur = tab;
        tab.used = System.currentTimeMillis();
        if (tab.web != null) {
            tab.web.onResume();
        }
        this.acc = 0;
        sync(tab);
        save();
    }

    private void trim() {
        int max = Math.max(1, P.i("maxTabs"));
        while (true) {
            Tab tab = null;
            int i = 0;
            Iterator<Tab> it = this.tabs.iterator();
            while (it.hasNext()) {
                Tab next = it.next();
                if (next.web != null) {
                    i++;
                    if (next != this.cur) {
                        if (tab != null) {
                            if (next.used < tab.used) {
                            }
                        }
                        tab = next;
                    }
                }
                next = tab;
                tab = next;
            }
            if (i <= max || tab == null) {
                return;
            } else {
                tab.sleep();
            }
        }
    }

    void close(Tab tab) {
        this.held.remove(tab);
        int indexOf = this.tabs.indexOf(tab);
        if (indexOf >= 0) {
            final String str = tab.url;
            this.tabs.remove(indexOf);
            boolean z = tab == this.cur;
            tab.destroy();
            if (z) {
                this.cur = null;
                if (!this.tabs.isEmpty()) {
                    select((tab.parent == null || !this.tabs.contains(tab.parent)) ? this.tabs.get(Math.min(indexOf, this.tabs.size() - 1)) : tab.parent);
                } else {
                    if (App.incognito) {
                        finishAndRemoveTask();
                        return;
                    }
                    add(null, true);
                }
            } else {
                sync(this.cur);
            }
            save();
            if (str.equals(HOME) || App.incognito) {
                return;
            }
            this.closed.add(str);
            if (this.closed.size() > 20) {
                this.closed.remove(0);
            }
            snack("Вкладка закрыта", "Вернуть", new Runnable() { // from class: app.parus.MainActivity.43
                @Override // java.lang.Runnable
                public void run() {
                    if (MainActivity.this.closed.remove(str)) {
                        MainActivity.this.closeGrid();
                        MainActivity.this.add(null, true).load(str);
                    }
                }
            });
            return;
        }
        tab.destroy();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void goHome() {
        if (this.cur == null) {
            return;
        }
        if (!P.s(TtmlNode.START).equals("url") || P.s("homeUrl").isEmpty()) {
            this.cur.load(HOME);
        } else {
            this.cur.load(input(P.s("homeUrl")));
        }
    }

    private void save() {
        if (App.incognito) {
            return;
        }
        try {
            JSONArray jSONArray = new JSONArray();
            Iterator<Tab> it = this.tabs.iterator();
            while (it.hasNext()) {
                Tab next = it.next();
                jSONArray.put(new JSONObject().put("u", next.url).put("t", next.title));
            }
            App.write(new File(getFilesDir(), "session.json"), new JSONObject().put("tabs", jSONArray).put("cur", this.tabs.indexOf(this.cur)).toString());
        } catch (Exception e) {
        }
    }

    private void restore() {
        try {
            JSONObject jSONObject = new JSONObject(App.read(new File(getFilesDir(), "session.json")));
            JSONArray jSONArray = jSONObject.getJSONArray("tabs");
            for (int i = 0; i < jSONArray.length(); i++) {
                Tab tab = new Tab(this);
                tab.url = jSONArray.getJSONObject(i).optString("u", HOME);
                tab.top = tab.url;
                tab.title = jSONArray.getJSONObject(i).optString("t");
                this.tabs.add(tab);
            }
            int optInt = jSONObject.optInt("cur");
            if (optInt < 0 || optInt >= this.tabs.size()) {
                return;
            }
            select(this.tabs.get(optInt));
        } catch (Exception e) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void openGrid() {
        if (this.grid == null) {
            if (this.cur != null) {
                this.cur.snap();
            }
            LinearLayout col = Ui.col(this);
            col.setBackgroundColor(Ui.bg);
            col.setClickable(true);
            LinearLayout row = Ui.row(this);
            row.setPadding(Ui.dp(8.0f), 0, Ui.dp(4.0f), 0);
            row.addView(Ui.button(this, "+ Новая вкладка", true, new Runnable() { // from class: app.parus.MainActivity.44
                @Override // java.lang.Runnable
                public void run() {
                    MainActivity.this.closeGrid();
                    MainActivity.this.add(null, true);
                }
            }));
            row.addView(new View(this), Ui.lp(0, 1, 1.0f));
            if (!App.incognito) {
                row.addView(Ui.btn(this, R.drawable.i_visibility_off, "Инкогнито", new Runnable() { // from class: app.parus.MainActivity.45
                    @Override // java.lang.Runnable
                    public void run() {
                        MainActivity.this.closeGrid();
                        MainActivity.this.incognito(null);
                    }
                }), Ui.lp(Ui.dp(48.0f), Ui.dp(48.0f), 0.0f));
            }
            if (!this.closed.isEmpty()) {
                row.addView(Ui.btn(this, R.drawable.i_history, "Вернуть закрытую", new Runnable() { // from class: app.parus.MainActivity.46
                    @Override // java.lang.Runnable
                    public void run() {
                        String str = (String) MainActivity.this.closed.remove(MainActivity.this.closed.size() - 1);
                        MainActivity.this.closeGrid();
                        MainActivity.this.add(null, true).load(str);
                    }
                }), Ui.lp(Ui.dp(48.0f), Ui.dp(48.0f), 0.0f));
            }
            row.addView(Ui.btn(this, R.drawable.i_delete, "Закрыть все", new Runnable() { // from class: app.parus.MainActivity.47
                @Override // java.lang.Runnable
                public void run() {
                    Ui.confirm(MainActivity.this, "Закрыть все вкладки?", "Открыто вкладок: " + MainActivity.this.tabs.size(), "Закрыть", new Runnable() { // from class: app.parus.MainActivity.47.1
                        @Override // java.lang.Runnable
                        public void run() {
                            MainActivity.this.closeGrid();
                            MainActivity.this.cur = null;
                            Iterator it = new ArrayList(MainActivity.this.tabs).iterator();
                            while (it.hasNext()) {
                                Tab tab = (Tab) it.next();
                                MainActivity.this.tabs.remove(tab);
                                tab.destroy();
                            }
                            if (App.incognito) {
                                MainActivity.this.finishAndRemoveTask();
                            } else {
                                MainActivity.this.add(null, true);
                            }
                        }
                    });
                }
            }), Ui.lp(Ui.dp(48.0f), Ui.dp(48.0f), 0.0f));
            row.addView(Ui.btn(this, R.drawable.i_close, "Назад", new Runnable() { // from class: app.parus.MainActivity.48
                @Override // java.lang.Runnable
                public void run() {
                    MainActivity.this.closeGrid();
                }
            }), Ui.lp(Ui.dp(48.0f), Ui.dp(48.0f), 0.0f));
            col.addView(row, Ui.lp(-1, Ui.dp(60.0f), 0.0f));
            GridView gridView = new GridView(this);
            gridView.setNumColumns(getResources().getConfiguration().orientation == 2 ? 4 : 2);
            gridView.setPadding(Ui.dp(8.0f), 0, Ui.dp(8.0f), Ui.dp(8.0f));
            gridView.setClipToPadding(false);
            gridView.setSelector(android.R.color.transparent);
            col.addView(gridView, Ui.lp(-1, 0, 1.0f));
            gridView.setAdapter((ListAdapter) new BaseAdapter() { // from class: app.parus.MainActivity.49
                @Override // android.widget.Adapter
                public int getCount() {
                    return MainActivity.this.tabs.size();
                }

                @Override // android.widget.Adapter
                public Object getItem(int i) {
                    return MainActivity.this.tabs.get(i);
                }

                @Override // android.widget.Adapter
                public long getItemId(int i) {
                    return MainActivity.this.tabs.get(i).id;
                }

                @Override // android.widget.Adapter
                public View getView(int i, View view, ViewGroup viewGroup) {
                    String disp;
                    final Tab tab = MainActivity.this.tabs.get(i);
                    FrameLayout frameLayout = new FrameLayout(MainActivity.this);
                    frameLayout.setPadding(Ui.dp(5.0f), Ui.dp(5.0f), Ui.dp(5.0f), Ui.dp(5.0f));
                    LinearLayout col2 = Ui.col(MainActivity.this);
                    col2.setBackground(Ui.round(tab == MainActivity.this.cur ? Ui.accent : Ui.pill, 24.0f));
                    col2.setPadding(Ui.dp(4.0f), Ui.dp(3.0f), Ui.dp(4.0f), Ui.dp(4.0f));
                    col2.setClipToOutline(true);
                    int i2 = tab == MainActivity.this.cur ? Ui.onAccent : Ui.text;
                    LinearLayout row2 = Ui.row(MainActivity.this);
                    row2.setPadding(Ui.dp(12.0f), 0, 0, 0);
                    if (tab.icon != null) {
                        ImageView imageView = new ImageView(MainActivity.this);
                        imageView.setImageBitmap(tab.icon);
                        row2.addView(imageView, Ui.lpm(Ui.dp(16.0f), Ui.dp(16.0f), 0.0f, 0, 0, 6, 0));
                    }
                    MainActivity mainActivity = MainActivity.this;
                    if (tab.home()) {
                        disp = "Новая вкладка";
                    } else {
                        disp = (tab.title == null || tab.title.isEmpty()) ? MainActivity.disp(tab.url) : tab.title;
                    }
                    row2.addView(Ui.one(Ui.tv(mainActivity, disp, 13.0f, i2)), Ui.lp(0, -2, 1.0f));
                    ImageView btn = Ui.btn(MainActivity.this, R.drawable.i_close, "Закрыть вкладку", new Runnable() { // from class: app.parus.MainActivity.49.1
                        @Override // java.lang.Runnable
                        public void run() {
                            MainActivity.this.close(tab);
                            if (MainActivity.this.isFinishing()) {
                                return;
                            }
                            this.notifyDataSetChanged();
                        }
                    });
                    btn.setImageDrawable(Ui.icon(MainActivity.this, R.drawable.i_close, i2));
                    btn.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                    btn.setPadding(Ui.dp(10.0f), Ui.dp(10.0f), Ui.dp(10.0f), Ui.dp(10.0f));
                    row2.addView(btn, Ui.lp(Ui.dp(40.0f), Ui.dp(38.0f), 0.0f));
                    col2.addView(row2);
                    FrameLayout frameLayout2 = new FrameLayout(MainActivity.this);
                    frameLayout2.setBackground(Ui.round(Ui.bg, 20.0f));
                    frameLayout2.setClipToOutline(true);
                    if (tab.thumb == null || tab.home()) {
                        TextView bold = Ui.bold(Ui.tv(MainActivity.this, tab.home() ? "⌂" : MainActivity.letter(tab.url), 40.0f, Ui.sub));
                        bold.setGravity(17);
                        frameLayout2.addView(bold, new FrameLayout.LayoutParams(-1, -1));
                    } else {
                        ImageView imageView2 = new ImageView(MainActivity.this);
                        imageView2.setScaleType(ImageView.ScaleType.CENTER_CROP);
                        imageView2.setImageBitmap(tab.thumb);
                        frameLayout2.addView(imageView2, new FrameLayout.LayoutParams(-1, -1));
                    }
                    col2.addView(frameLayout2, Ui.lp(-1, Ui.dp(190.0f), 0.0f));
                    col2.setOnClickListener(Ui.on(new Runnable() { // from class: app.parus.MainActivity.49.2
                        @Override // java.lang.Runnable
                        public void run() {
                            MainActivity.this.closeGrid();
                            MainActivity.this.select(tab);
                        }
                    }));
                    frameLayout.addView(col2);
                    MainActivity.this.swipe(frameLayout, col2, tab, this);
                    return frameLayout;
                }
            });
            gridView.setSelection(Math.max(0, this.tabs.indexOf(this.cur)));
            this.root.addView(col, new FrameLayout.LayoutParams(-1, -1));
            col.setElevation(Ui.dp(12.0f));
            this.grid = col;
            col.setAlpha(0.0f);
            col.setScaleX(1.04f);
            col.setScaleY(1.04f);
            col.animate().alpha(1.0f).scaleX(1.0f).scaleY(1.0f).setDuration(160L).start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void swipe(final View view, View view2, final Tab tab, final BaseAdapter baseAdapter) {
        view2.setOnTouchListener(new View.OnTouchListener() { // from class: app.parus.MainActivity.50
            boolean on;
            float x0;
            float y0;

            @Override // android.view.View.OnTouchListener
            public boolean onTouch(View view3, MotionEvent motionEvent) {
                int actionMasked = motionEvent.getActionMasked();
                float rawX = motionEvent.getRawX() - this.x0;
                if (actionMasked == 0) {
                    this.x0 = motionEvent.getRawX();
                    this.y0 = motionEvent.getRawY();
                    this.on = false;
                    return false;
                }
                if (actionMasked == 2) {
                    if (!this.on && Math.abs(rawX) > Ui.dp(14.0f) && Math.abs(rawX) > Math.abs(motionEvent.getRawY() - this.y0) * 1.5f) {
                        this.on = true;
                        view3.getParent().requestDisallowInterceptTouchEvent(true);
                        view3.cancelLongPress();
                        view3.setPressed(false);
                    }
                    if (this.on) {
                        view.setTranslationX(rawX);
                        view.setAlpha(Math.max(0.2f, 1.0f - (Math.abs(rawX) / (view.getWidth() * 1.3f))));
                        return true;
                    }
                }
                if (!this.on || (actionMasked != 1 && actionMasked != 3)) {
                    return false;
                }
                this.on = false;
                if (actionMasked != 1 || Math.abs(rawX) <= view.getWidth() * 0.38f) {
                    view.animate().translationX(0.0f).alpha(1.0f).setDuration(150L).start();
                } else {
                    view.animate().translationX(rawX > 0.0f ? view.getWidth() * 1.4f : (-view.getWidth()) * 1.4f).alpha(0.0f).setDuration(140L).withEndAction(new Runnable() { // from class: app.parus.MainActivity.50.1
                        @Override // java.lang.Runnable
                        public void run() {
                            MainActivity.this.close(tab);
                            if (MainActivity.this.isFinishing()) {
                                return;
                            }
                            baseAdapter.notifyDataSetChanged();
                        }
                    }).start();
                }
                view3.setPressed(false);
                return true;
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void closeGrid() {
        if (this.grid != null) {
            final View view = this.grid;
            this.grid = null;
            view.animate().alpha(0.0f).setDuration(130L).withEndAction(new Runnable() { // from class: app.parus.MainActivity.51
                @Override // java.lang.Runnable
                public void run() {
                    MainActivity.this.root.removeView(view);
                }
            }).start();
        }
    }

    void incognito(String str) {
        Intent addFlags = new Intent(this, (Class<?>) IncognitoActivity.class).addFlags(C.ENCODING_PCM_MU_LAW);
        if (str != null) {
            addFlags.putExtra("url", str);
        }
        startActivity(addFlags);
    }

    void hold(final Tab tab) {
        this.held.add(tab);
        this.h.postDelayed(new Runnable() { // from class: app.parus.MainActivity.52
            @Override // java.lang.Runnable
            public void run() {
                if (MainActivity.this.held.contains(tab) && tab.pendingPopup == null && tab.web != null && tab.web.getProgress() == 100 && tab.home()) {
                    MainActivity.this.accept(tab);
                    tab.url = "about:blank";
                    MainActivity.this.sync(tab);
                }
            }
        }, 2500L);
        this.h.postDelayed(new Runnable() { // from class: app.parus.MainActivity.53
            @Override // java.lang.Runnable
            public void run() {
                if (MainActivity.this.held.remove(tab)) {
                    tab.destroy();
                }
            }
        }, DefaultLoadErrorHandlingPolicy.DEFAULT_TRACK_BLACKLIST_MS);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void accept(Tab tab) {
        this.held.remove(tab);
        int indexOf = this.tabs.indexOf(tab.parent);
        this.tabs.add(indexOf < 0 ? this.tabs.size() : indexOf + 1, tab);
        if (P.b("newTabFront")) {
            select(tab);
        } else {
            sync(this.cur);
            snack("Открыто в новой вкладке", "Перейти", sel(tab));
        }
        trim();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public Runnable sel(final Tab tab) {
        return new Runnable() { // from class: app.parus.MainActivity.54
            @Override // java.lang.Runnable
            public void run() {
                if (MainActivity.this.tabs.contains(tab)) {
                    MainActivity.this.select(tab);
                }
            }
        };
    }

    boolean popupUrl(Tab tab, String str) {
        Tab tab2 = tab.parent;
        if (!str.startsWith("http")) {
            if (str.startsWith("about:") || str.startsWith("blob:") || str.startsWith("data:")) {
                accept(tab);
                tab.url = str;
                return false;
            }
            drop(tab);
            external(tab2, str, true);
            return true;
        }
        if (Tab.isVid(str) && P.b("vDirect")) {
            drop(tab);
            Tab.Media media = new Tab.Media();
            media.url = str;
            media.kind = "link";
            media.page = tab2.url;
            videoSheet(tab2, media);
            return true;
        }
        String host = FilterEngine.host(tab2.url);
        String popups = P.popups(host);
        boolean z = tab.anchor != null && same(tab.anchor, str);
        boolean z2 = !FilterEngine.site(FilterEngine.host(str)).equals(FilterEngine.site(host));
        if (!popups.equals("allow") && P.adsOn(host)) {
            FilterEngine filterEngine = AdBlock.eng;
            FilterEngine.Result checkPage = filterEngine == null ? FilterEngine.PASS : filterEngine.checkPage(str, host, true, P.max(host));
            if (checkPage.block) {
                AdBlock.hit(str, checkPage.rule);
                tab2.blocked++;
                tab.pendingPopup = str;
                snack("Рекламное окно заблокировано: " + disp(str), "Открыть", open(tab, str));
                return true;
            }
            if (popups.equals("ask") || (z2 && !z && !str.matches(LOGIN))) {
                tab.pendingPopup = str;
                snack("Сайт хочет открыть окно: " + disp(str), "Открыть", open(tab, str));
                return true;
            }
        }
        tab.url = str;
        tab.top = str;
        tab.loading = true;
        accept(tab);
        return false;
    }

    private static boolean same(String str, String str2) {
        return str.replaceFirst("^https?://", TtmlNode.ANONYMOUS_REGION_ID).replaceAll("/$", TtmlNode.ANONYMOUS_REGION_ID).equals(str2.replaceFirst("^https?://", TtmlNode.ANONYMOUS_REGION_ID).replaceAll("/$", TtmlNode.ANONYMOUS_REGION_ID));
    }

    private void drop(final Tab tab) {
        this.held.remove(tab);
        this.h.post(new Runnable() { // from class: app.parus.MainActivity.55
            @Override // java.lang.Runnable
            public void run() {
                tab.destroy();
            }
        });
    }

    private Runnable open(final Tab tab, final String str) {
        return new Runnable() { // from class: app.parus.MainActivity.56
            @Override // java.lang.Runnable
            public void run() {
                if (!MainActivity.this.held.contains(tab) || tab.web == null) {
                    MainActivity.this.add(MainActivity.this.cur, true).load(str);
                    return;
                }
                tab.pendingPopup = null;
                tab.url = str;
                tab.top = str;
                tab.loading = true;
                tab.veil(true);
                tab.web.loadUrl(str);
                MainActivity.this.accept(tab);
            }
        };
    }

    void blockedNav(final Tab tab, final String str, String str2) {
        if (tab == this.cur) {
            snack(str2, "Открыть", new Runnable() { // from class: app.parus.MainActivity.57
                @Override // java.lang.Runnable
                public void run() {
                    tab.load(str);
                }
            });
        }
    }

    boolean external(final Tab tab, final String str, boolean z) {
        String str2;
        if (str.startsWith("magnet:")) {
            Runnable runnable = new Runnable() { // from class: app.parus.MainActivity.58
                @Override // java.lang.Runnable
                public void run() {
                    MainActivity.this.torrent(str, null, null);
                }
            };
            if (z) {
                runnable.run();
            } else {
                snack("Сайт хотел открыть торрент", "Открыть", runnable);
            }
        } else {
            String s = P.s("extApps");
            if (str.startsWith("intent:") || str.startsWith("market:") || str.contains(":")) {
                try {
                    final Intent parseUri = str.startsWith("intent:") ? Intent.parseUri(str, 1) : new Intent("android.intent.action.VIEW", Uri.parse(str));
                    parseUri.addCategory("android.intent.category.BROWSABLE");
                    parseUri.setComponent(null);
                    parseUri.setSelector(null);
                    parseUri.setFlags(C.ENCODING_PCM_MU_LAW);
                    final String stringExtra = parseUri.getStringExtra("browser_fallback_url");
                    Runnable runnable2 = new Runnable() { // from class: app.parus.MainActivity.59
                        @Override // java.lang.Runnable
                        public void run() {
                            try {
                                MainActivity.this.startActivity(parseUri);
                            } catch (Exception e) {
                                if (stringExtra == null || !stringExtra.startsWith("http") || tab == null) {
                                    Ui.toast(MainActivity.this, "Нет подходящего приложения");
                                } else {
                                    tab.load(stringExtra);
                                }
                            }
                        }
                    };
                    if (str.startsWith("tel:")) {
                        str2 = "звонки";
                    } else {
                        str2 = str.startsWith("mailto:") ? "почту" : "другое приложение";
                    }
                    if (s.equals("never")) {
                        if (stringExtra != null && stringExtra.startsWith("http") && tab != null) {
                            tab.load(stringExtra);
                        } else if (z) {
                            snack("Сайт хотел открыть " + str2, "Открыть", runnable2);
                        }
                    } else if (!z) {
                        snack("Сайт хотел открыть " + str2, "Открыть", runnable2);
                    } else if (s.equals("always")) {
                        runnable2.run();
                    } else {
                        Ui.confirm(this, "Открыть " + str2 + "?", disp(tab == null ? TtmlNode.ANONYMOUS_REGION_ID : tab.url) + " хочет открыть " + str2 + ".", "Открыть", runnable2);
                    }
                } catch (Exception e) {
                }
            }
        }
        return true;
    }

    /* JADX WARN: Code restructure failed: missing block: B:19:0x007f, code lost:
    
        if (r0.startsWith("http") != false) goto L8;
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
    */
    static String engine(String str) {
        String s;
        String s2 = P.s("engine");
        try {
            str = URLEncoder.encode(str, C.UTF8_NAME);
        } catch (Exception e) {
        }
        switch (s2) {
            case "yandex":
                s = "https://yandex.ru/search/?text=%s";
                break;
            case "ddg":
                s = "https://duckduckgo.com/?q=%s";
                break;
            case "bing":
                s = "https://www.bing.com/search?q=%s";
                break;
            case "brave":
                s = "https://search.brave.com/search?q=%s";
                break;
            case "startpage":
                s = "https://www.startpage.com/do/search?q=%s";
                break;
            case "custom":
                s = P.s("engineUrl");
                if (s.contains("%s")) {
                    break;
                }
            default:
                s = "https://www.google.com/search?q=%s";
                break;
        }
        return s.replace("%s", str);
    }

    static String input(String str) {
        String trim = str.trim();
        if (!trim.equals(HOME)) {
            if (trim.matches("(?i)^https?://.+")) {
                return trim.replace(" ", "%20");
            }
            if (trim.startsWith("view-source:") || trim.startsWith("javascript:") || trim.startsWith("file:")) {
                return engine(trim);
            }
            if (!trim.contains(" ") && (trim.matches("(?i)^localhost(:\\d+)?(/.*)?$") || trim.matches("^\\d{1,3}(\\.\\d{1,3}){3}(:\\d+)?(/.*)?$"))) {
                return "http://" + trim;
            }
            if (trim.contains(" ") || !trim.matches("(?i)^[\\p{L}\\d]([-\\p{L}\\d]*\\.)+([a-z]{2,}|рф|бел|укр|қаз|xn--[a-z0-9-]+)(:\\d+)?([/?#].*)?$")) {
                return engine(trim);
            }
            if (trim.matches(".*[^\\x00-\\x7f].*")) {
                try {
                    int indexOf = trim.indexOf(47);
                    trim = IDN.toASCII(indexOf < 0 ? trim : trim.substring(0, indexOf)) + (indexOf < 0 ? TtmlNode.ANONYMOUS_REGION_ID : trim.substring(indexOf));
                } catch (Exception e) {
                }
            }
            return "https://" + trim;
        }
        return trim;
    }

    static String strip(String str) {
        boolean z;
        int indexOf = str.indexOf(63);
        if (indexOf < 0) {
            return str;
        }
        int indexOf2 = str.indexOf(35, indexOf);
        String substring = indexOf2 < 0 ? str.substring(indexOf + 1) : str.substring(indexOf + 1, indexOf2);
        String substring2 = indexOf2 < 0 ? TtmlNode.ANONYMOUS_REGION_ID : str.substring(indexOf2);
        StringBuilder sb = new StringBuilder();
        String[] split = substring.split("&");
        int length = split.length;
        int i = 0;
        boolean z2 = false;
        while (i < length) {
            String str2 = split[i];
            int indexOf3 = str2.indexOf(61);
            if (TRACK.matcher(indexOf3 < 0 ? str2 : str2.substring(0, indexOf3)).matches()) {
                z = true;
            } else {
                if (sb.length() > 0) {
                    sb.append('&');
                }
                sb.append(str2);
                z = z2;
            }
            i++;
            z2 = z;
        }
        if (z2) {
            return str.substring(0, indexOf) + (sb.length() > 0 ? "?" + ((Object) sb) : TtmlNode.ANONYMOUS_REGION_ID) + substring2;
        }
        return str;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void go(String str) {
        hideSuggest();
        if (str.trim().startsWith("magnet:")) {
            torrent(str.trim(), null, null);
        } else {
            if (str.trim().isEmpty() || this.cur == null) {
                return;
            }
            this.cur.load(input(str));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void focusUrl() {
        this.bar.setVisibility(0);
        this.url.setFocusableInTouchMode(true);
        this.url.requestFocus();
        this.url.post(new Runnable() { // from class: app.parus.MainActivity.60
            @Override // java.lang.Runnable
            public void run() {
                if (MainActivity.this.url.hasFocus()) {
                    ((InputMethodManager) MainActivity.this.getSystemService("input_method")).showSoftInput(MainActivity.this.url, 0);
                }
            }
        });
    }

    void hideSuggest() {
        if (this.url == null || !this.url.hasFocus()) {
            return;
        }
        this.sug.setVisibility(8);
        this.url.clearFocus();
        this.content.requestFocus();
        ((InputMethodManager) getSystemService("input_method")).hideSoftInputFromWindow(this.url.getWindowToken(), 0);
        sync(this.cur);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void suggest(String str) {
        int i = this.sugN + 1;
        this.sugN = i;
        ArrayList<String[]> arrayList = new ArrayList<>();
        if (str.isEmpty()) {
            try {
                ClipDescription primaryClipDescription = ((ClipboardManager) getSystemService("clipboard")).getPrimaryClipDescription();
                if (primaryClipDescription != null && primaryClipDescription.hasMimeType("text/*")) {
                    arrayList.add(new String[]{"Вставить из буфера и перейти", TtmlNode.ANONYMOUS_REGION_ID, "c"});
                }
            } catch (Exception e) {
            }
        }
        if (!str.isEmpty()) {
            arrayList.add(new String[]{str, input(str), "s"});
        }
        HashSet hashSet = new HashSet();
        Iterator<Db.Item> it = Db.get().query(true, str, 3).iterator();
        while (it.hasNext()) {
            Db.Item next = it.next();
            if (hashSet.add(next.url)) {
                arrayList.add(new String[]{next.title, next.url, "b"});
            }
        }
        if (!App.incognito) {
            Iterator<Db.Item> it2 = Db.get().query(false, str, str.isEmpty() ? 12 : 6).iterator();
            while (it2.hasNext()) {
                Db.Item next2 = it2.next();
                if (hashSet.add(next2.url)) {
                    arrayList.add(new String[]{next2.title, next2.url, "h"});
                }
            }
        }
        fillSug(arrayList);
        if (str.length() <= 1 || !P.b("suggest") || App.incognito || str.contains("://")) {
            return;
        }
        this.h.postDelayed(new AnonymousClass61(i, str, arrayList), 180L);
    }

    /* renamed from: app.parus.MainActivity$61, reason: invalid class name */
    class AnonymousClass61 implements Runnable {
        final /* synthetic */ int val$n;
        final /* synthetic */ String val$q;
        final /* synthetic */ ArrayList val$r;

        AnonymousClass61(int i, String str, ArrayList arrayList) {
            this.val$n = i;
            this.val$q = str;
            this.val$r = arrayList;
        }

        /* JADX WARN: Type inference failed for: r0v1, types: [app.parus.MainActivity$61$1] */
        @Override // java.lang.Runnable
        public void run() {
            if (this.val$n != MainActivity.this.sugN) {
                return;
            }
            new Thread() { // from class: app.parus.MainActivity.61.1
                @Override // java.lang.Thread, java.lang.Runnable
                public void run() {
                    int i;
                    int i2 = 1;
                    try {
                        Net.Hdr hdr = new Net.Hdr();
                        hdr.cookie = "x";
                        hdr.cookieHost = "-";
                        hdr.ua = MainActivity.uaMobile(MainActivity.this);
                        JSONArray jSONArray = new JSONArray(Net.text("https://suggestqueries.google.com/complete/search?client=firefox&hl=ru&ie=utf-8&oe=utf-8&q=" + URLEncoder.encode(AnonymousClass61.this.val$q, C.UTF8_NAME), hdr, 262144)).getJSONArray(1);
                        final ArrayList arrayList = new ArrayList(AnonymousClass61.this.val$r);
                        int i3 = 0;
                        while (i3 < Math.min(7, jSONArray.length())) {
                            if (jSONArray.getString(i3).equalsIgnoreCase(AnonymousClass61.this.val$q)) {
                                i = i2;
                            } else {
                                i = i2 + 1;
                                arrayList.add(Math.min(i2, arrayList.size()), new String[]{jSONArray.getString(i3), MainActivity.engine(jSONArray.getString(i3)), "s"});
                            }
                            i3++;
                            i2 = i;
                        }
                        MainActivity.this.h.post(new Runnable() { // from class: app.parus.MainActivity.61.1.1
                            @Override // java.lang.Runnable
                            public void run() {
                                if (AnonymousClass61.this.val$n == MainActivity.this.sugN && MainActivity.this.url.hasFocus()) {
                                    MainActivity.this.fillSug(arrayList);
                                }
                            }
                        });
                    } catch (Exception e) {
                    }
                }
            }.start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void fillSug(final ArrayList<String[]> arrayList) {
        this.sug.setAdapter((ListAdapter) new BaseAdapter() { // from class: app.parus.MainActivity.62
            @Override // android.widget.Adapter
            public int getCount() {
                return arrayList.size();
            }

            @Override // android.widget.Adapter
            public Object getItem(int i) {
                return arrayList.get(i);
            }

            @Override // android.widget.Adapter
            public long getItemId(int i) {
                return i;
            }

            @Override // android.widget.Adapter
            public View getView(int i, View view, ViewGroup viewGroup) {
                final String[] strArr = (String[]) arrayList.get(i);
                LinearLayout row = Ui.row(MainActivity.this);
                row.setBackground(Ui.circle2());
                row.setPadding(Ui.dp(18.0f), Ui.dp(6.0f), Ui.dp(4.0f), Ui.dp(6.0f));
                row.setMinimumHeight(Ui.dp(52.0f));
                ImageView imageView = new ImageView(MainActivity.this);
                imageView.setImageDrawable(Ui.icon(MainActivity.this, strArr[2].equals("s") ? R.drawable.i_search : strArr[2].equals("b") ? R.drawable.i_star : strArr[2].equals("c") ? R.drawable.i_content_copy : R.drawable.i_history, Ui.sub));
                row.addView(imageView, Ui.lpm(Ui.dp(22.0f), Ui.dp(22.0f), 0.0f, 0, 0, 16, 0));
                LinearLayout col = Ui.col(MainActivity.this);
                col.addView(Ui.one(Ui.tv(MainActivity.this, strArr[0], 15.5f, Ui.text)));
                if (!strArr[2].equals("s") && !strArr[2].equals("c")) {
                    col.addView(Ui.one(Ui.tv(MainActivity.this, strArr[1].replaceFirst("^https?://(www\\.)?", TtmlNode.ANONYMOUS_REGION_ID), 12.5f, Ui.accent)));
                }
                row.addView(col, Ui.lp(0, -2, 1.0f));
                ImageView btn = Ui.btn(MainActivity.this, R.drawable.i_arrow_back, "Вставить в строку", new Runnable() { // from class: app.parus.MainActivity.62.1
                    @Override // java.lang.Runnable
                    public void run() {
                        String str = strArr[2].equals("s") ? strArr[0] : strArr[1];
                        MainActivity.this.url.setText(str);
                        MainActivity.this.url.setSelection(str.length());
                    }
                });
                btn.setRotation(45.0f);
                row.addView(btn, Ui.lp(Ui.dp(46.0f), Ui.dp(46.0f), 0.0f));
                row.setOnClickListener(Ui.on(new Runnable() { // from class: app.parus.MainActivity.62.2
                    @Override // java.lang.Runnable
                    public void run() {
                        if (!strArr[2].equals("c")) {
                            MainActivity.this.hideSuggest();
                            MainActivity.this.cur.load(strArr[1]);
                        } else {
                            try {
                                MainActivity.this.go(((ClipboardManager) MainActivity.this.getSystemService("clipboard")).getPrimaryClip().getItemAt(0).coerceToText(MainActivity.this).toString());
                            } catch (Exception e) {
                                MainActivity.this.hideSuggest();
                            }
                        }
                    }
                }));
                return row;
            }
        });
    }

    private void mi(LinearLayout linearLayout, int i, String str, final Runnable runnable) {
        LinearLayout row = Ui.row(this);
        row.setBackground(Ui.circle2());
        row.setPadding(Ui.dp(22.0f), 0, Ui.dp(18.0f), 0);
        ImageView imageView = new ImageView(this);
        imageView.setImageDrawable(Ui.icon(this, i, Ui.text));
        row.addView(imageView, Ui.lpm(Ui.dp(22.0f), Ui.dp(22.0f), 0.0f, 0, 0, 16, 0));
        row.addView(Ui.tv(this, str, 15.5f, Ui.text));
        row.setOnClickListener(Ui.on(new Runnable() { // from class: app.parus.MainActivity.63
            @Override // java.lang.Runnable
            public void run() {
                MainActivity.this.pop.dismiss();
                runnable.run();
            }
        }));
        linearLayout.addView(row, Ui.lp(-1, Ui.dp(46.0f), 0.0f));
    }

    private void ln(LinearLayout linearLayout) {
        View view = new View(this);
        view.setBackgroundColor(Ui.line);
        linearLayout.addView(view, Ui.lpm(-1, Math.max(1, Ui.dp(0.7f)), 0.0f, 20, 6, 20, 6));
    }

    private ImageView top(LinearLayout linearLayout, int i, String str, boolean z, final Runnable runnable) {
        ImageView btn = Ui.btn(this, i, str, new Runnable() { // from class: app.parus.MainActivity.64
            @Override // java.lang.Runnable
            public void run() {
                MainActivity.this.pop.dismiss();
                runnable.run();
            }
        });
        btn.setEnabled(z);
        btn.setAlpha(z ? 1.0f : 0.35f);
        btn.setBackground(Ui.ripple(Ui.round(Ui.mix(Ui.dark ? Ui.card : Ui.bg, Ui.accent, 0.1f), 21.0f), 21.0f));
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.addView(btn, new FrameLayout.LayoutParams(Ui.dp(42.0f), Ui.dp(42.0f), 17));
        linearLayout.addView(frameLayout, Ui.lp(0, Ui.dp(54.0f), 1.0f));
        return btn;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void menu() {
        String str;
        final Tab tab = this.cur;
        if (tab != null) {
            boolean home = tab.home();
            LinearLayout col = Ui.col(this);
            col.setPadding(0, Ui.dp(8.0f), 0, Ui.dp(12.0f));
            LinearLayout row = Ui.row(this);
            row.setPadding(Ui.dp(6.0f), 0, Ui.dp(6.0f), 0);
            final boolean z = !home && Db.get().marked(tab.url);
            top(row, R.drawable.i_arrow_forward, "Вперёд", (home || tab.web == null || !tab.web.canGoForward()) ? false : true, new Runnable() { // from class: app.parus.MainActivity.65
                @Override // java.lang.Runnable
                public void run() {
                    tab.web.goForward();
                }
            });
            top(row, z ? R.drawable.i_star : R.drawable.i_star_border, "В закладки", !home, new Runnable() { // from class: app.parus.MainActivity.66
                @Override // java.lang.Runnable
                public void run() {
                    if (z) {
                        Db.get().del(true, tab.url);
                        MainActivity.this.snack("Закладка удалена", null, null);
                    } else {
                        Db.get().mark(tab.url, tab.title, TtmlNode.ANONYMOUS_REGION_ID);
                        MainActivity.this.snack("Добавлено в закладки", "Открыть", new Runnable() { // from class: app.parus.MainActivity.66.1
                            @Override // java.lang.Runnable
                            public void run() {
                                MainActivity.this.library(true);
                            }
                        });
                    }
                }
            });
            top(row, R.drawable.i_download, "Сохранить страницу: PDF или код", (home || tab.web == null) ? false : true, new Runnable() { // from class: app.parus.MainActivity.67
                @Override // java.lang.Runnable
                public void run() {
                    MainActivity.this.savePage(tab);
                }
            });
            top(row, R.drawable.i_info, "О сайте", !home, new Runnable() { // from class: app.parus.MainActivity.68
                @Override // java.lang.Runnable
                public void run() {
                    MainActivity.this.siteSheet();
                }
            });
            top(row, R.drawable.i_refresh, "Обновить", !home, new Runnable() { // from class: app.parus.MainActivity.69
                @Override // java.lang.Runnable
                public void run() {
                    tab.reload();
                }
            });
            col.addView(row);
            ln(col);
            mi(col, R.drawable.i_add, "Новая вкладка", new Runnable() { // from class: app.parus.MainActivity.70
                @Override // java.lang.Runnable
                public void run() {
                    MainActivity.this.add(null, true);
                }
            });
            if (!App.incognito) {
                mi(col, R.drawable.i_visibility_off, "Новая вкладка инкогнито", new Runnable() { // from class: app.parus.MainActivity.71
                    @Override // java.lang.Runnable
                    public void run() {
                        MainActivity.this.incognito(null);
                    }
                });
            }
            ln(col);
            mi(col, R.drawable.i_download, "Загрузки", new Runnable() { // from class: app.parus.MainActivity.72
                @Override // java.lang.Runnable
                public void run() {
                    MainActivity.this.downloads();
                }
            });
            mi(col, R.drawable.i_bookmarks, "Закладки", new Runnable() { // from class: app.parus.MainActivity.73
                @Override // java.lang.Runnable
                public void run() {
                    MainActivity.this.library(true);
                }
            });
            if (!App.incognito) {
                mi(col, R.drawable.i_history, "История", new Runnable() { // from class: app.parus.MainActivity.74
                    @Override // java.lang.Runnable
                    public void run() {
                        MainActivity.this.library(false);
                    }
                });
                mi(col, R.drawable.i_auto_delete, "Удалить историю за 15 минут", new Runnable() { // from class: app.parus.MainActivity.75
                    @Override // java.lang.Runnable
                    public void run() {
                        Db.get().clearHistory(System.currentTimeMillis() - 900000);
                        MainActivity.this.closed.clear();
                        MainActivity.this.snack("История за последние 15 минут удалена", null, null);
                    }
                });
            }
            ln(col);
            if (!App.incognito) {
                String s = P.s("gname");
                if (signed()) {
                    StringBuilder append = new StringBuilder().append("Google: ");
                    if (s.isEmpty()) {
                        s = "вход выполнен";
                    }
                    str = append.append(s).toString();
                } else {
                    str = "Войти в Google";
                }
                mi(col, R.drawable.i_account_circle, str, new Runnable() { // from class: app.parus.MainActivity.76
                    @Override // java.lang.Runnable
                    public void run() {
                        MainActivity.this.google();
                    }
                });
                ln(col);
            }
            if (!home) {
                mi(col, R.drawable.i_videocam, "Видео на странице", new Runnable() { // from class: app.parus.MainActivity.77
                    @Override // java.lang.Runnable
                    public void run() {
                        MainActivity.this.videoSheet(tab, null);
                    }
                });
                mi(col, R.drawable.i_folder_zip, "Сохранить PDF или код сайта", new Runnable() { // from class: app.parus.MainActivity.78
                    @Override // java.lang.Runnable
                    public void run() {
                        MainActivity.this.savePage(tab);
                    }
                });
                mi(col, R.drawable.i_touch_app, "Скрыть блок на странице", new Runnable() { // from class: app.parus.MainActivity.79
                    @Override // java.lang.Runnable
                    public void run() {
                        tab.picker();
                    }
                });
                if (tab.web != null) {
                    mi(col, R.drawable.i_menu_book, "Режим чтения", new Runnable() { // from class: app.parus.MainActivity.80
                        @Override // java.lang.Runnable
                        public void run() {
                            MainActivity.this.reader(tab);
                        }
                    });
                }
                mi(col, R.drawable.i_share, "Поделиться", new Runnable() { // from class: app.parus.MainActivity.81
                    @Override // java.lang.Runnable
                    public void run() {
                        Ui.share(MainActivity.this, tab.url);
                    }
                });
                mi(col, R.drawable.i_find_in_page, "Найти на странице", new Runnable() { // from class: app.parus.MainActivity.82
                    @Override // java.lang.Runnable
                    public void run() {
                        MainActivity.this.find.setVisibility(0);
                        MainActivity.this.bar.setVisibility(8);
                        MainActivity.this.fq.setText(TtmlNode.ANONYMOUS_REGION_ID);
                        MainActivity.this.fq.requestFocus();
                        ((InputMethodManager) MainActivity.this.getSystemService("input_method")).showSoftInput(MainActivity.this.fq, 0);
                    }
                });
                mi(col, R.drawable.i_translate, "Перевести", new Runnable() { // from class: app.parus.MainActivity.83
                    @Override // java.lang.Runnable
                    public void run() {
                        MainActivity.this.translate(tab);
                    }
                });
                mi(col, R.drawable.i_desktop_windows, tab.desktop() ? "✓ Версия для ПК" : "Версия для ПК", new Runnable() { // from class: app.parus.MainActivity.84
                    @Override // java.lang.Runnable
                    public void run() {
                        P.setSite(tab.host(), "desk", tab.desktop() ? 0 : 1);
                        tab.reload();
                    }
                });
                mi(col, R.drawable.i_home, "Добавить на главную", new Runnable() { // from class: app.parus.MainActivity.85
                    @Override // java.lang.Runnable
                    public void run() {
                        MainActivity.this.addTile(tab.url, tab.title);
                    }
                });
                mi(col, R.drawable.i_add_to_home_screen, "Ярлык на экран телефона", new Runnable() { // from class: app.parus.MainActivity.86
                    @Override // java.lang.Runnable
                    public void run() {
                        MainActivity.this.shortcut(tab);
                    }
                });
            }
            if (!App.incognito) {
                mi(col, R.drawable.i_dark_mode, Ui.dark ? "Светлая тема" : "Тёмная тема", new Runnable() { // from class: app.parus.MainActivity.87
                    @Override // java.lang.Runnable
                    public void run() {
                        P.set("theme", Ui.dark ? "1" : "2");
                        MainActivity.this.rebuild();
                        Iterator<Tab> it = MainActivity.this.tabs.iterator();
                        while (it.hasNext()) {
                            it.next().settings();
                        }
                    }
                });
            }
            mi(col, R.drawable.i_settings, "Настройки", new Runnable() { // from class: app.parus.MainActivity.88
                @Override // java.lang.Runnable
                public void run() {
                    MainActivity.this.settings(null);
                }
            });
            mi(col, R.drawable.i_exit_to_app, App.incognito ? "Закрыть инкогнито" : "Выход", new Runnable() { // from class: app.parus.MainActivity.89
                @Override // java.lang.Runnable
                public void run() {
                    MainActivity.this.exit();
                }
            });
            ScrollView scrollView = new ScrollView(this);
            scrollView.setBackground(Ui.round(Ui.dark ? Ui.card : Ui.bg, 26.0f));
            scrollView.setClipToOutline(true);
            scrollView.setVerticalScrollBarEnabled(false);
            scrollView.addView(col);
            boolean equals = P.s("bar").equals("bottom");
            Rect rect = new Rect();
            this.root.getWindowVisibleDisplayFrame(rect);
            scrollView.measure(View.MeasureSpec.makeMeasureSpec(Ui.dp(268.0f), 1073741824), 0);
            this.pop = new PopupWindow((View) scrollView, Ui.dp(268.0f), Math.min(scrollView.getMeasuredHeight(), rect.height() - Ui.dp(24.0f)), true);
            this.pop.setElevation(Ui.dp(10.0f));
            this.pop.setBackgroundDrawable(Ui.round(Ui.dark ? Ui.card : Ui.bg, 26.0f));
            this.pop.setOutsideTouchable(true);
            this.pop.showAtLocation(this.root, (equals ? 80 : 48) | 5, Ui.dp(8.0f), equals ? Ui.dp(12.0f) : rect.top + Ui.dp(6.0f));
            Ui.pop(scrollView, Ui.dp(268.0f), equals ? scrollView.getMeasuredHeight() : 0.0f);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void downloads() {
        startActivity(new Intent(this, (Class<?>) DownloadsActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void library(boolean z) {
        startActivityForResult(new Intent(this, (Class<?>) LibraryActivity.class).putExtra("book", z), 5);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void settings(String str) {
        startActivity(new Intent(this, (Class<?>) SettingsActivity.class).putExtra(TtmlNode.TAG_P, str));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void savePage(final Tab tab) {
        LinearLayout col = Ui.col(this);
        TextView bold = Ui.bold(Ui.tv(this, "Сохранить страницу", 18.0f, Ui.text));
        bold.setPadding(Ui.dp(20.0f), Ui.dp(4.0f), Ui.dp(20.0f), Ui.dp(8.0f));
        col.addView(bold);
        final PageSave.Done done = new PageSave.Done() { // from class: app.parus.MainActivity.90
            @Override // app.parus.PageSave.Done
            public void done(final File file, String str) {
                if (file == null) {
                    MainActivity.this.snack("Не удалось сохранить: " + str, null, null);
                    return;
                }
                if (!App.incognito) {
                    Dm.ready(file, tab.url);
                }
                Dm.scan(file, null);
                MainActivity.this.snack("Сохранено в загрузки: " + file.getName(), "Отправить", new Runnable() { // from class: app.parus.MainActivity.90.1
                    @Override // java.lang.Runnable
                    public void run() {
                        MainActivity.this.sendFile(file);
                    }
                });
            }
        };
        col.addView(Ui.card(this, R.drawable.i_print, "PDF", "Как выглядит страница", new Runnable() { // from class: app.parus.MainActivity.91
            @Override // java.lang.Runnable
            public void run() {
                MainActivity.this.sh.dismiss();
                MainActivity.this.pdf(tab);
            }
        }));
        col.addView(Ui.card(this, R.drawable.i_code, "Код сайта (ZIP)", "Код, вложенные окна, скрипты, запросы и ошибки. Этот файл можно прислать для разбора проблемы", new Runnable() { // from class: app.parus.MainActivity.92
            @Override // java.lang.Runnable
            public void run() {
                MainActivity.this.sh.dismiss();
                MainActivity.this.storage(new Runnable() { // from class: app.parus.MainActivity.92.1
                    @Override // java.lang.Runnable
                    public void run() {
                        MainActivity.this.snack("Собираем код страницы…", null, null);
                        PageSave.code(MainActivity.this, tab, done);
                    }
                });
            }
        }));
        col.addView(Ui.card(this, R.drawable.i_archive, "Страница целиком (MHT)", "Открывается без интернета в Chrome", new Runnable() { // from class: app.parus.MainActivity.93
            @Override // java.lang.Runnable
            public void run() {
                MainActivity.this.sh.dismiss();
                MainActivity.this.storage(new Runnable() { // from class: app.parus.MainActivity.93.1
                    @Override // java.lang.Runnable
                    public void run() {
                        PageSave.archive(MainActivity.this, tab, done);
                    }
                });
            }
        }));
        col.addView(new View(this), Ui.lp(-1, Ui.dp(12.0f), 0.0f));
        Ui.group(col);
        this.sh = Ui.sheet(this, col);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void reader(final Tab tab) {
        final String str = tab.url;
        tab.web.evaluateJavascript(asset("reader.js"), new ValueCallback<String>() { // from class: app.parus.MainActivity.94
            @Override // android.webkit.ValueCallback
            public void onReceiveValue(String str2) {
                String string;
                if (str2 != null) {
                    try {
                        if (str2.startsWith("\"")) {
                            string = new JSONArray("[" + str2 + "]").getString(0);
                            if (string.isEmpty() && tab.web != null) {
                                JSONObject jSONObject = new JSONObject(string);
                                tab.web.loadDataWithBaseURL(str, "<!doctype html><html lang=ru><meta charset=utf-8><meta name=viewport content='width=device-width,initial-scale=1'><title>" + TextUtils.htmlEncode(jSONObject.getString("t")) + "</title><style>" + ("body{background:" + MainActivity.hex(Ui.bg) + ";color:" + MainActivity.hex(Ui.text) + ";font:18px/1.65 Georgia,'Noto Serif',serif;max-width:680px;margin:0 auto;padding:20px 22px 80px;word-wrap:break-word}h2{font:600 24px/1.3 sans-serif;margin:8px 0}h3,h4,h5{font-family:sans-serif;line-height:1.35}img{max-width:100%;height:auto;border-radius:16px;margin:10px 0}a{color:" + MainActivity.hex(Ui.accent) + "}.m{color:" + MainActivity.hex(Ui.sub) + ";font:14px sans-serif;margin-bottom:22px}blockquote{margin:16px 0;padding:4px 16px;border-left:4px solid " + MainActivity.hex(Ui.accent) + "}pre,code{white-space:pre-wrap;font-size:15px}figure{margin:0}figcaption{font:14px sans-serif;color:" + MainActivity.hex(Ui.sub) + "}td,th{padding:6px;border-bottom:1px solid " + MainActivity.hex(Ui.line) + "}") + "</style><body><h2>" + TextUtils.htmlEncode(jSONObject.getString("t")) + "</h2><div class=m>" + TextUtils.htmlEncode(MainActivity.disp(str)) + " · " + jSONObject.optInt("m") + " мин. чтения</div>" + jSONObject.getString("h"), "text/html", "utf-8", str);
                                MainActivity.this.snack("Режим чтения. «Назад» вернёт обычную страницу", null, null);
                                return;
                            }
                            MainActivity.this.snack("На этой странице нет статьи для чтения", null, null);
                        }
                    } catch (Exception e) {
                        MainActivity.this.snack("Не получилось открыть режим чтения", null, null);
                        return;
                    }
                }
                string = TtmlNode.ANONYMOUS_REGION_ID;
                if (string.isEmpty()) {
                }
                MainActivity.this.snack("На этой странице нет статьи для чтения", null, null);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String hex(int i) {
        return String.format("#%06X", Integer.valueOf(16777215 & i));
    }

    void offerTranslate(final Tab tab) {
        if (P.b("trOffer") && tab == this.cur && tab.web != null && !tab.home() && tab.url.startsWith("http") && !tab.host().contains("translate.goog") && !tab.host().startsWith("translate.") && !this.offered.contains(tab.host())) {
            final String str = tab.url;
            tab.web.evaluateJavascript("(document.documentElement.lang||'').slice(0,2).toLowerCase()", new ValueCallback<String>() { // from class: app.parus.MainActivity.95
                @Override // android.webkit.ValueCallback
                public void onReceiveValue(String str2) {
                    String replace = str2 == null ? TtmlNode.ANONYMOUS_REGION_ID : str2.replace("\"", TtmlNode.ANONYMOUS_REGION_ID);
                    if (replace.matches("[a-z]{2}") && !replace.equals("ru") && !replace.equals(Locale.getDefault().getLanguage()) && tab == MainActivity.this.cur && str.equals(tab.url) && !MainActivity.this.inl.on() && MainActivity.this.offered.add(tab.host())) {
                        String displayLanguage = new Locale(replace).getDisplayLanguage(new Locale("ru"));
                        if (displayLanguage.equals(replace)) {
                            return;
                        }
                        MainActivity.this.snack("Язык страницы: " + displayLanguage, "Перевести", new Runnable() { // from class: app.parus.MainActivity.95.1
                            @Override // java.lang.Runnable
                            public void run() {
                                MainActivity.this.translate(tab);
                            }
                        });
                    }
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void translate(Tab tab) {
        try {
            tab.load("https://translate.google.com/translate?sl=auto&tl=ru&u=" + URLEncoder.encode(tab.url, C.UTF8_NAME));
        } catch (Exception e) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void torrent(String str, Tab tab, Tab.Media media) {
        Intent putExtra = new Intent(this, (Class<?>) TorrentActivity.class).putExtra("url", str);
        if (tab != null) {
            putExtra.putExtra("ua", tab.ua()).putExtra("referer", ref(media)).putExtra("cookie", cookie(str));
        }
        startActivity(putExtra);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendFile(File file) {
        try {
            startActivity(Intent.createChooser(new Intent("android.intent.action.SEND").setType(Net.mimeOf(file.getName())).putExtra("android.intent.extra.STREAM", Dm.uri(file)).addFlags(1), "Отправить"));
        } catch (Exception e) {
            Ui.toast(this, "Не удалось отправить");
        }
    }

    static boolean signed() {
        try {
            String cookie = CookieManager.getInstance().getCookie("https://myaccount.google.com");
            if (cookie == null) {
                return false;
            }
            if (!cookie.contains("SAPISID=") && !cookie.contains("; SID=")) {
                if (!cookie.startsWith("SID=")) {
                    return false;
                }
            }
            return true;
        } catch (Throwable th) {
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void google() {
        if (!signed()) {
            ((this.cur == null || !this.cur.home()) ? add(null, true) : this.cur).load(SIGN);
            return;
        }
        LinearLayout col = Ui.col(this);
        TextView bold = Ui.bold(Ui.tv(this, P.s("gname").isEmpty() ? "Аккаунт Google" : P.s("gname"), 18.0f, Ui.text));
        bold.setPadding(Ui.dp(20.0f), Ui.dp(4.0f), Ui.dp(20.0f), Ui.dp(8.0f));
        col.addView(bold);
        for (final Object[] objArr : new Object[][]{new Object[]{Integer.valueOf(R.drawable.i_mail), "Gmail", "https://mail.google.com"}, new Object[]{Integer.valueOf(R.drawable.i_cloud_upload), "Google Диск", "https://drive.google.com"}, new Object[]{Integer.valueOf(R.drawable.i_photo_library), "Google Фото", "https://photos.google.com"}, new Object[]{Integer.valueOf(R.drawable.i_movie), "YouTube", "https://m.youtube.com"}, new Object[]{Integer.valueOf(R.drawable.i_key), "Пароли Google", "https://passwords.google.com"}, new Object[]{Integer.valueOf(R.drawable.i_account_circle), "Управление аккаунтом", "https://myaccount.google.com"}, new Object[]{Integer.valueOf(R.drawable.i_add), "Добавить другой аккаунт", "https://accounts.google.com/AddSession?continue=https%3A%2F%2Fmyaccount.google.com%2F"}}) {
            col.addView(Ui.card(this, ((Integer) objArr[0]).intValue(), (String) objArr[1], null, new Runnable() { // from class: app.parus.MainActivity.96
                @Override // java.lang.Runnable
                public void run() {
                    MainActivity.this.sh.dismiss();
                    ((MainActivity.this.cur == null || !MainActivity.this.cur.home()) ? MainActivity.this.add(null, true) : MainActivity.this.cur).load((String) objArr[2]);
                }
            }));
        }
        col.addView(Ui.card(this, R.drawable.i_logout, "Выйти", null, new Runnable() { // from class: app.parus.MainActivity.97
            @Override // java.lang.Runnable
            public void run() {
                MainActivity.this.sh.dismiss();
                P.set("gname", TtmlNode.ANONYMOUS_REGION_ID);
                MainActivity.this.add(null, true).load("https://accounts.google.com/Logout");
            }
        }));
        col.addView(new View(this), Ui.lp(-1, Ui.dp(16.0f), 0.0f));
        Ui.group(col);
        this.sh = Ui.sheet(this, col);
    }

    void googleName(Tab tab) {
        if (App.incognito || tab.web == null || !FilterEngine.site(tab.host()).startsWith("google.") || !signed()) {
            return;
        }
        tab.web.evaluateJavascript("(function(){var a=document.querySelector('a[href*=\"SignOutOptions\"],a[aria-label*=\"@\"],button[aria-label*=\"@\"]');var m=a&&(a.getAttribute('aria-label')||'').match(/[\\w.+-]+@[\\w.-]+\\.\\w+/);return m?m[0]:''})()", new ValueCallback<String>() { // from class: app.parus.MainActivity.98
            @Override // android.webkit.ValueCallback
            public void onReceiveValue(String str) {
                if (str == null || !str.contains("@")) {
                    return;
                }
                P.set("gname", str.replace("\"", TtmlNode.ANONYMOUS_REGION_ID));
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void pdf(Tab tab) {
        try {
            ((PrintManager) getSystemService("print")).print(tab.title.isEmpty() ? "Страница" : tab.title, tab.web.createPrintDocumentAdapter(Net.clean(tab.title)), null);
        } catch (Exception e) {
            Ui.toast(this, "Печать недоступна");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void shortcut(Tab tab) {
        try {
            ShortcutManager shortcutManager = (ShortcutManager) getSystemService("shortcut");
            Bitmap bitmap = tab.icon;
            shortcutManager.requestPinShortcut(new ShortcutInfo.Builder(this, "s" + tab.url.hashCode()).setShortLabel(tab.title.isEmpty() ? disp(tab.url) : tab.title).setIcon((bitmap == null || bitmap.getWidth() < 48) ? Icon.createWithResource(this, R.mipmap.ic) : Icon.createWithBitmap(bitmap)).setIntent(new Intent(this, (Class<?>) MainActivity.class).setAction("android.intent.action.VIEW").setData(Uri.parse(tab.url))).build(), null);
        } catch (Throwable th) {
            Ui.toast(this, "Лаунчер не поддерживает ярлыки");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void endFind() {
        if (this.find.getVisibility() != 0) {
            return;
        }
        this.find.setVisibility(8);
        this.bar.setVisibility(0);
        if (this.cur != null && this.cur.web != null) {
            this.cur.web.clearMatches();
        }
        ((InputMethodManager) getSystemService("input_method")).hideSoftInputFromWindow(this.fq.getWindowToken(), 0);
    }

    void found(int i, int i2) {
        if (this.fnum != null) {
            this.fnum.setText(this.fq.length() == 0 ? TtmlNode.ANONYMOUS_REGION_ID : i + "/" + i2);
        }
    }

    private View toggle(String str, String str2, boolean z, final Ui.Pick pick) {
        LinearLayout row = Ui.row(this);
        row.setTag("row");
        row.setMinimumHeight(Ui.dp(56.0f));
        row.setPadding(Ui.dp(20.0f), Ui.dp(10.0f), Ui.dp(16.0f), Ui.dp(10.0f));
        row.setBackground(Ui.circle2());
        LinearLayout col = Ui.col(this);
        col.addView(Ui.tv(this, str, 15.5f, Ui.text));
        if (str2 != null) {
            col.addView(Ui.tv(this, str2, 13.0f, Ui.sub));
        }
        row.addView(col, Ui.lp(0, -2, 1.0f));
        final Ui.Sw sw = new Ui.Sw(this, z);
        row.addView(sw);
        row.setOnClickListener(Ui.on(new Runnable() { // from class: app.parus.MainActivity.99
            @Override // java.lang.Runnable
            public void run() {
                sw.set(!sw.is());
                pick.pick(sw.is() ? 1 : 0);
            }
        }));
        return row;
    }

    /* renamed from: app.parus.MainActivity$100, reason: invalid class name */
    class AnonymousClass100 implements Runnable {
        final /* synthetic */ String val$hs;
        final /* synthetic */ Tab val$t;
        final /* synthetic */ String[] val$x;

        AnonymousClass100(String str, String[] strArr, Tab tab) {
            this.val$hs = str;
            this.val$x = strArr;
            this.val$t = tab;
        }

        @Override // java.lang.Runnable
        public void run() {
            MainActivity.this.sh.dismiss();
            P.setLevel(this.val$hs, this.val$x[0]);
            Runnable runnable = new Runnable() { // from class: app.parus.MainActivity.100.1
                @Override // java.lang.Runnable
                public void run() {
                    MainActivity.this.h.post(new Runnable() { // from class: app.parus.MainActivity.100.1.1
                        @Override // java.lang.Runnable
                        public void run() {
                            AnonymousClass100.this.val$t.reload();
                        }
                    });
                }
            };
            FilterEngine filterEngine = AdBlock.eng;
            if (this.val$x[0].equals("off") || filterEngine == null || filterEngine.netCount != 0) {
                runnable.run();
            } else {
                AdBlock.reload(MainActivity.this, runnable);
            }
        }
    }

    private View levels(Tab tab, String str) {
        LinearLayout col = Ui.col(this);
        col.setTag("row");
        col.setPadding(Ui.dp(20.0f), Ui.dp(12.0f), Ui.dp(20.0f), Ui.dp(14.0f));
        col.addView(Ui.tv(this, "Защита на этом сайте", 15.5f, Ui.text));
        col.addView(Ui.tv(this, "Заблокировано на странице: " + tab.blocked, 13.0f, Ui.sub));
        LinearLayout row = Ui.row(this);
        row.setBackground(Ui.round(Ui.pill, 20.0f));
        row.setPadding(Ui.dp(3.0f), Ui.dp(3.0f), Ui.dp(3.0f), Ui.dp(3.0f));
        String level = P.level(str);
        for (String[] strArr : new String[][]{new String[]{"max", "Абсолютная"}, new String[]{"mid", "Средняя"}, new String[]{"off", "Выключена"}}) {
            boolean equals = level.equals(strArr[0]);
            TextView tv = Ui.tv(this, strArr[1], 13.5f, equals ? Ui.onAccent : Ui.text);
            if (equals) {
                Ui.bold(tv);
            }
            tv.setGravity(17);
            tv.setSingleLine(true);
            tv.setBackground(Ui.ripple(Ui.round(equals ? Ui.accent : 0, 17.0f), 17.0f));
            tv.setOnClickListener(Ui.on(new AnonymousClass100(str, strArr, tab)));
            row.addView(tv, Ui.lp(0, Ui.dp(38.0f), 1.0f));
        }
        col.addView(row, Ui.lpm(-1, -2, 0.0f, 0, 10, 0, 0));
        return col;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void siteSheet() {
        String str;
        final Tab tab = this.cur;
        final String host = tab.host();
        LinearLayout col = Ui.col(this);
        TextView bold = Ui.bold(Ui.tv(this, host, 18.0f, Ui.text));
        bold.setPadding(Ui.dp(20.0f), Ui.dp(4.0f), Ui.dp(20.0f), 0);
        col.addView(bold);
        SslCertificate certificate = tab.web == null ? null : tab.web.getCertificate();
        if (tab.url.startsWith("https")) {
            str = "Соединение защищено" + ((certificate == null || certificate.getIssuedBy() == null) ? TtmlNode.ANONYMOUS_REGION_ID : " · " + certificate.getIssuedBy().getOName());
        } else {
            str = "Соединение не защищено: не вводите здесь пароли и карты";
        }
        TextView tv = Ui.tv(this, str, 13.0f, tab.url.startsWith("https") ? Ui.sub : -2061824);
        tv.setPadding(Ui.dp(20.0f), Ui.dp(2.0f), Ui.dp(20.0f), Ui.dp(8.0f));
        col.addView(tv);
        col.addView(levels(tab, host));
        col.addView(toggle("JavaScript", "Без него многие сайты не работают", P.siteB(host, "js", P.b("js")), new Ui.Pick() { // from class: app.parus.MainActivity.101
            @Override // app.parus.Ui.Pick
            public void pick(int i) {
                P.setSite(host, "js", i);
                tab.reload();
            }
        }));
        col.addView(toggle("Картинки", null, P.siteB(host, "img", !P.s("images").equals("off")), new Ui.Pick() { // from class: app.parus.MainActivity.102
            @Override // app.parus.Ui.Pick
            public void pick(int i) {
                P.setSite(host, "img", i);
                tab.reload();
            }
        }));
        col.addView(toggle("Версия для ПК", null, tab.desktop(), new Ui.Pick() { // from class: app.parus.MainActivity.103
            @Override // app.parus.Ui.Pick
            public void pick(int i) {
                P.setSite(host, "desk", i);
                tab.reload();
            }
        }));
        col.addView(new View(this), Ui.lp(-1, Ui.dp(10.0f), 0.0f));
        col.addView(Ui.card(this, R.drawable.i_touch_app, "Скрыть блок на странице", "Нажмите на рекламу, которую пропустил фильтр", new Runnable() { // from class: app.parus.MainActivity.104
            @Override // java.lang.Runnable
            public void run() {
                MainActivity.this.sh.dismiss();
                tab.picker();
            }
        }));
        col.addView(Ui.card(this, R.drawable.i_shield, "Что заблокировано", null, new Runnable() { // from class: app.parus.MainActivity.105
            @Override // java.lang.Runnable
            public void run() {
                StringBuilder sb = new StringBuilder();
                synchronized (AdBlock.log) {
                    int i = 0;
                    Iterator<String> it = AdBlock.log.iterator();
                    do {
                        int i2 = i;
                        if (!it.hasNext()) {
                            break;
                        }
                        sb.append(it.next()).append("\n\n");
                        i = i2 + 1;
                    } while (i <= 60);
                }
                Ui.dlg(MainActivity.this).setTitle("Последние блокировки").setMessage(sb.length() == 0 ? "Пока ничего" : sb.toString()).setPositiveButton("ОК", (DialogInterface.OnClickListener) null).show();
            }
        }));
        col.addView(Ui.card(this, R.drawable.i_cookie, "Удалить cookie этого сайта", "Вы выйдете из аккаунта на нём", new Runnable() { // from class: app.parus.MainActivity.106
            @Override // java.lang.Runnable
            public void run() {
                MainActivity.this.sh.dismiss();
                CookieManager cookieManager = CookieManager.getInstance();
                String cookie = cookieManager.getCookie(tab.url);
                if (cookie != null) {
                    for (String str2 : cookie.split(";")) {
                        String str3 = str2.split("=")[0].trim() + "=; Max-Age=0; Path=/";
                        cookieManager.setCookie(tab.url, str3);
                        for (String str4 = host; str4.contains("."); str4 = str4.substring(str4.indexOf(46) + 1)) {
                            cookieManager.setCookie(tab.url, str3 + "; Domain=" + str4);
                        }
                    }
                }
                WebStorage.getInstance().deleteOrigin(tab.url.replaceAll("^(https?://[^/]+).*", "$1"));
                tab.reload();
            }
        }));
        col.addView(Ui.card(this, R.drawable.i_content_copy, "Копировать адрес", null, new Runnable() { // from class: app.parus.MainActivity.107
            @Override // java.lang.Runnable
            public void run() {
                MainActivity.this.sh.dismiss();
                Ui.copy(MainActivity.this, tab.url);
            }
        }));
        col.addView(new View(this), Ui.lp(-1, Ui.dp(12.0f), 0.0f));
        Ui.group(col);
        this.sh = Ui.sheet(this, col);
    }

    /* renamed from: app.parus.MainActivity$108, reason: invalid class name */
    class AnonymousClass108 implements Runnable {
        final /* synthetic */ String val$r;
        final /* synthetic */ Tab val$t;

        AnonymousClass108(String str, Tab tab) {
            this.val$r = str;
            this.val$t = tab;
        }

        @Override // java.lang.Runnable
        public void run() {
            AdBlock.setUserRules(MainActivity.this, AdBlock.userRules(MainActivity.this).replace(this.val$r + "\n", TtmlNode.ANONYMOUS_REGION_ID));
            AdBlock.reload(MainActivity.this, new Runnable() { // from class: app.parus.MainActivity.108.1
                @Override // java.lang.Runnable
                public void run() {
                    MainActivity.this.h.post(new Runnable() { // from class: app.parus.MainActivity.108.1.1
                        @Override // java.lang.Runnable
                        public void run() {
                            AnonymousClass108.this.val$t.reload();
                        }
                    });
                }
            });
        }
    }

    void hideRule(Tab tab, String str) {
        String str2 = P.strip(tab.host()) + "##" + str;
        if (App.incognito) {
            snack("Блок скрыт до обновления страницы", null, null);
            return;
        }
        AdBlock.setUserRules(this, AdBlock.userRules(this) + ((AdBlock.userRules(this).endsWith("\n") || AdBlock.userRules(this).isEmpty()) ? TtmlNode.ANONYMOUS_REGION_ID : "\n") + str2 + "\n");
        AdBlock.reload(this, null);
        snack("Блок скрыт и больше не появится", "Отменить", new AnonymousClass108(str2, tab));
    }

    boolean longPress(final Tab tab) {
        WebView.HitTestResult hitTestResult = tab.web.getHitTestResult();
        if (hitTestResult == null) {
            return false;
        }
        int type = hitTestResult.getType();
        final String extra = hitTestResult.getExtra();
        if (type == 8) {
            tab.web.requestFocusNodeHref(new Handler(new Handler.Callback() { // from class: app.parus.MainActivity.109
                @Override // android.os.Handler.Callback
                public boolean handleMessage(Message message) {
                    MainActivity.this.ctx(tab, message.getData().getString("url"), extra);
                    return true;
                }
            }).obtainMessage());
            return true;
        }
        if (type == 7) {
            ctx(tab, extra, null);
            return true;
        }
        if (type != 5) {
            return false;
        }
        ctx(tab, null, extra);
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void ctx(final Tab tab, final String str, final String str2) {
        String str3;
        if (str != null || str2 != null) {
            LinearLayout col = Ui.col(this);
            if (str != null) {
                str3 = str;
            } else {
                str3 = str2.startsWith("data:") ? "Картинка" : str2;
            }
            TextView tv = Ui.tv(this, str3, 13.0f, Ui.sub);
            tv.setMaxLines(2);
            tv.setEllipsize(TextUtils.TruncateAt.END);
            tv.setPadding(Ui.dp(20.0f), Ui.dp(4.0f), Ui.dp(20.0f), Ui.dp(8.0f));
            col.addView(tv);
            if (str != null && str.startsWith("http")) {
                ci(col, R.drawable.i_tab, "Открыть в новой вкладке", new Runnable() { // from class: app.parus.MainActivity.110
                    @Override // java.lang.Runnable
                    public void run() {
                        MainActivity.this.add(tab, true).load(str);
                    }
                });
                ci(col, R.drawable.i_add, "Открыть в фоне", new Runnable() { // from class: app.parus.MainActivity.111
                    @Override // java.lang.Runnable
                    public void run() {
                        Tab add = MainActivity.this.add(tab, false);
                        add.load(str);
                        MainActivity.this.snack("Открыто в новой вкладке", "Перейти", MainActivity.this.sel(add));
                    }
                });
                if (!App.incognito) {
                    ci(col, R.drawable.i_visibility_off, "Открыть в инкогнито", new Runnable() { // from class: app.parus.MainActivity.112
                        @Override // java.lang.Runnable
                        public void run() {
                            MainActivity.this.incognito(str);
                        }
                    });
                }
                ci(col, R.drawable.i_download, "Скачать по ссылке", new Runnable() { // from class: app.parus.MainActivity.113
                    @Override // java.lang.Runnable
                    public void run() {
                        MainActivity.this.askDownload(tab, str, null, null, -1L);
                    }
                });
            }
            if (str != null) {
                ci(col, R.drawable.i_content_copy, "Копировать ссылку", new Runnable() { // from class: app.parus.MainActivity.114
                    @Override // java.lang.Runnable
                    public void run() {
                        Ui.copy(MainActivity.this, str);
                    }
                });
                ci(col, R.drawable.i_share, "Поделиться ссылкой", new Runnable() { // from class: app.parus.MainActivity.115
                    @Override // java.lang.Runnable
                    public void run() {
                        Ui.share(MainActivity.this, str);
                    }
                });
            }
            if (str2 != null) {
                if (str2.startsWith("http")) {
                    ci(col, R.drawable.i_open_in_new, "Открыть картинку", new Runnable() { // from class: app.parus.MainActivity.116
                        @Override // java.lang.Runnable
                        public void run() {
                            MainActivity.this.add(tab, true).load(str2);
                        }
                    });
                }
                ci(col, R.drawable.i_image, "Скачать картинку", new Runnable() { // from class: app.parus.MainActivity.117
                    @Override // java.lang.Runnable
                    public void run() {
                        MainActivity.this.askDownload(tab, str2, null, null, -1L);
                    }
                });
                if (str2.startsWith("http")) {
                    ci(col, R.drawable.i_search, "Найти картинку в Google", new Runnable() { // from class: app.parus.MainActivity.118
                        @Override // java.lang.Runnable
                        public void run() {
                            try {
                                MainActivity.this.add(tab, true).load("https://lens.google.com/uploadbyurl?url=" + URLEncoder.encode(str2, C.UTF8_NAME));
                            } catch (Exception e) {
                            }
                        }
                    });
                }
            }
            this.sh = Ui.sheet(this, col);
        }
    }

    private void ci(LinearLayout linearLayout, int i, String str, final Runnable runnable) {
        linearLayout.addView(Ui.item(this, i, str, null, new Runnable() { // from class: app.parus.MainActivity.119
            @Override // java.lang.Runnable
            public void run() {
                MainActivity.this.sh.dismiss();
                runnable.run();
            }
        }));
    }

    private static String origin(String str) {
        int indexOf = str == null ? -1 : str.indexOf(47, 8);
        return (str == null || !str.startsWith("http")) ? TtmlNode.ANONYMOUS_REGION_ID : indexOf < 0 ? str + "/" : str.substring(0, indexOf + 1);
    }

    private String ref(Tab.Media media) {
        String str = (media.page == null || media.page.isEmpty()) ? TtmlNode.ANONYMOUS_REGION_ID : media.page;
        return FilterEngine.host(str).equals(FilterEngine.host(media.url)) ? str : origin(str);
    }

    private String cookie(String str) {
        String cookie = CookieManager.getInstance().getCookie(str);
        return cookie == null ? TtmlNode.ANONYMOUS_REGION_ID : cookie;
    }

    Net.Hdr hdr(Tab tab, Tab.Media media) {
        Net.Hdr hdr = new Net.Hdr();
        hdr.ua = tab.ua();
        hdr.referer = ref(media);
        hdr.extraHost = FilterEngine.host(media.url);
        hdr.extra.putAll(heads(media));
        return hdr;
    }

    private Map<String, String> heads(Tab.Media media) {
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        if (media.hd != null) {
            linkedHashMap.putAll(media.hd);
        }
        Iterator it = linkedHashMap.keySet().iterator();
        boolean z = false;
        while (it.hasNext()) {
            z = ((String) it.next()).equalsIgnoreCase("Origin") ? true : z;
        }
        String origin = origin(media.page);
        if (!z && ((media.hls() || media.dash()) && !origin.isEmpty() && !FilterEngine.host(origin).equals(FilterEngine.host(media.url)))) {
            linkedHashMap.put("Origin", origin.substring(0, origin.length() - 1));
        }
        return linkedHashMap;
    }

    String vname(Tab tab, Tab.Media media) {
        return (tab.title == null || tab.title.isEmpty() || media.kind.equals("link")) ? Net.fileName(media.url, null, null) : tab.title;
    }

    void playMedia(Tab tab, Tab.Media media) {
        if (tab == null) {
            return;
        }
        tab.pauseVideo();
        this.inl.open(tab, media);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void saveMedia(Tab tab, Tab.Media media, String str, String str2, boolean z, String str3, String str4) {
        if (str4 == null || str4.trim().isEmpty()) {
            str4 = vname(tab, media);
        }
        String clean = Net.clean(str4);
        String ext = z ? "mp4" : Net.ext(Net.fileName(media.url, null, null));
        if (!Dm.isMedia("a." + ext, TtmlNode.ANONYMOUS_REGION_ID)) {
            ext = media.audio ? "mp3" : "mp4";
        }
        if (Dm.isMedia(clean, TtmlNode.ANONYMOUS_REGION_ID)) {
            clean = clean.substring(0, (clean.length() - Net.ext(clean).length()) - 1);
        }
        final Intent putExtra = new Intent(this, (Class<?>) WorkService.class).putExtra("act", "add").putExtra("url", str).putExtra(MimeTypes.BASE_TYPE_AUDIO, str2).putExtra("hls", z).putExtra("mime", media.audio ? "audio/*" : "video/*").putExtra("ua", tab.ua()).putExtra("referer", ref(media)).putExtra("page", App.incognito ? TtmlNode.ANONYMOUS_REGION_ID : tab.url).putExtra("secret", App.incognito).putExtra("cookie", App.incognito ? cookie(str) : TtmlNode.ANONYMOUS_REGION_ID).putExtra("hd", new JSONObject(heads(media)).toString()).putExtra("name", clean + (str3 == null ? TtmlNode.ANONYMOUS_REGION_ID : " " + str3) + "." + ext);
        storage(new Runnable() { // from class: app.parus.MainActivity.120
            @Override // java.lang.Runnable
            public void run() {
                MainActivity.this.send(putExtra);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void send(Intent intent) {
        Ref.callOn(Context.class, this, "startForegroundService", new Class[]{Intent.class}, intent);
        snack("Загрузка началась", "Показать", new Runnable() { // from class: app.parus.MainActivity.121
            @Override // java.lang.Runnable
            public void run() {
                MainActivity.this.downloads();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void storage(final Runnable runnable) {
        if (checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE") == 0) {
            runnable.run();
        } else {
            ask(new String[]{"android.permission.WRITE_EXTERNAL_STORAGE", "android.permission.READ_EXTERNAL_STORAGE"}, runnable, new Runnable() { // from class: app.parus.MainActivity.122
                @Override // java.lang.Runnable
                public void run() {
                    Ui.toast(MainActivity.this, "Нет доступа к памяти: файл сохранится в папке приложения");
                    runnable.run();
                }
            });
        }
    }

    void downSheet(final Tab tab, final Tab.Media media) {
        if (!media.dash()) {
            LinearLayout col = Ui.col(this);
            col.setPadding(Ui.dp(20.0f), Ui.dp(4.0f), Ui.dp(20.0f), Ui.dp(20.0f));
            final Dialog[] dialogArr = new Dialog[1];
            final String[] strArr = {vname(tab, media)};
            LinearLayout row = Ui.row(this);
            final TextView bold = Ui.bold(Ui.tv(this, strArr[0], 17.0f, Ui.text));
            bold.setMaxLines(2);
            bold.setEllipsize(TextUtils.TruncateAt.END);
            row.addView(bold, Ui.lp(0, -2, 1.0f));
            row.addView(Ui.btn(this, R.drawable.i_edit, "Изменить имя", new Runnable() { // from class: app.parus.MainActivity.123
                @Override // java.lang.Runnable
                public void run() {
                    Ui.input(MainActivity.this, "Имя файла", strArr[0], TtmlNode.ANONYMOUS_REGION_ID, false, new Ui.Str() { // from class: app.parus.MainActivity.123.1
                        @Override // app.parus.Ui.Str
                        public void str(String str) {
                            if (str.trim().isEmpty()) {
                                return;
                            }
                            strArr[0] = str.trim();
                            bold.setText(strArr[0]);
                        }
                    });
                }
            }), Ui.lp(Ui.dp(44.0f), Ui.dp(44.0f), 0.0f));
            col.addView(row);
            TextView tv = Ui.tv(this, "Узнаём размер и качество…", 13.5f, Ui.sub);
            col.addView(tv, Ui.lpm(-1, -2, 0.0f, 0, 2, 0, 10));
            LinearLayout row2 = Ui.row(this);
            HorizontalScrollView horizontalScrollView = new HorizontalScrollView(this);
            horizontalScrollView.setHorizontalScrollBarEnabled(false);
            horizontalScrollView.addView(row2);
            col.addView(horizontalScrollView, Ui.lpm(-1, -2, 0.0f, 0, 0, 0, 12));
            col.addView(Ui.tv(this, "Папка: Download/" + (P.s("dDir").isEmpty() ? "Lo Pro" : P.s("dDir")) + " · потоков: " + P.s("dThreads"), 13.0f, Ui.sub), Ui.lpm(-1, -2, 0.0f, 0, 0, 0, 14));
            final Hls[] hlsArr = new Hls[1];
            final int[] iArr = {0};
            final String[] strArr2 = new String[1];
            Button button = Ui.button(this, "Скачать", true, new Runnable() { // from class: app.parus.MainActivity.124
                @Override // java.lang.Runnable
                public void run() {
                    boolean z = true;
                    if (strArr2[0] != null) {
                        Ui.toast(MainActivity.this, strArr2[0]);
                        return;
                    }
                    dialogArr[0].dismiss();
                    Hls hls = hlsArr[0];
                    if (hls == null || hls.variants.size() <= 0) {
                        MainActivity mainActivity = MainActivity.this;
                        Tab tab2 = tab;
                        Tab.Media media2 = media;
                        String str = media.url;
                        if (hls == null && !media.hls()) {
                            z = false;
                        }
                        mainActivity.saveMedia(tab2, media2, str, null, z, null, strArr[0]);
                        return;
                    }
                    Hls.Variant variant = hls.variants.get(Math.min(iArr[0], hls.variants.size() - 1));
                    MainActivity.this.saveMedia(tab, media, variant.url, variant.audioUrl, true, hls.variants.size() > 1 ? variant.name : null, strArr[0]);
                }
            });
            button.setTextSize(16.0f);
            button.setBackground(Ui.ripple(Ui.round(Ui.accent, 26.0f), 26.0f));
            col.addView(button, Ui.lp(-1, Ui.dp(52.0f), 0.0f));
            dialogArr[0] = Ui.sheet(this, col);
            new AnonymousClass125(media, hdr(tab, media), hlsArr, strArr2, tv, iArr, row2).start();
            return;
        }
        Ui.dlg(this).setTitle("Это видео пока только для просмотра").setMessage("Сайт отдаёт его в формате DASH. Смотреть в плеере можно, а скачивание этого формата ещё не готово.").setPositiveButton("Понятно", (DialogInterface.OnClickListener) null).show();
    }

    /* renamed from: app.parus.MainActivity$125, reason: invalid class name */
    class AnonymousClass125 extends Thread {
        final /* synthetic */ String[] val$bad;
        final /* synthetic */ Net.Hdr val$hh;
        final /* synthetic */ Hls[] val$hl;
        final /* synthetic */ Tab.Media val$m;
        final /* synthetic */ LinearLayout val$q;
        final /* synthetic */ int[] val$sel;
        final /* synthetic */ TextView val$st;

        AnonymousClass125(Tab.Media media, Net.Hdr hdr, Hls[] hlsArr, String[] strArr, TextView textView, int[] iArr, LinearLayout linearLayout) {
            this.val$m = media;
            this.val$hh = hdr;
            this.val$hl = hlsArr;
            this.val$bad = strArr;
            this.val$st = textView;
            this.val$sel = iArr;
            this.val$q = linearLayout;
        }

        @Override // java.lang.Thread, java.lang.Runnable
        public void run() {
            final String str;
            final long[] jArr = null;
            try {
                if (this.val$m.hls()) {
                    Hls load = Hls.load(this.val$m.url, this.val$hh);
                    this.val$hl[0] = load;
                    Hls load2 = load.variants.size() > 0 ? Hls.load(load.variants.get(0).url, this.val$hh) : load;
                    if (load.drm || load2.drm) {
                        this.val$bad[0] = "Видео защищено DRM, скачать его нельзя";
                    } else if (load2.live) {
                        this.val$bad[0] = "Это прямой эфир, скачать его нельзя";
                    }
                    String str2 = this.val$bad[0] != null ? this.val$bad[0] : "Длительность " + Ui.time((long) (load2.duration * 1000.0d));
                    jArr = new long[Math.max(1, load.variants.size())];
                    for (int i = 0; i < load.variants.size(); i++) {
                        jArr[i] = (long) ((load.variants.get(i).bw * load2.duration) / 8.0d);
                    }
                    str = str2;
                } else {
                    HttpURLConnection open = Net.open(this.val$m.url, this.val$hh, "bytes=0-0");
                    int responseCode = open.getResponseCode();
                    String headerField = open.getHeaderField("Content-Range");
                    long len = (headerField == null || !headerField.contains("/") || headerField.endsWith("*")) ? Net.len(open) : Long.parseLong(headerField.substring(headerField.indexOf(47) + 1).trim());
                    open.disconnect();
                    str = responseCode >= 400 ? "Сервер ответил " + responseCode + ", загрузка может не начаться" : (len > 1 ? Ui.size(len) : "Размер неизвестен") + (headerField != null ? TtmlNode.ANONYMOUS_REGION_ID : " · без докачки");
                }
            } catch (Exception e) {
                str = "Не удалось узнать размер, но скачать можно попробовать";
            }
            MainActivity.this.h.post(new Runnable() { // from class: app.parus.MainActivity.125.1
                @Override // java.lang.Runnable
                public void run() {
                    AnonymousClass125.this.val$st.setText(str);
                    Hls hls = AnonymousClass125.this.val$hl[0];
                    if (hls == null || hls.variants.size() < 1 || AnonymousClass125.this.val$bad[0] != null) {
                        return;
                    }
                    final ArrayList arrayList = new ArrayList();
                    int i2 = 0;
                    while (true) {
                        final int i3 = i2;
                        if (i3 >= hls.variants.size()) {
                            return;
                        }
                        Button button = Ui.button(MainActivity.this, hls.variants.get(i3).name + (jArr[i3] > 0 ? "\n≈ " + Ui.size(jArr[i3]) : TtmlNode.ANONYMOUS_REGION_ID), i3 == 0, null);
                        button.setTextSize(13.0f);
                        button.setOnClickListener(Ui.on(new Runnable() { // from class: app.parus.MainActivity.125.1.1
                            @Override // java.lang.Runnable
                            public void run() {
                                int i4 = 0;
                                AnonymousClass125.this.val$sel[0] = i3;
                                while (true) {
                                    int i5 = i4;
                                    if (i5 >= arrayList.size()) {
                                        return;
                                    }
                                    ((Button) arrayList.get(i5)).setBackground(Ui.ripple(Ui.round(i5 == i3 ? Ui.accent : Ui.pill, 20.0f), 20.0f));
                                    ((Button) arrayList.get(i5)).setTextColor(i5 == i3 ? Ui.onAccent : Ui.accent);
                                    i4 = i5 + 1;
                                }
                            }
                        }));
                        arrayList.add(button);
                        AnonymousClass125.this.val$q.addView(button, Ui.lpm(-2, -2, 0.0f, 0, 0, 8, 0));
                        i2 = i3 + 1;
                    }
                }
            });
        }
    }

    /* JADX WARN: Type inference failed for: r2v50, types: [app.parus.MainActivity$129] */
    void videoSheet(final Tab tab, Tab.Media media) {
        String str;
        if (tab != null) {
            ArrayList arrayList = new ArrayList();
            if (media != null) {
                arrayList.add(media);
            } else {
                arrayList.addAll(tab.videos());
            }
            LinearLayout col = Ui.col(this);
            TextView bold = Ui.bold(Ui.tv(this, media != null ? "Видео по ссылке" : "Видео на странице", 19.0f, Ui.text));
            bold.setPadding(Ui.dp(20.0f), Ui.dp(4.0f), Ui.dp(20.0f), Ui.dp(6.0f));
            col.addView(bold);
            if (arrayList.isEmpty() && !tab.home()) {
                tab.probe(tab.url);
            }
            if (arrayList.isEmpty()) {
                if (tab.host().contains("youtube.com") || tab.host().contains("youtu.be")) {
                    str = "YouTube передаёт видео в закрытом виде, поэтому скачать его и открыть своим плеером нельзя.";
                } else {
                    str = "Видео пока не найдено. Запустите ролик на странице и через пару секунд откройте это окно снова. Видео с DRM-защитой (Netflix и подобные) не скачиваются.\n\nДля проверки: скрипт " + (tab.docStart ? "есть" : "нет") + ", окон на странице " + tab.asked.size() + ", из них видим " + tab.frames.size() + ". Если ролик играет, а здесь пусто, сохраните «Код сайта (ZIP)» и пришлите его.";
                }
                TextView tv = Ui.tv(this, str, 15.0f, Ui.sub);
                tv.setPadding(Ui.dp(20.0f), Ui.dp(6.0f), Ui.dp(20.0f), Ui.dp(28.0f));
                col.addView(tv);
            }
            final HashMap hashMap = new HashMap();
            final Dialog[] dialogArr = new Dialog[1];
            int i = 0;
            while (true) {
                int i2 = i;
                if (i2 < Math.min(arrayList.size(), 25)) {
                    final Tab.Media media2 = (Tab.Media) arrayList.get(i2);
                    final LinearLayout col2 = Ui.col(this);
                    col2.setBackground(Ui.round(Ui.card, 16.0f));
                    col2.setPadding(Ui.dp(16.0f), Ui.dp(12.0f), Ui.dp(16.0f), Ui.dp(12.0f));
                    hashMap.put(media2.url, col2);
                    TextView bold2 = Ui.bold(Ui.tv(this, vname(tab, media2), 15.0f, Ui.text));
                    bold2.setMaxLines(2);
                    bold2.setEllipsize(TextUtils.TruncateAt.END);
                    col2.addView(bold2);
                    final TextView tv2 = Ui.tv(this, (media2.kind.equals("play") ? "Сейчас играет · " : TtmlNode.ANONYMOUS_REGION_ID) + (media2.h > 0 ? media2.h + "p · " : TtmlNode.ANONYMOUS_REGION_ID) + (media2.dur > 0.0d ? Ui.time((long) (media2.dur * 1000.0d)) + " · " : TtmlNode.ANONYMOUS_REGION_ID) + FilterEngine.host(media2.url), 13.0f, Ui.sub);
                    col2.addView(tv2, Ui.lpm(-1, -2, 0.0f, 0, 2, 0, 10));
                    final Hls[] hlsArr = new Hls[1];
                    LinearLayout row = Ui.row(this);
                    Button button = Ui.button(this, "▶  Смотреть", true, new Runnable() { // from class: app.parus.MainActivity.126
                        @Override // java.lang.Runnable
                        public void run() {
                            dialogArr[0].dismiss();
                            MainActivity.this.playMedia(tab, media2);
                        }
                    });
                    Button button2 = Ui.button(this, "Скачать", false, new Runnable() { // from class: app.parus.MainActivity.127
                        @Override // java.lang.Runnable
                        public void run() {
                            dialogArr[0].dismiss();
                            MainActivity.this.downSheet(tab, media2);
                        }
                    });
                    row.addView(button, Ui.lpm(0, -2, 1.0f, 0, 0, 5, 0));
                    row.addView(button2, Ui.lpm(0, -2, 1.0f, 5, 0, 0, 0));
                    col2.addView(row);
                    col2.setOnLongClickListener(new View.OnLongClickListener() { // from class: app.parus.MainActivity.128
                        @Override // android.view.View.OnLongClickListener
                        public boolean onLongClick(View view) {
                            Ui.copy(MainActivity.this, media2.url);
                            return true;
                        }
                    });
                    col.addView(col2, Ui.lpm(-1, -2, 0.0f, 14, 5, 14, 5));
                    final Net.Hdr hdr = hdr(tab, media2);
                    if (i2 < 10) {
                        new Thread() { // from class: app.parus.MainActivity.129
                            @Override // java.lang.Thread, java.lang.Runnable
                            public void run() {
                                final String str2;
                                try {
                                    final ArrayList arrayList2 = new ArrayList();
                                    if (media2.hls()) {
                                        Hls load = Hls.load(media2.url, hdr);
                                        hlsArr[0] = load;
                                        Iterator<Hls.Variant> it = load.variants.iterator();
                                        while (it.hasNext()) {
                                            Hls.Variant next = it.next();
                                            arrayList2.add(next.url);
                                            if (next.audioUrl != null) {
                                                arrayList2.add(next.audioUrl);
                                            }
                                        }
                                        if (!load.variants.isEmpty()) {
                                            StringBuilder sb = new StringBuilder();
                                            Iterator<Hls.Variant> it2 = load.variants.iterator();
                                            while (it2.hasNext()) {
                                                sb.append(sb.length() > 0 ? ", " : TtmlNode.ANONYMOUS_REGION_ID).append(it2.next().name);
                                            }
                                            str2 = sb.toString();
                                        } else if (load.drm) {
                                            str2 = "защищено DRM";
                                        } else {
                                            str2 = load.live ? "прямой эфир" : "HLS, " + Ui.time((long) (load.duration * 1000.0d));
                                        }
                                    } else {
                                        HttpURLConnection open = Net.open(media2.url, hdr, "bytes=0-0");
                                        int responseCode = open.getResponseCode();
                                        String headerField = open.getHeaderField("Content-Range");
                                        long len = (headerField == null || !headerField.contains("/") || headerField.endsWith("*")) ? Net.len(open) : Long.parseLong(headerField.substring(headerField.indexOf(47) + 1).trim());
                                        String contentType = open.getContentType();
                                        open.disconnect();
                                        if (contentType != null && contentType.contains("mpegurl")) {
                                            media2.hlsKnown = true;
                                            hlsArr[0] = Hls.load(media2.url, hdr);
                                        }
                                        str2 = responseCode >= 400 ? "сервер ответил " + responseCode : len > 1 ? Ui.size(len) : TtmlNode.ANONYMOUS_REGION_ID;
                                    }
                                    MainActivity.this.h.post(new Runnable() { // from class: app.parus.MainActivity.129.1
                                        @Override // java.lang.Runnable
                                        public void run() {
                                            if (!str2.isEmpty()) {
                                                tv2.setText(((Object) tv2.getText()) + " · " + str2);
                                            }
                                            Iterator it3 = arrayList2.iterator();
                                            while (it3.hasNext()) {
                                                View view = (View) hashMap.get((String) it3.next());
                                                if (view != null && view != col2) {
                                                    view.setVisibility(8);
                                                }
                                            }
                                        }
                                    });
                                } catch (Exception e) {
                                }
                            }
                        }.start();
                    }
                    i = i2 + 1;
                } else {
                    col.addView(new View(this), Ui.lp(-1, Ui.dp(14.0f), 0.0f));
                    dialogArr[0] = Ui.sheet(this, col);
                    return;
                }
            }
        }
    }

    void askDownload(Tab tab, String str, String str2, String str3, long j) {
        if (str.startsWith("data:")) {
            try {
                int indexOf = str.indexOf(44);
                String substring = str.substring(5, indexOf);
                saveBytes(substring.endsWith(";base64") ? Base64.decode(Uri.decode(str.substring(indexOf + 1)), 0) : Uri.decode(str.substring(indexOf + 1)).getBytes(C.UTF8_NAME), substring.split(";")[0], "file");
                return;
            } catch (Exception e) {
                Ui.toast(this, "Не удалось сохранить");
                return;
            }
        }
        if (str.startsWith("blob:")) {
            if (tab.web != null) {
                snack("Сохраняем файл…", null, null);
                tab.grabBlob(str, str2 == null ? TtmlNode.ANONYMOUS_REGION_ID : Net.fileName(TtmlNode.ANONYMOUS_REGION_ID, str2, str3));
                return;
            }
            return;
        }
        if (str.startsWith("http")) {
            String fileName = Net.fileName(str, str2, str3);
            boolean z = Dm.isMedia(fileName, str3) || Tab.isVid(str);
            Tab.Media media = new Tab.Media();
            media.url = str;
            media.kind = "link";
            media.page = tab.url;
            if (fileName.toLowerCase().endsWith(".torrent") || "application/x-bittorrent".equals(str3)) {
                torrent(str, tab, media);
                return;
            }
            if (!z) {
                Intent putExtra = new Intent(this, (Class<?>) WorkService.class).putExtra("act", "add").putExtra("url", str);
                if (str3 == null) {
                    str3 = TtmlNode.ANONYMOUS_REGION_ID;
                }
                final Intent putExtra2 = putExtra.putExtra("mime", str3).putExtra("ua", tab.ua()).putExtra("referer", ref(media)).putExtra("page", App.incognito ? TtmlNode.ANONYMOUS_REGION_ID : tab.url).putExtra("secret", App.incognito).putExtra("cookie", App.incognito ? cookie(str) : TtmlNode.ANONYMOUS_REGION_ID);
                if (P.b("dAsk")) {
                    fileSheet(putExtra2, fileName, j, hdr(tab, media));
                    return;
                } else {
                    putExtra2.putExtra("name", fileName);
                    storage(new Runnable() { // from class: app.parus.MainActivity.130
                        @Override // java.lang.Runnable
                        public void run() {
                            MainActivity.this.send(putExtra2);
                        }
                    });
                    return;
                }
            }
            videoSheet(tab, media);
        }
    }

    /* JADX WARN: Type inference failed for: r0v45, types: [app.parus.MainActivity$133] */
    private void fileSheet(final Intent intent, String str, final long j, final Net.Hdr hdr) {
        int i;
        LinearLayout col = Ui.col(this);
        col.setPadding(Ui.dp(20.0f), Ui.dp(4.0f), Ui.dp(20.0f), Ui.dp(20.0f));
        final String[] strArr = {str};
        final boolean[] zArr = new boolean[1];
        LinearLayout row = Ui.row(this);
        ImageView imageView = new ImageView(this);
        String mimeOf = Net.mimeOf(str);
        imageView.setScaleType(ImageView.ScaleType.CENTER);
        imageView.setBackground(Ui.round(Ui.pill, 14.0f));
        if (mimeOf.contains("android")) {
            i = R.drawable.i_android;
        } else {
            i = mimeOf.startsWith(TtmlNode.TAG_IMAGE) ? R.drawable.i_image : (mimeOf.contains("zip") || mimeOf.contains("rar") || mimeOf.contains("7z")) ? R.drawable.i_folder_zip : R.drawable.i_insert_drive_file;
        }
        imageView.setImageDrawable(Ui.icon(this, i, Ui.accent));
        row.addView(imageView, Ui.lpm(Ui.dp(50.0f), Ui.dp(50.0f), 0.0f, 0, 0, 14, 0));
        final TextView bold = Ui.bold(Ui.tv(this, str, 16.0f, Ui.text));
        bold.setMaxLines(3);
        bold.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        row.addView(bold, Ui.lp(0, -2, 1.0f));
        row.addView(Ui.btn(this, R.drawable.i_edit, "Изменить имя", new Runnable() { // from class: app.parus.MainActivity.131
            @Override // java.lang.Runnable
            public void run() {
                Ui.input(MainActivity.this, "Имя файла", strArr[0], TtmlNode.ANONYMOUS_REGION_ID, false, new Ui.Str() { // from class: app.parus.MainActivity.131.1
                    @Override // app.parus.Ui.Str
                    public void str(String str2) {
                        if (str2.trim().isEmpty()) {
                            return;
                        }
                        strArr[0] = Net.clean(str2);
                        zArr[0] = true;
                        bold.setText(strArr[0]);
                    }
                });
            }
        }), Ui.lp(Ui.dp(44.0f), Ui.dp(44.0f), 0.0f));
        col.addView(row);
        final TextView tv = Ui.tv(this, j > 0 ? Ui.size(j) : "Узнаём размер…", 13.5f, Ui.sub);
        col.addView(tv, Ui.lpm(-1, -2, 0.0f, 0, 10, 0, 2));
        col.addView(Ui.tv(this, "Папка: Download/" + (P.s("dDir").isEmpty() ? "Lo Pro" : P.s("dDir")) + " · потоков: " + P.s("dThreads"), 13.0f, Ui.sub), Ui.lpm(-1, -2, 0.0f, 0, 0, 0, 16));
        Button button = Ui.button(this, "Скачать", true, new Runnable() { // from class: app.parus.MainActivity.132
            @Override // java.lang.Runnable
            public void run() {
                r2[0].dismiss();
                intent.putExtra("name", strArr[0]);
                MainActivity.this.storage(new Runnable() { // from class: app.parus.MainActivity.132.1
                    @Override // java.lang.Runnable
                    public void run() {
                        MainActivity.this.send(intent);
                    }
                });
            }
        });
        button.setTextSize(16.0f);
        button.setBackground(Ui.ripple(Ui.round(Ui.accent, 26.0f), 26.0f));
        col.addView(button, Ui.lp(-1, Ui.dp(52.0f), 0.0f));
        final Dialog[] dialogArr = {Ui.sheet(this, col)};
        final String stringExtra = intent.getStringExtra("url");
        new Thread() { // from class: app.parus.MainActivity.133
            @Override // java.lang.Thread, java.lang.Runnable
            public void run() {
                final String size;
                try {
                    HttpURLConnection open = Net.open(stringExtra, hdr, "bytes=0-0");
                    int responseCode = open.getResponseCode();
                    String headerField = open.getHeaderField("Content-Range");
                    long len = (headerField == null || !headerField.contains("/") || headerField.endsWith("*")) ? responseCode == 200 ? Net.len(open) : -1L : Long.parseLong(headerField.substring(headerField.indexOf(47) + 1).trim());
                    r1 = responseCode < 400 ? Net.fileName(open.getURL().toString(), open.getHeaderField("Content-Disposition"), open.getContentType()) : null;
                    open.disconnect();
                    if (responseCode >= 400) {
                        size = "Сервер ответил " + responseCode + ", загрузка может не начаться";
                    } else {
                        size = (len > 0 ? Ui.size(len) : j > 0 ? Ui.size(j) : "Размер неизвестен") + (responseCode == 206 ? " · с докачкой, в несколько потоков" : " · без докачки");
                    }
                } catch (Exception e) {
                    size = j > 0 ? Ui.size(j) : "Размер неизвестен";
                }
                MainActivity.this.h.post(new Runnable() { // from class: app.parus.MainActivity.133.1
                    @Override // java.lang.Runnable
                    public void run() {
                        tv.setText(size);
                        if (r3 == null || zArr[0] || !Net.ext(strArr[0]).isEmpty() || Net.ext(r3).isEmpty()) {
                            return;
                        }
                        strArr[0] = r3;
                        bold.setText(r3);
                    }
                });
            }
        }.start();
    }

    /* renamed from: app.parus.MainActivity$134, reason: invalid class name */
    class AnonymousClass134 implements Runnable {
        final /* synthetic */ byte[] val$b;
        final /* synthetic */ String val$mime;
        final /* synthetic */ String val$name;

        AnonymousClass134(String str, String str2, byte[] bArr) {
            this.val$name = str;
            this.val$mime = str2;
            this.val$b = bArr;
        }

        /* JADX WARN: Type inference failed for: r0v0, types: [app.parus.MainActivity$134$1] */
        @Override // java.lang.Runnable
        public void run() {
            new Thread() { // from class: app.parus.MainActivity.134.1
                @Override // java.lang.Thread, java.lang.Runnable
                public void run() {
                    final String str;
                    try {
                        Dm.c = MainActivity.this.getApplicationContext();
                        File folder = Dm.folder();
                        folder.mkdirs();
                        File unique = Loader.unique(new File(folder, Net.fileName(TtmlNode.ANONYMOUS_REGION_ID, "filename=\"" + ((AnonymousClass134.this.val$name == null || AnonymousClass134.this.val$name.isEmpty()) ? "file" : AnonymousClass134.this.val$name.replace("\"", TtmlNode.ANONYMOUS_REGION_ID)) + "\"", AnonymousClass134.this.val$mime)));
                        FileOutputStream fileOutputStream = new FileOutputStream(unique);
                        fileOutputStream.write(AnonymousClass134.this.val$b);
                        fileOutputStream.close();
                        Dm.scan(unique, null);
                        str = "Сохранено: " + unique.getName();
                    } catch (Exception e) {
                        str = "Не удалось сохранить: " + e.getMessage();
                    }
                    MainActivity.this.h.post(new Runnable() { // from class: app.parus.MainActivity.134.1.1
                        @Override // java.lang.Runnable
                        public void run() {
                            MainActivity.this.snack(str, null, null);
                        }
                    });
                }
            }.start();
        }
    }

    void saveBytes(byte[] bArr, String str, String str2) {
        storage(new AnonymousClass134(str2, str, bArr));
    }

    void full(View view, WebChromeClient.CustomViewCallback customViewCallback) {
        if (this.fullV != null) {
            customViewCallback.onCustomViewHidden();
            return;
        }
        this.fullV = view;
        this.fullCb = customViewCallback;
        view.setBackgroundColor(-16777216);
        view.setKeepScreenOn(true);
        this.fullBox = new Inl.Full(this);
        this.fullBox.setBackgroundColor(-16777216);
        this.fullBox.addView(view, new FrameLayout.LayoutParams(-1, -1));
        ((FrameLayout) getWindow().getDecorView()).addView(this.fullBox, new FrameLayout.LayoutParams(-1, -1));
        setRequestedOrientation(6);
        sysUi();
    }

    void unfull() {
        if (this.fullV == null) {
            this.inl.unsite();
            return;
        }
        WebChromeClient.CustomViewCallback customViewCallback = this.fullCb;
        giveFull();
        if (customViewCallback != null) {
            customViewCallback.onCustomViewHidden();
        }
        setRequestedOrientation(-1);
        refit();
    }

    void giveFull() {
        this.fullBox.removeAllViews();
        ((FrameLayout) getWindow().getDecorView()).removeView(this.fullBox);
        this.fullBox = null;
        this.fullV = null;
        this.fullCb = null;
    }

    boolean chooseFile(ValueCallback<Uri[]> valueCallback, WebChromeClient.FileChooserParams fileChooserParams) {
        String mimeTypeFromExtension;
        if (this.fileCb != null) {
            this.fileCb.onReceiveValue(null);
        }
        this.fileCb = valueCallback;
        try {
            Intent type = new Intent("android.intent.action.GET_CONTENT").addCategory("android.intent.category.OPENABLE").setType("*/*");
            ArrayList arrayList = new ArrayList();
            if (fileChooserParams.getAcceptTypes() != null) {
                for (String str : fileChooserParams.getAcceptTypes()) {
                    String[] split = str.split(",");
                    for (String str2 : split) {
                        String trim = str2.trim();
                        if (trim.contains("/")) {
                            arrayList.add(trim);
                        } else if (trim.startsWith(".") && (mimeTypeFromExtension = MimeTypeMap.getSingleton().getMimeTypeFromExtension(trim.substring(1).toLowerCase())) != null) {
                            arrayList.add(mimeTypeFromExtension);
                        }
                    }
                }
            }
            if (arrayList.size() == 1) {
                type.setType((String) arrayList.get(0));
            } else if (arrayList.size() > 1) {
                type.putExtra("android.intent.extra.MIME_TYPES", (String[]) arrayList.toArray(new String[0]));
            }
            if (fileChooserParams.getMode() == 1) {
                type.putExtra("android.intent.extra.ALLOW_MULTIPLE", true);
            }
            startActivityForResult(Intent.createChooser(type, "Выберите файл"), 6);
            return true;
        } catch (Exception e) {
            this.fileCb = null;
            valueCallback.onReceiveValue(null);
            return true;
        }
    }

    @Override // android.app.Activity
    protected void onActivityResult(int i, int i2, Intent intent) {
        ArrayList<String> stringArrayListExtra;
        Uri[] uriArr;
        if (i == 6 && this.fileCb != null) {
            if (i2 == -1 && intent != null) {
                if (intent.getClipData() != null) {
                    Uri[] uriArr2 = new Uri[intent.getClipData().getItemCount()];
                    for (int i3 = 0; i3 < uriArr2.length; i3++) {
                        uriArr2[i3] = intent.getClipData().getItemAt(i3).getUri();
                    }
                    uriArr = uriArr2;
                } else if (intent.getData() != null) {
                    uriArr = new Uri[]{intent.getData()};
                }
                this.fileCb.onReceiveValue(uriArr);
                this.fileCb = null;
            }
            uriArr = null;
            this.fileCb.onReceiveValue(uriArr);
            this.fileCb = null;
        }
        if (i == 5 && i2 == -1 && intent != null) {
            if (intent.getBooleanExtra("new", false) || this.cur == null) {
                add(null, true).load(intent.getStringExtra("url"));
            } else {
                this.cur.load(intent.getStringExtra("url"));
            }
        }
        if (i == 7 && i2 == -1 && intent != null && this.inl.on()) {
            this.inl.v.subFile(intent.getData());
        }
        if (i == 8 && i2 == -1 && intent != null && (stringArrayListExtra = intent.getStringArrayListExtra("android.speech.extra.RESULTS")) != null && stringArrayListExtra.size() > 0) {
            go(stringArrayListExtra.get(0));
        }
        if (i == 9) {
            this.locked = false;
            this.away = 0L;
            if (i2 != -1) {
                finish();
            } else {
                this.root.setVisibility(0);
            }
        }
    }

    void ask(String[] strArr, Runnable runnable, Runnable runnable2) {
        int i = this.permN + 1;
        this.permN = i;
        this.perms.put(i, new Runnable[]{runnable, runnable2});
        requestPermissions(strArr, i);
    }

    @Override // android.app.Activity
    public void onRequestPermissionsResult(int i, String[] strArr, int[] iArr) {
        Runnable[] runnableArr = this.perms.get(i);
        this.perms.remove(i);
        if (runnableArr == null) {
            return;
        }
        boolean z = iArr.length > 0;
        for (int i2 : iArr) {
            if (i2 != 0) {
                z = false;
            }
        }
        if (z) {
            runnableArr[0].run();
        } else if (runnableArr[1] != null) {
            runnableArr[1].run();
        }
    }

    void webPerm(final PermissionRequest permissionRequest) {
        boolean z = false;
        boolean z2 = false;
        boolean z3 = false;
        for (String str : permissionRequest.getResources()) {
            if (str.equals("android.webkit.resource.VIDEO_CAPTURE")) {
                z3 = true;
            } else if (str.equals("android.webkit.resource.AUDIO_CAPTURE")) {
                z2 = true;
            } else if (str.equals("android.webkit.resource.PROTECTED_MEDIA_ID")) {
                z = true;
            }
        }
        if (!z || z3 || z2) {
            if ((z3 || z2) && ((!z3 || !P.s("permCam").equals("block")) && (!z2 || !P.s("permMic").equals("block")))) {
                final ArrayList arrayList = new ArrayList();
                final ArrayList arrayList2 = new ArrayList();
                if (z3) {
                    arrayList.add("android.permission.CAMERA");
                    arrayList2.add("android.webkit.resource.VIDEO_CAPTURE");
                }
                if (z2) {
                    arrayList.add("android.permission.RECORD_AUDIO");
                    arrayList2.add("android.webkit.resource.AUDIO_CAPTURE");
                }
                yesNo(permissionRequest.getOrigin().getHost() + " просит доступ к " + ((z3 && z2) ? "камере и микрофону" : z3 ? "камере" : "микрофону"), new Runnable() { // from class: app.parus.MainActivity.135
                    @Override // java.lang.Runnable
                    public void run() {
                        MainActivity.this.ask((String[]) arrayList.toArray(new String[0]), new Runnable() { // from class: app.parus.MainActivity.135.1
                            @Override // java.lang.Runnable
                            public void run() {
                                permissionRequest.grant((String[]) arrayList2.toArray(new String[0]));
                            }
                        }, new Runnable() { // from class: app.parus.MainActivity.135.2
                            @Override // java.lang.Runnable
                            public void run() {
                                permissionRequest.deny();
                            }
                        });
                    }
                }, new Runnable() { // from class: app.parus.MainActivity.136
                    @Override // java.lang.Runnable
                    public void run() {
                        permissionRequest.deny();
                    }
                });
                return;
            }
            permissionRequest.deny();
            return;
        }
        permissionRequest.grant(new String[]{"android.webkit.resource.PROTECTED_MEDIA_ID"});
    }

    void geo(final String str, final GeolocationPermissions.Callback callback) {
        if (P.s("permLoc").equals("block")) {
            callback.invoke(str, false, false);
        } else {
            final Runnable runnable = new Runnable() { // from class: app.parus.MainActivity.137
                @Override // java.lang.Runnable
                public void run() {
                    callback.invoke(str, false, false);
                }
            };
            yesNo(FilterEngine.host(str.contains("://") ? str : "https://" + str) + " хочет узнать, где вы находитесь", new Runnable() { // from class: app.parus.MainActivity.138
                @Override // java.lang.Runnable
                public void run() {
                    MainActivity.this.ask(new String[]{"android.permission.ACCESS_FINE_LOCATION", "android.permission.ACCESS_COARSE_LOCATION"}, new Runnable() { // from class: app.parus.MainActivity.138.1
                        @Override // java.lang.Runnable
                        public void run() {
                            callback.invoke(str, true, false);
                        }
                    }, runnable);
                }
            }, runnable);
        }
    }

    void yesNo(String str, final Runnable runnable, final Runnable runnable2) {
        Ui.dlg(this).setMessage(str).setCancelable(false).setPositiveButton("Разрешить", new DialogInterface.OnClickListener() { // from class: app.parus.MainActivity.140
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i) {
                runnable.run();
            }
        }).setNegativeButton("Запретить", new DialogInterface.OnClickListener() { // from class: app.parus.MainActivity.139
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i) {
                runnable2.run();
            }
        }).show();
    }

    void ssl(final Tab tab, final SslErrorHandler sslErrorHandler, SslError sslError) {
        Ui.dlg(this).setTitle("Небезопасное соединение").setMessage(FilterEngine.host(sslError.getUrl()) + "\n" + (sslError.hasError(1) ? "Сертификат сайта просрочен." : sslError.hasError(2) ? "Сертификат выдан другому сайту." : sslError.hasError(3) ? "Сертификату сайта нельзя доверять." : "Проблема с сертификатом сайта.") + " Злоумышленники могут перехватить пароли и данные карт.").setCancelable(false).setPositiveButton("Назад", new DialogInterface.OnClickListener() { // from class: app.parus.MainActivity.142
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i) {
                sslErrorHandler.cancel();
                if (tab.canBack()) {
                    tab.web.goBack();
                } else {
                    tab.load(MainActivity.HOME);
                }
            }
        }).setNegativeButton("Всё равно открыть", new DialogInterface.OnClickListener() { // from class: app.parus.MainActivity.141
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i) {
                sslErrorHandler.proceed();
            }
        }).show();
    }

    void auth(final HttpAuthHandler httpAuthHandler, String str) {
        LinearLayout col = Ui.col(this);
        col.setPadding(Ui.dp(20.0f), Ui.dp(8.0f), Ui.dp(20.0f), 0);
        final EditText editText = new EditText(this);
        final EditText editText2 = new EditText(this);
        editText.setHint("Имя");
        editText2.setHint("Пароль");
        editText2.setInputType(TsExtractor.TS_STREAM_TYPE_AC3);
        col.addView(editText);
        col.addView(editText2);
        Ui.dlg(this).setTitle("Вход на " + str).setView(col).setCancelable(false).setPositiveButton("Войти", new DialogInterface.OnClickListener() { // from class: app.parus.MainActivity.144
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i) {
                httpAuthHandler.proceed(editText.getText().toString(), editText2.getText().toString());
            }
        }).setNegativeButton("Отмена", new DialogInterface.OnClickListener() { // from class: app.parus.MainActivity.143
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i) {
                httpAuthHandler.cancel();
            }
        }).show();
    }

    boolean wifi() {
        try {
            return !this.cm.isActiveNetworkMetered();
        } catch (Exception e) {
            return true;
        }
    }

    static String uaMobile(Context context) {
        if (base == null) {
            try {
                Matcher matcher = Pattern.compile("Chrome/(\\d+)").matcher(WebSettings.getDefaultUserAgent(context));
                base = "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/" + (matcher.find() ? matcher.group(1) : "140") + ".0.0.0 Mobile Safari/537.36";
            } catch (Throwable th) {
                base = "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/140.0.0.0 Mobile Safari/537.36";
            }
        }
        return base;
    }

    static String uaDesktop(Context context) {
        Matcher matcher = Pattern.compile("Chrome/[\\d.]+").matcher(uaMobile(context));
        return "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) " + (matcher.find() ? matcher.group() : "Chrome/140.0.0.0") + " Safari/537.36";
    }

    static String uaFor(Context context) {
        String s = P.s("ua");
        return s.equals("desktop") ? uaDesktop(context) : s.equals("iphone") ? "Mozilla/5.0 (iPhone; CPU iPhone OS 18_5 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.5 Mobile/15E148 Safari/604.1" : s.equals("firefox") ? "Mozilla/5.0 (Android 14; Mobile; rv:140.0) Gecko/140.0 Firefox/140.0" : (!s.equals("custom") || P.s("uaCustom").trim().isEmpty()) ? uaMobile(context) : P.s("uaCustom").trim();
    }

    @Override // android.app.Activity, android.view.KeyEvent.Callback
    public boolean onKeyDown(int i, KeyEvent keyEvent) {
        if (this.inl.on() && this.inl.v.key(i)) {
            return true;
        }
        if (!P.b("volScroll") || this.cur == null || this.cur.web == null || this.cur.home() || !(i == 25 || i == 24)) {
            return super.onKeyDown(i, keyEvent);
        }
        if (i == 25) {
            this.cur.web.pageDown(false);
            return true;
        }
        this.cur.web.pageUp(false);
        return true;
    }

    @Override // android.app.Activity, android.view.KeyEvent.Callback
    public boolean onKeyUp(int i, KeyEvent keyEvent) {
        return (P.b("volScroll") && this.cur != null && !this.cur.home() && (i == 25 || i == 24)) || super.onKeyUp(i, keyEvent);
    }

    @Override // android.app.Activity
    public void onBackPressed() {
        if (!this.inl.back()) {
            if (this.fullV != null) {
                unfull();
                return;
            }
            if (this.grid != null) {
                closeGrid();
                return;
            }
            if (this.url.hasFocus()) {
                hideSuggest();
                return;
            }
            if (this.find.getVisibility() == 0) {
                endFind();
                return;
            }
            if (this.cur != null) {
                if (this.cur.error != null && !this.cur.home()) {
                    this.cur.error = null;
                    this.cur.stopRetry();
                    if (this.cur.canBack()) {
                        this.cur.web.goBack();
                        sync(this.cur);
                        return;
                    } else {
                        this.cur.load(HOME);
                        return;
                    }
                }
                if (this.cur.canBack()) {
                    this.cur.web.goBack();
                    return;
                }
                if (this.cur.parent != null && this.tabs.contains(this.cur.parent)) {
                    close(this.cur);
                    return;
                }
                if (!this.cur.home()) {
                    this.cur.load(HOME);
                    return;
                } else if (App.incognito) {
                    finishAndRemoveTask();
                    return;
                } else {
                    moveTaskToBack(true);
                    return;
                }
            }
            super.onBackPressed();
        }
    }
}