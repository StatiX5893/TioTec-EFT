// Define las rutas de Compose y conecta cada destino con su pantalla y su ViewModel.

package com.example.tiotecpreventivo.navegacion

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.tiotecpreventivo.interfaz.pantallas.PantallaConsejos
import com.example.tiotecpreventivo.interfaz.pantallas.PantallaCuenta
import com.example.tiotecpreventivo.interfaz.pantallas.PantallaDispositivo
import com.example.tiotecpreventivo.interfaz.pantallas.PantallaEvaluacion
import com.example.tiotecpreventivo.interfaz.pantallas.PantallaHistorial
import com.example.tiotecpreventivo.interfaz.pantallas.PantallaInicio
import com.example.tiotecpreventivo.interfaz.pantallas.PantallaPerfil
import com.example.tiotecpreventivo.interfaz.pantallas.PantallaPlan
import com.example.tiotecpreventivo.interfaz.pantallas.PantallaResultado
import com.example.tiotecpreventivo.viewmodel.ConsejosViewModel
import com.example.tiotecpreventivo.viewmodel.CuentaViewModel
import com.example.tiotecpreventivo.viewmodel.DispositivoViewModel
import com.example.tiotecpreventivo.viewmodel.EvaluacionViewModel
import com.example.tiotecpreventivo.viewmodel.HistorialViewModel
import com.example.tiotecpreventivo.viewmodel.PerfilViewModel
import com.example.tiotecpreventivo.viewmodel.PlanViewModel

@Composable
fun NavegacionApp(
    perfilViewModel: PerfilViewModel,
    dispositivoViewModel: DispositivoViewModel,
    evaluacionViewModel: EvaluacionViewModel,
    planViewModel: PlanViewModel,
    historialViewModel: HistorialViewModel,
    consejosViewModel: ConsejosViewModel,
    cuentaViewModel: CuentaViewModel
) {
    // Recuerda qué pantalla está abierta y a cuáles se puede volver.
    val navController = rememberNavController()

    // Inicio se abre primero. Debajo se indica qué pantalla corresponde a cada ruta.
    NavHost(
        navController = navController,
        startDestination = "inicio"
    ) {
        composable("inicio") {
            PantallaInicio(
                onComenzar = { navController.navigate("perfil") },
                onVerPlan = { navController.navigate("plan") },
                onVerHistorial = { navController.navigate("historial") },
                onVerConsejos = { navController.navigate("consejos") },
                onCuenta = { navController.navigate("cuenta") }
            )
        }

        composable("cuenta") {
            PantallaCuenta(cuentaViewModel, onVolver = { navController.popBackStack() })
        }

        composable("consejos") {
            PantallaConsejos(
                viewModel = consejosViewModel,
                onVolver = { navController.popBackStack() }
            )
        }

        // Perfil y Dispositivo llaman a Continuar cuando sus datos son válidos.
        composable("perfil") {
            PantallaPerfil(
                viewModel = perfilViewModel,
                onContinuar = { navController.navigate("dispositivo") },
                onVolver = { navController.popBackStack() }
            )
        }

        composable("dispositivo") {
            PantallaDispositivo(
                viewModel = dispositivoViewModel,
                onContinuar = { navController.navigate("evaluacion") },
                onVolver = { navController.popBackStack() }
            )
        }

        composable("evaluacion") {
            PantallaEvaluacion(
                viewModel = evaluacionViewModel,
                // Cuando las respuestas son válidas, pide guardar la evaluación y generar su plan.
                onVerResultado = {
                    val respuestas = evaluacionViewModel.estado.value

                    // Si falta alguna respuesta, se detiene aquí y no abre el resultado.
                    val evaluacionId = historialViewModel.guardarEvaluacion(
                        alias = perfilViewModel.estado.value.alias,
                        dispositivo = dispositivoViewModel.estado.value.nombre,
                        respuestas = respuestas
                    ) ?: return@PantallaEvaluacion

                    // El mismo ID permite relacionar la evaluación con su plan.
                    planViewModel.generarPlan(evaluacionId, respuestas)
                    navController.navigate("resultado")
                },
                onVolver = { navController.popBackStack() }
            )
        }

        composable("resultado") {
            PantallaResultado(
                viewModel = evaluacionViewModel,
                // Vuelve directo a Inicio y lo deja en la lista de pantallas abiertas.
                onVolverAlInicio = { navController.popBackStack("inicio", inclusive = false) }
            )
        }

        composable("plan") {
            PantallaPlan(
                viewModel = planViewModel,
                onVolver = { navController.popBackStack() }
            )
        }

        composable("historial") {
            PantallaHistorial(
                viewModel = historialViewModel,
                onVolver = { navController.popBackStack() }
            )
        }
    }
}
