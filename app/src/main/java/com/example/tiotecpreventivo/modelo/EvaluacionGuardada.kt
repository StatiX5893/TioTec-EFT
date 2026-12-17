// Reúne los datos de una evaluación terminada para mostrarla en Historial.

package com.example.tiotecpreventivo.modelo

data class EvaluacionGuardada(
    // El historial y el plan usan este mismo identificador para relacionarse.
    val id: String,
    // Guarda el momento en que se hizo la evaluación, antes de darle formato.
    val fecha: Long,
    // Son los nombres que se escribieron en Perfil y Dispositivo.
    val aliasFicticio: String,
    val dispositivoFicticio: String,
    // La evaluación terminada tiene una respuesta Sí o No en las cuatro preguntas.
    val tieneRespaldos: Boolean,
    val tieneActualizaciones: Boolean,
    val tieneDobleFactor: Boolean,
    val tieneRecuperacion: Boolean,
    // Son las acciones marcadas en el plan. Sin datos de progreso, queda en null.
    val accionesCompletadas: Set<String>? = null,
    // true si llegó al servidor, false si está pendiente y null si no hay un estado registrado.
    val sincronizada: Boolean? = null
)
