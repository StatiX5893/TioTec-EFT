// Inicia la interfaz de TíoTec y conecta la navegación con sus ViewModel.

package com.example.tiotecpreventivo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.tiotecpreventivo.interfaz.tema.TemaTioTecPreventivo
import com.example.tiotecpreventivo.navegacion.NavegacionApp
import com.example.tiotecpreventivo.viewmodel.ConsejosViewModel
import com.example.tiotecpreventivo.viewmodel.DispositivoViewModel
import com.example.tiotecpreventivo.viewmodel.EvaluacionViewModel
import com.example.tiotecpreventivo.viewmodel.HistorialViewModel
import com.example.tiotecpreventivo.viewmodel.PerfilViewModel
import com.example.tiotecpreventivo.viewmodel.PlanViewModel

class ActividadPrincipal : ComponentActivity() {

    // Obtiene los ViewModel de la actividad para compartirlos con la navegación.
    private val perfilViewModel: PerfilViewModel by viewModels()
    private val dispositivoViewModel: DispositivoViewModel by viewModels()
    private val evaluacionViewModel: EvaluacionViewModel by viewModels()
    private val planViewModel: PlanViewModel by viewModels()
    private val historialViewModel: HistorialViewModel by viewModels()
    private val consejosViewModel: ConsejosViewModel by viewModels()

    // Android llama a esta función al crear la actividad.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Inicia Compose, aplica el tema y entrega los ViewModel a la navegación.
        setContent {
            TemaTioTecPreventivo {
                NavegacionApp(
                    perfilViewModel = perfilViewModel,
                    dispositivoViewModel = dispositivoViewModel,
                    evaluacionViewModel = evaluacionViewModel,
                    planViewModel = planViewModel,
                    historialViewModel = historialViewModel,
                    consejosViewModel = consejosViewModel
                )
            }
        }
    }
}
