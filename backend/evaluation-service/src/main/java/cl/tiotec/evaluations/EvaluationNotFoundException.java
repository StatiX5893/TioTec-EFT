// Comunica que el identificador solicitado no existe.

package cl.tiotec.evaluations;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

// Si falta la evaluación, indica al cliente que el registro no existe con un 404.
@ResponseStatus(HttpStatus.NOT_FOUND)
public class EvaluationNotFoundException extends RuntimeException {
    public EvaluationNotFoundException(Long id) { super("Evaluación no encontrada: " + id); }
}
