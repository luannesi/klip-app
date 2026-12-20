package br.luan.coletas;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import java.io.*;
public class Imagens extends ContentProvider {
  public boolean onCreate() { return true; }
  public ParcelFileDescriptor openFile(Uri u, String modo) throws FileNotFoundException {
    String n = u.getLastPathSegment();
    if (n == null || !n.matches("print_\\d+\\.jpg")) throw new FileNotFoundException();
    return ParcelFileDescriptor.open(new File(getContext().getFilesDir(), n), ParcelFileDescriptor.MODE_READ_ONLY);
  }
  public String getType(Uri u) { return "image/jpeg"; }
  public Cursor query(Uri u, String[] p, String s, String[] a, String o) { return null; }
  public Uri insert(Uri u, ContentValues v) { return null; }
  public int delete(Uri u, String s, String[] a) { return 0; }
  public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}
