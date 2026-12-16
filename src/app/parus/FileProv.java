package app.parus;

import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.*;

/** Отдаёт файл другому приложению только по явно выданному разрешению. */
public class FileProv extends ContentProvider {
    private File f(Uri u) throws FileNotFoundException { try { return new File(new String(android.util.Base64.decode(u.getPathSegments().get(0), android.util.Base64.URL_SAFE))); } catch (Exception e) { throw new FileNotFoundException(); } }
    @Override public boolean onCreate() { return true; }
    @Override public Cursor query(Uri u, String[] p, String s, String[] a, String o) {
        if (p == null) p = new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE}; MatrixCursor c = new MatrixCursor(p); Object[] r = new Object[p.length];
        try { File f = f(u); for (int i = 0; i < p.length; i++) r[i] = p[i].equals(OpenableColumns.DISPLAY_NAME) ? f.getName() : p[i].equals(OpenableColumns.SIZE) ? (Object) f.length() : null; c.addRow(r); } catch (FileNotFoundException ignored) { } return c;
    }
    @Override public String getType(Uri u) { return Net.mimeOf(String.valueOf(u.getLastPathSegment())); }
    @Override public ParcelFileDescriptor openFile(Uri u, String m) throws FileNotFoundException { return ParcelFileDescriptor.open(f(u), ParcelFileDescriptor.MODE_READ_ONLY); }
    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public int delete(Uri u, String s, String[] a) { return 0; }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}
