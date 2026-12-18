package cl.tiotec.evaluations.cuentas;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.server.ResponseStatusException;

import static cl.tiotec.evaluations.cuentas.ServicioCuentas.Rol.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:cuentas-test",
        "TIOTEC_ADMIN_EMAIL=administrador@example.test",
        "TIOTEC_ADMIN_PASSWORD=fixture-administrador"
})
@ActiveProfiles("h2")
class ServicioCuentasTest {
    @Autowired ServicioCuentas servicio;

    @Test
    void distingueRolesYAplicaLosPermisosEnElServidor() {
        var administracion = cabecera(servicio.iniciar("administrador@example.test", "fixture-administrador"));
        var persona = servicio.registrar("persona@example.test", "Persona", "fixture-usuario");
        var personal = cabecera(persona);

        assertEquals(USUARIO, persona.perfil().rol());
        assertEquals("Perfil nuevo", servicio.editarPerfil(personal, "Perfil nuevo").nombre());
        assertEquals(401, assertThrows(ResponseStatusException.class, () -> servicio.aviso(null)).getStatusCode().value());
        assertEquals(403, assertThrows(ResponseStatusException.class, () -> servicio.resumen(personal)).getStatusCode().value());
        assertEquals(403, assertThrows(ResponseStatusException.class, () -> servicio.asignarRol(personal, persona.perfil().id(), ADMINISTRADOR)).getStatusCode().value());

        servicio.asignarRol(administracion, persona.perfil().id(), SUPERVISOR);
        assertTrue(servicio.resumen(personal).cuentas() >= 2);
        assertEquals(403, assertThrows(ResponseStatusException.class, () -> servicio.publicar(personal, "Consejo")).getStatusCode().value());

        servicio.asignarRol(administracion, persona.perfil().id(), EDITOR);
        servicio.publicar(personal, "Revisa tu doble factor.");
        assertEquals("Revisa tu doble factor.", servicio.aviso(personal).texto());
        assertEquals(403, assertThrows(ResponseStatusException.class, () -> servicio.listar(personal)).getStatusCode().value());
        assertTrue(servicio.listar(administracion).stream().anyMatch(cuenta -> cuenta.id().equals(persona.perfil().id())));
    }

    @Test
    void elCodigoSoloSeUsaUnaVezYSeCierranLasSesionesAntiguas() {
        var original = servicio.registrar("recuperar@example.test", "Recuperar", "fixture-inicial");
        var nueva = servicio.recuperar("recuperar@example.test", original.codigoRecuperacion(), "fixture-nueva-clave");
        assertNotEquals(original.codigoRecuperacion(), nueva.codigoRecuperacion());
        assertEquals(401, assertThrows(ResponseStatusException.class, () ->
                servicio.recuperar("recuperar@example.test", original.codigoRecuperacion(), "fixture-otro-intento"))
                .getStatusCode().value());
        assertEquals(401, assertThrows(ResponseStatusException.class, () ->
                servicio.autenticar(cabecera(original))).getStatusCode().value());
        assertEquals(nueva.perfil().id(), servicio.autenticar(cabecera(nueva)).id());
        servicio.salir(cabecera(nueva));
        assertEquals(401, assertThrows(ResponseStatusException.class, () ->
                servicio.autenticar(cabecera(nueva))).getStatusCode().value());
    }

    private static String cabecera(ServicioCuentas.Sesion sesion) {
        return "Bearer " + sesion.token();
    }
}
