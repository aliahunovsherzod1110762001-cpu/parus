package app.parus;

import android.app.*;
import android.content.Intent;
import android.net.Uri;
import android.os.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.regex.*;

/** Закладки и история. */
public class LibraryActivity extends Activity {
    private boolean book; private ArrayList<Object> rows = new ArrayList<Object>(); private BaseAdapter ad; private EditText q; private TextView empty; private String folder = "";
    @Override protected void onCreate(Bundle b) {
        Ui.apply(this); super.onCreate(b); Ui.bars(this); book = getIntent().getBooleanExtra("book", false); LinearLayout r = Ui.col(this); r.setFitsSystemWindows(true); r.setBackgroundColor(Ui.bg);
        LinearLayout hd = Ui.header(this, book ? "Закладки" : "История"); hd.addView(Ui.btn(this, book ? R.drawable.i_more_vert : R.drawable.i_delete, book ? "Ещё" : "Очистить", new Runnable() { public void run() { if (book) menu(); else clear(); } }), Ui.lp(Ui.dp(48), Ui.dp(48), 0)); r.addView(hd);
        q = new EditText(this); q.setHint("Поиск"); q.setSingleLine(true); q.setTextSize(15); q.setTextColor(Ui.text); q.setHintTextColor(Ui.sub); q.setBackground(Ui.round(Ui.pill, 22)); q.setPadding(Ui.dp(18), 0, Ui.dp(18), 0); r.addView(q, Ui.lpm(-1, Ui.dp(44), 0, 14, 2, 14, 8)); q.addTextChangedListener(new TextWatcher() { public void beforeTextChanged(CharSequence a, int x, int y, int z) { } public void onTextChanged(CharSequence a, int x, int y, int z) { fill(); } public void afterTextChanged(Editable e) { } });
        FrameLayout f = new FrameLayout(this); empty = Ui.tv(this, book ? "Закладок пока нет.\nНажмите звёздочку в меню страницы." : "История пуста", 15, Ui.sub); empty.setGravity(Gravity.CENTER); f.addView(empty, new FrameLayout.LayoutParams(-1, -1)); ListView lv = new ListView(this); lv.setDivider(null); lv.setSelector(android.R.color.transparent); f.addView(lv); r.addView(f, Ui.lp(-1, 0, 1)); setContentView(r); r.requestFocus();
        lv.setAdapter(ad = new BaseAdapter() {
            public int getCount() { return rows.size(); } public Object getItem(int i) { return rows.get(i); } public long getItemId(int i) { return i; }
            public View getView(int i, View v, ViewGroup p) {
                final Object o = rows.get(i);
                if (o instanceof String) { final String s = (String) o; if (s.startsWith("\u0001")) return Ui.item(LibraryActivity.this, R.drawable.i_folder, s.substring(1), null, new Runnable() { public void run() { folder = s.equals("\u0001..") ? "" : s.substring(1); fill(); } }); TextView t = Ui.bold(Ui.tv(LibraryActivity.this, s, 13.5f, Ui.accent)); t.setPadding(Ui.dp(20), Ui.dp(14), Ui.dp(20), Ui.dp(6)); return t; }
                final Db.Item d = (Db.Item) o; LinearLayout l = Ui.row(LibraryActivity.this); l.setBackground(Ui.circle2()); l.setPadding(Ui.dp(20), Ui.dp(8), Ui.dp(4), Ui.dp(8)); TextView ic = Ui.bold(Ui.tv(LibraryActivity.this, MainActivity.letter(d.url), 15, Ui.accent)); ic.setGravity(Gravity.CENTER); ic.setBackground(Ui.round(Ui.pill, 18)); l.addView(ic, Ui.lpm(Ui.dp(36), Ui.dp(36), 0, 0, 0, 14, 0)); LinearLayout c = Ui.col(LibraryActivity.this); c.addView(Ui.one(Ui.tv(LibraryActivity.this, d.title, 15, Ui.text))); c.addView(Ui.one(Ui.tv(LibraryActivity.this, (book ? "" : new SimpleDateFormat("HH:mm").format(new Date(d.t)) + " · ") + d.url.replaceFirst("^https?://(www\\.)?", ""), 12.5f, Ui.sub))); l.addView(c, Ui.lp(0, -2, 1));
                l.addView(Ui.btn(LibraryActivity.this, book ? R.drawable.i_more_vert : R.drawable.i_close, book ? "Ещё" : "Удалить", new Runnable() { public void run() { if (book) edit(d); else { Db.get().del(false, d.url); fill(); } } }), Ui.lp(Ui.dp(44), Ui.dp(44), 0)); l.setOnClickListener(Ui.on(new Runnable() { public void run() { open(d.url, false); } })); l.setOnLongClickListener(new View.OnLongClickListener() { public boolean onLongClick(View x) { Ui.choose(LibraryActivity.this, d.title, new String[]{"Открыть в новой вкладке", "Копировать ссылку", "Поделиться"}, new Ui.Pick() { public void pick(int k) { if (k == 0) open(d.url, true); if (k == 1) Ui.copy(LibraryActivity.this, d.url); if (k == 2) Ui.share(LibraryActivity.this, d.url); } }); return true; } }); return l;
            }
        }); fill();
    }
    private void open(String u, boolean nt) { if (getCallingActivity() == null) { startActivity(new Intent(this, MainActivity.class).setAction(Intent.ACTION_VIEW).setData(Uri.parse(u))); finish(); return; } setResult(RESULT_OK, new Intent().putExtra("url", u).putExtra("new", nt)); finish(); }
    private void fill() {
        String s = q.getText().toString().trim(); ArrayList<Object> r = new ArrayList<Object>(); ArrayList<Db.Item> l = Db.get().query(book, s.isEmpty() ? null : s, book ? 5000 : 800);
        if (book) { if (s.isEmpty()) { if (folder.isEmpty()) { TreeSet<String> f = new TreeSet<String>(); for (Db.Item x : l) if (!x.folder.isEmpty()) f.add(x.folder); for (String x : f) r.add("\u0001" + x); } else { r.add("\u0001.."); r.add(folder); } } for (Db.Item x : l) if (!s.isEmpty() || x.folder.equals(folder)) r.add(x); }
        else { String last = ""; SimpleDateFormat f = new SimpleDateFormat("d MMMM, EEEE", Ui.Locale()); if (!s.isEmpty()) Collections.sort(l, new Comparator<Db.Item>() { public int compare(Db.Item a, Db.Item b) { return Long.compare(b.t, a.t); } }); for (Db.Item x : l) { String d = android.text.format.DateUtils.isToday(x.t) ? "Сегодня" : f.format(new Date(x.t)); if (!d.equals(last)) { r.add(d); last = d; } r.add(x); } }
        rows = r; ad.notifyDataSetChanged(); empty.setVisibility(r.isEmpty() ? View.VISIBLE : View.GONE);
    }
    private void edit(final Db.Item d) { Ui.choose(this, d.title, new String[]{"Открыть в новой вкладке", "Изменить название", "Переместить в папку", "Копировать ссылку", "Удалить"}, new Ui.Pick() { public void pick(int k) {
        if (k == 0) open(d.url, true); if (k == 3) Ui.copy(LibraryActivity.this, d.url); if (k == 4) { Db.get().del(true, d.url); fill(); }
        if (k == 1) Ui.input(LibraryActivity.this, "Название", d.title, "", false, new Ui.Str() { public void str(String s) { Db.get().mark(d.url, s, d.folder); fill(); } });
        if (k == 2) Ui.input(LibraryActivity.this, "Папка (пусто = без папки)", d.folder, "Например, Фильмы", false, new Ui.Str() { public void str(String s) { Db.get().mark(d.url, d.title, s.trim()); fill(); } });
    } }); }
    private void clear() { final long[] t = {3600000L, 86400000L, 7 * 86400000L, 0}; Ui.choose(this, "Очистить историю", new String[]{"За последний час", "За сутки", "За неделю", "За всё время"}, new Ui.Pick() { public void pick(int i) { Db.get().clearHistory(t[i] == 0 ? 0 : System.currentTimeMillis() - t[i]); fill(); } }); }
    private void menu() { Ui.choose(this, "Закладки", new String[]{"Сохранить копию (телефон или Google Диск)", "Загрузить из копии или из Chrome (html)"}, new Ui.Pick() { public void pick(int i) { try { if (i == 0) startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("text/html").putExtra(Intent.EXTRA_TITLE, "parus-bookmarks.html"), 1); else startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), 2); } catch (Exception e) { Ui.toast(LibraryActivity.this, "Нет приложения для выбора файла"); } } }); }
    @Override protected void onActivityResult(int rq, int rs, Intent i) {
        if (rs != RESULT_OK || i == null || i.getData() == null) return;
        try {
            if (rq == 1) { StringBuilder s = new StringBuilder("<!DOCTYPE NETSCAPE-Bookmark-file-1>\n<META HTTP-EQUIV=\"Content-Type\" CONTENT=\"text/html; charset=UTF-8\">\n<DL><p>\n"); TreeMap<String, ArrayList<Db.Item>> m = new TreeMap<String, ArrayList<Db.Item>>(); for (Db.Item d : Db.get().query(true, null, 100000)) { if (!m.containsKey(d.folder)) m.put(d.folder, new ArrayList<Db.Item>()); m.get(d.folder).add(d); } for (Map.Entry<String, ArrayList<Db.Item>> e : m.entrySet()) { if (!e.getKey().isEmpty()) s.append("<DT><H3>").append(TextUtils.htmlEncode(e.getKey())).append("</H3>\n<DL><p>\n"); for (Db.Item d : e.getValue()) s.append("<DT><A HREF=\"").append(TextUtils.htmlEncode(d.url)).append("\">").append(TextUtils.htmlEncode(d.title)).append("</A>\n"); if (!e.getKey().isEmpty()) s.append("</DL><p>\n"); } s.append("</DL><p>\n"); OutputStream o = getContentResolver().openOutputStream(i.getData()); o.write(s.toString().getBytes("UTF-8")); o.close(); Ui.toast(this, "Копия сохранена"); }
            else { String s = new String(Net.read(getContentResolver().openInputStream(i.getData()), 32 << 20), "UTF-8"); Matcher m = Pattern.compile("<H3[^>]*>(.*?)</H3>|<A[^>]*HREF=\"([^\"]+)\"[^>]*>(.*?)</A>|</DL>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL).matcher(s); ArrayList<String> st = new ArrayList<String>(); int n = 0; while (m.find()) { if (m.group(1) != null) st.add(Html.fromHtml(m.group(1)).toString()); else if (m.group(2) != null) { if (m.group(2).startsWith("http")) { Db.get().mark(Html.fromHtml(m.group(2)).toString(), Html.fromHtml(m.group(3)).toString(), st.isEmpty() ? "" : st.get(st.size() - 1)); n++; } } else if (!st.isEmpty()) st.remove(st.size() - 1); } Ui.toast(this, "Добавлено закладок: " + n); fill(); }
        } catch (Exception e) { Ui.toast(this, "Не получилось: " + e.getMessage()); }
    }
    @Override public void onBackPressed() { if (book && !folder.isEmpty()) { folder = ""; fill(); } else super.onBackPressed(); }
}
