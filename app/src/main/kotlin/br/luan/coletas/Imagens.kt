package br.luan.coletas

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException

/** Prints guardados no app, entregues a outros apps só para leitura e só quando a pessoa compartilha. */
class Imagens : ContentProvider() {
    override fun onCreate() = true

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        val nome = uri.lastPathSegment
        if (nome == null || !NOME.matches(nome)) throw FileNotFoundException()
        return ParcelFileDescriptor.open(File(context!!.filesDir, nome), ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun getType(uri: Uri) = "image/jpeg"

    override fun query(uri: Uri, p: Array<String>?, s: String?, a: Array<String>?, o: String?) = null

    override fun insert(uri: Uri, values: ContentValues?) = null

    override fun delete(uri: Uri, s: String?, a: Array<String>?) = 0

    override fun update(uri: Uri, values: ContentValues?, s: String?, a: Array<String>?) = 0

    companion object {
        private const val LADO_MAXIMO = 3000
        private val NOME = Regex("print_\\d+\\.jpg")

        fun uri(contexto: Context, caminho: String): Uri = Uri.parse("content://${contexto.packageName}.img/${File(caminho).name}")

        @Synchronized
        private fun arquivoNovo(contexto: Context): File {
            var n = System.currentTimeMillis()
            while (true) {
                val f = File(contexto.filesDir, "print_$n.jpg")
                if (f.createNewFile()) return f
                n++
            }
        }

        fun gravar(contexto: Context, dados: ByteArray): String = arquivoNovo(contexto).apply { writeBytes(dados) }.absolutePath

        /** Copia uma imagem recebida, reduzida se for grande demais. */
        fun importar(contexto: Context, origem: Uri): String {
            val medidas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            ler(contexto, origem, medidas)
            val lado = maxOf(medidas.outWidth, medidas.outHeight)
            var amostra = 1
            while (lado / amostra > LADO_MAXIMO) amostra *= 2
            val bitmap =
                ler(contexto, origem, BitmapFactory.Options().apply { inSampleSize = amostra }) ?: throw IOException("imagem ilegível")
            val f = arquivoNovo(contexto)
            f.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 85, it) }
            return f.absolutePath
        }

        private fun ler(contexto: Context, origem: Uri, opcoes: BitmapFactory.Options): Bitmap? =
            contexto.contentResolver.openInputStream(origem).use { BitmapFactory.decodeStream(it, null, opcoes) }

        /** Versão pequena, para a lista. */
        fun miniatura(caminho: String, lado: Int): Bitmap? {
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(caminho, o)
            if (o.outWidth <= 0) return null
            var amostra = 1
            while (minOf(o.outWidth, o.outHeight) / (amostra * 2) >= lado) amostra *= 2
            return BitmapFactory.decodeFile(caminho, BitmapFactory.Options().apply { inSampleSize = amostra })
        }
    }
}
