package com.damage.repository;

import com.damage.model.TargetModel;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TargetModelRepository extends JpaRepository<TargetModel, Long> {
    List<TargetModel> findByNameContaining(String name);
    List<TargetModel> findByTargetType(String targetType);
}
