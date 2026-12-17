// Inicia Spring Boot y carga la configuración del servicio de planes.

package cl.tiotec.plan;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class PlanApplication {
    public static void main(String[] args) { SpringApplication.run(PlanApplication.class, args); }
}
