// Actualiza y valida el formulario del dispositivo.

package com.example.tiotecpreventivo.viewmodel

import androidx.lifecycle.ViewModel
import com.example.tiotecpreventivo.modelo.ErroresDispositivo
import com.example.tiotecpreventivo.modelo.EstadoDispositivo
import com.example.tiotecpreventivo.modelo.sistemasOperativosCelular
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class DispositivoViewModel : ViewModel() {

    // El ViewModel puede cambiar _estado. La pantalla lee los cambios desde estado.
    private val _estado = MutableStateFlow(EstadoDispositivo())
    val estado = _estado.asStateFlow()

    // La pantalla lee estos mensajes para mostrarlos junto a los campos.
    private val _errores = MutableStateFlow(ErroresDispositivo())
    val errores = _errores.asStateFlow()

    // Actualiza el nombre a medida que el usuario escribe.
    fun onNombreChange(nombre: String) {
        _estado.update { it.copy(nombre = nombre) }
    }

    // Guarda el sistema operativo que el usuario seleccionó.
    fun onSistemaChange(sistema: String) {
        _estado.update { it.copy(sistemaOperativo = sistema) }
    }

    // Valida al continuar y publica un mensaje por cada campo inválido.
    fun validarFormulario(): Boolean {
        // El nombre necesita tres caracteres sin contar los espacios de los extremos.
        val formulario = _estado.value
        val nombreValido = formulario.nombre.trim().length >= 3
        val sistemaValido = formulario.sistemaOperativo in sistemasOperativosCelular

        _errores.value = ErroresDispositivo(
            nombre = if (nombreValido) null else "Ingresa un nombre de al menos 3 caracteres.",
            sistemaOperativo = if (sistemaValido) null else "Selecciona un sistema operativo."
        )
        // Continuar solo funciona si los dos campos son válidos.
        return nombreValido && sistemaValido
    }
}
