// Contiene los avisos que la pantalla muestra para el nombre y el sistema.

package com.example.tiotecpreventivo.modelo

data class ErroresDispositivo(
    // Cada campo empieza sin aviso. Si falla una validación, recibe un mensaje.
    val nombre: String? = null,
    val sistemaOperativo: String? = null
)
