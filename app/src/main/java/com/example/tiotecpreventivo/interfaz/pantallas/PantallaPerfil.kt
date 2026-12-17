// Muestra el formulario de perfil y los errores que entrega el ViewModel.

package com.example.tiotecpreventivo.interfaz.pantallas

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.tiotecpreventivo.modelo.nivelesExperiencia
import com.example.tiotecpreventivo.viewmodel.PerfilViewModel

@Composable
fun PantallaPerfil(
    viewModel: PerfilViewModel,
    onContinuar: () -> Unit,
    onVolver: () -> Unit
) {
    // Observa el alias, el nivel seleccionado y los errores del formulario.
    val estado by viewModel.estado.collectAsState()
    val errores by viewModel.errores.collectAsState()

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
                text = "Perfil",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )

            // Envía el alias al ViewModel al escribir y muestra el aviso si es inválido.
            OutlinedTextField(
                value = estado.alias,
                onValueChange = viewModel::onAliasChange,
                label = { Text("Alias") },
                singleLine = true,
                isError = errores.alias != null,
                supportingText = { errores.alias?.let { Text(it) } },
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "Nivel de experiencia digital",
                style = MaterialTheme.typography.titleMedium
            )

            // Dibuja un selector por cada nivel permitido.
            nivelesExperiencia.forEach { nivel ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = estado.nivelExperiencia == nivel,
                        onClick = { viewModel.onNivelChange(nivel) }
                    )
                    Text(nivel)
                }
            }

            // Muestra el aviso del nivel solo si hay un mensaje de error.
            errores.nivelExperiencia?.let { mensaje ->
                Text(
                    text = mensaje,
                    color = MaterialTheme.colorScheme.error
                )
            }

            // Al pulsar Continuar, el ViewModel valida el formulario antes de navegar.
            Button(
                onClick = { if (viewModel.validarFormulario()) onContinuar() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Continuar")
            }

            OutlinedButton(onClick = onVolver, modifier = Modifier.fillMaxWidth()) {
                Text("Volver")
            }
        }
    }
}