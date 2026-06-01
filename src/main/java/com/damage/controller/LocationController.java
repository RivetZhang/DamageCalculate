package com.damage.controller;

import com.damage.model.TargetLocation;
import com.damage.repository.TargetLocationRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/locations")
public class LocationController {

    private final TargetLocationRepository repository;

    public LocationController(TargetLocationRepository repository) { this.repository = repository; }

    @GetMapping
    public List<TargetLocation> list() { return repository.findAll(); }

    @GetMapping("/{id}")
    public ResponseEntity<TargetLocation> get(@PathVariable Long id) {
        return repository.findById(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    public ResponseEntity<TargetLocation> update(@PathVariable Long id, @RequestBody TargetLocation location) {
        return repository.findById(id).map(existing -> {
            location.setId(id); location.setTarget(existing.getTarget()); location.setCreatedAt(existing.getCreatedAt());
            return ResponseEntity.ok(repository.save(location));
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (repository.existsById(id)) { repository.deleteById(id); return ResponseEntity.ok().build(); }
        return ResponseEntity.notFound().build();
    }
}
