// Representa una evaluación almacenada mediante JPA.

package cl.tiotec.evaluations;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.UUID;

// JPA usa esta clase para representar una fila de la tabla de evaluaciones.
@Entity
public class Evaluation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    // La base de datos asigna este número al crear el registro.
    private Long id;
    private String alias;
    private String device;
    @Column(length = 30)
    // Guarda las respuestas como texto separado por comas.
    private String answers;
    // Guarda la cantidad de respuestas Sí de la evaluación.
    private int activeMeasures;
    @Column(length = 2000)
    private String recommendations;
    private LocalDateTime createdAt;
    // El identificador que manda el celular debe ser único.
    @Column(unique = true)
    private UUID identificadorMovil;
    private Long fechaMovil;

    // JPA usa este constructor al leer evaluaciones guardadas.
    protected Evaluation() { }
    public Evaluation(String alias, String device, String answers, int activeMeasures, String recommendations) {
        this.alias = alias;
        this.device = device;
        this.answers = answers;
        this.activeMeasures = activeMeasures;
        this.recommendations = recommendations;
        this.createdAt = LocalDateTime.now();
    }
    public Long getId() { return id; }
    public String getAlias() { return alias; }
    public String getDevice() { return device; }
    public String getAnswers() { return answers; }
    public int getActiveMeasures() { return activeMeasures; }
    public String getRecommendations() { return recommendations; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    // Guarda el identificador y la fecha que recibió del celular.
    void vincularEvaluacionMovil(UUID id, long fecha) {
        this.identificadorMovil = id;
        this.fechaMovil = fecha;
    }

    // Convierte las respuestas de texto a una lista de Sí y No para enviarla al celular.
    MobileEvaluation paraAplicacion() {
        return new MobileEvaluation(identificadorMovil, fechaMovil, alias, device,
                Arrays.stream(answers.split(",")).map(Boolean::valueOf).toList());
    }
    public void update(String alias, String device, String answers, int score, String recommendations) {
        this.alias = alias;
        this.device = device;
        this.answers = answers;
        this.activeMeasures = score;
        this.recommendations = recommendations;
    }
}
