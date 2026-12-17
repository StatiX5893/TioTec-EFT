// Guarda lo que el usuario selecciona o escribe sobre su equipo.

package com.example.tiotecpreventivo.modelo

// Sirve para mostrar y aceptar las mismas dos opciones.
internal val sistemasOperativosCelular = listOf("Android", "iOS")

data class EstadoDispositivo(
    // El nombre y el sistema empiezan vacíos.
    val nombre: String = "",
    val sistemaOperativo: String = ""
)
