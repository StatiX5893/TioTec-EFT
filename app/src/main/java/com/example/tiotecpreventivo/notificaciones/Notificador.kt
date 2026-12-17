// Muestra el aviso de que todavía tienes acciones pendientes.

package com.example.tiotecpreventivo.notificaciones

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.tiotecpreventivo.ActividadPrincipal

class Notificador(private val context: Context) {

    // Nombre que Android usa para agrupar los avisos de TíoTec.
    private val canalId = "prevencion_digital"

    fun mostrarRecordatorio(titulo: String, texto: String) {
        // En Android 13 o posterior, revisa si el usuario permitió los avisos.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val permiso = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            )

            if (permiso != PackageManager.PERMISSION_GRANTED) return
        }

        val administrador = NotificationManagerCompat.from(context)
        if (!administrador.areNotificationsEnabled()) return

        // A partir de Android 8, registra el grupo de avisos en los ajustes.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(
                canalId,
                "Recordatorios preventivos",
                NotificationManager.IMPORTANCE_DEFAULT
            )

            canal.description = "Avisos para revisar tu plan preventivo"

            administrador.createNotificationChannel(canal)
            if (administrador.getNotificationChannel(canalId)?.importance == NotificationManager.IMPORTANCE_NONE) {
                return
            }
        }

        // Prepara lo que hará Android al tocar el aviso: abrir TíoTec.
        val intent = Intent(context, ActividadPrincipal::class.java)

        val abrirApp = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Arma el aviso con su ícono, el mensaje y la acción de abrir la app.
        val notificacion = NotificationCompat.Builder(context, canalId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(titulo)
            .setContentText(texto)
            .setContentIntent(abrirApp)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        try {
            administrador.notify(1001, notificacion)
        } catch (_: SecurityException) {
            // Si Android ya no permite mostrar el aviso, termina aquí.
        }
    }
}
