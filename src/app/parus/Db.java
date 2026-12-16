package app.parus;

import android.content.*;
import android.database.Cursor;
import android.database.sqlite.*;
import java.util.*;

/** История и закладки. */
class Db extends SQLiteOpenHelper {
    private static Db i; static synchronized Db get() { if (i == null) i = new Db(App.me); return i; }
    Db(Context c) { super(c, "browser.db", null, 1); }
    @Override public void onCreate(SQLiteDatabase d) { d.execSQL("create table h(url text primary key,title text,t integer,n integer)"); d.execSQL("create index ht on h(t)"); d.execSQL("create table b(url text primary key,title text,f text,t integer)"); }
    @Override public void onUpgrade(SQLiteDatabase d, int a, int b) { }
    static class Item { String url, title, folder = ""; long t; Item(String u, String n, long t) { url = u; title = n == null || n.isEmpty() ? u : n; this.t = t; } }

    void visit(String url, String title) {
        if (App.incognito || P.b("noHist") || !url.startsWith("http")) return;
        try { SQLiteDatabase d = getWritableDatabase(); ContentValues v = new ContentValues(); v.put("t", System.currentTimeMillis()); if (title != null && !title.isEmpty()) v.put("title", title); if (d.update("h", v, "url=?", new String[]{url}) == 0) { v.put("url", url); v.put("n", 1); d.insert("h", null, v); d.execSQL("delete from h where t<" + (System.currentTimeMillis() - 180L * 86400000)); } else d.execSQL("update h set n=n+1 where url=?", new Object[]{url}); } catch (Exception ignored) { }
    }
    void title(String url, String title) { if (App.incognito) return; try { ContentValues v = new ContentValues(); v.put("title", title); getWritableDatabase().update("h", v, "url=?", new String[]{url}); } catch (Exception ignored) { } }
    ArrayList<Item> query(boolean book, String q, int lim) {
        ArrayList<Item> l = new ArrayList<Item>(); Cursor c = null;
        try { String like = "%" + (q == null ? "" : q) + "%"; c = getReadableDatabase().rawQuery("select url,title,t" + (book ? ",f" : "") + " from " + (book ? "b" : "h") + " where url like ? or title like ? order by " + (q != null && !book ? "n desc," : "") + "t desc limit " + lim, new String[]{like, like}); while (c.moveToNext()) { Item x = new Item(c.getString(0), c.getString(1), c.getLong(2)); if (book && c.getString(3) != null) x.folder = c.getString(3); l.add(x); } } catch (Exception ignored) { } finally { if (c != null) c.close(); } return l;
    }
    boolean marked(String u) { try { return android.database.DatabaseUtils.longForQuery(getReadableDatabase(), "select count(*) from b where url=?", new String[]{u}) > 0; } catch (Exception e) { return false; } }
    void mark(String u, String t, String f) { ContentValues v = new ContentValues(); v.put("url", u); v.put("title", t); v.put("f", f); v.put("t", System.currentTimeMillis()); getWritableDatabase().insertWithOnConflict("b", null, v, SQLiteDatabase.CONFLICT_REPLACE); }
    void del(boolean book, String u) { getWritableDatabase().delete(book ? "b" : "h", "url=?", new String[]{u}); }
    void clearHistory(long since) { getWritableDatabase().delete("h", "t>=?", new String[]{"" + since}); }
}
