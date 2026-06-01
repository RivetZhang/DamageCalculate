package com.damage.controller;

import com.damage.model.TargetLocation;
import com.damage.model.TargetModel;
import com.damage.repository.TargetLocationRepository;
import com.damage.repository.TargetModelRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/targets")
public class TargetController {

    private final TargetModelRepository targetRepository;
    private final TargetLocationRepository locationRepository;

    public TargetController(TargetModelRepository targetRepository, TargetLocationRepository locationRepository) {
        this.targetRepository = targetRepository;
        this.locationRepository = locationRepository;
    }

    @GetMapping
    public List<TargetModel> list(@RequestParam(required = false) String name) {
        if (name != null && !name.isEmpty()) return targetRepository.findByNameContaining(name);
        return targetRepository.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<TargetModel> get(@PathVariable Long id) {
        return targetRepository.findById(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public TargetModel create(@RequestBody TargetModel model) { return targetRepository.save(model); }

    @PutMapping("/{id}")
    public ResponseEntity<TargetModel> update(@PathVariable Long id, @RequestBody TargetModel model) {
        return targetRepository.findById(id).map(existing -> {
            model.setId(id); model.setCreatedAt(existing.getCreatedAt());
            return ResponseEntity.ok(targetRepository.save(model));
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (targetRepository.existsById(id)) { targetRepository.deleteById(id); return ResponseEntity.ok().build(); }
        return ResponseEntity.notFound().build();
    }

    @GetMapping("/{targetId}/locations")
    public List<TargetLocation> getLocations(@PathVariable Long targetId) {
        return locationRepository.findByTargetId(targetId);
    }

    @PostMapping("/{targetId}/locations")
    public ResponseEntity<TargetLocation> addLocation(@PathVariable Long targetId, @RequestBody TargetLocation location) {
        return targetRepository.findById(targetId).map(target -> {
            location.setTarget(target); return ResponseEntity.ok(locationRepository.save(location));
        }).orElse(ResponseEntity.notFound().build());
    }
}
