// Coordina el plan guardado localmente y el envío de cambios al microservicio mediante PlanApi.

package com.example.tiotecpreventivo.repositorio

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.tiotecpreventivo.modelo.AccionPreventiva
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.MediaType
import okhttp3.RequestBody
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.HttpException

// Abre el espacio donde se guarda el plan en el celular.
private val Context.planDataStore by preferencesDataStore(
    name = "plan_preventivo"
)
// Evita que dos envíos o borrados del plan modifiquen el servidor a la vez.
private val mutexEnviosPlan = Mutex()

// Une el ID de la evaluación con las acciones que se muestran en Plan.
data class PlanGuardado(
    val evaluacionId: String? = null,
    val acciones: List<AccionPreventiva> = emptyList()
)

class RepositorioPlan(context: Context) {

    private val appContext = context.applicationContext

    private val claveAcciones = stringPreferencesKey("acciones")
    private val claveEvaluacion = stringPreferencesKey("evaluacion_del_plan")
    // Distingue qué acciones se completaron y qué versiones faltan enviar.
    private val prefijoProgreso = "acciones_completadas_"
    private val prefijoEnvio = "plan_pendiente_"
    private val api = crearPlanApi()
    val servidorConfigurado = api != null

    // Lee los datos guardados y los convierte en acciones.
    val plan: Flow<PlanGuardado> =
        appContext.planDataStore.data.map { preferencias ->
            val texto = preferencias[claveAcciones] ?: "[]"
            val arreglo = JSONArray(texto)
            val acciones = List(arreglo.length()) { indice ->
                val objeto = arreglo.getJSONObject(indice)
                AccionPreventiva(
                    id = objeto.getString("id"),
                    descripcion = objeto.getString("descripcion"),
                    completada = objeto.getBoolean("completada")
                )
            }

            PlanGuardado(preferencias[claveEvaluacion], acciones)
        }

    // Agrupa las acciones completadas por evaluación para mostrarlas en el historial.
    val progreso: Flow<Map<String, Set<String>>> = appContext.planDataStore.data.map { preferencias ->
        preferencias.asMap().keys
            .filter { it.name.startsWith(prefijoProgreso) }
            .associate { clave ->
                clave.name.removePrefix(prefijoProgreso) to
                    preferencias[stringSetPreferencesKey(clave.name)].orEmpty()
            }
    }

    // Guarda el progreso en DataStore y prepara el envío por Retrofit cuando hay servidor.
    suspend fun guardarPlan(
        evaluacionId: String?,
        acciones: List<AccionPreventiva>,
        soloSiEsActivo: Boolean = false
    ) {
        // Convierte la lista de acciones en texto JSON para poder guardarla.
        val arreglo = JSONArray()
        for (accion in acciones) {
            val objeto = JSONObject()
                .put("id", accion.id)
                .put("descripcion", accion.descripcion)
                .put("completada", accion.completada)
            arreglo.put(objeto)
        }

        appContext.planDataStore.edit { preferencias ->
            // Si cambió la evaluación abierta, evita reemplazar el plan que ahora está en pantalla.
            if (soloSiEsActivo && preferencias[claveEvaluacion] != evaluacionId) return@edit
            preferencias[claveAcciones] = arreglo.toString()
            if (evaluacionId == null) {
                preferencias.remove(claveEvaluacion)
            } else {
                preferencias[claveEvaluacion] = evaluacionId
                preferencias[stringSetPreferencesKey("$prefijoProgreso$evaluacionId")] =
                    acciones.filter { it.completada }.map { it.id }.toSet()
                if (servidorConfigurado) prepararEnvio(preferencias, evaluacionId, arreglo)
            }
        }
    }

    // Borra el progreso local y los envíos pendientes de la evaluación indicada.
    suspend fun descartar(evaluacionId: String) {
        appContext.planDataStore.edit { preferencias ->
            if (preferencias[claveEvaluacion] == evaluacionId) {
                preferencias.remove(claveEvaluacion)
                preferencias.remove(claveAcciones)
            }
            preferencias.remove(stringSetPreferencesKey("$prefijoProgreso$evaluacionId"))
            preferencias.remove(stringPreferencesKey("$prefijoEnvio$evaluacionId"))
            preferencias.remove(claveRevision(evaluacionId))
        }
    }

    // Retira el plan relacionado cuando un borrado del historial llega al servidor.
    suspend fun eliminarEnServidor(evaluacionId: String) = mutexEnviosPlan.withLock {
        descartar(evaluacionId)
        val servidor = api ?: return@withLock
        val respuesta = servidor.eliminar(evaluacionId)
        if (!respuesta.isSuccessful) throw HttpException(respuesta)
    }

    // Envía las versiones pendientes y espera la confirmación del servidor.
    suspend fun sincronizar() = mutexEnviosPlan.withLock {
        val servidor = api ?: return@withLock

        // Incluye el plan que ya existía cuando se instaló la sincronización.
        appContext.planDataStore.edit { preferencias ->
            val evaluacionId = preferencias[claveEvaluacion] ?: return@edit
            if (preferencias[claveRevision(evaluacionId)] == null) {
                prepararEnvio(preferencias, evaluacionId, JSONArray(preferencias[claveAcciones] ?: "[]"))
            }
        }

        val preferencias = appContext.planDataStore.data.first()
        for (clave in preferencias.asMap().keys) {
            if (!clave.name.startsWith(prefijoEnvio)) continue
            val claveEnvio = stringPreferencesKey(clave.name)
            val mensaje = preferencias[claveEnvio] ?: continue
            val id = clave.name.removePrefix(prefijoEnvio)
            val cuerpo = RequestBody.create(MediaType.parse("application/json; charset=utf-8"), mensaje)
            val respuesta = servidor.guardar(id, cuerpo)
            if (!respuesta.isSuccessful) throw HttpException(respuesta)

            appContext.planDataStore.edit { actuales ->
                // Borra el envío pendiente solo si sigue siendo el mismo. Así conserva cambios más nuevos.
                if (actuales[claveEnvio] == mensaje) actuales.remove(claveEnvio)
            }
        }
    }

    // Cada cambio recibe un número de versión y queda listo para enviarse.
    private fun prepararEnvio(preferencias: MutablePreferences, evaluacionId: String, acciones: JSONArray) {
        val claveRevision = claveRevision(evaluacionId)
        val revision = (preferencias[claveRevision] ?: 0L) + 1L
        preferencias[claveRevision] = revision
        preferencias[stringPreferencesKey("$prefijoEnvio$evaluacionId")] = JSONObject()
            .put("revision", revision)
            .put("acciones", acciones)
            .toString()
    }

    // Identifica la última revisión de este plan en DataStore.
    private fun claveRevision(evaluacionId: String) = longPreferencesKey("revision_plan_$evaluacionId")
}
