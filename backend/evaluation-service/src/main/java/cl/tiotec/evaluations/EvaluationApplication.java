// Inicia Spring Boot y carga la configuración del servicio de evaluaciones.

package cl.tiotec.evaluations;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Spring Boot encuentra la configuración y las clases de este servicio.
@SpringBootApplication
public class EvaluationApplication {
    public static void main(String[] args) {
        // Arranca el servidor de evaluaciones.
        SpringApplication.run(EvaluationApplication.class, args);
    }
}
