// Consulta los consejos en la API externa y prepara la lista para la app.

package com.example.tiotecpreventivo.repositorio

import com.example.tiotecpreventivo.BuildConfig
import com.google.gson.annotations.SerializedName
import java.net.URI
import java.net.URISyntaxException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Url

// Campos de cada consejo que el servidor devuelve en JSON.
data class Consejo(
    @SerializedName("titulo") val titulo: String?,
    @SerializedName("descripcion") val descripcion: String?,
    @SerializedName("categoria") val categoria: String?
)

internal interface ConsejosApi {
    // GET pide los consejos en la dirección indicada. Gson lee el JSON de la respuesta.
    @GET
    suspend fun listar(@Url endpoint: String): List<Consejo?>
}

internal class ConsejosRepository {
    // Solo se muestran consejos de estas cuatro categorías.
    private val categoriasPreventivas = setOf("respaldos", "actualizaciones", "autenticación", "recuperación")
    // Revisa que la dirección de la API sea HTTPS y tenga un servidor válido.
    private val endpoint = try {
        URI(BuildConfig.CONSEJOS_URL).takeIf {
            it.scheme.equals("https", ignoreCase = true) &&
                it.host != null && it.userInfo == null
        }
    } catch (_: URISyntaxException) {
        null
    }
    // El ViewModel puede mostrar un aviso cuando falta una dirección válida.
    val configurado = endpoint != null

    // Prepara Retrofit y Gson cuando se necesita consultar la API por primera vez.
    private val api by lazy {
        Retrofit.Builder()
            .baseUrl(requireNotNull(endpoint).resolve("/").toASCIIString())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ConsejosApi::class.java)
    }

    // Quita los valores nulos y compara las categorías sin espacios sobrantes ni mayúsculas.
    suspend fun listar(): List<Consejo> =
        api.listar(requireNotNull(endpoint).toASCIIString())
            .filterNotNull()
            .filter { it.categoria.orEmpty().trim().lowercase() in categoriasPreventivas }
}
