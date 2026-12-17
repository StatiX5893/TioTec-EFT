// Declara las peticiones Retrofit entre la app y el microservicio del plan.

package com.example.tiotecpreventivo.repositorio

import com.example.tiotecpreventivo.BuildConfig
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.PUT
import retrofit2.http.Path

internal interface PlanApi {
    // Envía las acciones y su número de versión para la evaluación indicada.
    @PUT("api/plans/mobile/{id}")
    suspend fun guardar(@Path("id") id: String, @Body plan: RequestBody): Response<Void>

    // Elimina del servidor el plan que pertenece a la evaluación indicada.
    @DELETE("api/plans/mobile/{id}")
    suspend fun eliminar(@Path("id") id: String): Response<Void>
}

// Construye el cliente Retrofit a partir de la URL del servicio de planes.
internal fun crearPlanApi(): PlanApi? {
    val url = BuildConfig.PLAN_URL
    if (url.isBlank()) return null

    // El repositorio ya prepara el JSON que se enviará.
    return Retrofit.Builder().baseUrl(url).build().create(PlanApi::class.java)
}
