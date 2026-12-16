package app.parus;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;

/** Раздача: список файлов, выбор, скачивание и просмотр во время загрузки. */
public class TorrentActivity extends Activity {
    private final Handler h = new Handler(Looper.getMainLooper()); private LinearLayout body, foot; private TextView head, info; private ProgressBar bar; private Bt.Swarm s; private Bt.Meta meta; private String key, src = ""; private boolean[] sel; private boolean mine, asked; private File dir; private final ArrayList<TextView> subs = new ArrayList<TextView>(); private int wait = -1; private String fail;
    private final Runnable tick = new Runnable() { public void run() { tick(); h.postDelayed(this, 700); } };

    @Override protected void onCreate(Bundle b) {
        Ui.apply(this); super.onCreate(b); Ui.bars(this); LinearLayout r = Ui.col(this); r.setFitsSystemWindows(true); r.setBackgroundColor(Ui.bg); r.addView(Ui.header(this, "Торрент")); head = Ui.bold(Ui.tv(this, "Получаем сведения о раздаче…", 18, Ui.text)); head.setPadding(Ui.dp(20), Ui.dp(2), Ui.dp(20), 0); r.addView(head); info = Ui.tv(this, "", 13.5f, Ui.sub); info.setPadding(Ui.dp(20), Ui.dp(4), Ui.dp(20), Ui.dp(8)); r.addView(info); bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal); bar.setProgressTintList(android.content.res.ColorStateList.valueOf(Ui.accent)); bar.setIndeterminate(true); r.addView(bar, Ui.lpm(-1, Ui.dp(6), 0, 20, 0, 20, 8));
        ScrollView sv = new ScrollView(this); body = Ui.col(this); sv.addView(body); r.addView(sv, Ui.lp(-1, 0, 1)); foot = Ui.row(this); foot.setPadding(Ui.dp(16), Ui.dp(10), Ui.dp(16), Ui.dp(12)); r.addView(foot); setContentView(r); perm(); load(getIntent());
    }
    private void perm() { if (checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE, Manifest.permission.READ_EXTERNAL_STORAGE}, 1); }
    private void load(final Intent i) {
        key = i.getStringExtra("key"); if (key != null) { Loader.Task t = Dm.torrent(key); dir = t != null ? new File(t.dir) : Dm.folder(this); s = Bt.live.get(key); File f = new File(new File(Dm.btDir(this), key), "meta.torrent"); try { if (s == null) { if (f.exists()) s = new Bt.Swarm(Bt.torrent(Net.read(new FileInputStream(f), 32 << 20)), dir, Dm.btDir(this)); else if (t != null) s = new Bt.Swarm(Bt.magnet(t.url), dir, Dm.btDir(this)); } } catch (Exception e) { error(e.getMessage()); } return; }
        final Uri u = i.getData(); final String x = i.getStringExtra("url") != null ? i.getStringExtra("url") : u != null ? u.toString() : ""; src = x;
        new Thread() { public void run() { try { final Bt.Meta m; if (x.startsWith("magnet:")) m = Bt.magnet(x); else { byte[] b; if (x.startsWith("http")) { Net.Hdr hd = new Net.Hdr(); hd.ua = Dm.s(i, "ua"); hd.referer = Dm.s(i, "referer"); hd.cookie = Dm.s(i, "cookie"); hd.cookieHost = FilterEngine.host(x); java.net.HttpURLConnection c = Net.open(x, hd, null); if (c.getResponseCode() >= 400) throw new IOException("Сервер ответил " + c.getResponseCode()); b = Net.read(c.getInputStream(), 32 << 20); } else b = Net.read(getContentResolver().openInputStream(u), 32 << 20); m = Bt.torrent(b); } h.post(new Runnable() { public void run() { begin(m); } }); } catch (final Exception e) { h.post(new Runnable() { public void run() { error(e.getMessage()); } }); } } }.start();
    }
    private void begin(Bt.Meta m) { key = Bt.hex(m.hash); Loader.Task t = Dm.torrent(key); dir = t != null ? new File(t.dir) : Dm.folder(this); s = Bt.live.get(key); if (s == null) s = new Bt.Swarm(m, dir, Dm.btDir(this)); if (s.meta == null && !s.run) { Dm.conf(); mine = true; s.start(); } if (!m.name.isEmpty() && s.meta == null) head.setText(m.name); tick(); }
    private void error(String m) { fail = m == null ? "Не удалось открыть торрент" : m; head.setText("Не получилось"); info.setText(fail); bar.setVisibility(View.GONE); }

    private void list() {
        meta = s.meta; head.setText(meta.name); bar.setIndeterminate(false); int n = meta.files.size(); sel = new boolean[n]; Loader.Task t = Dm.torrent(key); for (int i = 0; i < n; i++) sel[i] = meta.files.get(i).path != null && meta.files.get(i).want; body.removeAllViews(); subs.clear();
        if (n > 1) { LinearLayout a = Ui.row(this); a.setPadding(Ui.dp(16), 0, Ui.dp(16), Ui.dp(4)); a.addView(Ui.button(this, "Выбрать все", false, new Runnable() { public void run() { all(true); } }), Ui.lpm(-2, -2, 0, 0, 0, 8, 0)); a.addView(Ui.button(this, "Снять все", false, new Runnable() { public void run() { all(false); } })); body.addView(a); }
        Integer[] o = new Integer[n]; for (int i = 0; i < n; i++) o[i] = i; Arrays.sort(o, new Comparator<Integer>() { public int compare(Integer a, Integer b) { return nat(meta.files.get(a).path, meta.files.get(b).path); } }); for (int i = 0; i < n; i++) subs.add(null);
        int shown = 0; for (final int i : o) { final Bt.F f = meta.files.get(i); if (f.path == null || shown++ > 1500) continue; LinearLayout r = Ui.row(this); r.setBackground(Ui.circle2()); r.setPadding(Ui.dp(12), Ui.dp(6), Ui.dp(8), Ui.dp(6)); final CheckBox c = new CheckBox(this); c.setButtonTintList(android.content.res.ColorStateList.valueOf(Ui.accent)); c.setChecked(sel[i]); c.setClickable(false); c.setTag(i); r.addView(c); LinearLayout v = Ui.col(this); TextView nm = Ui.tv(this, f.path, 14.5f, Ui.text); nm.setMaxLines(3); v.addView(nm); TextView st = Ui.tv(this, Ui.size(f.len), 12.5f, Ui.sub); subs.set(i, st); v.addView(st); r.addView(v, Ui.lpm(0, -2, 1, 6, 0, 6, 0)); final boolean media = Dm.isMedia(f.path, ""); ImageView p = Ui.btn(this, media ? R.drawable.i_play_arrow : R.drawable.i_open_in_new, media ? "Смотреть" : "Открыть", new Runnable() { public void run() { open(i); } }); if (media) p.setImageDrawable(Ui.icon(this, R.drawable.i_play_arrow, Ui.accent)); r.addView(p, Ui.lp(Ui.dp(46), Ui.dp(46), 0)); r.setOnClickListener(Ui.on(new Runnable() { public void run() { sel[i] = !sel[i]; c.setChecked(sel[i]); foot(); } })); body.addView(r); }
        foot();
    }
    /** Порядок как у людей: серия 2 раньше серии 10. */
    static int nat(String a, String b) { if (a == null || b == null) return a == b ? 0 : a == null ? 1 : -1; a = a.toLowerCase(); b = b.toLowerCase(); int i = 0, j = 0; while (i < a.length() && j < b.length()) { char x = a.charAt(i), y = b.charAt(j); if (Character.isDigit(x) && Character.isDigit(y)) { int p = i, q = j; while (i < a.length() && Character.isDigit(a.charAt(i))) i++; while (j < b.length() && Character.isDigit(b.charAt(j))) j++; int c = new java.math.BigInteger(a.substring(p, i)).compareTo(new java.math.BigInteger(b.substring(q, j))); if (c != 0) return c; } else { if (x != y) return x - y; i++; j++; } } return (a.length() - i) - (b.length() - j); }
    private void all(boolean v) { for (int i = 0; i < sel.length; i++) sel[i] = v && meta.files.get(i).path != null; for (int i = 0; i < body.getChildCount(); i++) { View x = ((ViewGroup) body.getChildAt(i)).getChildAt(0); if (x instanceof CheckBox) ((CheckBox) x).setChecked(v); } foot(); }
    private long chosen() { long n = 0; for (int i = 0; i < sel.length; i++) if (sel[i]) n += meta.files.get(i).len; return n; }
    private void foot() {
        foot.removeAllViews(); Loader.Task t = Dm.torrent(key); boolean run = t != null && (t.active || t.state == Loader.WAIT); boolean same = t != null; if (same) for (int i = 0; i < sel.length; i++) if (meta.files.get(i).path != null && sel[i] != meta.files.get(i).want) same = false; final int v = best();
        String l = run && same ? "Пауза" : t != null && t.state == Loader.DONE && same ? "Всё скачано" : "Скачать " + Ui.size(chosen()); final boolean ps = run && same, dn = l.equals("Всё скачано"); Button b = Ui.button(this, l, !ps && !dn, new Runnable() { public void run() { if (dn) return; if (ps) { Dm.pause(Dm.torrent(key)); h.postDelayed(new Runnable() { public void run() { foot(); } }, 600); } else go(-1); } }); b.setTextSize(15); foot.addView(b, Ui.lpm(0, Ui.dp(50), 1, 0, 0, v >= 0 ? 8 : 0, 0)); if (v >= 0) { Button w = Ui.button(this, "▶  Смотреть", ps || dn, new Runnable() { public void run() { open(v); } }); w.setTextSize(15); foot.addView(w, Ui.lp(0, Ui.dp(50), 1)); }
    }
    private int best() { int b = -1; for (int i = 0; i < meta.files.size(); i++) { Bt.F f = meta.files.get(i); if (f.path != null && Dm.isMedia(f.path, "") && (b < 0 || f.len > meta.files.get(b).len)) b = i; } return b; }
    /** Поставить в загрузку выбранное; extra добавляется к выбору. */
    private boolean go(int extra) {
        if (extra >= 0) { Loader.Task t = Dm.torrent(key); if (t == null) Arrays.fill(sel, false); else for (int i = 0; i < sel.length; i++) sel[i] = meta.files.get(i).want && meta.files.get(i).path != null; sel[extra] = true; } if (chosen() == 0) { Ui.toast(this, "Выберите хотя бы один файл"); return false; }
        StringBuilder w = new StringBuilder(); for (int i = 0; i < sel.length; i++) if (sel[i]) w.append(w.length() > 0 ? "," : "").append(i); s.select(sel); s.save(); s.download(true); mine = false; Loader.Task t = Dm.torrent(key); if (t != null && t.active) { t.want = w.toString(); t.total = s.need(); Dm.save(); } else Dm.addTorrent(key, meta.name, src.startsWith("magnet:") ? src : "magnet:?xt=urn:btih:" + key, w.toString(), dir); Ui.toast(this, "Загрузка началась"); if (extra >= 0) list(); else foot(); return true;
    }
    private void open(int i) {
        Bt.F f = meta.files.get(i); File x = s.file(i); boolean ready = s.percent(i) == 100 && x.exists(); if (ready) { if (Dm.isMedia(f.path, "")) startActivity(new Intent(this, PlayerActivity.class).putExtra("url", x.getPath()).putExtra("title", x.getName())); else try { startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(Dm.uri(x), Net.mimeOf(x.getName())).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)); } catch (Exception e) { Ui.toast(this, "Нет приложения для такого файла"); } return; }
        if (!Dm.isMedia(f.path, "")) { Ui.toast(this, "Файл ещё не скачан"); return; } Loader.Task t = Dm.torrent(key); if (t == null || !f.want || !(t.active || t.state == Loader.WAIT)) if (!go(i)) return; wait = i; Ui.toast(this, "Готовим просмотр…"); watch();
    }
    private void watch() { if (wait < 0) return; Bt.Swarm l = Bt.live.get(key); if (l == null || l.meta == null || !l.meta.files.get(wait).want) return; s = l; int i = wait; wait = -1; startActivity(new Intent(this, PlayerActivity.class).putExtra("url", "bt:" + key + "/" + i).putExtra("title", new File(l.meta.files.get(i).path).getName())); }

    private void tick() {
        if (fail != null || s == null) return; Bt.Swarm l = Bt.live.get(key); if (l != null) s = l; if (s.meta == null) { info.setText(s.error.isEmpty() ? "Ищем участников: найдено " + s.seen + ", подключено " + s.connected() + (asked ? "" : "\nОбычно это занимает до минуты") : s.error); return; } if (meta == null || meta != s.meta) list(); watch();
        Loader.Task t = Dm.torrent(key); long need = s.need(), done = s.done(); int p = need > 0 ? (int) (done * 100 / need) : 0; bar.setProgress(p); bar.setVisibility(t == null ? View.GONE : View.VISIBLE); info.setText(Ui.size(meta.total) + " · файлов " + meta.files.size() + (t == null ? "" : t.state == Loader.DONE ? " · скачано" : t.state == Loader.FAIL ? "\nОшибка: " + t.error : "\n" + p + "% · " + (l != null && t.active ? Ui.size(l.speed) + "/с · участников " + l.connected() + " из " + l.seen + (l.speed > 1000 && need > done ? " · ещё " + Ui.time((need - done) * 1000 / l.speed) : "") : t.state == Loader.WAIT ? "в очереди" : "пауза"))); for (int i = 0; i < subs.size(); i++) if (subs.get(i) != null) { Bt.F f = meta.files.get(i); int q = f.want && t != null ? s.percent(i) : -1; subs.get(i).setText(Ui.size(f.len) + (q < 0 ? "" : q == 100 ? " · готово" : " · " + q + "%")); } int st = t == null ? -1 : t.active ? 1 : t.state; if (st != last) { last = st; foot(); }
    }
    private int last = -2;
    @Override protected void onResume() { super.onResume(); tick.run(); } @Override protected void onPause() { super.onPause(); h.removeCallbacks(tick); }
    @Override protected void onDestroy() { super.onDestroy(); if (mine && s != null) { final Bt.Swarm x = s; new Thread() { public void run() { x.stop(); if (Dm.torrent(x.key) == null) x.wipe(); } }.start(); } }
}
