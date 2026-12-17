// Genera las acciones del plan y actualiza las que el usuario marca.

package com.example.tiotecpreventivo.modelo

internal object PlanPreventivo {
    // Por cada respuesta No, agrega una tarea. Las respuestas pendientes aún no generan tareas.
    fun generar(evaluacion: EstadoEvaluacion): List<AccionPreventiva> = buildList {
        if (evaluacion.tieneRespaldos == false) {
            add(AccionPreventiva("respaldos", "Configura respaldos periódicos."))
        }
        if (evaluacion.tieneActualizaciones == false) {
            add(AccionPreventiva("actualizaciones", "Revisa las actualizaciones disponibles."))
        }
        if (evaluacion.tieneDobleFactor == false) {
            add(AccionPreventiva("dobleFactor", "Activa la autenticación de dos factores."))
        }
        if (evaluacion.tieneRecuperacion == false) {
            add(AccionPreventiva("recuperacion", "Configura la recuperación de tus cuentas."))
        }
    }

    // Recorre el plan y cambia el estado solo de la acción que tiene el ID elegido.
    fun cambiarEstado(
        acciones: List<AccionPreventiva>,
        id: String,
        completada: Boolean
    ): List<AccionPreventiva> = acciones.map { accion ->
        if (accion.id == id) accion.copy(completada = completada) else accion
    }
}
