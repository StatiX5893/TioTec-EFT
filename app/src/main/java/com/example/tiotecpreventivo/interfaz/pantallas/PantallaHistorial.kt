// Muestra las evaluaciones registradas y permite consultar su información.

package com.example.tiotecpreventivo.interfaz.pantallas

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.tiotecpreventivo.modelo.EvaluacionGuardada
import com.example.tiotecpreventivo.viewmodel.HistorialViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PantallaHistorial(
    viewModel: HistorialViewModel,
    onVolver: () -> Unit
) {
    // Observa los registros y el estado de sincronización.
    val evaluaciones by viewModel.evaluaciones.collectAsState()
    val error by viewModel.error.collectAsState()
    val sincronizando by viewModel.sincronizando.collectAsState()
    val estadoServidor by viewModel.estadoServidor.collectAsState()
    // Recuerda qué registro está abierto, en edición o pendiente de confirmación.
    var detalleAbiertoId by rememberSaveable { mutableStateOf<String?>(null) }
    var editarId by rememberSaveable { mutableStateOf<String?>(null) }
    var eliminarId by rememberSaveable { mutableStateOf<String?>(null) }

    // Pide permiso de red local y vuelve a intentar la sincronización.
    val solicitarRedLocal = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.sincronizarHistorial()
    }

    // Al entrar, pide al ViewModel que revise si hay datos nuevos.
    LaunchedEffect(viewModel) { viewModel.sincronizarHistorial() }

    // Muestra la fecha y la hora en un formato fácil de leer.
    val formatoFecha = remember {
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
    }

    // Busca la evaluación seleccionada y abre el formulario de edición.
    evaluaciones.firstOrNull { it.id == editarId }?.let { evaluacion ->
        EditarEvaluacionDialog(
            evaluacion = evaluacion,
            onCancelar = { editarId = null },
            onGuardar = { alias, dispositivo ->
                viewModel.editarEvaluacion(evaluacion.id, alias, dispositivo)
                editarId = null
            }
        )
    }

    // Pide confirmación antes de eliminar la evaluación y su plan.
    evaluaciones.firstOrNull { it.id == eliminarId }?.let { evaluacion ->
        AlertDialog(
            onDismissRequest = { eliminarId = null },
            title = { Text("Eliminar evaluación") },
            text = { Text("Se eliminará la evaluación de «${evaluacion.aliasFicticio}» y su plan asociado.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.eliminarEvaluacion(evaluacion.id)
                    eliminarId = null
                }) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { eliminarId = null }) { Text("Cancelar") }
            }
        )
    }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Historial de evaluaciones",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )

            error?.let { mensaje ->
                Text(
                    text = mensaje,
                    color = MaterialTheme.colorScheme.error
                )
            }

            // Ofrece sincronizar con el servidor y muestra el resultado del intento.
            if (viewModel.servidorConfigurado) {
                OutlinedButton(
                    onClick = {
                        if (viewModel.faltaPermisoDeRedLocal()) {
                            solicitarRedLocal.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
                        } else {
                            viewModel.sincronizarHistorial()
                        }
                    },
                    enabled = !sincronizando,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (sincronizando) "Sincronizando…" else "Sincronizar historial")
                }
                estadoServidor?.let { Text(it) }
            }

            if (evaluaciones.isEmpty()) {
                Text("Todavía no hay evaluaciones guardadas.")
            }

            // Crea una tarjeta por evaluación con las respuestas y el avance del plan.
            evaluaciones.forEach { evaluacion ->
                // Junta el identificador, el nombre y la respuesta de cada medida.
                val respuestas = listOf(
                    Triple("respaldos", "Copias de seguridad", evaluacion.tieneRespaldos),
                    Triple("actualizaciones", "Actualizaciones del celular", evaluacion.tieneActualizaciones),
                    Triple("dobleFactor", "Verificación en dos pasos", evaluacion.tieneDobleFactor),
                    Triple("recuperacion", "Recuperación de cuentas", evaluacion.tieneRecuperacion)
                )
                val medidasActivas = respuestas.count { (_, _, respuesta) -> respuesta }
                val accionesDelPlan = respuestas.filterNot { (_, _, respuesta) -> respuesta }
                val completadas = evaluacion.accionesCompletadas
                val detalleAbierto = detalleAbiertoId == evaluacion.id

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = evaluacion.dispositivoFicticio,
                            style = MaterialTheme.typography.titleMedium
                        )

                        Text("Perfil: ${evaluacion.aliasFicticio}")

                        Text(formatoFecha.format(Date(evaluacion.fecha)))

                        Text("Al evaluar · $medidasActivas de ${respuestas.size} medidas ya activas")
                        // Indica si la evaluación se guardó en el servidor o sigue pendiente.
                        when (evaluacion.sincronizada) {
                            true -> Text("Guardada en el servidor", style = MaterialTheme.typography.bodySmall)
                            false -> Text("Pendiente de sincronizar", style = MaterialTheme.typography.bodySmall)
                            null -> Unit
                        }

                        // Cuenta cuáles de las acciones pendientes se completaron después.
                        if (completadas != null && accionesDelPlan.isNotEmpty()) {
                            val totalCompletadas = accionesDelPlan.count { (id, _, _) -> id in completadas }
                            Text("Después de evaluar · $totalCompletadas de ${accionesDelPlan.size} acciones completadas")
                        }

                        // Si se abre el detalle, explica el estado de cada medida.
                        if (detalleAbierto) {
                            HorizontalDivider()
                            respuestas.forEach { (id, medida, activaAlEvaluar) ->
                                val estado = when {
                                    activaAlEvaluar -> "Ya estaba activa al evaluar"
                                    completadas == null -> "Estaba pendiente al evaluar"
                                    id in completadas -> "Completada después de la evaluación"
                                    else -> "Pendiente en el plan"
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(medida, style = MaterialTheme.typography.titleSmall)
                                    Text(estado, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }

                        // Estos botones abren el detalle, el formulario o la confirmación de borrado.
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = {
                                detalleAbiertoId = if (detalleAbierto) null else evaluacion.id
                            }) {
                                Text(if (detalleAbierto) "Ocultar detalle" else "Ver detalle")
                            }
                            TextButton(onClick = { editarId = evaluacion.id }) { Text("Editar") }
                            TextButton(onClick = { eliminarId = evaluacion.id }) {
                                Text("Eliminar", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            OutlinedButton(onClick = onVolver, modifier = Modifier.fillMaxWidth()) {
                Text("Volver")
            }
        }
    }
}

// Abre la edición y habilita Guardar cuando los dos nombres son válidos.
@Composable
private fun EditarEvaluacionDialog(
    evaluacion: EvaluacionGuardada,
    onCancelar: () -> Unit,
    onGuardar: (String, String) -> Unit
) {
    var alias by rememberSaveable(evaluacion.id) { mutableStateOf(evaluacion.aliasFicticio) }
    var dispositivo by rememberSaveable(evaluacion.id) { mutableStateOf(evaluacion.dispositivoFicticio) }
    val datosValidos = alias.trim().length in 3..255 && dispositivo.trim().length in 3..255

    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text("Editar evaluación") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = alias,
                    onValueChange = { alias = it },
                    label = { Text("Alias") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = dispositivo,
                    onValueChange = { dispositivo = it },
                    label = { Text("Nombre del celular") },
                    singleLine = true
                )
                if (!datosValidos) {
                    Text("Cada nombre debe tener entre 3 y 255 caracteres.")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onGuardar(alias, dispositivo) }, enabled = datosValidos) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onCancelar) { Text("Cancelar") }
        }
    )
}
