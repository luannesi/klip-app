package br.luan.coletas;
import android.content.*;
import android.database.Cursor;
import android.database.sqlite.*;
import java.util.*;
public class Db extends SQLiteOpenHelper {
  static class Item { String id, plataforma, url, imagem, texto, nota; long ts; boolean enviado; }
  private static Db d;
  static synchronized Db de(Context c) { if (d == null) d = new Db(c.getApplicationContext()); return d; }
  private Db(Context c) { super(c, "coletas.db", null, 3); }
  public void onCreate(SQLiteDatabase b) { b.execSQL("create table c(id text primary key, ts integer, plataforma text, url text, imagem text, enviado integer default 0, texto text, nota text)"); }
  public void onUpgrade(SQLiteDatabase b, int a, int n) { if (a < 2) b.execSQL("alter table c add column texto text"); if (a < 3) b.execSQL("alter table c add column nota text"); }
  void inserir(Item i) {
    ContentValues v = new ContentValues();
    v.put("id", i.id); v.put("ts", i.ts); v.put("plataforma", i.plataforma); v.put("url", i.url); v.put("imagem", i.imagem); v.put("texto", i.texto); v.put("nota", i.nota);
    getWritableDatabase().insert("c", null, v);
  }
  List<Item> listar(String onde, String[] args, String ordem) {
    List<Item> l = new ArrayList<Item>();
    Cursor c = getReadableDatabase().query("c", new String[]{"id","ts","plataforma","url","imagem","enviado","texto","nota"}, onde, args, null, null, ordem);
    while (c.moveToNext()) {
      Item i = new Item();
      i.id = c.getString(0); i.ts = c.getLong(1); i.plataforma = c.getString(2); i.url = c.getString(3); i.imagem = c.getString(4); i.enviado = c.getInt(5) == 1; i.texto = c.getString(6); i.nota = c.getString(7);
      l.add(i);
    }
    c.close(); return l;
  }
  List<String> plataformas() {
    List<String> l = new ArrayList<String>();
    Cursor c = getReadableDatabase().rawQuery("select distinct plataforma from c order by 1", null);
    while (c.moveToNext()) l.add(c.getString(0));
    c.close(); return l;
  }
  void enviado(String id) { ContentValues v = new ContentValues(); v.put("enviado", 1); getWritableDatabase().update("c", v, "id=?", new String[]{id}); }
  // Salvar a nota marca a coleta como pendente: o arquivo no repositório é atualizado no próximo envio.
  void nota(String id, String nota) { ContentValues v = new ContentValues(); v.put("nota", nota); v.put("enviado", 0); getWritableDatabase().update("c", v, "id=?", new String[]{id}); }
  void excluir(String id) { getWritableDatabase().delete("c", "id=?", new String[]{id}); }
}
