// Declara las peticiones Retrofit que comunican la app con la API de evaluaciones.

package com.example.tiotecpreventivo.repositorio

import com.example.tiotecpreventivo.BuildConfig
import com.example.tiotecpreventivo.modelo.EvaluacionGuardada
import com.google.gson.annotations.SerializedName
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Path

internal interface EvaluacionesApi {
    // Consulta el historial que el microservicio de Spring Boot guarda en MySQL.
    @GET("api/evaluations/mobile")
    suspend fun listar(): List<EvaluacionRemota>

    // Envía la evaluación en JSON. El ID de la ruta indica qué registro se guarda.
    @PUT("api/evaluations/mobile/{id}")
    suspend fun guardar(@Path("id") id: String, @Body evaluacion: EvaluacionRemota): Response<Void>

    // Pide eliminar del servidor la evaluación identificada por su UUID.
    @DELETE("api/evaluations/mobile/{id}")
    suspend fun eliminar(@Path("id") id: String): Response<Void>
}

// Usa la URL de la configuración y registra Gson para leer y escribir JSON.
internal fun crearEvaluacionesApi(): EvaluacionesApi? {
    val url = BuildConfig.EVALUACIONES_URL
    if (url.isBlank()) return null

    return Retrofit.Builder()
        .baseUrl(url)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(EvaluacionesApi::class.java)
}

// Estos son los nombres de los datos que entiende el servidor.
internal data class EvaluacionRemota(
    @SerializedName("id") val id: String,
    @SerializedName("fecha") val fecha: Long,
    @SerializedName("alias") val alias: String,
    @SerializedName("dispositivo") val dispositivo: String,
    @SerializedName("respuestas") val respuestas: List<Boolean>
) {
    // Arma el registro que se envía y coloca las respuestas en el orden del cuestionario.
    constructor(evaluacion: EvaluacionGuardada) : this(
        evaluacion.id,
        evaluacion.fecha,
        evaluacion.aliasFicticio,
        evaluacion.dispositivoFicticio,
        listOf(
            evaluacion.tieneRespaldos,
            evaluacion.tieneActualizaciones,
            evaluacion.tieneDobleFactor,
            evaluacion.tieneRecuperacion
        )
    )

    // Convierte la respuesta REST en el modelo que usa la pantalla de historial.
    fun paraHistorial(): EvaluacionGuardada? {
        // Solo se pueden mostrar evaluaciones con las cuatro respuestas.
        if (respuestas.size != 4) return null

        return EvaluacionGuardada(
            id = id,
            fecha = fecha,
            aliasFicticio = alias,
            dispositivoFicticio = dispositivo,
            tieneRespaldos = respuestas[0],
            tieneActualizaciones = respuestas[1],
            tieneDobleFactor = respuestas[2],
            tieneRecuperacion = respuestas[3],
            sincronizada = true
        )
    }
}
