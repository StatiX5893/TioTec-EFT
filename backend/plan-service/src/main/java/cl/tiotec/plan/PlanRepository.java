// Da acceso a las acciones del CRUD general de planes mediante JPA.

package cl.tiotec.plan;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PlanRepository extends JpaRepository<PlanAction, Long> { }
