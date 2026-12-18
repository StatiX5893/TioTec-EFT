package com.example.tiotecpreventivo.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tiotecpreventivo.repositorio.*
import com.google.gson.JsonParseException
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject
import org.json.JSONException
import retrofit2.HttpException

data class EstadoCuenta(
    val perfil: PerfilCuenta? = null,
    val codigo: String? = null,
    val resumen: ResumenCuentas? = null,
    val aviso: String? = null,
    val cuentas: List<PerfilCuenta> = emptyList(),
    val ocupado: Boolean = false,
    val mensaje: String? = null
)

class CuentaViewModel : ViewModel() {
    private val api by lazy { crearCuentasApi() }
    // El token se conserva solo mientras la actividad existe.
    private var token: String? = null
    private val _estado = MutableStateFlow(EstadoCuenta())
    val estado = _estado.asStateFlow()

    fun registrar(correo: String, nombre: String, clave: String) = ejecutar {
        abrir(api.registrar(RegistroCuenta(correo, nombre, clave)))
    }

    fun iniciar(correo: String, clave: String) = ejecutar {
        abrir(api.iniciar(AccesoCuenta(correo, clave)))
    }

    fun recuperar(correo: String, codigo: String, clave: String) = ejecutar {
        abrir(api.recuperar(RecuperacionCuenta(correo, codigo.trim(), clave)))
    }

    fun ocultarCodigo() = _estado.update { it.copy(codigo = null) }

    fun renovarCodigo() = conSesion { cabecera ->
        val codigo = api.renovarCodigo(cabecera).codigo
        _estado.update { it.copy(codigo = codigo) }
    }

    fun editar(nombre: String) = conSesion { cabecera ->
        val perfil = api.editar(cabecera, NombreCuenta(nombre))
        _estado.update { it.copy(perfil = perfil, mensaje = "Perfil actualizado.") }
    }

    fun aviso() = conSesion { cabecera ->
        val texto = api.aviso(cabecera).texto
        _estado.update { it.copy(aviso = texto) }
    }

    fun publicar(texto: String) = conSesion { cabecera ->
        val aviso = api.publicar(cabecera, AvisoCuenta(texto)).texto
        _estado.update { it.copy(aviso = aviso, mensaje = "Aviso actualizado.") }
    }

    fun resumen() = conSesion { cabecera ->
        val resumen = api.resumen(cabecera)
        _estado.update { it.copy(resumen = resumen) }
    }

    fun cuentas() = conSesion { cabecera ->
        val cuentas = api.cuentas(cabecera)
        _estado.update { it.copy(cuentas = cuentas) }
    }

    fun asignar(id: String, rol: RolCuenta) = conSesion { cabecera ->
        api.asignar(cabecera, id, CambiarRol(rol))
        val cuentas = api.cuentas(cabecera)
        _estado.update { it.copy(cuentas = cuentas, mensaje = "Rol actualizado.") }
    }

    fun salir() = conSesion { cabecera ->
        api.salir(cabecera)
        cerrar("Sesión cerrada.")
    }

    private fun abrir(sesion: SesionCuenta) {
        token = sesion.token
        _estado.value = EstadoCuenta(perfil = sesion.perfil, codigo = sesion.codigoRecuperacion)
    }

    private fun cerrar(mensaje: String) {
        token = null
        _estado.value = EstadoCuenta(mensaje = mensaje)
    }

    private fun conSesion(operacion: suspend (String) -> Unit) {
        val actual = token ?: return
        ejecutar { operacion("Bearer $actual") }
    }

    private fun ejecutar(operacion: suspend () -> Unit) {
        if (_estado.value.ocupado) return
        _estado.update { it.copy(ocupado = true, mensaje = null) }
        viewModelScope.launch {
            try {
                operacion()
            } catch (error: HttpException) {
                if (error.code() == 401 && token != null) {
                    cerrar("Tu sesión terminó. Inicia sesión de nuevo.")
                } else {
                    val texto = mensajeServidor(error)
                    _estado.update { it.copy(mensaje = texto) }
                }
            } catch (_: IOException) {
                _estado.update { it.copy(mensaje = "No se pudo conectar al servidor de cuentas.") }
            } catch (_: JsonParseException) {
                _estado.update { it.copy(mensaje = "El servidor envió una respuesta inválida.") }
            } finally {
                _estado.update { it.copy(ocupado = false) }
            }
        }
    }

    private fun mensajeServidor(error: HttpException): String {
        val detalle = error.response()?.errorBody()?.string().orEmpty()
        return try {
            JSONObject(detalle).optString("mensaje").ifBlank { "Solicitud rechazada (${error.code()})." }
        } catch (_: JSONException) {
            "Solicitud rechazada (${error.code()})."
        }
    }
}
