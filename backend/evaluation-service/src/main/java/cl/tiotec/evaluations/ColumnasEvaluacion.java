// Prepara las columnas y la vista que combinan el estado de las evaluaciones y sus planes.

package cl.tiotec.evaluations;

import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
// Ejecuta la preparación de la vista con MySQL y la omite en las pruebas con H2.
@Profile("!h2")
public class ColumnasEvaluacion implements ApplicationRunner {

    // Cada nombre corresponde a una de las cuatro preguntas.
    private static final List<String> COLUMNAS = List.of(
            "copia_de_seguridad",
            "actualizacion_del_celular",
            "verificacion_en_dos_pasos",
            "recuperacion_de_cuentas"
    );

    private final JdbcTemplate jdbc;

    public ColumnasEvaluacion(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        crearColumnasSiFaltan();
        // Comprueba si el servicio de planes ya creó su tabla de acciones.
        boolean existePlan = Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (
                    SELECT 1 FROM information_schema.TABLES
                    WHERE TABLE_SCHEMA = 'tiotec_plan' AND TABLE_NAME = 'acciones_plan'
                )
                """, Boolean.class));
        // Si está la tabla, la vista también muestra el avance del plan.
        if (existePlan) {
            crearVistaConPlan();
            return;
        }

        jdbc.execute("""
                CREATE OR REPLACE SQL SECURITY INVOKER VIEW vista_evaluaciones AS
                SELECT alias AS `Perfil`,
                       device AS `Celular`,
                       CONCAT(active_measures, ' de 4') AS `Medidas activas al evaluar`,
                       copia_de_seguridad AS `Copia de seguridad`,
                       actualizacion_del_celular AS `Celular actualizado`,
                       verificacion_en_dos_pasos AS `Verificación en dos pasos`,
                       recuperacion_de_cuentas AS `Recuperación de cuentas`
                FROM evaluation
                ORDER BY fecha_movil DESC, id DESC
                """);
    }

    // Construye la consulta que muestra las evaluaciones junto con su avance.
    private void crearVistaConPlan() {
        jdbc.execute("""
                CREATE OR REPLACE SQL SECURITY INVOKER VIEW vista_evaluaciones AS
                WITH acciones AS (
                    SELECT evaluacion_id,
                           MAX(CASE WHEN accion_id = 'respaldos' AND completada THEN 1 ELSE 0 END) AS respaldos,
                           MAX(CASE WHEN accion_id = 'actualizaciones' AND completada THEN 1 ELSE 0 END) AS actualizaciones,
                           MAX(CASE WHEN accion_id = 'dobleFactor' AND completada THEN 1 ELSE 0 END) AS doble_factor,
                           MAX(CASE WHEN accion_id = 'recuperacion' AND completada THEN 1 ELSE 0 END) AS recuperacion
                    FROM tiotec_plan.acciones_plan
                    GROUP BY evaluacion_id
                ),
                estado_actual AS (
                    SELECT e.alias, e.device, e.fecha_movil, e.id, e.active_measures, p.evaluacion_id,
                           CASE WHEN p.respaldos = 1 THEN 'Sí' ELSE e.copia_de_seguridad END AS respaldos,
                           CASE WHEN p.actualizaciones = 1 THEN 'Sí' ELSE e.actualizacion_del_celular END AS actualizaciones,
                           CASE WHEN p.doble_factor = 1 THEN 'Sí' ELSE e.verificacion_en_dos_pasos END AS doble_factor,
                           CASE WHEN p.recuperacion = 1 THEN 'Sí' ELSE e.recuperacion_de_cuentas END AS recuperacion
                    FROM evaluation e
                    LEFT JOIN acciones p ON p.evaluacion_id = BIN_TO_UUID(e.identificador_movil)
                )
                SELECT alias AS `Perfil`,
                       device AS `Celular`,
                       CONCAT(
                           CASE WHEN evaluacion_id IS NULL THEN active_measures
                                ELSE (CASE WHEN respaldos = 'Sí' THEN 1 ELSE 0 END)
                                     + (CASE WHEN actualizaciones = 'Sí' THEN 1 ELSE 0 END)
                                     + (CASE WHEN doble_factor = 'Sí' THEN 1 ELSE 0 END)
                                     + (CASE WHEN recuperacion = 'Sí' THEN 1 ELSE 0 END)
                           END, ' de 4'
                       ) AS `Medidas activas`,
                       respaldos AS `Copia de seguridad`,
                       actualizaciones AS `Celular actualizado`,
                       doble_factor AS `Verificación en dos pasos`,
                       recuperacion AS `Recuperación de cuentas`
                FROM estado_actual
                ORDER BY fecha_movil DESC, id DESC
                """);
    }

    // Agrega las columnas generadas ausentes al iniciar el servicio.
    private void crearColumnasSiFaltan() {
        // Consulta cuáles columnas generadas ya están en la tabla.
        List<String> existentes = columnasGeneradas();
        List<String> nuevas = new ArrayList<>();
        for (int indice = 0; indice < COLUMNAS.size(); indice++) {
            String nombre = COLUMNAS.get(indice);
            if (!existentes.contains(nombre)) {
                nuevas.add(definicionColumna(nombre, indice + 1));
            }
        }
        if (nuevas.isEmpty()) return;

        try {
            jdbc.execute("ALTER TABLE evaluation " + String.join(", ", nuevas));
        } catch (DataAccessException excepcion) {
            // Otra instancia del servicio puede haber completado el cambio al mismo tiempo.
            if (!columnasGeneradas().containsAll(COLUMNAS)) throw excepcion;
        }
    }

    private List<String> columnasGeneradas() {
        return jdbc.queryForList("""
                SELECT COLUMN_NAME
                FROM information_schema.COLUMNS
                WHERE TABLE_SCHEMA = DATABASE()
                  AND TABLE_NAME = 'evaluation'
                  AND EXTRA IN ('VIRTUAL GENERATED', 'STORED GENERATED')
                """, String.class);
    }

    // Lee una respuesta por su posición y la muestra como Sí o No.
    private static String definicionColumna(String nombre, int posicion) {
        return """
                ADD COLUMN %s VARCHAR(2) CHARACTER SET utf8mb4 GENERATED ALWAYS AS (
                    CASE WHEN CHAR_LENGTH(answers) - CHAR_LENGTH(REPLACE(answers, ',', '')) = 3 THEN
                        CASE LOWER(TRIM(SUBSTRING_INDEX(SUBSTRING_INDEX(answers, ',', %d), ',', -1)))
                            WHEN 'true' THEN 'Sí'
                            WHEN 'false' THEN 'No'
                        END
                    END
                ) VIRTUAL
                """.formatted(nombre, posicion);
    }
}
