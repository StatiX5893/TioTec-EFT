// Representa el plan por evaluación y sus acciones guardadas con JPA.

package cl.tiotec.plan;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "planes_evaluacion")
public class PlanMovil {
    @Id
    @Column(name = "evaluacion_id", length = 36)
    private String evaluacionId;

    @Version
    private Long version;

    private long revision;

    @ElementCollection
    @CollectionTable(name = "acciones_plan", joinColumns = @JoinColumn(name = "evaluacion_id"))
    @OrderColumn(name = "posicion")
    private List<AccionGuardada> acciones = new ArrayList<>();

    protected PlanMovil() { }

    PlanMovil(String evaluacionId) {
        this.evaluacionId = evaluacionId;
    }

    void aplicar(EstadoPlan estado) {
        if (estado.revision() <= revision) return;

        revision = estado.revision();
        acciones.clear();
        for (EstadoPlan.Accion accion : estado.acciones()) {
            acciones.add(new AccionGuardada(accion));
        }
    }

    EstadoPlan estado() {
        return new EstadoPlan(revision, acciones.stream().map(AccionGuardada::estado).toList());
    }

    @Embeddable
    static class AccionGuardada {
        @Column(name = "accion_id", nullable = false, length = 32)
        private String id;

        @Column(nullable = false, length = 300)
        private String descripcion;

        @Column(nullable = false)
        private boolean completada;

        protected AccionGuardada() { }

        AccionGuardada(EstadoPlan.Accion accion) {
            id = accion.id();
            descripcion = accion.descripcion();
            completada = accion.completada();
        }

        EstadoPlan.Accion estado() {
            return new EstadoPlan.Accion(id, descripcion, completada);
        }
    }
}
