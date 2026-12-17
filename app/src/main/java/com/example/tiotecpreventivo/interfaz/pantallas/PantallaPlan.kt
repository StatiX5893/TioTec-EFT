// Muestra las acciones preventivas y envía sus cambios al ViewModel.

package com.example.tiotecpreventivo.interfaz.pantallas

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.tiotecpreventivo.viewmodel.PlanViewModel
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.Operation
import androidx.work.WorkManager
import androidx.work.await
import androidx.work.workDataOf
import com.example.tiotecpreventivo.notificaciones.CLAVE_EVALUACION_RECORDATORIO
import com.example.tiotecpreventivo.notificaciones.NOMBRE_RECORDATORIO_PLAN
import com.example.tiotecpreventivo.notificaciones.RecordatorioPlanWorker
import java.util.Calendar
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

@Composable
fun PantallaPlan(
    viewModel: PlanViewModel,
    onVolver: () -> Unit
) {
    // Observa el plan guardado y el resultado del último intento de sincronización.
    val plan by viewModel.plan.collectAsState()
    val evaluacionId = plan.evaluacionId
    val acciones = plan.acciones
    val estadoServidor by viewModel.estadoServidor.collectAsState()
    val sincronizando by viewModel.sincronizando.collectAsState()
    // Pide permiso para conectar con el servidor de la red local.
    val solicitarRedLocal = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { viewModel.sincronizarPlan() }

    // Intenta sincronizar cuando hay una evaluación asociada al plan.
    LaunchedEffect(viewModel, evaluacionId) {
        if (evaluacionId != null) viewModel.sincronizarPlan()
    }
    // Cuenta las acciones por hacer y las que ya se completaron.
    val pendientes = acciones.count { !it.completada }
    val completadas = acciones.size - pendientes
    // Mantiene visible por unos segundos una acción que acaba de marcarse.
    val accionesEnConfirmacion = remember(evaluacionId) { mutableStateListOf<String>() }
    val accionesVisibles = acciones.filter { accion ->
        !accion.completada || accion.id in accionesEnConfirmacion
    }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var mensajeNotificacion by remember(evaluacionId) { mutableStateOf("") }
    var accionConGuia by rememberSaveable(evaluacionId) { mutableStateOf<String?>(null) }

    // Consulta si Android ya tiene programado un recordatorio para esta evaluación.
    val workManager = remember(context) { WorkManager.getInstance(context) }
    val nombreRecordatorio = evaluacionId?.let { "$NOMBRE_RECORDATORIO_PLAN-$it" }
    val recordatorios = remember(workManager, nombreRecordatorio) {
        if (nombreRecordatorio == null) flowOf(emptyList())
        else workManager.getWorkInfosForUniqueWorkFlow(nombreRecordatorio)
    }
    val recordatorioActivo = key(nombreRecordatorio) {
        val trabajos by recordatorios.collectAsState(initial = emptyList())
        trabajos.any { !it.state.isFinished }
    }

    // Espera el resultado de programar o cancelar el recordatorio antes de mostrar el aviso.
    fun confirmarCambio(operacion: Operation, confirmacion: String) {
        scope.launch {
            mensajeNotificacion = try {
                operacion.await()
                confirmacion
            } catch (excepcion: CancellationException) {
                throw excepcion
            } catch (excepcion: Exception) {
                "No se pudo guardar el cambio del recordatorio."
            }
        }
    }

    // Calcula la espera hasta mañana a las 09:00 y agenda el aviso con WorkManager.
    fun programarRecordatorio() {
        if (pendientes == 0 || nombreRecordatorio == null) return

        val manana = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val espera = (manana.timeInMillis - System.currentTimeMillis()).coerceAtLeast(0L)
        val solicitud = OneTimeWorkRequestBuilder<RecordatorioPlanWorker>()
            .setInitialDelay(espera, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(CLAVE_EVALUACION_RECORDATORIO to evaluacionId))
            .build()

        confirmarCambio(
            workManager.enqueueUniqueWork(
                nombreRecordatorio,
                ExistingWorkPolicy.KEEP,
                solicitud
            ),
            "Recordatorio programado para mañana a partir de las 09:00."
        )
    }

    // Si Android concede el permiso de notificaciones, programa el aviso.
    val solicitarPermiso = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { permitido ->
        if (permitido) {
            programarRecordatorio()
        } else {
            mensajeNotificacion = "Permiso no concedido. Puedes seguir usando el plan."
        }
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
                text = "Mi plan preventivo",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )

            if (pendientes > 0) {
                Text("Estas acciones se generaron a partir de tus respuestas. Marca cada una cuando la completes.")
            }

            // Muestra una ayuda si falta un plan o, si ya hay uno, muestra su avance.
            if (acciones.isEmpty()) {
                Text(
                    text = "No hay acciones pendientes en el plan. " +
                            "Si aún no has realizado una evaluación, " +
                            "completa primero el cuestionario."
                )
            } else {
                Text(
                    text = "$completadas de ${acciones.size} completadas",
                    style = MaterialTheme.typography.titleMedium
                )

                if (pendientes == 0 && accionesVisibles.isEmpty()) {
                    Text("Completaste todas las acciones de tu plan preventivo.")
                }

                accionesVisibles.forEach { accion ->
                    val pasos = pasosPorAccion[accion.id]
                    val guiaAbierta = accionConGuia == accion.id
                    val marcada = accion.completada || accion.id in accionesEnConfirmacion

                    // Al marcar, guarda el cambio y deja visible la tarjeta por dos segundos.
                    TarjetaAccionPreventiva(
                        descripcion = accion.descripcion,
                        marcada = marcada,
                        pasos = pasos,
                        guiaAbierta = guiaAbierta,
                        alMarcar = {
                            accionesEnConfirmacion.add(accion.id)
                            mensajeNotificacion = ""
                            viewModel.cambiarEstado(
                                evaluacionId = evaluacionId,
                                id = accion.id,
                                completada = true
                            )
                            scope.launch {
                                delay(2_000)
                                accionesEnConfirmacion.remove(accion.id)
                            }
                        },
                        alCambiarGuia = {
                            accionConGuia = if (guiaAbierta) null else accion.id
                        }
                    )
                }
            }
            // Permite cancelar un aviso existente o programar uno cuando hay pendientes.
            if (recordatorioActivo && nombreRecordatorio != null) {
                if (mensajeNotificacion.isEmpty()) {
                    Text("Tienes un recordatorio programado.")
                }
                OutlinedButton(
                    onClick = {
                        confirmarCambio(
                            workManager.cancelUniqueWork(nombreRecordatorio),
                            "Recordatorio cancelado."
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cancelar recordatorio")
                }
            } else if (pendientes > 0 && nombreRecordatorio != null) {
                Button(
                    onClick = {
                        if (
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) != PackageManager.PERMISSION_GRANTED
                        ) {
                            solicitarPermiso.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            programarRecordatorio()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Recordarme mañana")
                }
            }

            if (mensajeNotificacion.isNotEmpty()) {
                Text(mensajeNotificacion)
            }

            // Muestra el botón y el resultado de guardar el plan en el servidor.
            if (viewModel.servidorConfigurado && evaluacionId != null) {
                estadoServidor?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                OutlinedButton(
                    onClick = {
                        if (viewModel.faltaPermisoDeRedLocal()) {
                            solicitarRedLocal.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
                        } else {
                            viewModel.sincronizarPlan()
                        }
                    },
                    enabled = !sincronizando,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (sincronizando) "Sincronizando…" else "Sincronizar plan")
                }
            }

            OutlinedButton(onClick = onVolver, modifier = Modifier.fillMaxWidth()) {
                Text("Volver")
            }
        }
    }
}

// Dibuja una acción con su casilla y permite abrir los pasos de ayuda.
@Composable
private fun TarjetaAccionPreventiva(
    descripcion: String,
    marcada: Boolean,
    pasos: List<String>?,
    guiaAbierta: Boolean,
    alMarcar: () -> Unit,
    alCambiarGuia: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Checkbox(
                checked = marcada,
                enabled = !marcada,
                onCheckedChange = { alMarcar() }
            )

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(descripcion)

                if (marcada) {
                    Text("Completada", style = MaterialTheme.typography.bodySmall)
                }

                if (pasos != null) {
                    TextButton(onClick = alCambiarGuia) {
                        Text(if (guiaAbierta) "Ocultar pasos" else "Cómo hacerlo")
                    }

                    if (guiaAbierta) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            pasos.forEachIndexed { indice, paso ->
                                Text(
                                    text = "${indice + 1}. $paso",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// Relaciona cada acción del plan con los pasos que se muestran en su guía.
private val pasosPorAccion = mapOf(
    "respaldos" to listOf(
        "Abre Ajustes en tu celular y busca las opciones de copia de seguridad.",
        "Activa la copia de seguridad y revisa qué fotos, archivos y datos se incluyen.",
        "Comprueba la fecha de la última copia. Si está pendiente, inicia una copia ahora."
    ),
    "actualizaciones" to listOf(
        "Abre Ajustes y busca las actualizaciones del sistema.",
        "Si hay una actualización disponible, instálala con el celular conectado a Wi-Fi y con batería suficiente.",
        "Vuelve a revisar la pantalla de actualizaciones para confirmar el estado."
    ),
    "dobleFactor" to listOf(
        "Abre la configuración de seguridad de una cuenta importante.",
        "Activa la verificación en dos pasos y configura un método adicional, como una aplicación autenticadora.",
        "Si la cuenta ofrece códigos de respaldo, guárdalos en un lugar seguro."
    ),
    "recuperacion" to listOf(
        "Entra a la configuración de seguridad de la cuenta y busca las opciones de recuperación.",
        "Comprueba que puedes acceder al correo o teléfono registrado. Actualízalo si cambió.",
        "Completa la confirmación del nuevo dato si el servicio la solicita."
    )
)
