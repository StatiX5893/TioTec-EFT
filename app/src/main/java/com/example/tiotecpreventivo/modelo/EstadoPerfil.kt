// Guarda el alias y el nivel elegidos en el formulario de Perfil.

package com.example.tiotecpreventivo.modelo

// La pantalla ofrece estos niveles y el ViewModel acepta estas mismas opciones.
internal val nivelesExperiencia = listOf("Básico", "Intermedio", "Avanzado")

data class EstadoPerfil(
    // El alias y el nivel empiezan vacíos.
    val alias: String = "",
    val nivelExperiencia: String = ""
)