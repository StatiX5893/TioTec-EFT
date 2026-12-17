// Describe los campos que recibe el servicio al crear o actualizar una evaluación.

package cl.tiotec.evaluations;

import java.util.List;

// Agrupa los datos que llegan al crear o editar desde las rutas generales.
public record EvaluationRequest(String alias, String device, List<Boolean> answers,
                                int activeMeasures, String recommendations) { }
