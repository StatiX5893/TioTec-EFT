package com.example.tiotecpreventivo.repositorio

import com.example.tiotecpreventivo.BuildConfig
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*

enum class RolCuenta { USUARIO, SUPERVISOR, EDITOR, ADMINISTRADOR }

data class PerfilCuenta(val id: String, val correo: String, val nombre: String, val rol: RolCuenta)
data class SesionCuenta(val token: String, val perfil: PerfilCuenta, val codigoRecuperacion: String?)
data class ResumenCuentas(val cuentas: Long, val evaluaciones: Long)
data class AvisoCuenta(val texto: String)

internal data class RegistroCuenta(val correo: String, val nombre: String, val clave: String)
internal data class AccesoCuenta(val correo: String, val clave: String)
internal data class RecuperacionCuenta(val correo: String, val codigo: String, val clave: String)
internal data class NombreCuenta(val nombre: String)
internal data class CambiarRol(val rol: RolCuenta)
internal data class CodigoCuenta(val codigo: String)

// Cuentas usa el mismo servidor que Evaluaciones, con sus propias rutas.
internal interface CuentasApi {
    @POST("api/cuentas/registro")
    suspend fun registrar(@Body datos: RegistroCuenta): SesionCuenta

    @POST("api/cuentas/sesiones")
    suspend fun iniciar(@Body datos: AccesoCuenta): SesionCuenta

    @POST("api/cuentas/recuperacion")
    suspend fun recuperar(@Body datos: RecuperacionCuenta): SesionCuenta

    @PUT("api/cuentas/mi-perfil/codigo-recuperacion")
    suspend fun renovarCodigo(@Header("Authorization") token: String): CodigoCuenta

    @DELETE("api/cuentas/sesiones/actual")
    suspend fun salir(@Header("Authorization") token: String)

    @PUT("api/cuentas/mi-perfil")
    suspend fun editar(@Header("Authorization") token: String, @Body datos: NombreCuenta): PerfilCuenta

    @GET("api/cuentas/resumen")
    suspend fun resumen(@Header("Authorization") token: String): ResumenCuentas

    @GET("api/cuentas/aviso")
    suspend fun aviso(@Header("Authorization") token: String): AvisoCuenta

    @PUT("api/cuentas/aviso")
    suspend fun publicar(@Header("Authorization") token: String, @Body aviso: AvisoCuenta): AvisoCuenta

    @GET("api/cuentas")
    suspend fun cuentas(@Header("Authorization") token: String): List<PerfilCuenta>

    @PUT("api/cuentas/{id}/rol")
    suspend fun asignar(@Header("Authorization") token: String, @Path("id") id: String, @Body rol: CambiarRol)
}

internal fun crearCuentasApi(): CuentasApi = Retrofit.Builder()
    .baseUrl(BuildConfig.EVALUACIONES_URL)
    .addConverterFactory(GsonConverterFactory.create())
    .build()
    .create(CuentasApi::class.java)
