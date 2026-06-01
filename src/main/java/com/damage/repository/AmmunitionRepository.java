package com.damage.repository;

import com.damage.model.AmmunitionModel;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AmmunitionRepository extends JpaRepository<AmmunitionModel, Long> {
    List<AmmunitionModel> findByNameContaining(String name);
}
