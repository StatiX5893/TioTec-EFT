// Consulta la API de consejos y expone a Compose los datos y el estado de carga.

package com.example.tiotecpreventivo.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tiotecpreventivo.repositorio.Consejo
import com.example.tiotecpreventivo.repositorio.ConsejosRepository
import com.google.gson.JsonParseException
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException

// Indica qué debe mostrar la pantalla: carga, aviso o consejos.
sealed interface EstadoConsejos {
    data object Inicial : EstadoConsejos
    data object Cargando : EstadoConsejos
    data object SinConfigurar : EstadoConsejos
    data class Listo(val consejos: List<Consejo>) : EstadoConsejos
    data object Error : EstadoConsejos
}

class ConsejosViewModel : ViewModel() {
    private val repositorio = ConsejosRepository()
    // La pantalla lee el estado. El ViewModel decide cuándo cambiarlo.
    private val _estado = MutableStateFlow<EstadoConsejos>(EstadoConsejos.Inicial)
    val estado = _estado.asStateFlow()

    // Pide los consejos cuando se abre la pantalla por primera vez.
    fun cargarSiHaceFalta() {
        if (_estado.value == EstadoConsejos.Inicial) cargar()
    }

    // Pide los consejos y muestra el resultado cuando llega.
    fun cargar() {
        // Evita iniciar dos consultas al mismo tiempo.
        if (_estado.value == EstadoConsejos.Cargando) return
        if (!repositorio.configurado) {
            _estado.value = EstadoConsejos.SinConfigurar
            return
        }
        _estado.value = EstadoConsejos.Cargando
        viewModelScope.launch {
            _estado.value = try {
                val consejos = repositorio.listar()
                // Solo acepta consejos que traen título y descripción.
                val validos = consejos.filter { !it.titulo.isNullOrBlank() && !it.descripcion.isNullOrBlank() }
                if (consejos.isNotEmpty() && validos.isEmpty()) {
                    EstadoConsejos.Error
                } else {
                    EstadoConsejos.Listo(validos)
                }
            } catch (_: IOException) {
                EstadoConsejos.Error
            } catch (_: HttpException) {
                EstadoConsejos.Error
            } catch (_: JsonParseException) {
                EstadoConsejos.Error
            }
        }
    }
}
