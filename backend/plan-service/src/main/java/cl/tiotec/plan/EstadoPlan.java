// Define el JSON del plan, con su revisión y sus acciones.

package cl.tiotec.plan;

import java.util.List;

public record EstadoPlan(long revision, List<Accion> acciones) {
    public record Accion(String id, String descripcion, Boolean completada) { }
}
