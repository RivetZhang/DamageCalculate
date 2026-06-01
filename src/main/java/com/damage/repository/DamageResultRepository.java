package com.damage.repository;

import com.damage.model.DamageResult;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DamageResultRepository extends JpaRepository<DamageResult, Long> {
    List<DamageResult> findByEventId(Long eventId);
    List<DamageResult> findByEventIdOrderByDistanceAsc(Long eventId);
}
