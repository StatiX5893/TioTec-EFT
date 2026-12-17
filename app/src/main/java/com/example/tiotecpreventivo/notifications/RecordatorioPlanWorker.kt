// Permite ejecutar los avisos que WorkManager ya tenía programados.
package com.example.tiotecpreventivo.notifications

import android.content.Context
import androidx.work.WorkerParameters

class RecordatorioPlanWorker(
    context: Context,
    parametros: WorkerParameters
) : com.example.tiotecpreventivo.notificaciones.RecordatorioPlanWorker(context, parametros)
