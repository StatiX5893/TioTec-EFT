// Verifica operaciones del servicio de evaluaciones con la base de pruebas.

package cl.tiotec.evaluations;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:evaluations-test")
@ActiveProfiles("h2")
class EvaluationServiceTest {
    @Autowired ServicioEvaluaciones service;

    @Test void createsAndListsEvaluation() {
        Evaluation saved = service.create(new EvaluationRequest("Demo", "EquipoDemo",
                List.of(true, false, true, false), 2, "Actualizar sistema"));
        assertEquals(2, saved.getActiveMeasures());
        assertEquals("Demo", service.list().stream()
                .filter(item -> item.getId().equals(saved.getId())).findFirst().orElseThrow().getAlias());
        service.delete(saved.getId());
    }

    @Test void losReintentosGuardanUnaSolaEvaluacionMovil() {
        UUID id = UUID.randomUUID();
        var evaluacion = new MobileEvaluation(id, 1_800_000_000_000L, "Demo", "Celular de prueba",
                List.of(true, false, true, false));

        service.guardarMovil(id, evaluacion);
        service.guardarMovil(id, evaluacion);

        assertEquals(List.of(evaluacion), service.listarMoviles().stream()
                .filter(registro -> registro.id().equals(id)).toList());
    }
}
