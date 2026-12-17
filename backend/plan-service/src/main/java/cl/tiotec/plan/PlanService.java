// Coordina la lectura, creación, actualización y eliminación de las acciones del CRUD general.

package cl.tiotec.plan;

import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class PlanService {
    private final PlanRepository repository;
    public PlanService(PlanRepository repository) { this.repository = repository; }
    public List<PlanAction> list() { return repository.findAll(); }
    public PlanAction create(PlanAction body) { return repository.save(new PlanAction(body.getDescription(), body.isCompleted())); }
    public PlanAction update(Long id, PlanAction body) {
        PlanAction entity = repository.findById(id).orElseThrow(() -> new PlanNotFoundException(id));
        entity.update(body.getDescription(), body.isCompleted());
        return repository.save(entity);
    }
    public void delete(Long id) {
        if (!repository.existsById(id)) throw new PlanNotFoundException(id);
        repository.deleteById(id);
    }
}
