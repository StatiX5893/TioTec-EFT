// Elige los colores y aplica el estilo de texto de TíoTec.

package com.example.tiotecpreventivo.interfaz.tema

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// Colores de respaldo para teléfonos con Android anterior a 12.
private val PaletaOscura = darkColorScheme(
    primary = Color(0xFFD0BCFF),
    secondary = Color(0xFFCCC2DC),
    tertiary = Color(0xFFEFB8C8)
)

private val PaletaClara = lightColorScheme(
    primary = Color(0xFF6650A4),
    secondary = Color(0xFF625B71),
    tertiary = Color(0xFF7D5260)
)

@Composable
fun TemaTioTecPreventivo(content: @Composable () -> Unit) {
    val temaOscuro = isSystemInDarkTheme()

    // En Android 12 o posterior, usa los colores del dispositivo.
    val paleta = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val contexto = LocalContext.current
            if (temaOscuro) dynamicDarkColorScheme(contexto) else dynamicLightColorScheme(contexto)
        }
        temaOscuro -> PaletaOscura
        else -> PaletaClara
    }

    // Las pantallas que están dentro reciben la misma paleta y tipografía.
    MaterialTheme(colorScheme = paleta, typography = TipografiaTioTec, content = content)
}
