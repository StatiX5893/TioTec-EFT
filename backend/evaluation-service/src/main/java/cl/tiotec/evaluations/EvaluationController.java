// Recibe las peticiones REST de TíoTec para leer, guardar y borrar evaluaciones.

package cl.tiotec.evaluations;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import java.util.List;
import java.util.UUID;

// Spring recibe aquí las peticiones de evaluaciones.
@RestController
@RequestMapping("/api/evaluations")
public class EvaluationController {
    // El controlador pasa al servicio lo que recibe por la API.
    private final ServicioEvaluaciones service;
    public EvaluationController(ServicioEvaluaciones service) { this.service = service; }

    // Estas cuatro rutas permiten listar, crear, actualizar y borrar evaluaciones.
    @GetMapping public List<Evaluation> list() { return service.list(); }
    @PostMapping public Evaluation create(@RequestBody EvaluationRequest body) { return service.create(body); }
    @PutMapping("/{id}") public Evaluation update(@PathVariable Long id, @RequestBody EvaluationRequest body) { return service.update(id, body); }
    @DeleteMapping("/{id}") public void delete(@PathVariable Long id) { service.delete(id); }

    @GetMapping("/mobile")
    // GET devuelve las evaluaciones que la app muestra en Historial.
    public List<MobileEvaluation> listarMoviles() {
        return service.listarMoviles();
    }

    // Recibe la evaluación que Android envía desde EvaluacionesApi. El UUID de la URL identifica el registro.
    @PutMapping("/mobile/{id}")
    // Devuelve 204 cuando guarda correctamente, sin enviar datos en la respuesta.
    @ResponseStatus(HttpStatus.NO_CONTENT)
    // PUT recibe el identificador de la URL y la evaluación del cuerpo JSON.
    public void guardarMovil(@PathVariable("id") UUID id, @RequestBody MobileEvaluation evaluacion) {
        service.guardarMovil(id, evaluacion);
    }

    @DeleteMapping("/mobile/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    // DELETE borra la evaluación que coincide con el identificador.
    public void eliminarMovil(@PathVariable("id") UUID id) {
        service.eliminarMovil(id);
    }
}
