package app.parus;

import android.app.Activity;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.format.DateUtils;
import android.view.View;
import android.webkit.CookieManager;
import android.webkit.GeolocationPermissions;
import android.webkit.WebStorage;
import android.webkit.WebView;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import app.parus.AdBlock;
import app.parus.Loader;
import app.parus.MainActivity;
import app.parus.Ui;
import com.google.android.exoplayer2.C;
import com.google.android.exoplayer2.text.ttml.TtmlNode;
import com.google.android.exoplayer2.util.MimeTypes;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONObject;

/* loaded from: /tmp/w/classes.dex */
public class SettingsActivity extends Activity {
    private static final Object[][] PAGES = {new Object[]{"ads", Integer.valueOf(R.drawable.i_shield), "Блокировка рекламы", "Фильтры, всплывающие окна, свои правила"}, new Object[]{MimeTypes.BASE_TYPE_VIDEO, Integer.valueOf(R.drawable.i_movie), "Видео и плеер", "Открытие видео, жесты, скорость, плавающее окно"}, new Object[]{"down", Integer.valueOf(R.drawable.i_download), "Загрузки", "Потоки, папка, скорость, Wi-Fi"}, new Object[]{"priv", Integer.valueOf(R.drawable.i_security), "Конфиденциальность и безопасность", "Cookie, HTTPS, разрешения, блокировка входа"}, new Object[]{"look", Integer.valueOf(R.drawable.i_palette), "Внешний вид", "Тема, цвет, адресная строка, размер текста"}, new Object[]{"main", Integer.valueOf(R.drawable.i_search), "Поиск и запуск", "Поисковик, подсказки, стартовая страница"}, new Object[]{"tabs", Integer.valueOf(R.drawable.i_tab), "Вкладки и поведение", "Память, новые вкладки, другие приложения"}, new Object[]{"save", Integer.valueOf(R.drawable.i_data_saver_on), "Экономия трафика", "Картинки, шрифты, кэш"}, new Object[]{"dev", Integer.valueOf(R.drawable.i_code), "Для опытных", "Версия браузера, свои CSS и JavaScript"}, new Object[]{"data", Integer.valueOf(R.drawable.i_storage), "Данные и копии", "Очистка, резервная копия, сброс"}, new Object[]{"about", Integer.valueOf(R.drawable.i_info), "О программе", "Версия и лицензии"}};
    static final String[] PERM = {"ask", "Спрашивать", "block", "Запретить всем"};
    private FrameLayout holder;
    private LinearLayout l;
    private String page;
    private boolean searching;
    private ScrollView sv;
    private String q = TtmlNode.ANONYMOUS_REGION_ID;
    private String path = TtmlNode.ANONYMOUS_REGION_ID;
    private final Runnable redns = new Runnable() { // from class: app.parus.SettingsActivity.11
        @Override // java.lang.Runnable
        public void run() {
            Route.clear();
        }
    };
    private final Runnable refilter = new Runnable() { // from class: app.parus.SettingsActivity.12
        @Override // java.lang.Runnable
        public void run() {
            AdBlock.reload(SettingsActivity.this, null);
        }
    };
    private final Runnable recolor = new Runnable() { // from class: app.parus.SettingsActivity.13
        @Override // java.lang.Runnable
        public void run() {
            Ui.apply(SettingsActivity.this);
            SettingsActivity.this.draw();
        }
    };

    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        Ui.apply(this);
        super.onCreate(bundle);
        this.page = getIntent().getStringExtra(TtmlNode.TAG_P);
        draw();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void draw() {
        int scrollY = this.sv == null ? 0 : this.sv.getScrollY();
        Ui.bars(this);
        LinearLayout col = Ui.col(this);
        col.setFitsSystemWindows(true);
        col.setBackgroundColor(Ui.bg);
        String str = "Настройки";
        for (Object[] objArr : PAGES) {
            if (objArr[0].equals(this.page)) {
                str = (String) objArr[2];
            }
        }
        col.addView(Ui.header(this, str));
        this.holder = new FrameLayout(this);
        col.addView(this.holder, Ui.lp(-1, 0, 1.0f));
        if (this.page == null) {
            EditText editText = new EditText(this);
            editText.setHint("Поиск настроек");
            Ui.soft(editText);
            editText.setSingleLine(true);
            editText.setText(this.q);
            editText.setTextSize(15.0f);
            editText.setTextColor(Ui.text);
            editText.setHintTextColor(Ui.sub);
            editText.setBackground(Ui.round(Ui.pill, 22.0f));
            editText.setPadding(Ui.dp(18.0f), 0, Ui.dp(18.0f), 0);
            col.addView(editText, 1, Ui.lpm(-1, Ui.dp(44.0f), 0.0f, 14, 2, 14, 8));
            editText.addTextChangedListener(new MainActivity.W() { // from class: app.parus.SettingsActivity.1
                @Override // app.parus.MainActivity.W
                void ch(String str2) {
                    SettingsActivity.this.q = str2.trim();
                    SettingsActivity.this.body(0);
                }
            });
        }
        setContentView(col);
        col.setFocusableInTouchMode(true);
        col.requestFocus();
        body(scrollY);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void body(final int i) {
        this.l = Ui.col(this);
        this.l.setPadding(0, 0, 0, Ui.dp(40.0f));
        this.sv = new ScrollView(this);
        this.sv.addView(this.l);
        this.searching = false;
        if (this.page != null) {
            fill(this.page);
        } else if (this.q.isEmpty()) {
            for (final Object[] objArr : PAGES) {
                this.l.addView(Ui.card(this, ((Integer) objArr[1]).intValue(), (String) objArr[2], (String) objArr[3], new Runnable() { // from class: app.parus.SettingsActivity.2
                    @Override // java.lang.Runnable
                    public void run() {
                        SettingsActivity.this.startActivity(new Intent(SettingsActivity.this, (Class<?>) SettingsActivity.class).putExtra(TtmlNode.TAG_P, (String) objArr[0]));
                    }
                }));
            }
        } else {
            this.searching = true;
            for (Object[] objArr2 : PAGES) {
                this.path = (String) objArr2[2];
                fill((String) objArr2[0]);
            }
            if (this.l.getChildCount() == 0) {
                note0("Ничего не найдено");
            }
        }
        Ui.group(this.l);
        this.holder.removeAllViews();
        this.holder.addView(this.sv);
        this.sv.post(new Runnable() { // from class: app.parus.SettingsActivity.3
            @Override // java.lang.Runnable
            public void run() {
                SettingsActivity.this.sv.scrollTo(0, i);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void re() {
        body(this.sv.getScrollY());
    }

    @Override // android.app.Activity
    protected void onResume() {
        super.onResume();
        if (this.page == null && this.l != null && this.q.isEmpty()) {
            int i = Ui.bg;
            int i2 = Ui.accent;
            Ui.init(this);
            if (i == Ui.bg && i2 == Ui.accent) {
                return;
            }
            recreate();
        }
    }

    private boolean hide(String str, String str2) {
        return this.searching && !new StringBuilder().append(str).append(" ").append(str2).toString().toLowerCase().contains(this.q.toLowerCase());
    }

    private void h(String str) {
        if (this.searching) {
            return;
        }
        TextView bold = Ui.bold(Ui.tv(this, str, 14.0f, Ui.accent));
        bold.setPadding(Ui.dp(28.0f), Ui.dp(20.0f), Ui.dp(20.0f), Ui.dp(8.0f));
        this.l.addView(bold);
    }

    private void level() {
        if (!this.searching) {
            h("Режим защиты");
        }
        String level = P.level();
        for (final String[] strArr : new String[][]{new String[]{"max", "Абсолютная", "Всё сразу: реклама, слежка, счётчики, чужие cookie, любые переходы без нажатия. Часть сайтов может не открыться"}, new String[]{"mid", "Средняя", "Реклама, всплывающие окна и опасные сайты. Подходит для большинства сайтов"}, new String[]{"off", "Выключена", "Ничего не блокировать, сайты открываются как в Chrome"}}) {
            if (!hide("Защита: " + strArr[1], strArr[2])) {
                LinearLayout rowv = rowv(this.searching ? "Защита: " + strArr[1] : strArr[1], strArr[2], true);
                if (strArr[0].equals(level)) {
                    ImageView imageView = new ImageView(this);
                    imageView.setImageDrawable(Ui.icon(this, R.drawable.i_check, Ui.accent));
                    rowv.addView(imageView, Ui.lp(Ui.dp(24.0f), Ui.dp(24.0f), 0.0f));
                }
                rowv.setOnClickListener(Ui.on(new Runnable() { // from class: app.parus.SettingsActivity.4
                    @Override // java.lang.Runnable
                    public void run() {
                        P.setLevel(strArr[0]);
                        SettingsActivity.this.refilter.run();
                        SettingsActivity.this.re();
                    }
                }));
            }
        }
        if (!this.searching) {
            note("Для одного сайта защиту можно сменить отдельно: нажмите на щит в адресной строке.");
            h("Что делает защита");
        }
    }

    private void maker() {
        if (this.searching) {
            return;
        }
        ImageView imageView = new ImageView(this);
        imageView.setImageResource(R.drawable.lopro);
        LinearLayout.LayoutParams lpm = Ui.lpm(Ui.dp(128.0f), Ui.dp(128.0f), 0.0f, 0, 18, 0, 0);
        lpm.gravity = 1;
        this.l.addView(imageView, lpm);
        TextView bold = Ui.bold(Ui.tv(this, "Lo Pro Program", 18.0f, Ui.text));
        bold.setGravity(17);
        this.l.addView(bold, Ui.lpm(-1, -2, 0.0f, 0, 12, 0, 18));
    }

    private void note(String str) {
        if (this.searching) {
            return;
        }
        note0(str);
    }

    private void note0(String str) {
        TextView tv = Ui.tv(this, str, 13.0f, Ui.sub);
        tv.setPadding(Ui.dp(28.0f), Ui.dp(8.0f), Ui.dp(28.0f), Ui.dp(8.0f));
        this.l.addView(tv);
    }

    private LinearLayout rowv(String str, String str2, boolean z) {
        LinearLayout row = Ui.row(this);
        row.setPadding(Ui.dp(20.0f), Ui.dp(11.0f), Ui.dp(18.0f), Ui.dp(11.0f));
        row.setMinimumHeight(Ui.dp(56.0f));
        row.setTag("row");
        LinearLayout col = Ui.col(this);
        col.addView(Ui.tv(this, str, 15.5f, Ui.text));
        if (str2 != null && !str2.isEmpty()) {
            col.addView(Ui.tv(this, str2, 13.0f, Ui.sub));
        }
        if (this.searching) {
            col.addView(Ui.tv(this, this.path, 12.0f, Ui.accent));
        }
        row.addView(col, Ui.lpm(0, -2, 1.0f, 0, 0, 12, 0));
        if (!z) {
            row.setAlpha(0.45f);
        }
        this.l.addView(row);
        return row;
    }

    private void sw(String str, String str2, String str3) {
        sw(str, str2, str3, null);
    }

    private void sw(final String str, String str2, String str3, final Runnable runnable) {
        if (hide(str2, str3)) {
            return;
        }
        LinearLayout rowv = rowv(str2, str3, true);
        final Ui.Sw sw = new Ui.Sw(this, P.b(str));
        rowv.addView(sw);
        rowv.setOnClickListener(Ui.on(new Runnable() { // from class: app.parus.SettingsActivity.5
            @Override // java.lang.Runnable
            public void run() {
                boolean z = !P.b(str);
                P.set(str, Boolean.valueOf(z));
                sw.set(z);
                if (runnable != null) {
                    runnable.run();
                }
            }
        }));
    }

    private void ls(String str, String str2, String... strArr) {
        ls(str, str2, null, strArr);
    }

    private void ls(final String str, final String str2, final Runnable runnable, final String... strArr) {
        String s = P.s(str);
        final String[] strArr2 = new String[strArr.length / 2];
        final int i = -1;
        String str3 = s;
        for (int i2 = 0; i2 < strArr2.length; i2++) {
            strArr2[i2] = strArr[(i2 * 2) + 1];
            if (strArr[i2 * 2].equals(s)) {
                str3 = strArr2[i2];
                i = i2;
            }
        }
        if (hide(str2, str3)) {
            return;
        }
        rowv(str2, str3, true).setOnClickListener(Ui.on(new Runnable() { // from class: app.parus.SettingsActivity.6
            @Override // java.lang.Runnable
            public void run() {
                Ui.choose(SettingsActivity.this, str2, strArr2, i, new Ui.Pick() { // from class: app.parus.SettingsActivity.6.1
                    @Override // app.parus.Ui.Pick
                    public void pick(int i3) {
                        P.set(str, strArr[i3 * 2]);
                        if (runnable != null) {
                            runnable.run();
                        }
                        SettingsActivity.this.re();
                    }
                });
            }
        }));
    }

    private void tx(final String str, final String str2, String str3, final String str4, final boolean z, final Runnable runnable) {
        String s = P.s(str);
        if (!s.isEmpty()) {
            str3 = z ? s.split("\n").length + " стр." : s;
        }
        if (hide(str2, str3)) {
            return;
        }
        rowv(str2, str3, true).setOnClickListener(Ui.on(new Runnable() { // from class: app.parus.SettingsActivity.7
            @Override // java.lang.Runnable
            public void run() {
                Ui.input(SettingsActivity.this, str2, P.s(str), str4, z, new Ui.Str() { // from class: app.parus.SettingsActivity.7.1
                    @Override // app.parus.Ui.Str
                    public void str(String str5) {
                        P.set(str, str5.trim());
                        if (runnable != null) {
                            runnable.run();
                        }
                        SettingsActivity.this.re();
                    }
                });
            }
        }));
    }

    private void ac(String str, String str2, Runnable runnable) {
        if (hide(str, str2 == null ? TtmlNode.ANONYMOUS_REGION_ID : str2)) {
            return;
        }
        rowv(str, str2, true).setOnClickListener(Ui.on(runnable));
    }

    private void presets() {
        h("Готовые темы");
        LinearLayout row = Ui.row(this);
        row.setPadding(Ui.dp(12.0f), 0, Ui.dp(12.0f), Ui.dp(6.0f));
        boolean z = (App.me.getResources().getConfiguration().uiMode & 48) == 32;
        String[][] strArr = Ui.THEMES;
        int length = strArr.length;
        int i = 0;
        while (true) {
            int i2 = i;
            if (i2 >= length) {
                HorizontalScrollView horizontalScrollView = new HorizontalScrollView(this);
                horizontalScrollView.setHorizontalScrollBarEnabled(false);
                horizontalScrollView.addView(row);
                this.l.addView(horizontalScrollView);
                return;
            }
            final String[] strArr2 = strArr[i2];
            boolean z2 = strArr2[0].equals(P.s("look")) && strArr2[2].equals(P.s("accent")) && strArr2[3].equals(P.s("wall"));
            String[] strArr3 = Ui.ACC[0];
            String[][] strArr4 = Ui.ACC;
            int length2 = strArr4.length;
            int i3 = 0;
            while (i3 < length2) {
                String[] strArr5 = strArr4[i3];
                if (!strArr5[0].equals(strArr2[2])) {
                    strArr5 = strArr3;
                }
                i3++;
                strArr3 = strArr5;
            }
            boolean z3 = strArr2[4].equals("2") || (strArr2[4].equals("0") && z);
            int parseColor = Color.parseColor(strArr3[z3 ? (char) 3 : (char) 2]);
            int mix = z3 ? strArr2[5].isEmpty() ? Ui.mix(-15263717, parseColor, 0.04f) : -16777216 : -197121;
            int mix2 = strArr2[6].isEmpty() ? mix : Ui.mix(mix, parseColor, 0.17f);
            LinearLayout col = Ui.col(this);
            col.setGravity(17);
            FrameLayout frameLayout = new FrameLayout(this);
            frameLayout.setBackground(Ui.round(z2 ? Ui.accent : Ui.line, 22.0f));
            int dp = Ui.dp(z2 ? 3.0f : 1.0f);
            frameLayout.setPadding(dp, dp, dp, dp);
            LinearLayout col2 = Ui.col(this);
            col2.setGravity(1);
            col2.setBackground(strArr2[3].equals("none") ? Ui.round(mix, 20.0f) : new Ui.Wall(strArr2[3], Ui.dp(20.0f)));
            col2.setClipToOutline(true);
            LinearLayout row2 = Ui.row(this);
            GradientDrawable gradientDrawable = new GradientDrawable();
            float dp2 = Ui.dp(20.0f);
            gradientDrawable.setColor(mix2);
            gradientDrawable.setCornerRadii(new float[]{dp2, dp2, dp2, dp2, 0.0f, 0.0f, 0.0f, 0.0f});
            row2.setBackground(gradientDrawable);
            row2.setPadding(Ui.dp(10.0f), 0, Ui.dp(10.0f), 0);
            View view = new View(this);
            view.setBackground(Ui.round(Ui.mix(mix2, z3 ? -1 : parseColor, z3 ? 0.13f : 0.12f), 7.0f));
            row2.addView(view, Ui.lp(0, Ui.dp(14.0f), 1.0f));
            col2.addView(row2, Ui.lp(-1, Ui.dp(28.0f), 0.0f));
            View view2 = new View(this);
            view2.setBackground(Ui.round(strArr2[3].equals("none") ? Ui.mix(mix, parseColor, 0.14f) : z3 ? -434299101 : -218103809, 9.0f));
            col2.addView(view2, Ui.lpm(Ui.dp(76.0f), Ui.dp(18.0f), 0.0f, 0, 30, 0, 12));
            LinearLayout row3 = Ui.row(this);
            int i4 = 0;
            while (true) {
                int i5 = i4;
                if (i5 >= 3) {
                    break;
                }
                View view3 = new View(this);
                view3.setBackground(Ui.round(i5 == 0 ? parseColor : strArr2[3].equals("none") ? Ui.mix(mix, parseColor, 0.25f) : -1275068417, 9.0f));
                row3.addView(view3, Ui.lpm(Ui.dp(18.0f), Ui.dp(18.0f), 0.0f, 4, 0, 4, 0));
                i4 = i5 + 1;
            }
            col2.addView(row3);
            frameLayout.addView(col2, new FrameLayout.LayoutParams(-1, -1));
            col.addView(frameLayout, Ui.lp(Ui.dp(104.0f), Ui.dp(164.0f), 0.0f));
            TextView tv = Ui.tv(this, strArr2[1], 13.0f, z2 ? Ui.text : Ui.sub);
            if (z2) {
                Ui.bold(tv);
            }
            col.addView(tv, Ui.lpm(-2, -2, 0.0f, 0, 7, 0, 0));
            col.setContentDescription("Тема " + strArr2[1]);
            col.setOnClickListener(Ui.on(new Runnable() { // from class: app.parus.SettingsActivity.8
                @Override // java.lang.Runnable
                public void run() {
                    P.set("look", strArr2[0]);
                    P.set("accent", strArr2[2]);
                    P.set("wall", strArr2[3]);
                    P.set("theme", strArr2[4]);
                    P.set("amoled", Boolean.valueOf(!strArr2[5].isEmpty()));
                    P.set("tintBar", Boolean.valueOf(strArr2[6].isEmpty() ? false : true));
                    SettingsActivity.this.recolor.run();
                    Ui.toast(SettingsActivity.this, "Тема «" + strArr2[1] + "»");
                }
            }));
            row.addView(col, Ui.lpm(-2, -2, 0.0f, 6, 0, 6, 0));
            i = i2 + 1;
        }
    }

    private void looks() {
        if (!this.searching) {
            presets();
            h("Цвет");
            LinearLayout row = Ui.row(this);
            row.setPadding(Ui.dp(14.0f), 0, Ui.dp(14.0f), 0);
            for (final String[] strArr : Ui.ACC) {
                boolean equals = strArr[0].equals(P.s("accent"));
                LinearLayout col = Ui.col(this);
                col.setGravity(17);
                ImageView imageView = new ImageView(this);
                GradientDrawable gradientDrawable = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{Color.parseColor(strArr[3]), Color.parseColor(strArr[2])});
                gradientDrawable.setShape(1);
                imageView.setBackground(gradientDrawable);
                if (equals) {
                    imageView.setScaleType(ImageView.ScaleType.CENTER);
                    imageView.setImageDrawable(Ui.icon(this, R.drawable.i_check, -1));
                }
                imageView.setContentDescription(strArr[1]);
                col.addView(imageView, Ui.lp(Ui.dp(46.0f), Ui.dp(46.0f), 0.0f));
                TextView tv = Ui.tv(this, strArr[1], 11.5f, equals ? Ui.text : Ui.sub);
                tv.setGravity(17);
                col.addView(tv, Ui.lpm(-2, -2, 0.0f, 0, 5, 0, 0));
                col.setOnClickListener(Ui.on(new Runnable() { // from class: app.parus.SettingsActivity.9
                    @Override // java.lang.Runnable
                    public void run() {
                        P.set("accent", strArr[0]);
                        SettingsActivity.this.recolor.run();
                    }
                }));
                row.addView(col, Ui.lp(Ui.dp(76.0f), -2, 0.0f));
            }
            HorizontalScrollView horizontalScrollView = new HorizontalScrollView(this);
            horizontalScrollView.setHorizontalScrollBarEnabled(false);
            horizontalScrollView.addView(row);
            this.l.addView(horizontalScrollView);
            h("Фон главной");
            LinearLayout row2 = Ui.row(this);
            row2.setPadding(Ui.dp(14.0f), 0, Ui.dp(14.0f), Ui.dp(10.0f));
            for (final String[] strArr2 : Ui.WALLS) {
                boolean equals2 = strArr2[0].equals(P.s("wall"));
                LinearLayout col2 = Ui.col(this);
                col2.setGravity(17);
                FrameLayout frameLayout = new FrameLayout(this);
                frameLayout.setBackground(Ui.round(equals2 ? Ui.accent : 0, 20.0f));
                int dp = Ui.dp(3.0f);
                frameLayout.setPadding(dp, dp, dp, dp);
                ImageView imageView2 = new ImageView(this);
                imageView2.setBackground(strArr2[0].equals("none") ? Ui.round(Ui.pill, 17.0f) : new Ui.Wall(strArr2[0], Ui.dp(17.0f)));
                if (strArr2[0].equals("photo") && !new File(getFilesDir(), "wall.jpg").exists()) {
                    imageView2.setScaleType(ImageView.ScaleType.CENTER);
                    imageView2.setImageDrawable(Ui.icon(this, R.drawable.i_image, Ui.sub));
                }
                imageView2.setContentDescription(strArr2[1]);
                frameLayout.addView(imageView2, new FrameLayout.LayoutParams(-1, -1));
                col2.addView(frameLayout, Ui.lp(Ui.dp(80.0f), Ui.dp(120.0f), 0.0f));
                col2.addView(Ui.tv(this, strArr2[1], 12.0f, equals2 ? Ui.text : Ui.sub), Ui.lpm(-2, -2, 0.0f, 0, 5, 0, 0));
                col2.setOnClickListener(Ui.on(new Runnable() { // from class: app.parus.SettingsActivity.10
                    @Override // java.lang.Runnable
                    public void run() {
                        if (strArr2[0].equals("photo")) {
                            SettingsActivity.this.pick(new Intent("android.intent.action.OPEN_DOCUMENT").setType("image/*"), 3);
                        } else {
                            P.set("wall", strArr2[0]);
                            SettingsActivity.this.recolor.run();
                        }
                    }
                }));
                row2.addView(col2, Ui.lpm(-2, -2, 0.0f, 5, 0, 5, 0));
            }
            HorizontalScrollView horizontalScrollView2 = new HorizontalScrollView(this);
            horizontalScrollView2.setHorizontalScrollBarEnabled(false);
            horizontalScrollView2.addView(row2);
            this.l.addView(horizontalScrollView2);
            h("Остальное");
        }
    }

    private void photo(Uri uri) throws Exception {
        int i = 1;
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        InputStream openInputStream = getContentResolver().openInputStream(uri);
        BitmapFactory.decodeStream(openInputStream, null, options);
        openInputStream.close();
        while (true) {
            if (options.outWidth / i <= 1600 && options.outHeight / i <= 2800) {
                break;
            } else {
                i *= 2;
            }
        }
        BitmapFactory.Options options2 = new BitmapFactory.Options();
        options2.inSampleSize = i;
        InputStream openInputStream2 = getContentResolver().openInputStream(uri);
        Bitmap decodeStream = BitmapFactory.decodeStream(openInputStream2, null, options2);
        openInputStream2.close();
        if (decodeStream == null) {
            throw new IOException();
        }
        FileOutputStream fileOutputStream = new FileOutputStream(new File(getFilesDir(), "wall.jpg"));
        decodeStream.compress(Bitmap.CompressFormat.JPEG, 88, fileOutputStream);
        fileOutputStream.close();
        P.set("wall", "photo");
        P.setL("wallT", System.currentTimeMillis());
        this.recolor.run();
    }

    private void fill(String str) {
        switch (str) {
            case "ads":
                if (!this.searching) {
                    LinearLayout col = Ui.col(this);
                    col.setBackground(Ui.round(Ui.card, 24.0f));
                    col.setPadding(Ui.dp(20.0f), Ui.dp(16.0f), Ui.dp(18.0f), Ui.dp(14.0f));
                    col.addView(Ui.bold(Ui.tv(this, String.format(Ui.Locale(), "%,d", Long.valueOf(AdBlock.total())), 28.0f, Ui.accent)));
                    FilterEngine filterEngine = AdBlock.eng;
                    col.addView(Ui.tv(this, "заблокировано запросов за всё время" + (filterEngine == null ? TtmlNode.ANONYMOUS_REGION_ID : "\nПравил работает: " + String.format(Ui.Locale(), "%,d", Integer.valueOf(filterEngine.cosCount + filterEngine.netCount))), 13.0f, Ui.sub));
                    this.l.addView(col, Ui.lpm(-1, -2, 0.0f, 14, 8, 14, 12));
                }
                level();
                sw("adsHide", "Скрывать рекламные блоки", "Убирает пустые места и баннеры внутри страниц");
                sw("adsJs", "Обход антиблокировщиков", "Скрипты против «Отключите блокировщик» и рекламы в плеерах");
                sw("yt", "Реклама в YouTube", "Убирает ролики перед видео. YouTube часто меняет защиту, поэтому иногда может не сработать");
                h("Окна и переходы");
                ls("popups", "Всплывающие окна", "smart", "Умная защита: блокировать рекламные, о других спрашивать", "ask", "Спрашивать о каждом", "allow", "Разрешать");
                ls("redir", "Рекламные перебросы", "smart", "Блокировать рекламные сайты", "strict", "Строго: любой переход без нажатия", "off", "Не блокировать");
                h("Списки фильтров");
                for (String[] strArr : AdBlock.LISTS) {
                    sw("l_" + strArr[0], strArr[1], strArr[2], this.refilter);
                }
                tx("customLists", "Свои списки", "Не добавлены", "Адреса списков, каждый с новой строки", true, new Runnable() { // from class: app.parus.SettingsActivity.14
                    @Override // java.lang.Runnable
                    public void run() {
                        SettingsActivity.this.upd();
                    }
                });
                h("Обновление");
                ls("listUpdate", "Обновлять списки", "1", "Каждый день", "3", "Раз в 3 дня", "7", "Раз в неделю", "0", "Только вручную");
                long l = P.l("listTime");
                ac("Обновить сейчас", AdBlock.updating ? "Обновляется…" : l == 0 ? "Работают списки из приложения" : "Обновлено " + ((Object) DateUtils.getRelativeTimeSpanString(l)), new Runnable() { // from class: app.parus.SettingsActivity.15
                    @Override // java.lang.Runnable
                    public void run() {
                        SettingsActivity.this.upd();
                    }
                });
                h("Свои правила");
                String userRules = AdBlock.userRules(this);
                ac("Мои фильтры", userRules.trim().isEmpty() ? "Нет. Добавляются через «Скрыть блок на странице»" : "Правил: " + userRules.trim().split("\n").length, new Runnable() { // from class: app.parus.SettingsActivity.16
                    @Override // java.lang.Runnable
                    public void run() {
                        Ui.input(SettingsActivity.this, "Мои фильтры", AdBlock.userRules(SettingsActivity.this), "||ads.example.com^\nexample.com##.banner", true, new Ui.Str() { // from class: app.parus.SettingsActivity.16.1
                            @Override // app.parus.Ui.Str
                            public void str(String str2) {
                                AdBlock.setUserRules(SettingsActivity.this, str2.trim().isEmpty() ? TtmlNode.ANONYMOUS_REGION_ID : str2.trim() + "\n");
                                SettingsActivity.this.refilter.run();
                                SettingsActivity.this.re();
                            }
                        });
                    }
                });
                ac("Сайты без блокировки", off(), new Runnable() { // from class: app.parus.SettingsActivity.17
                    @Override // java.lang.Runnable
                    public void run() {
                        SettingsActivity.this.offSites();
                    }
                });
                ac("Обнулить счётчик", null, new Runnable() { // from class: app.parus.SettingsActivity.18
                    @Override // java.lang.Runnable
                    public void run() {
                        P.setL("blocked", 0L);
                        AdBlock.session.set(0);
                        SettingsActivity.this.re();
                    }
                });
                break;
            case "video":
                h("Видео на сайтах");
                ls("vEngine", "Загрузка видео", "site", "Надёжная: видео грузит сам сайт, как в Chrome", "fast", "Ускоренная: в несколько соединений (как в UC), работает не везде");
                ls("vPlayer", "Плеер на сайтах", "auto", "Всегда плеер Паруса (как в UC)", "full", "Только во весь экран", "button", "Плеер сайта, свой по кнопке «Видео»");
                note("В плеере есть кнопка с глобусом: она возвращает плеер сайта, например чтобы выбрать озвучку или серию.");
                sw("vButton", "Кнопка «Видео»", "Появляется, когда на странице найден ролик");
                sw("vDirect", "Перехватывать ссылки на видео", "Предлагать «Смотреть» или «Скачать» для mp4, m3u8 и других");
                sw("vAutoplay", "Запретить автозапуск", "Видео со звуком не начнётся, пока вы не нажмёте на страницу");
                h("Плеер");
                ls("pSpeed", "Скорость по умолчанию", "0.75", "0.75×", "1.0", "Обычная", "1.25", "1.25×", "1.5", "1.5×", "1.75", "1.75×", "2.0", "2×");
                ls("pLong", "Скорость при удержании", "1.5", "1.5×", "2.0", "2×", "2.5", "2.5×", "3.0", "3×");
                ls("pSeek", "Перемотка двойным нажатием", "5", "5 секунд", "10", "10 секунд", "15", "15 секунд", "30", "30 секунд", "60", "1 минута");
                ls("pRotate", "Поворот экрана", MimeTypes.BASE_TYPE_VIDEO, "По форме видео", "land", "Всегда горизонтально", "auto", "Как в телефоне");
                ls("pAspect", "Размер кадра", "0", "Вписать", "1", "Заполнить экран", "2", "Растянуть", "3", "16:9", "4", "4:3");
                sw("pGest", "Жесты", "Слева яркость, справа громкость, вбок перемотка, щипок для масштаба");
                sw("pKeepBr", "Запоминать яркость", "Только внутри плеера");
                sw("pResume", "Продолжать с места остановки", null);
                sw("pNext", "Включать следующее видео", "Для скачанных файлов");
                sw("pPip", "Плавающее окно при выходе", "Видео сворачивается в маленькое окно");
                sw("pBg", "Звук в фоне", "Играть при выключенном экране. Плавающее окно при выходе тогда не открывается");
                ls("pSubSize", "Размер субтитров", "14", "Мелкий", "20", "Обычный", "26", "Крупный", "32", "Очень крупный");
                ac("Забыть места остановки", null, new Runnable() { // from class: app.parus.SettingsActivity.19
                    @Override // java.lang.Runnable
                    public void run() {
                        SettingsActivity.this.getSharedPreferences("pos", 0).edit().clear().apply();
                        Ui.toast(SettingsActivity.this, "Готово");
                    }
                });
                break;
            case "down":
                h("Скорость");
                ls("dThreads", "Потоков на файл", "1", "1", "2", "2", "4", "4", "6", "6", "8", "8", "12", "12", "16", "16");
                ls("dMax", "Загрузок одновременно", "1", "1", "2", "2", "3", "3", "5", "5", "8", "8");
                ls("dLimit", "Ограничить скорость", "0", "Без ограничений", "256", "256 КБ/с", "512", "512 КБ/с", "1024", "1 МБ/с", "2048", "2 МБ/с", "5120", "5 МБ/с", "10240", "10 МБ/с");
                ls("dRetry", "Повторы при обрыве", "2", "2", "5", "5", "10", "10", "30", "30");
                h("Файлы");
                tx("dDir", "Папка в «Download»", "Parus", "Parus", false, null);
                sw("dAsk", "Спрашивать имя файла", null);
                sw("dMux", "Собирать видео в mp4", "Для потокового видео (m3u8). Без перекодирования, качество не меняется");
                sw("dScan", "Показывать в галерее", null);
                h("Торренты");
                ls("btPeers", "Участников одновременно", "20", "20, меньше нагрузки", "40", "40", "70", "70, быстрее");
                ls("btUp", "Отдавать другим не быстрее", "50", "50 КБ/с", "300", "300 КБ/с", "1024", "1 МБ/с", "5120", "5 МБ/с");
                note("Если отдавать совсем мало, другие участники тоже будут отдавать вам медленнее. Раздача идёт только во время загрузки. Ваш IP-адрес видят другие участники, так устроены все торренты.");
                h("Остальное");
                sw("dWifi", "Скачивать только по Wi-Fi", "На мобильной сети загрузки ждут");
                sw("dNotify", "Уведомлять о готовых файлах", null);
                note("Файл можно отправить в Google Диск: «Загрузки» → меню файла. Нужно приложение «Google Диск», место в нём бесплатно до 15 ГБ на аккаунт.");
                break;
            case "priv":
                h("Соединение");
                sw("https", "Открывать сайты по HTTPS", "Если сайт его не поддерживает, откроется обычная версия");
                ls("dns", "Безопасный DNS", this.redns, "auto", "Когда сайт не открывается обычным путём", "all", "Для всех сайтов", "off", "Выключен");
                ac("Забыть сайты с запасным путём", "Сейчас: " + Relay.sites.size(), new Runnable() { // from class: app.parus.SettingsActivity.20
                    @Override // java.lang.Runnable
                    public void run() {
                        Route.clear();
                        SettingsActivity.this.re();
                    }
                });
                if (!this.searching) {
                    note("Если сеть не отвечает или подменяет адрес сайта, Парус узнаёт его у серверов Google и Cloudflare, как это делает Chrome. Им передаётся только имя такого сайта.");
                }
                sw("mixed", "Разрешать незащищённые картинки и видео", "На страницах HTTPS. Выключите для строгой защиты");
                sw("safe", "Предупреждать об опасных сайтах", "Google Safe Browsing");
                h("Слежка");
                ls("cookies", "Cookie", "auto", "Как в режиме защиты: сторонние запрещает только абсолютная", "no3", "Запретить сторонние", "all", "Разрешить все", "none", "Запретить все (вход на сайты не работает)");
                sw("cleanUrl", "Очищать ссылки", "Убирает метки utm, gclid, yclid, fbclid");
                sw("gpc", "Просить не следить", "Сигналы Do Not Track и Global Privacy Control");
                sw("nortc", "Отключить WebRTC", "Скрывает локальный IP. Звонки в браузере перестанут работать");
                h("Разрешения сайтов");
                ls("permLoc", "Геолокация", PERM);
                ls("permCam", "Камера", PERM);
                ls("permMic", "Микрофон", PERM);
                sw("js", "JavaScript", "Без него большинство сайтов не работает");
                h("Доступ к браузеру");
                sw("lock", "Блокировка входа", "Отпечаток, PIN или графический ключ телефона");
                sw("secure", "Запретить снимки экрана", "И скрыть содержимое в списке приложений");
                sw("incSecure", "Запретить снимки в инкогнито", "Действует со следующего запуска инкогнито");
                h("Пароли");
                ac("Автозаполнение паролей", "Выберите «Google», чтобы пароли из аккаунта Google подставлялись на сайтах", new Runnable() { // from class: app.parus.SettingsActivity.21
                    @Override // java.lang.Runnable
                    public void run() {
                        try {
                            SettingsActivity.this.startActivity(new Intent("android.settings.REQUEST_SET_AUTOFILL_SERVICE").setData(Uri.parse("package:" + SettingsActivity.this.getPackageName())));
                        } catch (Exception e) {
                            Ui.toast(SettingsActivity.this, "Настройки телефона → Пароли и автозаполнение");
                        }
                    }
                });
                h("История");
                sw("noHist", "Не сохранять историю", null);
                sw("clrHist", "Стирать историю при выходе", null);
                sw("clrCookies", "Стирать cookie при выходе", "Придётся входить на сайты заново");
                sw("clrCache", "Стирать кэш при выходе", null);
                sw("clrTabs", "Закрывать вкладки при выходе", null);
                note("Выход — это пункт «Выход» в меню. Если просто смахнуть приложение, данные сотрутся при следующем запуске.");
                break;
            case "look":
                looks();
                ls("theme", "Светлая или тёмная", this.recolor, "0", "Как в телефоне", "1", "Светлая", "2", "Тёмная");
                sw("splash", "Заставка Lo Pro при запуске", "Логотип на секунду, когда открываете браузер");
                sw("tintBar", "Цветная панель", "Адресная строка в цвет темы", this.recolor);
                sw("amoled", "Чёрный фон в тёмной теме", "Бережёт батарею на экранах AMOLED", this.recolor);
                ls("darkWeb", "Тёмные страницы", "0", "Не менять сайты", "1", "Вместе с тёмной темой", "2", "Всегда");
                ls("bar", "Адресная строка", "top", "Сверху", "bottom", "Снизу");
                sw("barHide", "Прятать строку при прокрутке", null);
                sw("fullscreen", "Полноэкранный режим", "Скрывает часы и кнопки телефона");
                ls("textZoom", "Размер текста на сайтах", "75", "75%", "85", "85%", "100", "100%", "115", "115%", "130", "130%", "150", "150%", "175", "175%", "200", "200%");
                sw("forceZoom", "Масштаб на любом сайте", "Разрешает щипок, даже если сайт его запретил");
                sw("homeStats", "Счётчик рекламы на главной", null);
                sw("keepOn", "Не гасить экран", "Пока открыт браузер");
                break;
            case "main":
                ls("engine", "Поисковик", "google", "Google", "yandex", "Яндекс", "ddg", "DuckDuckGo", "bing", "Bing", "brave", "Brave Search", "startpage", "Startpage", "custom", "Свой");
                if (this.searching || P.s("engine").equals("custom")) {
                    tx("engineUrl", "Адрес своего поисковика", "Не задан, работает Google", "https://example.com/?q=%s", false, null);
                }
                sw("suggest", "Подсказки при вводе", "Набранный текст отправляется в Google");
                ls(TtmlNode.START, "При запуске открывать", "restore", "Прошлые вкладки", "home", "Главную Паруса", "url", "Свою страницу");
                if (this.searching || P.s(TtmlNode.START).equals("url")) {
                    tx("homeUrl", "Адрес своей страницы", "Не задан", "https://", false, null);
                }
                ac("Браузер по умолчанию", "Открыть системные настройки", new Runnable() { // from class: app.parus.SettingsActivity.22
                    @Override // java.lang.Runnable
                    public void run() {
                        try {
                            SettingsActivity.this.startActivity(new Intent("android.settings.MANAGE_DEFAULT_APPS_SETTINGS"));
                        } catch (Exception e) {
                            Ui.toast(SettingsActivity.this, "Настройки → Приложения → По умолчанию");
                        }
                    }
                });
                break;
            case "tabs":
                ls("maxTabs", "Вкладок в памяти", "2", "2, для слабых телефонов", "4", "4", "6", "6", "10", "10", "20", "20");
                note("Остальные вкладки не теряются, но загружаются заново.");
                sw("newTabFront", "Сразу переходить в новую вкладку", "Когда сайт открывает её сам");
                ls("extApps", "Ссылки на приложения", "ask", "Спрашивать", "always", "Открывать сразу", "never", "Оставаться в браузере");
                sw("pull", "Потянуть вниз для обновления", "Как в Chrome, в начале страницы");
                sw("swipeBar", "Листать вкладки по адресной строке", "Влево и вправо: соседняя вкладка, вниз: все вкладки");
                sw("trOffer", "Предлагать перевод страниц", "Если сайт на незнакомом языке");
                sw("bgWeb", "Звук сайтов в фоне", "Не останавливать страницу при сворачивании");
                sw("volScroll", "Прокрутка кнопками громкости", null);
                break;
            case "save":
                ls("images", "Картинки", "on", "Загружать всегда", "wifi", "Только по Wi-Fi", "off", "Не загружать");
                sw("noFonts", "Не загружать шрифты сайтов", "Страницы открываются быстрее, значки могут пропасть");
                ls("cacheMode", "Кэш", "0", "Обычный", "1", "Сначала из кэша (меньше трафика)", "2", "Не использовать");
                note("Больше всего трафика экономит блокировка рекламы, она уже включена.");
                break;
            case "dev":
                ls("ua", "Представляться сайтам как", "mobile", "Chrome на Android", "desktop", "Chrome на компьютере", "iphone", "Safari на iPhone", "firefox", "Firefox на Android", "custom", "Своя строка");
                if (this.searching || P.s("ua").equals("custom")) {
                    tx("uaCustom", "Строка User-Agent", "Не задана", "Mozilla/5.0 …", false, null);
                }
                sw("desktop", "Всегда версия для ПК", null);
                tx("userCss", "Свой CSS", "Нет", "body { … }", true, null);
                tx("userJs", "Свой JavaScript", "Нет. Запускается на каждой странице", "// код", true, null);
                note("Вставляйте только код, который понимаете: он получает доступ ко всем открытым сайтам. CSS пишите по одному правилу в строке.");
                ac("Сбросить настройки отдельных сайтов", null, new Runnable() { // from class: app.parus.SettingsActivity.23
                    @Override // java.lang.Runnable
                    public void run() {
                        P.resetSites();
                        Ui.toast(SettingsActivity.this, "Готово");
                    }
                });
                break;
            case "data":
                ac("Очистить данные", "История, cookie, кэш, загрузки", new Runnable() { // from class: app.parus.SettingsActivity.24
                    @Override // java.lang.Runnable
                    public void run() {
                        SettingsActivity.this.clear();
                    }
                });
                ac("Сохранить настройки в файл", "На телефон или в Google Диск", new Runnable() { // from class: app.parus.SettingsActivity.25
                    @Override // java.lang.Runnable
                    public void run() {
                        SettingsActivity.this.pick(new Intent("android.intent.action.CREATE_DOCUMENT").setType("application/json").putExtra("android.intent.extra.TITLE", "parus-settings.json"), 1);
                    }
                });
                ac("Загрузить настройки из файла", null, new Runnable() { // from class: app.parus.SettingsActivity.26
                    @Override // java.lang.Runnable
                    public void run() {
                        SettingsActivity.this.pick(new Intent("android.intent.action.OPEN_DOCUMENT").setType("*/*"), 2);
                    }
                });
                ac("Закладки: копия и перенос из Chrome", "Откройте меню на экране закладок", new Runnable() { // from class: app.parus.SettingsActivity.27
                    @Override // java.lang.Runnable
                    public void run() {
                        SettingsActivity.this.startActivity(new Intent(SettingsActivity.this, (Class<?>) LibraryActivity.class).putExtra("book", true));
                    }
                });
                ac("Сбросить все настройки", "Закладки, история и файлы останутся", new Runnable() { // from class: app.parus.SettingsActivity.28
                    @Override // java.lang.Runnable
                    public void run() {
                        Ui.confirm(SettingsActivity.this, "Сбросить настройки?", "Все параметры вернутся к исходным.", "Сбросить", new Runnable() { // from class: app.parus.SettingsActivity.28.1
                            @Override // java.lang.Runnable
                            public void run() {
                                String string = P.sp.getString("tiles", null);
                                P.resetSites();
                                P.sp.edit().clear().commit();
                                if (string != null) {
                                    P.set("tiles", string);
                                }
                                SettingsActivity.this.refilter.run();
                                SettingsActivity.this.recolor.run();
                            }
                        });
                    }
                });
                break;
            case "about":
                maker();
                ac("Парус " + App.ver(), "Android " + Build.VERSION.RELEASE + " · WebView " + wv(), new Runnable() { // from class: app.parus.SettingsActivity.29
                    @Override // java.lang.Runnable
                    public void run() {
                    }
                });
                ac("Обновить движок", "Страницы показывает Android System WebView из Google Play", new Runnable() { // from class: app.parus.SettingsActivity.30
                    @Override // java.lang.Runnable
                    public void run() {
                        try {
                            SettingsActivity.this.startActivity(new Intent("android.intent.action.VIEW", Uri.parse("market://details?id=com.google.android.webview")));
                        } catch (Exception e) {
                            Ui.toast(SettingsActivity.this, "Google Play не найден");
                        }
                    }
                });
                note("Фильтры: EasyList и EasyPrivacy (авторы EasyList, GPLv3 / CC BY-SA 3.0), AdGuard Filters (GPLv3), uBlock Origin uAssets (GPLv3). Видео: ExoPlayer 2.9.6, Google (Apache 2.0, изменён). Значки: Material Icons, Google (Apache 2.0). Парус не связан с Google и UCWeb.");
                break;
        }
    }

    private static String wv() {
        Matcher matcher = Pattern.compile("Chrome/([\\d]+)").matcher(MainActivity.uaMobile(App.me));
        return matcher.find() ? matcher.group(1) : "?";
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void upd() {
        if (AdBlock.updating) {
            return;
        }
        Ui.toast(this, "Обновляем списки…");
        AdBlock.update(this, new AdBlock.Done() { // from class: app.parus.SettingsActivity.31
            @Override // app.parus.AdBlock.Done
            public void done(int i, int i2) {
                Ui.toast(SettingsActivity.this, i2 == 0 ? "Списки обновлены: " + i : "Обновлено " + i + ", не удалось " + i2);
                if (SettingsActivity.this.isDestroyed()) {
                    return;
                }
                SettingsActivity.this.re();
            }
        });
        re();
    }

    private ArrayList<String> offList() {
        ArrayList<String> arrayList = new ArrayList<>();
        for (Map.Entry<String, ?> entry : P.sp.getAll().entrySet()) {
            if (entry.getKey().startsWith("site:") && String.valueOf(entry.getValue()).contains("\"ads\":0")) {
                arrayList.add(entry.getKey().substring(5));
            }
        }
        return arrayList;
    }

    private String off() {
        int size = offList().size();
        return size == 0 ? "Нет" : "Сайтов: " + size;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void offSites() {
        int i = 0;
        final ArrayList<String> offList = offList();
        String[] strArr = new String[offList.size() + 1];
        strArr[0] = "+ Добавить сайт";
        while (true) {
            int i2 = i;
            if (i2 >= offList.size()) {
                Ui.choose(this, "Сайты без блокировки", strArr, new Ui.Pick() { // from class: app.parus.SettingsActivity.32
                    @Override // app.parus.Ui.Pick
                    public void pick(int i3) {
                        if (i3 == 0) {
                            Ui.input(SettingsActivity.this, "Адрес сайта", TtmlNode.ANONYMOUS_REGION_ID, "example.com", false, new Ui.Str() { // from class: app.parus.SettingsActivity.32.1
                                @Override // app.parus.Ui.Str
                                public void str(String str) {
                                    String lowerCase = str.trim().toLowerCase();
                                    if (lowerCase.isEmpty()) {
                                        return;
                                    }
                                    P.setSite(lowerCase.contains("://") ? FilterEngine.host(lowerCase) : lowerCase.split("/")[0], "ads", 0);
                                    SettingsActivity.this.re();
                                }
                            });
                        } else {
                            P.setSite((String) offList.get(i3 - 1), "ads", -1);
                            SettingsActivity.this.re();
                        }
                    }
                });
                return;
            } else {
                strArr[i2 + 1] = "✕  " + offList.get(i2);
                i = i2 + 1;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void clear() {
        final boolean[] zArr = {true, false, true, false};
        Ui.dlg(this).setTitle("Что очистить").setMultiChoiceItems(new String[]{"Историю", "Cookie и данные сайтов", "Кэш", "Список загрузок (файлы останутся)"}, zArr, new DialogInterface.OnMultiChoiceClickListener() { // from class: app.parus.SettingsActivity.34
            @Override // android.content.DialogInterface.OnMultiChoiceClickListener
            public void onClick(DialogInterface dialogInterface, int i, boolean z) {
                zArr[i] = z;
            }
        }).setPositiveButton("Очистить", new DialogInterface.OnClickListener() { // from class: app.parus.SettingsActivity.33
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialogInterface, int i) {
                if (zArr[0]) {
                    Db.get().clearHistory(0L);
                }
                if (zArr[1]) {
                    CookieManager.getInstance().removeAllCookies(null);
                    WebStorage.getInstance().deleteAllData();
                    GeolocationPermissions.getInstance().clearAll();
                }
                if (zArr[2]) {
                    WebView webView = new WebView(SettingsActivity.this);
                    webView.clearCache(true);
                    webView.destroy();
                    Loader.wipe(new File(SettingsActivity.this.getFilesDir(), "icons"));
                }
                if (zArr[3]) {
                    Iterator<Loader.Task> it = Dm.all().iterator();
                    while (it.hasNext()) {
                        Loader.Task next = it.next();
                        if (next.state == 3) {
                            Dm.remove(next, false);
                        }
                    }
                }
                Ui.toast(SettingsActivity.this, "Очищено");
            }
        }).setNegativeButton("Отмена", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void pick(Intent intent, int i) {
        try {
            startActivityForResult(intent.addCategory("android.intent.category.OPENABLE"), i);
        } catch (Exception e) {
            Ui.toast(this, "Нет приложения для выбора файла");
        }
    }

    @Override // android.app.Activity
    protected void onActivityResult(int i, int i2, Intent intent) {
        int i3;
        if (i2 == -1 && intent != null && intent.getData() != null) {
            if (i == 3) {
                try {
                    photo(intent.getData());
                } catch (Exception e) {
                    Ui.toast(this, "Не получилось: файл не подходит");
                    return;
                }
            }
            if (i == 1) {
                JSONObject jSONObject = new JSONObject();
                for (Map.Entry<String, ?> entry : P.sp.getAll().entrySet()) {
                    if (!(entry.getValue() instanceof Long) && !entry.getKey().equals("gname")) {
                        jSONObject.put(entry.getKey(), entry.getValue());
                    }
                }
                jSONObject.put("_rules", AdBlock.userRules(this));
                OutputStream openOutputStream = getContentResolver().openOutputStream(intent.getData());
                openOutputStream.write(jSONObject.toString(1).getBytes(C.UTF8_NAME));
                openOutputStream.close();
                Ui.toast(this, "Настройки сохранены");
            }
            if (i == 2) {
                JSONObject jSONObject2 = new JSONObject(new String(Net.read(getContentResolver().openInputStream(intent.getData()), 4194304), C.UTF8_NAME));
                int i4 = 0;
                Iterator<String> keys = jSONObject2.keys();
                while (keys.hasNext()) {
                    String next = keys.next();
                    Object obj = jSONObject2.get(next);
                    if (next.equals("_rules")) {
                        AdBlock.setUserRules(this, obj.toString());
                        i3 = i4;
                    } else if (!next.equals("userJs")) {
                        if (next.equals("tiles") || next.startsWith("site:") || (P.D.containsKey(next) && P.D.get(next).getClass() == obj.getClass())) {
                            P.set(next, obj);
                            i3 = i4 + 1;
                        } else {
                            i3 = i4;
                        }
                    }
                    i4 = i3;
                }
                this.refilter.run();
                Ui.apply(this);
                draw();
                Ui.toast(this, "Загружено настроек: " + i4);
            }
        }
    }
}