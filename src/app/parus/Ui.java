package app.parus;

import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.Build;
import android.text.*;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;

/** Цвета и простые элементы интерфейса. */
class Ui {
    static boolean dark; static int bg, pill, text, sub, accent, onAccent, line, card;
    static float den = 3;
    static final String[][] ACC = {{"blue", "Синий", "#0B57D0", "#A8C7FA"}, {"indigo", "Индиго", "#4355B9", "#BAC3FF"}, {"violet", "Фиолетовый", "#7A3EB1", "#DDB7FF"}, {"pink", "Розовый", "#A63A6B", "#FFB0CF"}, {"red", "Красный", "#B3261E", "#F2B8B5"}, {"orange", "Оранжевый", "#9A4600", "#FFB68C"}, {"gold", "Золотой", "#775A00", "#EDC148"}, {"green", "Зелёный", "#146C2E", "#6DD58C"}, {"teal", "Бирюзовый", "#00696E", "#4FD8DF"}, {"gray", "Графит", "#4A5058", "#C3C7CF"}, {"sky", "Небесный", "#00639B", "#93CCFF"}, {"mint", "Мятный", "#006C4F", "#6FDBB3"}, {"coral", "Коралловый", "#A13F28", "#FFB4A2"}, {"cherry", "Вишнёвый", "#9C2149", "#FFB1C3"}, {"lime", "Лайм", "#4C6705", "#B4D26A"}, {"cocoa", "Какао", "#7A5338", "#EBBD9F"}};
    /** Готовые темы: код, название, цвет, фон главной, вид (0 как в телефоне, 1 светлая, 2 тёмная), чёрный фон, цветная панель. */
    static final String[][] THEMES = {{"classic", "Классика", "blue", "none", "0", "", ""}, {"sakura", "Сакура", "pink", "sakura", "1", "", "1"}, {"sea", "Море", "sky", "waves", "0", "", "1"}, {"hills", "Горы", "teal", "hills", "0", "", ""}, {"sunset", "Закат", "coral", "dusk", "2", "", "1"}, {"aurora", "Сияние", "mint", "aurora", "2", "", ""}, {"space", "Космос", "indigo", "stars", "2", "1", ""}, {"forest", "Лес", "green", "forest", "0", "", "1"}, {"lavender", "Лаванда", "violet", "lilac", "1", "", "1"}, {"honey", "Мёд", "gold", "bubbles", "1", "", "1"}, {"amoled", "Чёрная", "gray", "none", "2", "1", ""}, {"cherry", "Вишня", "cherry", "silk", "2", "", "1"}};
    static int toolbar() { return !App.incognito && P.b("tintBar") ? mix(bg, accent, dark ? .16f : .17f) : bg; }
    /** Фоны главной: код, название, три цвета. */
    static final String[][] WALLS = {{"none", "Без фона"}, {"dawn", "Рассвет", "#FF9A8B", "#FF6A88", "#7F7FD5"}, {"ocean", "Океан", "#2193B0", "#1B5FAA", "#12305E"}, {"aurora", "Сияние", "#0F2B46", "#116A6B", "#5C3C92"}, {"forest", "Лес", "#134E3A", "#2F7A4F", "#0B2B26"}, {"lilac", "Сирень", "#8E7CF0", "#B48DE3", "#5B6FD8"}, {"night", "Ночь", "#0B1026", "#1B2350", "#0A0E1E"}, {"sand", "Дюны", "#C98B5B", "#A65E4E", "#5B3A4A"}, {"sakura", "Сакура", "#FFD9E6", "#F7A8C4", "#C76B98", "bubbles"}, {"waves", "Волны", "#8FD3F4", "#3E8EDE", "#1C4E9C", "waves"}, {"hills", "Горы", "#F6C9A8", "#7C8DB5", "#274060", "hills"}, {"dusk", "Сумерки", "#FF8C61", "#B5487A", "#2E1F5E", "hills"}, {"stars", "Звёзды", "#101735", "#1C1B4B", "#05060F", "stars"}, {"bubbles", "Мёд", "#FFD36E", "#F5A742", "#C56A1E", "bubbles"}, {"silk", "Шёлк", "#B23A5F", "#7A1F47", "#3A0D2A", "waves"}, {"mint", "Мята", "#A8E6CF", "#56B99A", "#1E6F63", "waves"}, {"photo", "Своё фото"}};
    static int mix(int a, int b, float k) { return Color.rgb(Math.round(Color.red(a) * (1 - k) + Color.red(b) * k), Math.round(Color.green(a) * (1 - k) + Color.green(b) * k), Math.round(Color.blue(a) * (1 - k) + Color.blue(b) * k)); }
    /** Светлый оттенок цвета темы: виден на видео и тёмном фоне. */
    static int vivid() { String[] a = ACC[0]; for (String[] x : ACC) if (x[0].equals(P.s("accent"))) a = x; return mix(Color.parseColor(a[3]), Color.parseColor(a[2]), .25f); }
    static boolean wall() { return !App.incognito && !P.s("wall").equals("none") && (!P.s("wall").equals("photo") || new java.io.File(App.me.getFilesDir(), "wall.jpg").exists()); }
    static void cutout(Activity a, boolean on) { if (Build.VERSION.SDK_INT >= 28) try { WindowManager.LayoutParams w = a.getWindow().getAttributes(); w.getClass().getField("layoutInDisplayCutoutMode").setInt(w, on ? 1 : 0); a.getWindow().setAttributes(w); } catch (Exception ignored) { } }
    /** Мягкий фон из перетекающих цветов. */
    static class Wall extends Drawable {
        private final String k; private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG); private Bitmap photo; private final float r; Wall(String k, float r) { this.k = k; this.r = r; if (k.equals("photo")) try { photo = BitmapFactory.decodeFile(new java.io.File(App.me.getFilesDir(), "wall.jpg").getPath()); } catch (Throwable ignored) { } }
        @Override public void draw(Canvas c) {
            RectF b = new RectF(getBounds()); float w = b.width(), h = b.height(); c.save(); if (r > 0) { Path q = new Path(); q.addRoundRect(b, r, r, Path.Direction.CW); c.clipPath(q); }
            if (photo != null) { float s = Math.max(w / photo.getWidth(), h / photo.getHeight()); Matrix m = new Matrix(); m.setScale(s, s); m.postTranslate(b.left + (w - photo.getWidth() * s) / 2, b.top + (h - photo.getHeight() * s) / 2); c.drawBitmap(photo, m, p); c.drawColor(0x40000000); }
            else { String[] x = null; for (String[] y : WALLS) if (y[0].equals(k)) x = y; if (x == null || x.length < 5) { c.drawColor(pill); c.restore(); return; } int a0 = Color.parseColor(x[2]), a1 = Color.parseColor(x[3]), a2 = Color.parseColor(x[4]); p.setShader(new LinearGradient(b.left, b.top, b.left + w * .6f, b.bottom, new int[]{a0, a1, a2}, null, Shader.TileMode.CLAMP)); c.drawRect(b, p); blob(c, b.left + w * .9f, b.top + h * .12f, w * .75f, mix(a0, Color.WHITE, .35f)); blob(c, b.left, b.top + h * .6f, w * .8f, a1); blob(c, b.left + w * .8f, b.bottom, w * .7f, mix(a2, a0, .5f)); p.setShader(null); if (x.length > 5) shapes(c, b, x[5], a0, a1, a2); }
            c.restore();
        }
        /** Рисунок поверх цвета: волны, горы, круги или звёзды. */
        private void shapes(Canvas c, RectF b, String k, int a0, int a1, int a2) {
            float w = b.width(), h = b.height(); java.util.Random r = new java.util.Random(7); p.setStyle(Paint.Style.FILL);
            if (k.equals("waves")) for (int i = 0; i < 4; i++) { p.setColor(mix(a1, a2, .25f + i * .22f) & 0xFFFFFF | 0x8C000000); c.drawPath(line(b, .55f + i * .12f, .022f, 1.1f + i * .13f, i * 1.9f, .008f, 2.3f), p); }
            else if (k.equals("hills")) { p.setColor(0x66FFFFFF); c.drawCircle(b.left + w * .7f, b.top + h * .42f, w * .11f, p); for (int i = 0; i < 4; i++) { p.setColor(mix(a1, a2, .25f + i * .25f)); c.drawPath(line(b, .62f + i * .095f, .04f - i * .005f, .85f + i * .3f, 1.2f + i * 2.1f, .014f, 2.6f + i * .4f), p); } }
            else if (k.equals("bubbles")) for (int i = 0; i < 11; i++) { p.setColor((i % 3 == 0 ? 0xFFFFFF : mix(a0, Color.WHITE, .5f) & 0xFFFFFF) | (0x18 + r.nextInt(0x20)) << 24); c.drawCircle(b.left + w * r.nextFloat(), b.top + h * r.nextFloat(), w * (.06f + r.nextFloat() * .2f), p); }
            else if (k.equals("stars")) for (int i = 0; i < 90; i++) { p.setColor(0xFFFFFF | (0x50 + r.nextInt(0xA0)) << 24); c.drawCircle(b.left + w * r.nextFloat(), b.top + h * r.nextFloat() * .85f, w * (.0015f + r.nextFloat() * .004f), p); }
        }
        /** Плавная линия из двух синусоид, снизу закрашена. */
        private static Path line(RectF b, float y, float a1, float f1, float ph, float a2, float f2) { Path q = new Path(); q.moveTo(b.left, b.bottom); for (int i = 0; i <= 48; i++) { double t = i / 48.0 * Math.PI * 2; q.lineTo(b.left + b.width() * i / 48, b.top + b.height() * (float) (y - a1 * Math.sin(t * f1 + ph) - a2 * Math.sin(t * f2 + ph * 1.7))); } q.lineTo(b.right, b.bottom); q.close(); return q; }
        private void blob(Canvas c, float x, float y, float R, int col) { p.setShader(new RadialGradient(x, y, R, (col & 0xFFFFFF) | 0x99000000, col & 0xFFFFFF, Shader.TileMode.CLAMP)); c.drawCircle(x, y, R, p); }
        @Override public void setAlpha(int a) { } @Override public void setColorFilter(ColorFilter f) { } @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    static void init(Context c) {
        den = c.getResources().getDisplayMetrics().density;
        int t = P.i("theme"); boolean sys = (App.me.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        dark = App.incognito || t == 2 || (t == 0 && sys);
        String[] a = ACC[0]; for (String[] x : ACC) if (x[0].equals(P.s("accent"))) a = x;
        accent = Color.parseColor(a[dark ? 3 : 2]); onAccent = dark ? 0xFF10131A : Color.WHITE;
        int tint = accent; boolean black = dark && P.b("amoled") && !App.incognito; bg = dark ? black ? 0xFF000000 : mix(0xFF17181B, tint, .035f) : mix(Color.WHITE, tint, .012f); pill = dark ? mix(black ? 0xFF1A1B1E : 0xFF2A2B2F, tint, .07f) : mix(0xFFF1F3F6, tint, .07f); card = dark ? mix(black ? 0xFF121315 : 0xFF212226, tint, .05f) : mix(0xFFF2F4F8, tint, .05f); text = dark ? 0xFFE9EAED : 0xFF1C1D20; sub = dark ? 0xFFA9AEB5 : 0xFF5A5F66; line = dark ? 0xFF36383C : mix(0xFFE4E6EA, tint, .06f);
        if (App.incognito) { bg = 0xFF28292D; pill = 0xFF3C3D42; card = 0xFF34353A; }
    }
    static void apply(Activity a) {
        init(a); a.setTheme(dark ? android.R.style.Theme_Material_NoActionBar : android.R.style.Theme_Material_Light_NoActionBar);
    }
    static void bars(Activity a) { bars(a, bg); }
    static void bars(Activity a, int top) {
        Window w = a.getWindow(); w.setBackgroundDrawable(new ColorDrawable(bg)); w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS); w.setStatusBarColor(top); w.setNavigationBarColor(bg);
        View d = w.getDecorView(); int f = d.getSystemUiVisibility(); int L = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | 0x10; d.setSystemUiVisibility(dark ? f & ~L : f | L);
    }
    static int dp(float v) { return Math.round(v * den); }
    static Drawable round(int color, float r) { GradientDrawable g = new GradientDrawable(); g.setColor(color); g.setCornerRadius(dp(r)); return g; }
    static Drawable ripple(Drawable d, float r) { return new RippleDrawable(ColorStateList.valueOf(dark ? 0x33FFFFFF : 0x22000000), d, round(Color.WHITE, r)); }
    static Drawable circle() { return new RippleDrawable(ColorStateList.valueOf(dark ? 0x33FFFFFF : 0x22000000), null, null); }
    static Drawable icon(Context c, int res, int color) { Drawable d = c.getDrawable(res).mutate(); d.setColorFilter(color, PorterDuff.Mode.SRC_IN); return d; }

    static TextView tv(Context c, CharSequence s, float sp, int color) { TextView t = new TextView(c); t.setText(s); t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp); t.setTextColor(color); return t; }
    static TextView one(TextView t) { t.setSingleLine(true); t.setEllipsize(TextUtils.TruncateAt.END); return t; }
    static TextView bold(TextView t) { t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL)); return t; }
    static ImageView btn(Context c, int res, String label, final Runnable r) {
        ImageView v = new ImageView(c); v.setImageDrawable(icon(c, res, text)); v.setScaleType(ImageView.ScaleType.CENTER); v.setBackground(circle()); v.setContentDescription(label); v.setFocusable(true);
        if (r != null) v.setOnClickListener(on(r)); return v;
    }
    static Button button(Context c, String s, boolean fill, Runnable r) {
        Button b = new Button(c); b.setText(s); b.setAllCaps(false); b.setTextSize(14); b.setStateListAnimator(null); b.setTextColor(fill ? onAccent : accent); b.setTypeface(Typeface.create("sans-serif-medium", 0)); b.setBackground(ripple(round(fill ? accent : pill, 24), 24)); b.setMinHeight(0); b.setMinimumHeight(0); b.setMinWidth(0); b.setMinimumWidth(0); b.setPadding(dp(16), dp(10), dp(16), dp(10)); if (r != null) b.setOnClickListener(on(r)); return b;
    }
    static View.OnClickListener on(final Runnable r) { return new View.OnClickListener() { public void onClick(View v) { r.run(); } }; }
    static LinearLayout col(Context c) { LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.VERTICAL); return l; }
    static LinearLayout row(Context c) { LinearLayout l = new LinearLayout(c); l.setGravity(Gravity.CENTER_VERTICAL); return l; }
    static LinearLayout.LayoutParams lp(int w, int h, float wt) { return new LinearLayout.LayoutParams(w, h, wt); }
    static LinearLayout.LayoutParams lpm(int w, int h, float wt, int l, int t, int r, int b) { LinearLayout.LayoutParams p = lp(w, h, wt); p.setMargins(dp(l), dp(t), dp(r), dp(b)); return p; }
    static final int MP = -1, WC = -2;

    static void toast(Context c, String s) { Toast.makeText(c.getApplicationContext(), s, s.length() > 40 ? Toast.LENGTH_LONG : Toast.LENGTH_SHORT).show(); }
    /** Окно со скруглёнными углами и кнопками цвета темы, одинаковое на всех оболочках. */
    static AlertDialog.Builder dlg(Context c) {
        return new AlertDialog.Builder(c, dark ? android.R.style.Theme_Material_Dialog_Alert : android.R.style.Theme_Material_Light_Dialog_Alert) {
            @Override public AlertDialog create() { final AlertDialog d = super.create(); d.getWindow().setBackgroundDrawable(new InsetDrawable(round(dark ? card : bg, 28), dp(22))); d.setOnShowListener(new DialogInterface.OnShowListener() { public void onShow(DialogInterface x) { for (int k : new int[]{-1, -2, -3}) { Button b = d.getButton(k); if (b != null) { b.setAllCaps(false); b.setTextColor(accent); b.setTextSize(15); b.setTypeface(Typeface.create("sans-serif-medium", 0)); b.setBackground(ripple(null, 20)); } } } }); return d; }
        };
    }
    static void confirm(Context c, String title, String msg, String yes, final Runnable r) { dlg(c).setTitle(title).setMessage(msg).setPositiveButton(yes, new DialogInterface.OnClickListener() { public void onClick(DialogInterface d, int w) { r.run(); } }).setNegativeButton("Отмена", null).show(); }
    interface Pick { void pick(int i); }
    static void choose(Context c, String title, String[] items, Pick p) { choose(c, title, items, -2, p); }
    /** Список снизу. on: выбранная строка; -2, если выбор не отмечается. */
    static void choose(Context c, String title, String[] items, int on, final Pick p) {
        final Dialog[] d = new Dialog[1]; LinearLayout l = col(c); if (title != null && !title.isEmpty()) { TextView t = bold(tv(c, title, 18, text)); t.setMaxLines(3); t.setEllipsize(TextUtils.TruncateAt.END); t.setPadding(dp(24), dp(4), dp(24), dp(12)); l.addView(t); }
        for (int i = 0; i < items.length; i++) { final int k = i; LinearLayout r = row(c); r.setTag("row"); r.setPadding(dp(18), dp(12), dp(16), dp(12)); r.setMinimumHeight(dp(52)); TextView t = tv(c, items[i], 15.5f, i == on ? accent : text); if (i == on) bold(t); r.addView(t, lp(0, WC, 1)); if (i == on) { ImageView v = new ImageView(c); v.setImageDrawable(icon(c, R.drawable.i_check, accent)); r.addView(v, lpm(dp(22), dp(22), 0, 10, 0, 0, 0)); } r.setOnClickListener(on(new Runnable() { public void run() { d[0].dismiss(); p.pick(k); } })); l.addView(r); }
        group(l); l.addView(new View(c), lp(MP, dp(16), 0)); d[0] = sheet((Activity) c, l);
    }
    /** Соседние строки собираются в одну карточку: крупные углы снаружи, мелкие внутри. */
    static void group(ViewGroup l) {
        int n = l.getChildCount(); for (int i = 0; i < n; i++) { View v = l.getChildAt(i); if (!"row".equals(v.getTag())) continue; boolean a = i == 0 || !"row".equals(l.getChildAt(i - 1).getTag()), b = i == n - 1 || !"row".equals(l.getChildAt(i + 1).getTag()); float R = dp(22), r = dp(5), t = a ? R : r, m = b ? R : r; GradientDrawable g = new GradientDrawable(); g.setColor(card); g.setCornerRadii(new float[]{t, t, t, t, m, m, m, m}); v.setBackground(new RippleDrawable(ColorStateList.valueOf(dark ? 0x26FFFFFF : 0x14000000), g, null)); LinearLayout.LayoutParams p = (LinearLayout.LayoutParams) v.getLayoutParams(); p.width = MP; p.setMargins(dp(14), a ? 0 : dp(2), dp(14), 0); v.setLayoutParams(p); }
    }
    /** Переключатель в стиле Material 3, в цвет темы. */
    static class Sw extends View {
        private boolean on; private float k; private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); Sw(Context c, boolean v) { super(c); on = v; k = v ? 1 : 0; }
        boolean is() { return on; }
        void set(boolean v) { if (on == v) return; on = v; android.animation.ValueAnimator a = android.animation.ValueAnimator.ofFloat(k, v ? 1 : 0); a.setDuration(170); a.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() { public void onAnimationUpdate(android.animation.ValueAnimator x) { k = (Float) x.getAnimatedValue(); invalidate(); } }); a.start(); }
        @Override protected void onMeasure(int w, int h) { setMeasuredDimension(dp(52), dp(32)); }
        @Override protected void onDraw(Canvas c) { float h = getHeight(), w = getWidth(), o = dp(1); p.setStyle(Paint.Style.FILL); p.setColor(mix(dark ? 0xFF3A3C41 : 0xFFDFE2E8, accent, k)); c.drawRoundRect(o, o, w - o, h - o, h / 2, h / 2, p); p.setColor(mix(dark ? 0xFF9A9EA6 : 0xFF7B8087, onAccent, k)); c.drawCircle(h / 2 + (w - h) * k, h / 2, dp(8) + dp(4) * k, p); }
    }
    /** Поле ввода: мягкая подложка, курсор и выделение цвета темы. */
    static void soft(EditText e) { e.setHighlightColor(accent & 0xFFFFFF | 0x55000000); GradientDrawable g = new GradientDrawable(); g.setColor(accent); g.setSize(dp(2), dp(20)); if (Build.VERSION.SDK_INT >= 29) Ref.callOn(TextView.class, e, "setTextCursorDrawable", new Class[]{Drawable.class}, g); }
    /** Мягкое появление. */
    static void pop(View v, float px, float py) { v.setPivotX(px); v.setPivotY(py); v.setScaleX(.92f); v.setScaleY(.92f); v.setAlpha(0); v.animate().scaleX(1).scaleY(1).alpha(1).setDuration(170).setInterpolator(new android.view.animation.DecelerateInterpolator(2)).start(); }
    interface Str { void str(String s); }
    static void input(Context c, String title, String val, String hint, boolean multi, final Str r) {
        final EditText e = new EditText(c); e.setText(val); e.setHint(hint); e.setTextColor(text); e.setHintTextColor(sub);
        if (multi) { e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS); e.setMinLines(6); e.setMaxLines(14); e.setGravity(Gravity.TOP); e.setTypeface(Typeface.MONOSPACE); e.setTextSize(13); } else { e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS); e.setSelectAllOnFocus(true); }
        soft(e); e.setBackground(round(pill, 16)); e.setPadding(dp(16), dp(13), dp(16), dp(13)); FrameLayout f = new FrameLayout(c); f.setPadding(dp(20), dp(14), dp(20), dp(4)); f.addView(e);
        AlertDialog d = dlg(c).setTitle(title).setView(f).setPositiveButton("Готово", new DialogInterface.OnClickListener() { public void onClick(DialogInterface x, int w) { r.str(e.getText().toString()); } }).setNegativeButton("Отмена", null).create();
        d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE); d.show(); e.requestFocus();
    }
    /** Нижняя панель. */
    static Dialog sheet(Activity a, View content) {
        Dialog d = new Dialog(a, dark ? android.R.style.Theme_Material_Dialog : android.R.style.Theme_Material_Light_Dialog); d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout l = col(a); GradientDrawable g = new GradientDrawable(); g.setColor(bg); float r = dp(28); g.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0}); l.setBackground(g);
        View h = new View(a); h.setBackground(round(line, 2)); LinearLayout.LayoutParams hp = lpm(dp(34), dp(4), 0, 0, 12, 0, 14); hp.gravity = Gravity.CENTER_HORIZONTAL; l.addView(h, hp);
        ScrollView s = new ScrollView(a); s.addView(content); l.addView(s, lp(MP, WC, 1));
        d.setContentView(l); Window w = d.getWindow(); w.setBackgroundDrawable(new ColorDrawable(0)); w.setGravity(Gravity.BOTTOM); int sw = a.getResources().getDisplayMetrics().widthPixels; w.setLayout(sw > dp(600) ? dp(560) : MP, WC); w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS); w.setNavigationBarColor(bg); if (!dark) w.getDecorView().setSystemUiVisibility(0x10); w.getDecorView().setPadding(0, 0, 0, 0); w.setDimAmount(.45f); w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND); w.setWindowAnimations(android.R.style.Animation_InputMethod);
        d.setCanceledOnTouchOutside(true); d.show(); return d;
    }
    static View item(Context c, int icon, String title, String subt, Runnable r) {
        LinearLayout l = row(c); l.setPadding(dp(20), dp(12), dp(16), dp(12)); l.setBackground(circle2()); l.setMinimumHeight(dp(48));
        if (icon != 0) { ImageView i = new ImageView(c); i.setImageDrawable(icon(c, icon, sub)); l.addView(i, lpm(dp(24), dp(24), 0, 0, 0, 18, 0)); }
        LinearLayout t = col(c); t.addView(tv(c, title, 15.5f, text)); if (subt != null && !subt.isEmpty()) { TextView s = tv(c, subt, 13, sub); s.setMaxLines(4); t.addView(s); } l.addView(t, lp(0, WC, 1));
        if (r != null) l.setOnClickListener(on(r)); return l;
    }
    /** Строка с цветным кружком вокруг значка, для карточек. */
    static View card(Context c, int icon, String title, String subt, Runnable r) { LinearLayout l = (LinearLayout) item(c, icon, title, subt, r); l.setTag("row"); l.setPadding(dp(14), dp(11), dp(14), dp(11)); if (icon != 0) { ImageView i = (ImageView) l.getChildAt(0); i.setImageDrawable(icon(c, icon, accent)); i.setScaleType(ImageView.ScaleType.CENTER); i.setBackground(round(mix(card, accent, dark ? .18f : .12f), 20)); i.setLayoutParams(lpm(dp(40), dp(40), 0, 0, 0, 14, 0)); } return l; }
    static Drawable circle2() { return new RippleDrawable(ColorStateList.valueOf(dark ? 0x26FFFFFF : 0x14000000), null, new InsetDrawable(round(Color.WHITE, 18), dp(8), dp(1), dp(8), dp(1))); }
    static String size(long b) { if (b < 0) return "?"; if (b < 1024) return b + " Б"; if (b < 1 << 20) return b / 1024 + " КБ"; if (b < 1 << 30) return String.format(Locale(), "%.1f МБ", b / 1048576.0); return String.format(Locale(), "%.2f ГБ", b / 1073741824.0); }
    static java.util.Locale Locale() { return new java.util.Locale("ru"); }
    static String time(long ms) { long s = Math.max(0, ms) / 1000; return s >= 3600 ? String.format("%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60) : String.format("%d:%02d", s / 60, s % 60); }
    static void copy(Context c, String s) { ((android.content.ClipboardManager) c.getSystemService("clipboard")).setPrimaryClip(ClipData.newPlainText("", s)); toast(c, "Скопировано"); }
    static void share(Context c, String s) { c.startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, s), "Поделиться")); }
    static LinearLayout header(final Activity a, String title) {
        LinearLayout h = row(a); h.setPadding(dp(4), 0, dp(4), 0); h.addView(btn(a, R.drawable.i_arrow_back, "Назад", new Runnable() { public void run() { a.onBackPressed(); } }), lp(dp(48), dp(56), 0));
        TextView t = one(bold(tv(a, title, 20, text))); h.addView(t, lpm(0, WC, 1, 8, 0, 8, 0)); return h;
    }
}
