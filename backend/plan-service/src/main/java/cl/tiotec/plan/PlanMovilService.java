// Valida y guarda las acciones del plan y controla su revisión.

package cl.tiotec.plan;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PlanMovilService {
    private static final Set<String> ACCIONES_VALIDAS = Set.of(
            "respaldos", "actualizaciones", "dobleFactor", "recuperacion");

    private final PlanMovilRepository repository;

    PlanMovilService(PlanMovilRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    // Busca por identificador de evaluación y devuelve el estado del plan.
    public EstadoPlan obtener(UUID evaluacionId) {
        return repository.findById(evaluacionId.toString())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Plan no encontrado."))
                .estado();
    }

    @Transactional
    // Valida las acciones y guarda el plan de esa evaluación en la base de datos.
    // Valida los datos y guarda el plan respetando su número de revisión.
    public void guardar(UUID evaluacionId, EstadoPlan estado) {
        validar(estado);
        String id = evaluacionId.toString();
        // Busca el plan existente o crea uno para esta evaluación.
        PlanMovil plan = repository.findById(id).orElseGet(() -> new PlanMovil(id));
        // Actualiza las acciones según la revisión enviada.
        plan.aplicar(estado);
        repository.saveAndFlush(plan);
    }

    @Transactional
    public void eliminar(UUID evaluacionId) {
        repository.deleteById(evaluacionId.toString());
    }

    // Comprueba la revisión y las acciones permitidas antes de escribir.
    private void validar(EstadoPlan estado) {
        if (estado.revision() < 1 || estado.acciones() == null
                || estado.acciones().size() > ACCIONES_VALIDAS.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El plan no es válido.");
        }
        // Recuerda los identificadores que ya aparecieron para detectar repetidos.
        var ids = new HashSet<String>();
        for (EstadoPlan.Accion accion : estado.acciones()) {
            if (accion == null || accion.id() == null || !ACCIONES_VALIDAS.contains(accion.id())
                    || !ids.add(accion.id()) || accion.completada() == null
                    || accion.descripcion() == null || accion.descripcion().isBlank()
                    || accion.descripcion().length() > 300) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El plan contiene una acción inválida.");
            }
        }
    }
}
