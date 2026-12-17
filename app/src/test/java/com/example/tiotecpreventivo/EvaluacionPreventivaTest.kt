// Verifica las reglas y resultados de la evaluación preventiva.

package com.example.tiotecpreventivo

import com.example.tiotecpreventivo.viewmodel.EvaluacionViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EvaluacionPreventivaTest {
    // Comprueba que cada pregunta sea obligatoria y que No cuente como respuesta.
    @Test
    fun cadaPreguntaEsObligatoriaYResponderNoEsValido() {
        // Deja una pregunta sin contestar en cada vuelta.
        repeat(4) { preguntaPendiente ->
            val evaluacion = EvaluacionViewModel()
            val responder = respuestas(evaluacion)
            responder.forEachIndexed { indice, actualizar ->
                if (indice != preguntaPendiente) actualizar(false)
            }
            // El formulario debe rechazar una pregunta pendiente y mostrar un aviso.
            assertFalse("Pregunta pendiente: $preguntaPendiente", evaluacion.validarEvaluacion())
            assertNotNull(evaluacion.estado.value.error)

            // Al responder No en la pregunta pendiente, el aviso debe desaparecer.
            responder[preguntaPendiente](false)
            assertNull(evaluacion.estado.value.error)
            assertTrue(evaluacion.validarEvaluacion())
        }
    }

    // Prueba todas las combinaciones de Sí y No para las cuatro preguntas.
    @Test
    fun cuentaLasMedidasYRecomiendaUnaAccionPorCadaNo() {
        repeat(16) { combinacion ->
            val evaluacion = EvaluacionViewModel()
            // Escribe cada combinación con cuatro dígitos. 1 es Sí y 0 es No.
            val opciones = combinacion.toString(2).padStart(4, '0')
            respuestas(evaluacion).forEachIndexed { indice, responder ->
                responder(opciones[indice] == '1')
            }
            val medidasEsperadas = opciones.count { it == '1' }
            assertEquals(opciones, medidasEsperadas, evaluacion.contarMedidasActivas())
            assertEquals(opciones, opciones.count { it == '0' }, evaluacion.obtenerRecomendaciones().size)
        }
    }

    // Revisa qué mensaje se muestra con cero, dos, tres y cuatro medidas activas.
    @Test
    fun orientaSegunLaCantidadDeMedidasActivas() {
        val evaluacion = EvaluacionViewModel()
        val responder = respuestas(evaluacion)
        responder.forEach { it(false) }
        assertEquals("Prioriza las medidas pendientes", evaluacion.obtenerOrientacion())

        responder[0](true)
        responder[1](true)
        assertEquals("Hay medidas por mejorar", evaluacion.obtenerOrientacion())

        responder[2](true)
        assertEquals("Hay medidas por mejorar", evaluacion.obtenerOrientacion())

        responder[3](true)
        assertEquals("Mantén tus hábitos preventivos", evaluacion.obtenerOrientacion())
    }

    // Comprueba el texto de la recomendación de doble factor.
    @Test
    fun recomiendaSoloLasMedidasQueSeRespondieronConNo() {
        val evaluacion = EvaluacionViewModel()
        evaluacion.onDobleFactorChange(false)
        assertEquals(
            listOf("Activa la autenticación de dos factores en tus cuentas."),
            evaluacion.obtenerRecomendaciones()
        )
    }

    // Reúne las cuatro funciones que guardan las respuestas del cuestionario.
    private fun respuestas(evaluacion: EvaluacionViewModel) = listOf(
        evaluacion::onRespaldosChange,
        evaluacion::onActualizacionesChange,
        evaluacion::onDobleFactorChange,
        evaluacion::onRecuperacionChange
    )
}
