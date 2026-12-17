// Prepara el archivo donde la cámara del sistema guardará la foto.

package com.example.tiotecpreventivo.camara

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

class ArchivoFoto(private val context: Context) {

    fun crearUriFoto(): Uri {
        // Busca la carpeta privada de fotos y créala si todavía no existe.
        val carpeta = File(context.filesDir, "fotos")
        check(carpeta.exists() || carpeta.mkdirs()) {
            "No se pudo crear la carpeta de fotografías."
        }

        // Crea un archivo vacío con un nombre distinto para cada foto.
        val archivo = File.createTempFile("dispositivo_", ".jpg", carpeta)

        // Usa el identificador del FileProvider que declara el manifiesto.
        val autoridad = "${context.packageName}.fileprovider"
        return FileProvider.getUriForFile(context, autoridad, archivo)
    }
}
