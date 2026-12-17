// Guarda las respuestas mientras el usuario completa el cuestionario.

package com.example.tiotecpreventivo.modelo

// Cada respuesta empieza sin contestar. Sí se guarda como true y No como false.
data class EstadoEvaluacion(
    val tieneRespaldos: Boolean? = null,
    val tieneActualizaciones: Boolean? = null,
    val tieneDobleFactor: Boolean? = null,
    val tieneRecuperacion: Boolean? = null,
    // Es el aviso que se muestra si el usuario intenta avanzar sin responder todo.
    val error: String? = null
)