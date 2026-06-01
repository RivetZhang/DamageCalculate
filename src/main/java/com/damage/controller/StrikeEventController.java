package com.damage.controller;

import com.damage.model.DamageResult;
import com.damage.model.StrikeEvent;
import com.damage.service.StrikeEventService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/events")
public class StrikeEventController {

    private final StrikeEventService eventService;

    public StrikeEventController(StrikeEventService eventService) { this.eventService = eventService; }

    @GetMapping
    public List<StrikeEvent> list() { return eventService.getAllEvents(); }

    @GetMapping("/{id}")
    public ResponseEntity<StrikeEvent> get(@PathVariable Long id) {
        StrikeEvent event = eventService.getEvent(id);
        return event != null ? ResponseEntity.ok(event) : ResponseEntity.notFound().build();
    }

    @PostMapping
    public StrikeEvent create(@RequestBody StrikeEvent event) { return eventService.createEvent(event); }

    @GetMapping("/{id}/results")
    public List<DamageResult> getResults(@PathVariable Long id) { return eventService.getEventResults(id); }
}
