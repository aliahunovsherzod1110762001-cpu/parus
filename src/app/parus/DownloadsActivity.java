package app.parus;

import android.app.*;
import android.content.Intent;
import android.graphics.*;
import android.os.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.io.File;
import java.util.*;

public class DownloadsActivity extends Activity {
    private final Handler h = new Handler(Looper.getMainLooper()); private ArrayList<Loader.Task> data = new ArrayList<Loader.Task>(); private BaseAdapter ad; private int filter; private TextView empty, space; private LinearLayout tabs;
    private final Runnable tick = new Runnable() { public void run() { fill(); h.postDelayed(this, 1000); } };

    @Override protected void onCreate(Bundle b) {
        Ui.apply(this); super.onCreate(b); Ui.bars(this); LinearLayout root = Ui.col(this); root.setFitsSystemWindows(true); root.setBackgroundColor(Ui.bg);
        LinearLayout hd = Ui.header(this, "Загрузки"); hd.addView(Ui.btn(this, R.drawable.i_add, "Добавить ссылку", new Runnable() { public void run() { addLink(); } }), Ui.lp(Ui.dp(48), Ui.dp(48), 0));
        hd.addView(Ui.btn(this, R.drawable.i_more_vert, "Ещё", new Runnable() { public void run() { menu(); } }), Ui.lp(Ui.dp(48), Ui.dp(48), 0)); root.addView(hd);
        tabs = Ui.row(this); tabs.setPadding(Ui.dp(12), 0, Ui.dp(12), Ui.dp(6)); HorizontalScrollView hs = new HorizontalScrollView(this); hs.setHorizontalScrollBarEnabled(false); hs.addView(tabs); root.addView(hs); chips();
        space = Ui.tv(this, "", 12.5f, Ui.sub); space.setPadding(Ui.dp(20), Ui.dp(2), Ui.dp(20), Ui.dp(6)); root.addView(space);
        FrameLayout f = new FrameLayout(this); ListView lv = new ListView(this); lv.setDivider(null); lv.setSelector(android.R.color.transparent);
        empty = Ui.tv(this, "Здесь появятся загрузки.\nНажмите кнопку «Видео» на странице с роликом или удерживайте ссылку.", 15, Ui.sub); empty.setGravity(Gravity.CENTER); empty.setPadding(Ui.dp(40), 0, Ui.dp(40), Ui.dp(60)); f.addView(empty, new FrameLayout.LayoutParams(-1, -1)); f.addView(lv); root.addView(f, Ui.lp(-1, 0, 1)); setContentView(root);
        lv.setAdapter(ad = new BaseAdapter() {
            public int getCount() { return data.size(); } public Object getItem(int i) { return data.get(i); } public long getItemId(int i) { return data.get(i).id; } public boolean hasStableIds() { return true; }
            public View getView(int i, View v, ViewGroup p) { Row r = v == null ? new Row() : (Row) v.getTag(); r.bind(data.get(i)); return r.v; }
        });
        open(getIntent());
    }
    @Override protected void onNewIntent(Intent i) { open(i); }
    private void open(Intent i) { long id = i.getLongExtra("open", 0); if (id != 0) { i.removeExtra("open"); Loader.Task t = Dm.find(id); if (t != null && t.state == Loader.DONE) Dm.openFile(this, t, false); } }
    @Override protected void onResume() { super.onResume(); tick.run(); }
    @Override protected void onPause() { super.onPause(); h.removeCallbacks(tick); }

    private void chips() {
        tabs.removeAllViews(); String[] n = {"Все", "Видео и музыка", "Другие файлы", "Торренты", "В процессе"};
        for (int i = 0; i < n.length; i++) { final int k = i; Button b = Ui.button(this, n[i], filter == i, new Runnable() { public void run() { filter = k; chips(); fill(); } }); b.setTextSize(13); b.setPadding(Ui.dp(14), Ui.dp(7), Ui.dp(14), Ui.dp(7)); tabs.addView(b, Ui.lpm(-2, -2, 0, 4, 0, 4, 0)); }
    }
    private void fill() {
        ArrayList<Loader.Task> l = new ArrayList<Loader.Task>(); for (Loader.Task t : Dm.all()) { boolean m = t.hls || Dm.isMedia(t.name, t.mime); if (filter == 0 || (filter == 1 && m) || (filter == 2 && !m && !t.bt) || (filter == 3 && t.bt) || (filter == 4 && t.state != Loader.DONE)) l.add(t); }
        data = l; ad.notifyDataSetChanged(); empty.setVisibility(l.isEmpty() ? View.VISIBLE : View.GONE); File d = Dm.folder(); space.setText("Свободно " + Ui.size(d.getUsableSpace()) + " · папка " + (d.getPath().contains("/Android/") ? "приложения (нет доступа к памяти)" : "Download/" + d.getName()));
    }

    private class Row {
        final LinearLayout v; final ImageView ic, act; final TextView name, st; final ProgressBar pb; Loader.Task t;
        Row() {
            v = Ui.row(DownloadsActivity.this); v.setPadding(Ui.dp(16), Ui.dp(8), Ui.dp(4), Ui.dp(8)); v.setTag(this); v.setBackground(Ui.circle2());
            ic = new ImageView(DownloadsActivity.this); ic.setScaleType(ImageView.ScaleType.CENTER); ic.setBackground(Ui.round(Ui.pill, 12)); v.addView(ic, Ui.lpm(Ui.dp(46), Ui.dp(46), 0, 0, 0, 14, 0));
            LinearLayout c = Ui.col(DownloadsActivity.this); name = Ui.tv(DownloadsActivity.this, "", 15, Ui.text); name.setMaxLines(2); name.setEllipsize(TextUtils.TruncateAt.MIDDLE); c.addView(name); pb = new ProgressBar(DownloadsActivity.this, null, android.R.attr.progressBarStyleHorizontal); pb.setProgressTintList(android.content.res.ColorStateList.valueOf(Ui.accent)); c.addView(pb, Ui.lpm(-1, Ui.dp(6), 0, 0, 4, 0, 2)); st = Ui.tv(DownloadsActivity.this, "", 12.5f, Ui.sub); st.setMaxLines(3); c.addView(st); v.addView(c, Ui.lp(0, -2, 1));
            act = Ui.btn(DownloadsActivity.this, R.drawable.i_pause, "", new Runnable() { public void run() { if (t.state == Loader.DONE) more(t); else if (t.active || t.state == Loader.WAIT) Dm.pause(t); else Dm.resume(t); fill(); } }); v.addView(act, Ui.lp(Ui.dp(48), Ui.dp(48), 0));
            v.setOnClickListener(Ui.on(new Runnable() { public void run() { if (t.state == Loader.DONE) Dm.openFile(DownloadsActivity.this, t, false); else if (t.bt) startActivity(new Intent(DownloadsActivity.this, TorrentActivity.class).putExtra("key", t.btKey())); else more(t); } }));
            v.setOnLongClickListener(new View.OnLongClickListener() { public boolean onLongClick(View x) { more(t); return true; } });
        }
        void bind(Loader.Task t) {
            this.t = t; name.setText(t.name); String m = Net.mimeOf(t.name); boolean media = t.hls || Dm.isMedia(t.name, t.mime); if (t.bt && t.file().isDirectory()) m = "torrent";
            ic.setImageDrawable(Ui.icon(DownloadsActivity.this, m.equals("torrent") ? R.drawable.i_folder : m.startsWith("audio") ? R.drawable.i_music_note : media ? R.drawable.i_movie : m.startsWith("image") ? R.drawable.i_image : m.contains("android") ? R.drawable.i_android : R.drawable.i_insert_drive_file, Ui.accent));
            pb.setVisibility(t.state == Loader.DONE ? View.GONE : View.VISIBLE); int p = t.percent(); pb.setIndeterminate(t.active && (p < 0 || t.muxing)); if (p >= 0) pb.setProgress(p);
            String s; long b = t.bytes();
            if (t.state == Loader.DONE) s = Ui.size(t.done) + " · " + android.text.format.DateUtils.getRelativeTimeSpanString(t.created);
            else if (t.state == Loader.FAIL) s = "Ошибка: " + t.error; else if (t.muxing) s = "Собираем файл…"; else if (t.state == Loader.WAIT && !t.active) s = Dm.wifiOk() ? "В очереди" : "Ждём Wi-Fi";
            else { s = (p >= 0 ? p + "% · " : "") + Ui.size(b) + (t.hls ? "" : t.total > 0 ? " из " + Ui.size(t.total) : ""); if (t.active) { s += " · " + Ui.size(t.speed) + "/с"; if (t.bt) s += " · участников " + t.peers; if (!t.hls && t.total > 0 && t.speed > 0) s += " · ещё " + Ui.time((t.total - b) * 1000 / t.speed); } else s += " · пауза"; }
            st.setText(s); st.setTextColor(t.state == Loader.FAIL ? 0xFFD9534F : Ui.sub);
            act.setImageDrawable(Ui.icon(DownloadsActivity.this, t.state == Loader.DONE ? R.drawable.i_more_vert : t.active || t.state == Loader.WAIT ? R.drawable.i_pause : t.state == Loader.FAIL ? R.drawable.i_refresh : R.drawable.i_play_arrow, Ui.text)); act.setContentDescription(t.state == Loader.DONE ? "Ещё" : t.active ? "Пауза" : "Продолжить");
        }
    }

    @Override protected void onActivityResult(int q, int r, Intent d) { if (q == 1 && r == RESULT_OK && d != null && d.getData() != null) startActivity(new Intent(this, TorrentActivity.class).setData(d.getData()).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)); }
    private Dialog sh;
    private void it(LinearLayout l, int ic, String s, final Runnable r) { l.addView(Ui.item(this, ic, s, null, new Runnable() { public void run() { sh.dismiss(); r.run(); } })); }
    private void more(final Loader.Task t) {
        LinearLayout l = Ui.col(this); TextView n = Ui.bold(Ui.tv(this, t.name, 16, Ui.text)); n.setPadding(Ui.dp(20), Ui.dp(4), Ui.dp(20), Ui.dp(8)); l.addView(n); final File f = t.file();
        if (t.bt) it(l, R.drawable.i_folder, "Файлы раздачи", new Runnable() { public void run() { startActivity(new Intent(DownloadsActivity.this, TorrentActivity.class).putExtra("key", t.btKey())); } });
        if (t.state == Loader.DONE && !(t.bt && f.isDirectory())) {
            it(l, R.drawable.i_play_arrow, "Открыть", new Runnable() { public void run() { Dm.openFile(DownloadsActivity.this, t, false); } });
            it(l, R.drawable.i_open_in_new, "Открыть в другом приложении", new Runnable() { public void run() { Dm.openFile(DownloadsActivity.this, t, true); } });
            it(l, R.drawable.i_cloud_upload, "Сохранить в Google Диск", new Runnable() { public void run() { if (f.exists()) Dm.toDrive(DownloadsActivity.this, f); } });
            it(l, R.drawable.i_share, "Поделиться", new Runnable() { public void run() { if (f.exists()) startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType(Net.mimeOf(t.name)).putExtra(Intent.EXTRA_STREAM, Dm.uri(f)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "Поделиться")); } });
            it(l, R.drawable.i_edit, "Переименовать", new Runnable() { public void run() { Ui.input(DownloadsActivity.this, "Новое имя", t.name, "", false, new Ui.Str() { public void str(String s) { File x = Loader.unique(new File(t.dir, Net.clean(s))); if (!s.trim().isEmpty() && t.file().renameTo(x)) { Dm.scan(f, null); t.name = x.getName(); Dm.scan(x, null); Dm.save(); fill(); } } }); } });
        } else if (t.state != Loader.DONE) {
            it(l, R.drawable.i_play_arrow, t.active ? "Пауза" : "Продолжить", new Runnable() { public void run() { if (t.active) Dm.pause(t); else Dm.resume(t); } });
            it(l, R.drawable.i_restart_alt, "Начать заново", new Runnable() { public void run() { new Thread() { public void run() { t.cancel(); for (int i = 0; t.active && i < 100; i++) SystemClock.sleep(100); Loader.clean(t); t.pos = null; t.done = 0; t.segDone = 0; Dm.resume(t); } }.start(); } });
        }
        it(l, R.drawable.i_content_copy, "Копировать ссылку", new Runnable() { public void run() { Ui.copy(DownloadsActivity.this, t.url); } });
        if (t.page.startsWith("http")) it(l, R.drawable.i_public, "Открыть страницу", new Runnable() { public void run() { startActivity(new Intent(DownloadsActivity.this, MainActivity.class).setAction(Intent.ACTION_VIEW).setData(android.net.Uri.parse(t.page))); } });
        it(l, R.drawable.i_close, "Убрать из списка", new Runnable() { public void run() { Dm.remove(t, false); fill(); } });
        if (t.state == Loader.DONE || t.bt) it(l, R.drawable.i_delete, t.bt ? "Удалить вместе с файлами" : "Удалить файл", new Runnable() { public void run() { Ui.confirm(DownloadsActivity.this, "Удалить файл?", t.name, "Удалить", new Runnable() { public void run() { Dm.remove(t, true); fill(); } }); } });
        sh = Ui.sheet(this, l);
    }
    private void menu() {
        Ui.choose(this, "Загрузки", new String[]{"Приостановить все", "Продолжить все", "Убрать готовые из списка", "Настройки загрузок", "Открыть .torrent файл"}, new Ui.Pick() { public void pick(int i) {
            if (i == 4) { try { startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), 1); } catch (Exception e) { Ui.toast(DownloadsActivity.this, "Нет приложения для выбора файла"); } return; }
            if (i == 3) { startActivity(new Intent(DownloadsActivity.this, SettingsActivity.class).putExtra("p", "down")); return; }
            for (Loader.Task t : Dm.all()) { if (i == 0) Dm.pause(t); if (i == 1 && !t.active && (t.state == Loader.PAUSE || t.state == Loader.FAIL)) Dm.resume(t); if (i == 2 && t.state == Loader.DONE) Dm.remove(t, false); } fill();
        } });
    }
    private void addLink() { Ui.input(this, "Ссылка, magnet или .torrent", "", "https:// или magnet:", false, new Ui.Str() { public void str(String s) { s = s.trim(); if (s.startsWith("magnet:") || s.matches("(?i)^https?://.*\\.torrent(\\?.*)?$")) { startActivity(new Intent(DownloadsActivity.this, TorrentActivity.class).putExtra("url", s)); return; } if (!s.startsWith("http")) { Ui.toast(DownloadsActivity.this, "Нужна ссылка http или https"); return; } boolean hls = s.matches("(?i).*\\.m3u8(\\?.*)?$"); Dm.add(new Intent().putExtra("url", s).putExtra("hls", hls).putExtra("name", hls ? "video " + new java.text.SimpleDateFormat("dd.MM HH-mm").format(new Date()) : Net.fileName(s, null, null)).putExtra("ua", MainActivity.uaMobile(DownloadsActivity.this))); WorkService.start(DownloadsActivity.this); } }); }
}
