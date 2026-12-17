// Crea la vista SQL que resume el avance de los planes.

package cl.tiotec.plan;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@Profile("!h2")
class VistaPlan implements ApplicationRunner {
    private final JdbcTemplate jdbc;

    VistaPlan(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        jdbc.execute("""
                CREATE OR REPLACE SQL SECURITY INVOKER VIEW vista_plan_preventivo AS
                SELECT evaluacion_id AS `ID de evaluación`,
                       descripcion AS `Acción`,
                       CASE WHEN completada THEN 'Completada' ELSE 'Pendiente' END AS `Estado`
                FROM acciones_plan
                ORDER BY evaluacion_id, posicion
                """);
    }
}
