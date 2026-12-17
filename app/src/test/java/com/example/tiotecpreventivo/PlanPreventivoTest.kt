// Verifica las reglas que construyen el plan preventivo.

package com.example.tiotecpreventivo

import com.example.tiotecpreventivo.modelo.EstadoEvaluacion
import com.example.tiotecpreventivo.modelo.PlanPreventivo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanPreventivoTest {
    // Comprueba que cada respuesta No genere una acción pendiente.
    @Test
    fun generaCuatroAccionesPendientesSiTodasLasRespuestasSonNo() {
        val acciones = PlanPreventivo.generar(EstadoEvaluacion(false, false, false, false))

        // Comprueba los cuatro identificadores y que cada tarea empiece pendiente.
        assertEquals(listOf("respaldos", "actualizaciones", "dobleFactor", "recuperacion"), acciones.map { it.id })
        assertTrue(acciones.all { it.descripcion.isNotBlank() && !it.completada })
    }

    // Solo tienen respuesta No la actualización y la recuperación.
    @Test
    fun generaAccionesSoloParaLasMedidasQueFaltan() {
        val acciones = PlanPreventivo.generar(EstadoEvaluacion(true, false, true, false))
        assertEquals(listOf("actualizaciones", "recuperacion"), acciones.map { it.id })
    }

    // Revisa el plan con todos Sí y también con el cuestionario vacío.
    @Test
    fun noGeneraAccionesParaRespuestasAfirmativasONoContestadas() {
        assertTrue(PlanPreventivo.generar(EstadoEvaluacion(true, true, true, true)).isEmpty())
        assertTrue(PlanPreventivo.generar(EstadoEvaluacion()).isEmpty())
    }

    @Test
    fun marcaYDesmarcaSoloLaAccionElegida() {
        val acciones = PlanPreventivo.generar(EstadoEvaluacion(true, false, true, false))
        // Crea una copia del plan con la primera acción completada.
        val marcadas = PlanPreventivo.cambiarEstado(acciones, "actualizaciones", true)

        assertTrue(marcadas.first().completada)
        assertFalse(marcadas.last().completada)
        // La lista original sigue pendiente.
        assertFalse(acciones.first().completada)
        // Desmarcar recupera el plan inicial. Un ID que no existe deja la lista igual.
        assertEquals(acciones, PlanPreventivo.cambiarEstado(marcadas, "actualizaciones", false))
        assertEquals(marcadas, PlanPreventivo.cambiarEstado(marcadas, "inexistente", false))
    }
}
