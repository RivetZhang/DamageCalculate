package com.damage.repository;

import com.damage.model.StrikeEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface StrikeEventRepository extends JpaRepository<StrikeEvent, Long> {
    List<StrikeEvent> findByStatusOrderByCreatedAtDesc(String status);
    List<StrikeEvent> findAllByOrderByCreatedAtDesc();
}
