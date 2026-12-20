package br.luan.coletas;
import android.service.quicksettings.TileService;
import android.widget.Toast;
public class Botao extends TileService {
  @Override public void onClick() {
    if (Coletor.ativo == null) Toast.makeText(this, "Ative a acessibilidade do app Coletas", Toast.LENGTH_LONG).show();
    else Coletor.ativo.coletarPeloBotao();
  }
}
