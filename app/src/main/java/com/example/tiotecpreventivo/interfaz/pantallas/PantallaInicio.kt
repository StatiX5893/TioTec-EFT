// Muestra las opciones principales y permite entrar a los flujos de la app.

package com.example.tiotecpreventivo.interfaz.pantallas

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

@Composable
fun PantallaInicio(
    onComenzar: () -> Unit,
    onVerPlan: () -> Unit,
    onVerHistorial: () -> Unit,
    onVerConsejos: () -> Unit,
    onCuenta: () -> Unit
) {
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
                text = "TíoTec Preventivo",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.headlineMedium
            )

            Text("Cuida tu seguridad digital paso a paso.", style = MaterialTheme.typography.bodyLarge)

            // Resume qué revisa la evaluación antes de que el usuario la empiece.
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Evaluación preventiva",
                        style = MaterialTheme.typography.titleLarge
                    )

                    Text(
                        text = "Revisa tus hábitos de respaldo, " +
                                "actualización y protección de cuentas."
                    )
                }
            }

            // Cada botón avisa a la navegación qué pantalla abrir.
            Button(onClick = onComenzar, modifier = Modifier.fillMaxWidth()) {
                Text("Comenzar evaluación")
            }

            OutlinedButton(onClick = onVerPlan, modifier = Modifier.fillMaxWidth()) {
                Text("Ver plan preventivo")
            }

            OutlinedButton(onClick = onVerHistorial, modifier = Modifier.fillMaxWidth()) {
                Text("Ver historial")
            }

            OutlinedButton(onClick = onCuenta, modifier = Modifier.fillMaxWidth()) {
                Text("Mi cuenta")
            }

            OutlinedButton(onClick = onVerConsejos, modifier = Modifier.fillMaxWidth()) {
                Text("Consejos preventivos")
            }
        }
    }
}

// Muestra el diseño en Android Studio con botones de ejemplo.
@Preview(showBackground = true)
@Composable
private fun VistaPreviaInicio() {
    MaterialTheme {
        PantallaInicio(
            onComenzar = {},
            onVerPlan = {},
            onVerHistorial = {},
            onVerConsejos = {},
            onCuenta = {}
        )
    }
}
