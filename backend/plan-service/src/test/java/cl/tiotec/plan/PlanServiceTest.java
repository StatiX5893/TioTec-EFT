// Verifica operaciones del servicio de planes con la base de pruebas.

package cl.tiotec.plan;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("h2")
class PlanServiceTest {
    @Autowired PlanService service;
    @Autowired PlanMovilService planMovil;

    @Test void updatesCompletionState() {
        PlanAction created = service.create(new PlanAction("Activar MFA", false));
        PlanAction updated = service.update(created.getId(), new PlanAction("Activar MFA", true));
        assertTrue(updated.isCompleted());
        service.delete(created.getId());
    }

    @Test void guardaUnaAccionCompletadaYConservaLaVersionAnteUnReintentoAntiguo() {
        UUID id = UUID.randomUUID();
        var inicial = new EstadoPlan(1, List.of(new EstadoPlan.Accion("respaldos", "Configurar respaldo", false)));
        var completa = new EstadoPlan(2, List.of(new EstadoPlan.Accion("respaldos", "Configurar respaldo", true)));
        planMovil.guardar(id, inicial);
        planMovil.guardar(id, completa);
        planMovil.guardar(id, inicial);
        assertEquals(completa, planMovil.obtener(id));
    }
}
