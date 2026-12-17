// Actualiza y valida el formulario del perfil desde su estado observable.

package com.example.tiotecpreventivo.viewmodel

import androidx.lifecycle.ViewModel
import com.example.tiotecpreventivo.modelo.ErroresPerfil
import com.example.tiotecpreventivo.modelo.EstadoPerfil
import com.example.tiotecpreventivo.modelo.nivelesExperiencia
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class PerfilViewModel : ViewModel() {

    // El ViewModel puede cambiar _estado. La pantalla lee los cambios desde estado.
    private val _estado = MutableStateFlow(EstadoPerfil())
    val estado = _estado.asStateFlow()

    // La pantalla lee estos mensajes para mostrarlos junto a los campos.
    private val _errores = MutableStateFlow(ErroresPerfil())
    val errores = _errores.asStateFlow()

    // Actualiza el alias a medida que el usuario escribe.
    fun onAliasChange(nuevoAlias: String) {
        _estado.update { it.copy(alias = nuevoAlias) }
    }

    // Guarda el nivel de experiencia elegido.
    fun onNivelChange(nuevoNivel: String) {
        _estado.update { it.copy(nivelExperiencia = nuevoNivel) }
    }

    // Valida al continuar y publica un mensaje por cada campo inválido.
    fun validarFormulario(): Boolean {
        // El alias necesita tres caracteres sin contar los espacios de los extremos.
        val formulario = _estado.value
        val aliasValido = formulario.alias.trim().length >= 3
        val nivelValido = formulario.nivelExperiencia in nivelesExperiencia

        _errores.value = ErroresPerfil(
            alias = if (aliasValido) null else "El alias debe tener al menos 3 caracteres.",
            nivelExperiencia = if (nivelValido) null else "Selecciona tu nivel de experiencia."
        )
        // Continuar solo funciona si los dos campos son válidos.
        return aliasValido && nivelValido
    }
}
