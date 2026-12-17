// Da acceso al plan guardado por evaluación mediante Spring Data JPA.

package cl.tiotec.plan;

import org.springframework.data.jpa.repository.JpaRepository;

interface PlanMovilRepository extends JpaRepository<PlanMovil, String> { }
