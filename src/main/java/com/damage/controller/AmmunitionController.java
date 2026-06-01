package com.damage.controller;

import com.damage.model.AmmunitionModel;
import com.damage.repository.AmmunitionRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ammunition")
public class AmmunitionController {

    private final AmmunitionRepository repository;

    public AmmunitionController(AmmunitionRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<AmmunitionModel> list(@RequestParam(required = false) String name) {
        if (name != null && !name.isEmpty()) return repository.findByNameContaining(name);
        return repository.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<AmmunitionModel> get(@PathVariable Long id) {
        return repository.findById(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public AmmunitionModel create(@RequestBody AmmunitionModel model) { return repository.save(model); }

    @PutMapping("/{id}")
    public ResponseEntity<AmmunitionModel> update(@PathVariable Long id, @RequestBody AmmunitionModel model) {
        return repository.findById(id).map(existing -> {
            model.setId(id); model.setCreatedAt(existing.getCreatedAt());
            return ResponseEntity.ok(repository.save(model));
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (repository.existsById(id)) { repository.deleteById(id); return ResponseEntity.ok().build(); }
        return ResponseEntity.notFound().build();
    }
}
