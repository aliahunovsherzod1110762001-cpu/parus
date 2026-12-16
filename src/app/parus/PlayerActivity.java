package app.parus;

import android.app.Activity;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.Color;
import android.net.Uri;
import android.os.*;
import android.view.*;
import java.io.File;
import java.util.*;

/** Скачанные файлы и видео из других приложений. Вид тот же, что у плеера на странице. */
public class PlayerActivity extends Activity implements Pv.Host {
    static PlayerActivity me; private Pv v; private String url, title; private Uri data; private ArrayList<String> queue; private BroadcastReceiver rec;
    @Override protected void onCreate(Bundle b) {
        setTheme(android.R.style.Theme_Material_NoActionBar); super.onCreate(b); Ui.init(this); me = this; getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.BLACK)); getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN); setVolumeControlStream(3); Ui.cutout(this, true); rec = Pv.receiver(this); load(getIntent());
    }
    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); if (i.getBooleanExtra("back", false)) return; load(i); }
    private void load(Intent i) {
        url = i.getStringExtra("url"); title = i.getStringExtra("title"); queue = i.getStringArrayListExtra("queue"); data = url == null ? i.getData() : null; if (data != null && "file".equals(data.getScheme())) { url = data.getPath(); data = null; } if (url == null && data == null) { finish(); return; } if (title == null || title.isEmpty()) title = data != null ? name(data) : new File(url).getName(); play();
    }
    private String name(Uri u) { try { android.database.Cursor c = getContentResolver().query(u, new String[]{"_display_name"}, null, null, null); try { if (c.moveToFirst()) return c.getString(0); } finally { c.close(); } } catch (Exception ignored) { } return "Видео"; }
    private void play() {
        if (v != null) v.release(); String k = Long.toHexString(FilterEngine.h64(data != null ? data.toString() : url)); v = new Pv(this, new Eng(this, url, data, Eng.AUTO, null, Pv.saved(this, k), true), this, true); v.key = k; v.title(title); v.buttons(false, false); setContentView(v); v.full(true); ui();
        if (url != null && !url.startsWith("bt:")) for (String e : new String[]{".srt", ".vtt"}) { int d = url.lastIndexOf('.'); File f = new File((d > 0 ? url.substring(0, d) : url) + e); if (f.exists()) { v.parseSub(App.read(f)); break; } }
    }
    private void ui() { getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION); }
    @Override public void onWindowFocusChanged(boolean f) { super.onWindowFocusChanged(f); if (f) ui(); }
    public void full(boolean on) { if (!on) finish(); } public void site() { } public void download() { } public void exit() { finish(); } public boolean hasNext() { return queue != null && queue.size() > 1; }
    public boolean next(int d) { if (queue == null) return false; int i = queue.indexOf(url) + d; if (i < 0 || i >= queue.size()) return false; url = queue.get(i); title = new File(url).getName(); play(); return true; }
    public void error(String m) { if (m == null) play(); else v.showError(m, new Runnable() { public void run() { play(); } }); } public void done() { if (P.b("pNext")) next(1); }
    public void subs() { try { startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), 7); } catch (Exception ignored) { } }
    public void external() { if (url != null && url.startsWith("bt:")) { v.say("Откроется после загрузки файла"); return; } try { if (v.c.playing()) v.toggle(); startActivity(Intent.createChooser(new Intent(Intent.ACTION_VIEW).setDataAndType(data != null ? data : Dm.uri(new File(url)), "video/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "Открыть в")); } catch (Exception e) { Ui.toast(this, "Нет другого плеера"); } }
    public void drag(float dy, float vy) { }
    @Override protected void onActivityResult(int q, int r, Intent d) { if (q == 7 && r == RESULT_OK && d != null && v != null) v.subFile(d.getData()); }
    @Override protected void onUserLeaveHint() { if (v != null && P.b("pPip") && !P.b("pBg") && v.c.playing() && v.c.w > 0 && !isFinishing()) v.goPip(); }
    public void onPictureInPictureModeChanged(boolean in, Configuration c) { if (v != null) v.pip(in); }
    @Override protected void onStart() { super.onStart(); if (WorkService.playing) { WorkService.playing = false; WorkService.kick(); } }
    @Override protected void onStop() { super.onStop(); if (v == null || isFinishing()) return; v.save(); if (P.b("pBg") && v.c.playing() && !v.pip) { WorkService.playTitle = title; WorkService.main = false; WorkService.playing = true; WorkService.start(this); } else if (v.c.playing()) v.toggle(); }
    void finishAll() { finish(); }
    @Override protected void onDestroy() { super.onDestroy(); if (v != null) v.release(); try { unregisterReceiver(rec); } catch (Exception ignored) { } if (me == this) me = null; if (WorkService.playing && !WorkService.main) { WorkService.playing = false; WorkService.kick(); } }
    @Override public boolean onKeyDown(int k, KeyEvent e) { return v != null && v.key(k) || super.onKeyDown(k, e); }
    @Override public void onBackPressed() { if (v == null || !v.back()) finish(); }
}
