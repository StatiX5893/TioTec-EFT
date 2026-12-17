// Coordina el historial local y su intercambio con el servicio de evaluaciones.

package com.example.tiotecpreventivo.repositorio

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.tiotecpreventivo.modelo.EvaluacionGuardada
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.HttpException

// Abre el espacio donde se guarda el historial en el celular.
private val Context.historialDataStore by preferencesDataStore(
    name = "historial_evaluaciones"
)

class RepositorioHistorial(context: Context) {

    private val appContext = context.applicationContext
    // Una clave guarda los registros y la otra anota qué borrados faltan enviar.
    private val claveHistorial = stringPreferencesKey("evaluaciones")
    private val claveEliminaciones = stringSetPreferencesKey("evaluaciones_por_eliminar")
    private val planes = RepositorioPlan(context)
    private val api = crearEvaluacionesApi()
    val servidorConfigurado = api != null

    // Lee el historial de DataStore y entrega una lista observable.
    val evaluaciones: Flow<List<EvaluacionGuardada>> =
        appContext.historialDataStore.data.map { preferencias ->
            leerEvaluaciones(preferencias[claveHistorial] ?: "[]")
        }

    // Guarda el registro local y lo marca para un próximo envío cuando hay servidor.
    suspend fun guardar(evaluacion: EvaluacionGuardada) {
        actualizarHistorial { anteriores ->
            // El registro nuevo aparece primero.
            listOf(evaluacion.copy(sincronizada = if (servidorConfigurado) false else null)) +
                anteriores.filterNot { it.id == evaluacion.id }
        }
    }

    // Cambia el alias y el dispositivo del registro elegido.
    suspend fun editar(id: String, alias: String, dispositivo: String) {
        actualizarHistorial { registros ->
            registros.map { evaluacion ->
                if (evaluacion.id == id) evaluacion.copy(
                    aliasFicticio = alias,
                    dispositivoFicticio = dispositivo,
                    sincronizada = if (servidorConfigurado) false else null
                ) else evaluacion
            }
        }
    }

    // Retira el registro local y anota el borrado para sincronizarlo cuando corresponda.
    suspend fun eliminar(id: String) {
        appContext.historialDataStore.edit { preferencias ->
            val registros = leerEvaluaciones(preferencias[claveHistorial] ?: "[]")
            preferencias[claveHistorial] = convertirATexto(registros.filterNot { it.id == id })
            if (servidorConfigurado) {
                preferencias[claveEliminaciones] = preferencias[claveEliminaciones].orEmpty() + id
            }
        }
        planes.descartar(id)
    }

    // Aplica primero los borrados, envía los cambios pendientes y al final descarga el historial.
    suspend fun sincronizar() {
        val servidor = api ?: return
        val eliminaciones = appContext.historialDataStore.data.first()[claveEliminaciones].orEmpty()
        // Quita el aviso de borrado pendiente cuando el servidor confirma la evaluación y el plan.
        for (id in eliminaciones) {
            val respuesta = servidor.eliminar(id)
            if (!respuesta.isSuccessful) throw HttpException(respuesta)
            planes.eliminarEnServidor(id)
            appContext.historialDataStore.edit { preferencias ->
                preferencias[claveEliminaciones] = preferencias[claveEliminaciones].orEmpty() - id
            }
        }

        // Solo se envían registros marcados como pendientes.
        evaluaciones.first().filter { it.sincronizada == false }.forEach { pendiente ->
            val respuesta = servidor.guardar(pendiente.id, EvaluacionRemota(pendiente))
            if (!respuesta.isSuccessful) throw HttpException(respuesta)
            actualizarHistorial { locales ->
                locales.map { registro ->
                    if (registro.id == pendiente.id) registro.copy(sincronizada = true) else registro
                }
            }
        }

        // Junta las evaluaciones por ID y conserva los cambios que aún son locales.
        val remotas = servidor.listar().mapNotNull { it.paraHistorial() }
        actualizarHistorial { locales ->
            val porId = remotas.associateBy { it.id }.toMutableMap()
            for (local in locales) {
                if (local.sincronizada != true) porId[local.id] = local
            }
            porId.values.sortedByDescending { it.fecha }
        }
    }

    // Lee, modifica y vuelve a guardar la lista dentro de una misma operación de DataStore.
    private suspend fun actualizarHistorial(
        actualizar: (List<EvaluacionGuardada>) -> List<EvaluacionGuardada>
    ) {
        appContext.historialDataStore.edit { preferencias ->
            val anteriores = leerEvaluaciones(preferencias[claveHistorial] ?: "[]")
            preferencias[claveHistorial] = convertirATexto(actualizar(anteriores))
        }
    }

    // Convierte el JSON guardado en registros Kotlin.
    private fun leerEvaluaciones(texto: String): List<EvaluacionGuardada> {
        val arreglo = JSONArray(texto)
        return List(arreglo.length()) { indice ->
            val objeto = arreglo.getJSONObject(indice)
            EvaluacionGuardada(
                id = objeto.getString("id"),
                fecha = objeto.getLong("fecha"),
                aliasFicticio = objeto.getString("alias"),
                dispositivoFicticio = objeto.getString("dispositivo"),
                tieneRespaldos = objeto.getBoolean("respaldos"),
                tieneActualizaciones = objeto.getBoolean("actualizaciones"),
                tieneDobleFactor = objeto.getBoolean("dobleFactor"),
                tieneRecuperacion = objeto.getBoolean("recuperacion"),
                sincronizada = if (objeto.has("sincronizada")) objeto.getBoolean("sincronizada") else null
            )
        }
    }

    // Convierte los registros a JSON para guardarlos como una preferencia.
    private fun convertirATexto(
        evaluaciones: List<EvaluacionGuardada>
    ): String {
        val arreglo = JSONArray()

        evaluaciones.forEach { evaluacion ->
            val objeto = JSONObject()
                .put("id", evaluacion.id)
                .put("fecha", evaluacion.fecha)
                .put("alias", evaluacion.aliasFicticio)
                .put("dispositivo", evaluacion.dispositivoFicticio)
                .put("respaldos", evaluacion.tieneRespaldos)
                .put("actualizaciones", evaluacion.tieneActualizaciones)
                .put("dobleFactor", evaluacion.tieneDobleFactor)
                .put("recuperacion", evaluacion.tieneRecuperacion)
            // Guarda el estado de sincronización cuando se conoce.
            evaluacion.sincronizada?.let { objeto.put("sincronizada", it) }

            arreglo.put(objeto)
        }

        return arreglo.toString()
    }
}
