// Guarda las respuestas y prepara el resultado y las recomendaciones.

package com.example.tiotecpreventivo.viewmodel

import androidx.lifecycle.ViewModel
import com.example.tiotecpreventivo.modelo.EstadoEvaluacion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class EvaluacionViewModel : ViewModel() {

    // La pantalla observa las respuestas y el ViewModel guarda cada selección.
    private val _estado = MutableStateFlow(EstadoEvaluacion())
    val estado = _estado.asStateFlow()

    // Cada función registra una respuesta y limpia el aviso de preguntas pendientes.
    fun onRespaldosChange(respuesta: Boolean) {
        _estado.update { it.copy(tieneRespaldos = respuesta, error = null) }
    }

    fun onActualizacionesChange(respuesta: Boolean) {
        _estado.update { it.copy(tieneActualizaciones = respuesta, error = null) }
    }

    fun onDobleFactorChange(respuesta: Boolean) {
        _estado.update { it.copy(tieneDobleFactor = respuesta, error = null) }
    }

    fun onRecuperacionChange(respuesta: Boolean) {
        _estado.update { it.copy(tieneRecuperacion = respuesta, error = null) }
    }

    // Sí y No cuentan como respuesta. Un null significa que falta responder.
    fun validarEvaluacion(): Boolean {
        val respuestas = _estado.value

        val completa =
            respuestas.tieneRespaldos != null &&
                    respuestas.tieneActualizaciones != null &&
                    respuestas.tieneDobleFactor != null &&
                    respuestas.tieneRecuperacion != null

        val mensaje = if (completa) null else "Responde todas las preguntas antes de continuar."
        _estado.update { it.copy(error = mensaje) }

        return completa
    }

    // Cuenta las medidas que el usuario respondió con "Sí".
    fun contarMedidasActivas(): Int {
        val respuestas = _estado.value

        return listOf(
            respuestas.tieneRespaldos,
            respuestas.tieneActualizaciones,
            respuestas.tieneDobleFactor,
            respuestas.tieneRecuperacion
        ).count { it == true }
    }

    // Elige un mensaje según la cantidad de medidas que ya practica el usuario.
    fun obtenerOrientacion(): String = when (contarMedidasActivas()) {
        4 -> "Mantén tus hábitos preventivos"
        2, 3 -> "Hay medidas por mejorar"
        else -> "Prioriza las medidas pendientes"
    }

    // Agrega una recomendación por cada respuesta "No".
    fun obtenerRecomendaciones(): List<String> = buildList {
        val respuestas = _estado.value

        if (respuestas.tieneRespaldos == false) {
            add("Configura respaldos periódicos de tus archivos.")
        }

        if (respuestas.tieneActualizaciones == false) {
            add("Revisa las actualizaciones del sistema y las aplicaciones.")
        }

        if (respuestas.tieneDobleFactor == false) {
            add("Activa la autenticación de dos factores en tus cuentas.")
        }

        if (respuestas.tieneRecuperacion == false) {
            add("Revisa las opciones de recuperación de tus cuentas.")
        }

    }
}