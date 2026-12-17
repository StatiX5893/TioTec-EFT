// Una tarea del plan empieza pendiente y cambia al marcarla como completada.

package com.example.tiotecpreventivo.modelo

data class AccionPreventiva(
    // Identifica la acción, por ejemplo, respaldos.
    val id: String,
    // Es el texto que se muestra en la tarjeta del plan.
    val descripcion: String,
    val completada: Boolean = false
)