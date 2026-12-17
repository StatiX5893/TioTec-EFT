// Guarda las acciones del plan y coordina el envío de los cambios al servidor.

package com.example.tiotecpreventivo.viewmodel

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.tiotecpreventivo.modelo.EstadoEvaluacion
import com.example.tiotecpreventivo.modelo.PlanPreventivo
import com.example.tiotecpreventivo.repositorio.RepositorioPlan
import com.example.tiotecpreventivo.repositorio.PlanGuardado
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException

class PlanViewModel(application: Application) :
    AndroidViewModel(application) {

    private val repositorio = RepositorioPlan(application)

    private val _plan = MutableStateFlow(PlanGuardado())
    val plan = _plan.asStateFlow()
    private val _estadoServidor = MutableStateFlow<String?>(null)
    val estadoServidor = _estadoServidor.asStateFlow()
    private val _sincronizando = MutableStateFlow(false)
    val sincronizando = _sincronizando.asStateFlow()
    val servidorConfigurado = repositorio.servidorConfigurado

    // Un turno para guardar el plan en el celular y otro para sincronizarlo.
    private val mutexGuardado = Mutex()
    private val mutexSincronizacion = Mutex()

    // Lee los cambios guardados por el repositorio y actualiza la pantalla.
    init {
        viewModelScope.launch {
            repositorio.plan.collect { _plan.value = it }
        }
    }

    // Convierte las respuestas No en acciones, guarda el plan y pide sincronizarlo.
    fun generarPlan(evaluacionId: String, evaluacion: EstadoEvaluacion) {
        viewModelScope.launch {
            mutexGuardado.withLock {
                repositorio.guardarPlan(evaluacionId, PlanPreventivo.generar(evaluacion))
            }
            sincronizarPlan()
        }
    }

    // Marca la acción solo si sigue abierto el plan al que pertenece.
    fun cambiarEstado(evaluacionId: String?, id: String, completada: Boolean) {
        viewModelScope.launch {
            mutexGuardado.withLock {
                val actual = repositorio.plan.first()
                // Si se abrió otra evaluación, termina el cambio para evitar marcar la acción en el plan equivocado.
                if (actual.evaluacionId != evaluacionId) return@launch

                val actualizadas = PlanPreventivo.cambiarEstado(actual.acciones, id, completada)

                repositorio.guardarPlan(evaluacionId, actualizadas, soloSiEsActivo = true)
            }
            sincronizarPlan()
        }
    }

    // Comprueba si Android permite acceder al servidor local.
    fun faltaPermisoDeRedLocal(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN &&
            ContextCompat.checkSelfPermission(
                getApplication(),
                Manifest.permission.ACCESS_LOCAL_NETWORK
            ) != PackageManager.PERMISSION_GRANTED

    // Envía los cambios mediante el repositorio y publica el resultado en pantalla.
    fun sincronizarPlan() {
        // Solo intenta conectarse si hay servidor y permiso de red local.
        if (!servidorConfigurado) return
        if (faltaPermisoDeRedLocal()) {
            _estadoServidor.value = "Pulsa Sincronizar plan para permitir el acceso a la red local."
            return
        }

        viewModelScope.launch {
            mutexSincronizacion.withLock {
                _sincronizando.value = true
                _estadoServidor.value = null
                try {
                    repositorio.sincronizar()
                    _estadoServidor.value = "Plan guardado en el servidor."
                } catch (_: IOException) {
                    _estadoServidor.value = "Cambios guardados en el celular. Servidor del plan no disponible."
                } catch (_: HttpException) {
                    _estadoServidor.value = "El servidor no completó el guardado. Puedes volver a sincronizar."
                // Quita el aviso de sincronización al terminar.
                } finally {
                    _sincronizando.value = false
                }
            }
        }
    }
}
