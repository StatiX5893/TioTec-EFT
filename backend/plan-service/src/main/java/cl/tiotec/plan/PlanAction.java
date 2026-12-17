// Representa una acción que persiste con JPA.

package cl.tiotec.plan;

import jakarta.persistence.*;

@Entity
public class PlanAction {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 300)
    private String description;
    private boolean completed;

    public PlanAction() { }
    public PlanAction(String description, boolean completed) {
        this.description = description;
        this.completed = completed;
    }
    public Long getId() { return id; }
    public String getDescription() { return description; }
    public boolean isCompleted() { return completed; }
    public void setDescription(String description) { this.description = description; }
    public void setCompleted(boolean completed) { this.completed = completed; }
    public void update(String description, boolean completed) {
        this.description = description;
        this.completed = completed;
    }
}
