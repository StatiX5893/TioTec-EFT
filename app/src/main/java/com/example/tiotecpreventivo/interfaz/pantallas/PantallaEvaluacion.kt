// Muestra las preguntas, recibe las respuestas y permite continuar al resultado.

package com.example.tiotecpreventivo.interfaz.pantallas

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.tiotecpreventivo.viewmodel.EvaluacionViewModel

@Composable
fun PantallaEvaluacion(
    viewModel: EvaluacionViewModel,
    onVerResultado: () -> Unit,
    onVolver: () -> Unit
) {
    // Lee las respuestas que el usuario ya eligió.
    val estado by viewModel.estado.collectAsState()

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Evaluación preventiva",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )

            Text(
                text = "Responde según tus hábitos de seguridad en el celular " +
                        "y en las cuentas que usas."
            )

            // Cada tarjeta muestra una pregunta y envía su respuesta al ViewModel.
            PreguntaPreventiva(
                titulo = "¿Haces copias de seguridad de las fotos y archivos de tu celular?",
                respuesta = estado.tieneRespaldos,
                onRespuesta = viewModel::onRespaldosChange
            )

            PreguntaPreventiva(
                titulo = "¿Mantienes actualizado el sistema operativo de tu celular?",
                respuesta = estado.tieneActualizaciones,
                onRespuesta = viewModel::onActualizacionesChange
            )

            PreguntaPreventiva(
                titulo = "¿Usas la verificación en dos pasos en tus cuentas importantes?",
                respuesta = estado.tieneDobleFactor,
                onRespuesta = viewModel::onDobleFactorChange
            )

            PreguntaPreventiva(
                titulo = "¿Tienes un correo o teléfono de recuperación actualizado en tus cuentas?",
                respuesta = estado.tieneRecuperacion,
                onRespuesta = viewModel::onRecuperacionChange
            )

            // Muestra el aviso si faltan respuestas y anima su aparición.
            AnimatedVisibility(visible = estado.error != null) {
                Text(
                    text = estado.error
                        ?: "Responde todas las preguntas antes de continuar.",
                    color = MaterialTheme.colorScheme.error
                )
            }

            // La navegación recibe el aviso solo si todas las preguntas están contestadas.
            Button(
                onClick = { if (viewModel.validarEvaluacion()) onVerResultado() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Ver resultado")
            }

            OutlinedButton(onClick = onVolver, modifier = Modifier.fillMaxWidth()) {
                Text("Volver al dispositivo")
            }
        }
    }
}

// Dibuja una tarjeta con las opciones Sí y No.
@Composable
private fun PreguntaPreventiva(
    titulo: String,
    respuesta: Boolean?,
    onRespuesta: (Boolean) -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleMedium
            )

            // Mientras no haya respuesta, las dos opciones aparecen sin marcar.
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(
                    selected = respuesta == true,
                    onClick = { onRespuesta(true) }
                )
                Text("Sí")

                Spacer(modifier = Modifier.width(16.dp))

                RadioButton(
                    selected = respuesta == false,
                    onClick = { onRespuesta(false) }
                )
                Text("No")
            }
        }
    }
}