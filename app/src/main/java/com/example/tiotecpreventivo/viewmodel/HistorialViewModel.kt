// Coordina la carga del historial y entrega su estado a la pantalla.

package com.example.tiotecpreventivo.viewmodel

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.tiotecpreventivo.modelo.EvaluacionGuardada
import com.example.tiotecpreventivo.modelo.EstadoEvaluacion
import com.example.tiotecpreventivo.repositorio.RepositorioHistorial
import com.example.tiotecpreventivo.repositorio.RepositorioPlan
import com.google.gson.JsonParseException
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException

class HistorialViewModel(application: Application) :
    AndroidViewModel(application) {

    private val repositorio = RepositorioHistorial(application)
    private val repositorioPlan = RepositorioPlan(application)

    // La lista del Historial empieza vacía hasta que se leen los registros.
    private val _evaluaciones = MutableStateFlow<List<EvaluacionGuardada>>(emptyList())
    val evaluaciones = _evaluaciones.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    // Deja que cada edición, borrado o sincronización termine antes de empezar otra.
    private val mutexSincronizacion = Mutex()
    private val _sincronizando = MutableStateFlow(false)
    val sincronizando = _sincronizando.asStateFlow()
    private val _estadoServidor = MutableStateFlow<String?>(null)
    val estadoServidor = _estadoServidor.asStateFlow()
    val servidorConfigurado = repositorio.servidorConfigurado

    // Combina las evaluaciones guardadas con el progreso del plan de cada una.
    init {
        viewModelScope.launch {
            try {
                repositorio.evaluaciones.combine(repositorioPlan.progreso) { guardadas, progreso ->
                    guardadas.map { evaluacion ->
                        evaluacion.copy(accionesCompletadas = progreso[evaluacion.id])
                    }
                }.collect { _evaluaciones.value = it }
            } catch (_: IOException) {
                _error.value = "No se pudo leer el historial."
            }
        }
    }

    // Crea un ID para la evaluación y lo entrega a la navegación para relacionar su plan.
    fun guardarEvaluacion(
        alias: String,
        dispositivo: String,
        respuestas: EstadoEvaluacion
    ): String? {
        // Solo guardamos cuestionarios completos.
        val respaldos = respuestas.tieneRespaldos ?: return null
        val actualizaciones = respuestas.tieneActualizaciones ?: return null
        val dobleFactor = respuestas.tieneDobleFactor ?: return null
        val recuperacion = respuestas.tieneRecuperacion ?: return null

        // Reúne el alias, el equipo y las respuestas en un solo registro.
        val evaluacion = EvaluacionGuardada(
            id = UUID.randomUUID().toString(),
            fecha = System.currentTimeMillis(),
            aliasFicticio = alias,
            dispositivoFicticio = dispositivo,
            tieneRespaldos = respaldos,
            tieneActualizaciones = actualizaciones,
            tieneDobleFactor = dobleFactor,
            tieneRecuperacion = recuperacion
        )

        viewModelScope.launch {
            try {
                repositorio.guardar(evaluacion)
                _error.value = null
                sincronizarHistorial()
            } catch (_: IOException) {
                _error.value = "No se pudo guardar la evaluación."
            }
        }
        // El ID ya está disponible mientras el repositorio guarda la evaluación.
        return evaluacion.id
    }

    // Pide al repositorio que sincronice y publica el resultado para la pantalla.
    fun sincronizarHistorial() {
        // Solo intenta conectarse si hay servidor y permiso de red local.
        if (!servidorConfigurado) return
        if (faltaPermisoDeRedLocal()) {
            _estadoServidor.value = "Pulsa Sincronizar historial para permitir el acceso al servidor local."
            return
        }

        viewModelScope.launch {
            mutexSincronizacion.withLock {
                _sincronizando.value = true
                _estadoServidor.value = null
                try {
                    repositorio.sincronizar()
                    _estadoServidor.value = "Historial sincronizado con el servidor."
                } catch (_: IOException) {
                    _estadoServidor.value = "Servidor no disponible. El historial local sigue disponible."
                } catch (_: HttpException) {
                    _estadoServidor.value = "El servidor no completó la sincronización. Puedes reintentar."
                } catch (_: JsonParseException) {
                    _estadoServidor.value = "No se pudo leer la respuesta del servidor."
                // Quita el aviso de sincronización tanto si el envío funciona como si falla.
                } finally {
                    _sincronizando.value = false
                }
            }
        }
    }

    // Limpia espacios en los campos y solicita al repositorio guardar la edición.
    fun editarEvaluacion(id: String, alias: String, dispositivo: String) {
        cambiarHistorial("No se pudo guardar la edición.") {
            repositorio.editar(id, alias.trim(), dispositivo.trim())
        }
    }

    // Solicita el borrado del registro seleccionado.
    fun eliminarEvaluacion(id: String) {
        cambiarHistorial("No se pudo completar la eliminación.") {
            repositorio.eliminar(id)
        }
    }

    // Ejecuta la edición o el borrado y después intenta sincronizar.
    private fun cambiarHistorial(mensajeError: String, operacion: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                mutexSincronizacion.withLock { operacion() }
                _error.value = null
                sincronizarHistorial()
            } catch (_: IOException) {
                _error.value = mensajeError
            }
        }
    }

    // Comprueba el permiso de Android para contactar un servidor de la red local.
    fun faltaPermisoDeRedLocal(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN &&
            ContextCompat.checkSelfPermission(
                getApplication(),
                Manifest.permission.ACCESS_LOCAL_NETWORK
            ) != PackageManager.PERMISSION_GRANTED
}
