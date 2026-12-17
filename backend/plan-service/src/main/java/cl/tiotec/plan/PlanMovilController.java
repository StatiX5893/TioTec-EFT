// Recibe los GET, PUT y DELETE del plan que usa la app Android.

package cl.tiotec.plan;

import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
// Prefijo común para las rutas del plan móvil.
@RequestMapping("/api/plans/mobile")
class PlanMovilController {
    private final PlanMovilService service;

    PlanMovilController(PlanMovilService service) {
        this.service = service;
    }

    // Busca el plan con el identificador de la evaluación en la URL.
    @GetMapping("/{id}")
    public EstadoPlan obtener(@PathVariable("id") UUID id) {
        return service.obtener(id);
    }

    // Recibe el progreso que Android envía desde PlanApi y lo entrega al servicio con el UUID de evaluación.
    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void guardar(@PathVariable("id") UUID id, @RequestBody EstadoPlan estado) {
        service.guardar(id, estado);
    }

    // Borra el plan asociado a esa evaluación.
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable("id") UUID id) {
        service.eliminar(id);
    }

    // Devuelve 409 si dos operaciones chocan al guardar el plan.
    @ExceptionHandler({OptimisticLockingFailureException.class, DataIntegrityViolationException.class})
    @ResponseStatus(HttpStatus.CONFLICT)
    public void conflicto() { }
}
