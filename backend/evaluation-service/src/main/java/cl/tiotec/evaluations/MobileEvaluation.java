// Define el JSON de una evaluación que intercambian la app y el microservicio.

package cl.tiotec.evaluations;

import java.util.List;
import java.util.UUID;

// Agrupa el identificador, la fecha, el perfil, el dispositivo y las cuatro respuestas.
public record MobileEvaluation(UUID id, long fecha, String alias, String dispositivo, List<Boolean> respuestas) { }
