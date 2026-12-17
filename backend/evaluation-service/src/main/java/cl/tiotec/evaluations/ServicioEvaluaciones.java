// Valida las evaluaciones y coordina las operaciones con el repositorio de MySQL.

package cl.tiotec.evaluations;

import org.springframework.stereotype.Service;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ServicioEvaluaciones {
    private final EvaluationRepository repository;
    public ServicioEvaluaciones(EvaluationRepository repository) { this.repository = repository; }

    public List<Evaluation> list() { return repository.findAll(); }

    // Busca el historial del celular y convierte cada fila al formato que entiende la app.
    public List<MobileEvaluation> listarMoviles() {
        return repository.findByIdentificadorMovilIsNotNullOrderByFechaMovilDesc()
                .stream().map(Evaluation::paraAplicacion).toList();
    }

    // Valida los datos antes de guardarlos. Si el UUID existe, permite editar los nombres y conserva las respuestas.
    public void guardarMovil(UUID id, MobileEvaluation datos) {
        // Comprueba que coincidan los identificadores y que lleguen cuatro respuestas válidas.
        if (!id.equals(datos.id()) || datos.fecha() <= 0
                || !nombreValido(datos.alias()) || !nombreValido(datos.dispositivo())
                || datos.respuestas() == null || datos.respuestas().size() != 4
                || datos.respuestas().stream().anyMatch(Objects::isNull)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La evaluación no es válida.");
        }
        // Si la evaluación ya existe, cambia el alias y el dispositivo.
        if (repository.actualizarNombres(id, datos.alias(), datos.dispositivo()) > 0) return;

        // Guarda las respuestas separadas por comas y cuenta los Sí.
        String respuestas = datos.respuestas().stream().map(String::valueOf).collect(Collectors.joining(","));
        int activas = (int) datos.respuestas().stream().filter(Boolean::booleanValue).count();
        Evaluation evaluacion = new Evaluation(datos.alias(), datos.dispositivo(), respuestas, activas, "");
        // Vincula el registro con el identificador que también usa el plan.
        evaluacion.vincularEvaluacionMovil(id, datos.fecha());

        try {
            // Guarda la evaluación nueva y envía el cambio a la base en ese momento.
            repository.saveAndFlush(evaluacion);
        } catch (DataIntegrityViolationException excepcion) {
            if (repository.actualizarNombres(id, datos.alias(), datos.dispositivo()) == 0
                    && !repository.existsByIdentificadorMovil(id)) throw excepcion;
        }
    }

    public void eliminarMovil(UUID id) {
        repository.eliminarMovil(id);
    }

    private boolean nombreValido(String valor) {
        return valor != null && valor.strip().length() >= 3 && valor.length() <= 255;
    }
    public Evaluation create(EvaluationRequest request) { return repository.save(toEntity(request)); }
    public Evaluation update(Long id, EvaluationRequest request) {
        Evaluation entity = repository.findById(id).orElseThrow(() -> new EvaluationNotFoundException(id));
        String answers = request.answers().stream().map(String::valueOf).reduce((a,b) -> a + "," + b).orElse("");
        entity.update(request.alias(), request.device(), answers, request.activeMeasures(), request.recommendations());
        return repository.save(entity);
    }
    public void delete(Long id) {
        if (!repository.existsById(id)) throw new EvaluationNotFoundException(id);
        repository.deleteById(id);
    }
    private Evaluation toEntity(EvaluationRequest request) {
        String answers = request.answers().stream().map(String::valueOf).reduce((a,b) -> a + "," + b).orElse("");
        return new Evaluation(request.alias(), request.device(), answers, request.activeMeasures(), request.recommendations());
    }
}
