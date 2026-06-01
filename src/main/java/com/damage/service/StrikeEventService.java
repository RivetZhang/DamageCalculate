package com.damage.service;

import com.damage.model.*;
import com.damage.repository.*;
import com.damage.websocket.DamageWebSocketHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class StrikeEventService {

    private static final Logger log = LoggerFactory.getLogger(StrikeEventService.class);

    private final StrikeEventRepository eventRepository;
    private final DamageResultRepository resultRepository;
    private final AmmunitionRepository ammunitionRepository;
    private final TargetLocationRepository locationRepository;
    private final TargetModelRepository targetRepository;
    private final DamageCalculationService calculationService;
    private final DamageWebSocketHandler webSocketHandler;

    public StrikeEventService(StrikeEventRepository eventRepository,
                               DamageResultRepository resultRepository,
                               AmmunitionRepository ammunitionRepository,
                               TargetLocationRepository locationRepository,
                               TargetModelRepository targetRepository,
                               DamageCalculationService calculationService,
                               DamageWebSocketHandler webSocketHandler) {
        this.eventRepository = eventRepository;
        this.resultRepository = resultRepository;
        this.ammunitionRepository = ammunitionRepository;
        this.locationRepository = locationRepository;
        this.targetRepository = targetRepository;
        this.calculationService = calculationService;
        this.webSocketHandler = webSocketHandler;
    }

    @Transactional
    public StrikeEvent createEvent(StrikeEvent event) {
        event.setStatus("pending");
        StrikeEvent saved = eventRepository.save(event);
        processEventAsync(saved);
        return saved;
    }

    @Async
    public void processEventAsync(StrikeEvent event) {
        try {
            event.setStatus("processing");
            eventRepository.save(event);

            AmmunitionModel ammo = event.getAmmunition();
            if (ammo == null) {
                ammo = ammunitionRepository.findById(event.getAmmunition().getId()).orElse(null);
            }

            if (ammo == null) {
                event.setStatus("failed");
                eventRepository.save(event);
                return;
            }

            List<TargetLocation> nearbyLocations = locationRepository.findByStatus("active");

            if (nearbyLocations.isEmpty()) {
                event.setStatus("completed");
                eventRepository.save(event);
                webSocketHandler.sendEventUpdate(event.getId(), "completed", List.of());
                return;
            }

            Map<Long, TargetModel> targetMap = targetRepository.findAll().stream()
                .collect(Collectors.toMap(TargetModel::getId, t -> t));

            List<DamageResult> results = calculationService.calculateDamage(
                event, ammo, nearbyLocations, targetMap);

            List<DamageResult> hitResults = results.stream()
                .filter(r -> Boolean.TRUE.equals(r.getHitFlag()))
                .sorted((a, b) -> Double.compare(a.getDistance() != null ? a.getDistance() : 0,
                                                  b.getDistance() != null ? b.getDistance() : 0))
                .toList();

            resultRepository.saveAll(results);

            event.setStatus("completed");
            eventRepository.save(event);

            List<DamageResult> displayResults = hitResults.isEmpty()
                ? results.stream().sorted((a, b) -> {
                    double da = a.getDistance() != null ? a.getDistance() : Double.MAX_VALUE;
                    double db = b.getDistance() != null ? b.getDistance() : Double.MAX_VALUE;
                    return Double.compare(da, db);
                }).limit(20).toList()
                : hitResults;

            webSocketHandler.sendEventUpdate(event.getId(), "completed", displayResults);

            log.info("Event {} processed: {} targets, {} hits", event.getId(), results.size(), hitResults.size());

        } catch (Exception e) {
            log.error("Error processing event {}", event.getId(), e);
            event.setStatus("failed");
            eventRepository.save(event);
            webSocketHandler.sendEventUpdate(event.getId(), "failed", List.of());
        }
    }

    public StrikeEvent getEvent(Long id) {
        return eventRepository.findById(id).orElse(null);
    }

    public List<StrikeEvent> getAllEvents() {
        return eventRepository.findAllByOrderByCreatedAtDesc();
    }

    public List<DamageResult> getEventResults(Long eventId) {
        return resultRepository.findByEventIdOrderByDistanceAsc(eventId);
    }
}
