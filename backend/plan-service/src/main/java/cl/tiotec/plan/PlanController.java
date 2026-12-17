// Expone el CRUD general de acciones preventivas.

package cl.tiotec.plan;

import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/plans")
public class PlanController {
    private final PlanService service;
    public PlanController(PlanService service) { this.service = service; }
    @GetMapping public List<PlanAction> list() { return service.list(); }
    @PostMapping public PlanAction create(@RequestBody PlanAction body) { return service.create(body); }
    @PutMapping("/{id}") public PlanAction update(@PathVariable Long id, @RequestBody PlanAction body) { return service.update(id, body); }
    @DeleteMapping("/{id}") public void delete(@PathVariable Long id) { service.delete(id); }
}
