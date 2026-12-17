// Define el estilo de texto bodyLarge que usa el subtítulo de Inicio.

package com.example.tiotecpreventivo.interfaz.tema

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

internal val TipografiaTioTec = Typography(
    // Usa la letra del dispositivo en peso normal.
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    )
)
