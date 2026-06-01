package com.damage.repository;

import com.damage.model.TargetLocation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface TargetLocationRepository extends JpaRepository<TargetLocation, Long> {
    List<TargetLocation> findByTargetId(Long targetId);

    List<TargetLocation> findByStatus(String status);

    @Query(value = "SELECT * FROM target_location tl WHERE " +
           "(6371000 * acos(cos(radians(:lat)) * cos(radians(tl.latitude)) * " +
           "cos(radians(tl.longitude) - radians(:lon)) + sin(radians(:lat)) * " +
           "sin(radians(tl.latitude)))) < :radius AND tl.status = 'active'",
           nativeQuery = true)
    List<TargetLocation> findWithinRadius(@Param("lat") double lat,
                                          @Param("lon") double lon,
                                          @Param("radius") double radius);
}
