// Verifica las validaciones de los formularios.

package com.example.tiotecpreventivo

import com.example.tiotecpreventivo.viewmodel.DispositivoViewModel
import com.example.tiotecpreventivo.viewmodel.PerfilViewModel
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidacionFormulariosTest {
    // Verifica el mínimo del alias después de quitar los espacios de los extremos.
    @Test
    fun perfilRechazaAliasCortoYAceptaElMinimo() {
        val perfil = PerfilViewModel()
        perfil.onNivelChange("Básico")
        // Con un nivel válido, se puede probar el alias por separado.
        perfil.onAliasChange("  AB  ")
        assertFalse(perfil.validarFormulario())
        assertNotNull(perfil.errores.value.alias)

        // Con tres caracteres, el campo debe quedar sin aviso.
        perfil.onAliasChange("  ABC  ")
        assertTrue(perfil.validarFormulario())
        assertNull(perfil.errores.value.alias)
    }

    // Prueba un nivel fuera de la lista y después uno permitido.
    @Test
    fun perfilRequiereUnNivelDeExperienciaValido() {
        val perfil = PerfilViewModel()
        perfil.onAliasChange("Demo")
        perfil.onNivelChange("Experto")
        assertFalse(perfil.validarFormulario())
        assertNotNull(perfil.errores.value.nivelExperiencia)

        perfil.onNivelChange("Intermedio")
        assertTrue(perfil.validarFormulario())
        assertNull(perfil.errores.value.nivelExperiencia)
    }

    // Verifica el mínimo del nombre y que un nombre válido ya no muestre error.
    @Test
    fun dispositivoRechazaNombreCortoYAceptaElMinimo() {
        val dispositivo = DispositivoViewModel()
        dispositivo.onSistemaChange("Android")
        // Con Android seleccionado, solo debe fallar el nombre corto.
        dispositivo.onNombreChange("  AB ")
        assertFalse(dispositivo.validarFormulario())
        assertNotNull(dispositivo.errores.value.nombre)

        dispositivo.onNombreChange(" ABC ")
        assertTrue(dispositivo.validarFormulario())
        assertNull(dispositivo.errores.value.nombre)
    }

    // Prueba un sistema desconocido y después una opción válida.
    @Test
    fun dispositivoRequiereUnSistemaOperativoValido() {
        val dispositivo = DispositivoViewModel()
        dispositivo.onNombreChange("Celular de prueba")
        dispositivo.onSistemaChange("Desconocido")
        assertFalse(dispositivo.validarFormulario())
        assertNotNull(dispositivo.errores.value.sistemaOperativo)

        dispositivo.onSistemaChange("iOS")
        assertTrue(dispositivo.validarFormulario())
        assertNull(dispositivo.errores.value.sistemaOperativo)
    }
}
