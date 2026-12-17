// Muestra los consejos preventivos y avisa si todavía están cargando o si algo falla.

package com.example.tiotecpreventivo.interfaz.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.tiotecpreventivo.viewmodel.ConsejosViewModel
import com.example.tiotecpreventivo.viewmodel.EstadoConsejos

@Composable
fun PantallaConsejos(viewModel: ConsejosViewModel, onVolver: () -> Unit) {
    // Observa lo que pasa con la carga para actualizar la pantalla.
    val estado by viewModel.estado.collectAsState()

    // Al entrar, pide los consejos si el ViewModel todavía no los ha cargado.
    LaunchedEffect(viewModel) { viewModel.cargarSiHaceFalta() }

    // Respeta el espacio de las barras del teléfono y deja deslizar la lista.
    Scaffold { espacioDelSistema ->
        LazyColumn(
            modifier = Modifier.padding(espacioDelSistema).fillMaxSize(),
            contentPadding = PaddingValues(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "Consejos preventivos",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.headlineMedium
                )
            }

            // Elige qué mostrar según el resultado de la consulta.
            when (val actual = estado) {
                EstadoConsejos.Inicial, EstadoConsejos.Cargando -> item {
                    CircularProgressIndicator()
                }
                EstadoConsejos.SinConfigurar -> item {
                    Text("Falta configurar el servicio de consejos.")
                }
                EstadoConsejos.Error -> item {
                    Text("No pudimos cargar los consejos.")
                    // Al tocar Reintentar, el ViewModel vuelve a pedir los datos.
                    Button(onClick = viewModel::cargar) { Text("Reintentar") }
                }
                is EstadoConsejos.Listo -> {
                    if (actual.consejos.isEmpty()) {
                        item { Text("Por ahora no hay consejos disponibles.") }
                    } else {
                        // Muestra una tarjeta con el título y la descripción de cada consejo.
                        items(actual.consejos) { consejo ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(consejo.titulo.orEmpty(), style = MaterialTheme.typography.titleMedium)
                                    Text(consejo.descripcion.orEmpty())
                                }
                            }
                        }
                    }
                }
            }

            // La navegación indica qué hacer al tocar Volver.
            item {
                OutlinedButton(onClick = onVolver, modifier = Modifier.fillMaxWidth()) {
                    Text("Volver")
                }
            }
        }
    }
}
