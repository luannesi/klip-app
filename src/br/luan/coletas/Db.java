package br.luan.coletas;
import android.content.*;
import android.database.Cursor;
import android.database.sqlite.*;
import java.io.File;
import java.util.*;
public class Db extends SQLiteOpenHelper {
  static class Item { String id, plataforma, url, imagem, texto, nota, titulo; long ts, excluido; boolean enviado; }
  private static final String[] COLS = {"id","ts","plataforma","url","imagem","enviado","texto","nota","titulo","excluido"};
  private static Db d;
  static synchronized Db de(Context c) { if (d == null) d = new Db(c.getApplicationContext()); return d; }
  private Db(Context c) { super(c, "coletas.db", null, 4); }
  public void onCreate(SQLiteDatabase b) {
    b.execSQL("create table c(id text primary key, ts integer, plataforma text, url text, imagem text, enviado integer default 0, texto text, nota text, titulo text, excluido integer default 0)");
  }
  public void onUpgrade(SQLiteDatabase b, int a, int n) {
    if (a < 2) b.execSQL("alter table c add column texto text");
    if (a < 3) b.execSQL("alter table c add column nota text");
    if (a < 4) { b.execSQL("alter table c add column titulo text"); b.execSQL("alter table c add column excluido integer default 0"); }
  }
  static long inicioHoje() {
    Calendar c = Calendar.getInstance(); c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
    return c.getTimeInMillis();
  }
  void inserir(Item i) {
    ContentValues v = new ContentValues();
    v.put("id", i.id); v.put("ts", i.ts); v.put("plataforma", i.plataforma); v.put("url", i.url); v.put("imagem", i.imagem); v.put("texto", i.texto); v.put("nota", i.nota);
    getWritableDatabase().insert("c", null, v);
  }
  private List<Item> consulta(String onde, String[] args, String ordem) {
    List<Item> l = new ArrayList<Item>();
    Cursor c = getReadableDatabase().query("c", COLS, onde, args, null, null, ordem);
    while (c.moveToNext()) {
      Item i = new Item();
      i.id = c.getString(0); i.ts = c.getLong(1); i.plataforma = c.getString(2); i.url = c.getString(3); i.imagem = c.getString(4);
      i.enviado = c.getInt(5) == 1; i.texto = c.getString(6); i.nota = c.getString(7); i.titulo = c.getString(8); i.excluido = c.getLong(9);
      l.add(i);
    }
    c.close(); return l;
  }
  // Lista só as coletas fora da lixeira.
  List<Item> listar(String onde, String[] args, String ordem) { return consulta(onde == null ? "excluido=0" : "(" + onde + ") and excluido=0", args, ordem); }
  List<Item> lixeira() { return consulta("excluido>0", null, "excluido desc"); }
  List<String> plataformas() {
    List<String> l = new ArrayList<String>();
    Cursor c = getReadableDatabase().rawQuery("select distinct plataforma from c where excluido=0 order by 1", null);
    while (c.moveToNext()) l.add(c.getString(0));
    c.close(); return l;
  }
  boolean existeUrlHoje(String url) {
    Cursor c = getReadableDatabase().rawQuery("select 1 from c where url=? and ts>=? and excluido=0 limit 1", new String[]{url, String.valueOf(inicioHoje())});
    boolean e = c.moveToFirst(); c.close(); return e;
  }
  void enviado(String id) { ContentValues v = new ContentValues(); v.put("enviado", 1); getWritableDatabase().update("c", v, "id=?", new String[]{id}); }
  void titulo(String id, String t) { ContentValues v = new ContentValues(); v.put("titulo", t); getWritableDatabase().update("c", v, "id=?", new String[]{id}); }
  // Salvar a nota marca a coleta como pendente: o arquivo no repositório é atualizado no próximo envio.
  void nota(String id, String nota) { ContentValues v = new ContentValues(); v.put("nota", nota); v.put("enviado", 0); getWritableDatabase().update("c", v, "id=?", new String[]{id}); }
  void paraLixeira(String id) { ContentValues v = new ContentValues(); v.put("excluido", System.currentTimeMillis()); getWritableDatabase().update("c", v, "id=?", new String[]{id}); }
  void restaurar(String id) { ContentValues v = new ContentValues(); v.put("excluido", 0); getWritableDatabase().update("c", v, "id=?", new String[]{id}); }
  void apagar(Item i) { if (i.imagem != null) new File(i.imagem).delete(); getWritableDatabase().delete("c", "id=?", new String[]{i.id}); }
  // Apaga de vez (e os prints) o que foi para a lixeira antes do limite.
  void purgar(long limite) {
    for (Item i : consulta("excluido>0 and excluido<?", new String[]{String.valueOf(limite)}, null)) {
      if (i.imagem != null) new File(i.imagem).delete();
      getWritableDatabase().delete("c", "id=?", new String[]{i.id});
    }
  }
}
