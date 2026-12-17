// Contiene los avisos que la pantalla muestra para el alias y el nivel.

package com.example.tiotecpreventivo.modelo

data class ErroresPerfil(
    // Cada campo empieza sin aviso. Si falla una validación, recibe un mensaje.
    val alias: String? = null,
    val nivelExperiencia: String? = null
)