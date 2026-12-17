// Accede a las evaluaciones de MySQL y define las operaciones que usa el servicio.

package cl.tiotec.evaluations;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;

// Spring Data aporta los métodos básicos para guardar, buscar y borrar.
public interface EvaluationRepository extends JpaRepository<Evaluation, Long> {
    // Comprueba si el identificador de la app ya está registrado.
    boolean existsByIdentificadorMovil(UUID identificador);
    // Trae las evaluaciones del celular desde la más reciente.
    List<Evaluation> findByIdentificadorMovilIsNotNullOrderByFechaMovilDesc();

    @Transactional
    @Modifying
    // Cambia el alias y el dispositivo de la evaluación elegida.
    @Query("update Evaluation e set e.alias = :alias, e.device = :device where e.identificadorMovil = :id")
    int actualizarNombres(@Param("id") UUID id, @Param("alias") String alias, @Param("device") String device);

    @Transactional
    @Modifying
    // Borra la evaluación que coincide con el identificador de la app.
    @Query("delete from Evaluation e where e.identificadorMovil = :id")
    void eliminarMovil(@Param("id") UUID id);
}
