        // Registra el nombre y el sistema del celular. La foto es opcional.

package com.example.tiotecpreventivo.interfaz.pantallas

import android.content.ActivityNotFoundException
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.tiotecpreventivo.camara.ArchivoFoto
import com.example.tiotecpreventivo.modelo.sistemasOperativosCelular
import com.example.tiotecpreventivo.viewmodel.DispositivoViewModel
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun PantallaDispositivo(
    viewModel: DispositivoViewModel,
    onContinuar: () -> Unit,
    onVolver: () -> Unit
) {
    // Muestra lo que el usuario ingresó y los errores que encuentra el ViewModel.
    val estado by viewModel.estado.collectAsState()
    val errores by viewModel.errores.collectAsState()

    // Deja espacio para las barras del teléfono y permite bajar por el formulario.
    Scaffold { espacioDelSistema ->
        Column(
            modifier = Modifier
                .padding(espacioDelSistema)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Dispositivo",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text("Registra un celular. No ingreses números de serie ni datos personales.")

            // Avisa al ViewModel al escribir y muestra el error debajo del nombre.
            OutlinedTextField(
                value = estado.nombre,
                onValueChange = viewModel::onNombreChange,
                label = { Text("Nombre del equipo") },
                singleLine = true,
                isError = errores.nombre != null,
                supportingText = { errores.nombre?.let { Text(it) } },
                modifier = Modifier.fillMaxWidth()
            )

            Text("Sistema operativo", style = MaterialTheme.typography.titleMedium)

            // Muestra las opciones del modelo y marca la que el usuario eligió.
            sistemasOperativosCelular.forEach { sistema ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = estado.sistemaOperativo == sistema,
                        onClick = { viewModel.onSistemaChange(sistema) }
                    )
                    Text(sistema)
                }
            }
            errores.sistemaOperativo?.let { mensaje ->
                Text(mensaje, color = MaterialTheme.colorScheme.error)
            }

            SeccionFotografia()

            // Pasa a la evaluación solo si el nombre y el sistema son válidos.
            Button(
                onClick = { if (viewModel.validarFormulario()) onContinuar() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Continuar")
            }

            OutlinedButton(onClick = onVolver, modifier = Modifier.fillMaxWidth()) {
                Text("Volver al perfil")
            }
        }
    }
}

// Reúne el botón, la captura y la vista previa de la foto opcional.
@Composable
private fun SeccionFotografia() {
    val contexto = LocalContext.current
    val archivoFoto = remember(contexto) { ArchivoFoto(contexto) }

    // Conserva la dirección de la captura y la última foto guardada si se gira el celular.
    var fotoPendiente by rememberSaveable { mutableStateOf<String?>(null) }
    var fotoConfirmada by rememberSaveable { mutableStateOf<String?>(null) }
    var mensajeFoto by rememberSaveable { mutableStateOf("") }
    var confirmarFoto by rememberSaveable { mutableStateOf(false) }

    // Si se cancela una captura, conserva la foto anterior.
    val abrirCamara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { guardada ->
        if (guardada) {
            fotoConfirmada = fotoPendiente
            mensajeFoto = "Foto capturada."
        } else {
            mensajeFoto = "Captura cancelada. Puedes intentarlo nuevamente."
        }
    }

    // Prepara el archivo y abre la cámara del teléfono con la dirección donde guardará la foto.
    fun tomarFoto() {
        try {
            val uri = archivoFoto.crearUriFoto()
            fotoPendiente = uri.toString()
            abrirCamara.launch(uri)
        } catch (_: ActivityNotFoundException) {
            mensajeFoto = "No hay una aplicación de cámara."
        } catch (_: IOException) {
            mensajeFoto = "No se pudo crear el archivo."
        } catch (_: SecurityException) {
            mensajeFoto = "No se pudo acceder a la cámara."
        } catch (_: IllegalArgumentException) {
            mensajeFoto = "Revisa la configuración de FileProvider."
        } catch (_: IllegalStateException) {
            mensajeFoto = "No se pudo preparar la carpeta."
        }
    }

    // Carga una copia más pequeña de la foto sin frenar la pantalla.
    val imagen by produceState<Bitmap?>(null, fotoConfirmada) {
        value = null
        val direccion = fotoConfirmada ?: return@produceState
        value = withContext(Dispatchers.IO) {
            try {
                val opciones = BitmapFactory.Options().apply { inSampleSize = 4 }
                contexto.contentResolver.openInputStream(Uri.parse(direccion))?.use { archivo ->
                    BitmapFactory.decodeStream(archivo, null, opciones)
                }
            } catch (_: IOException) {
                null
            }
        }
    }

    // Pregunta antes de abrir la cámara del sistema.
    if (confirmarFoto) {
        AlertDialog(
            onDismissRequest = { confirmarFoto = false },
            title = { Text("Tomar una foto") },
            text = { Text("¿Quieres abrir la cámara para fotografiar el dispositivo?") },
            confirmButton = {
                TextButton(onClick = {
                    confirmarFoto = false
                    tomarFoto()
                }) {
                    Text("Abrir cámara")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    confirmarFoto = false
                    mensajeFoto = "Puedes continuar sin foto."
                }) {
                    Text("Ahora no")
                }
            }
        )
    }

    Text("Fotografía (opcional)", style = MaterialTheme.typography.titleMedium)
    OutlinedButton(onClick = { confirmarFoto = true }, modifier = Modifier.fillMaxWidth()) {
        Text("Tomar foto")
    }
    if (mensajeFoto.isNotEmpty()) Text(mensajeFoto)

    // Muestra la vista previa cuando la foto está lista.
    imagen?.let { foto ->
        Card(modifier = Modifier.fillMaxWidth()) {
            Image(
                bitmap = foto.asImageBitmap(),
                contentDescription = "Fotografía del dispositivo",
                modifier = Modifier.fillMaxWidth().height(200.dp),
                contentScale = ContentScale.Fit
            )
        }
    }
}
