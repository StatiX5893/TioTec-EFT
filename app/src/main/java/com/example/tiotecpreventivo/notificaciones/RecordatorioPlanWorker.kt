// Cuando se ejecuta el recordatorio, revisa si todavía hay acciones pendientes.

package com.example.tiotecpreventivo.notificaciones

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.tiotecpreventivo.repositorio.RepositorioPlan
import kotlinx.coroutines.flow.first

// PantallaPlan usa este nombre para identificar el recordatorio.
internal const val NOMBRE_RECORDATORIO_PLAN = "recordatorio_plan_preventivo"
// Esta clave guarda el ID de la evaluación dentro del recordatorio.
internal const val CLAVE_EVALUACION_RECORDATORIO = "evaluacion_id"

open class RecordatorioPlanWorker(
    context: Context,
    parametros: WorkerParameters
) : CoroutineWorker(context, parametros) {

    // WorkManager ejecuta estos pasos cuando toca revisar el plan.
    override suspend fun doWork(): Result {
        val evaluacionId = inputData.getString(CLAVE_EVALUACION_RECORDATORIO)
            ?: return Result.success()
        // Lee el plan guardado y comprueba que sea el mismo para el que se agendó el aviso.
        val plan = RepositorioPlan(applicationContext).plan.first()
        if (plan.evaluacionId != evaluacionId) return Result.success()

        // Si se completaron todas las acciones, el trabajo termina sin mostrar aviso.
        val pendientes = plan.acciones.count { !it.completada }
        if (pendientes == 0) return Result.success()

        // Ajusta el texto según quede una acción o varias.
        val mensaje = if (pendientes == 1) {
            "Te queda 1 acción por completar en tu plan preventivo."
        } else {
            "Te quedan $pendientes acciones por completar en tu plan preventivo."
        }
        Notificador(applicationContext).mostrarRecordatorio("Acciones pendientes", mensaje)
        return Result.success()
    }
}
