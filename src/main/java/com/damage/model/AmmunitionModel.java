package com.damage.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Entity
@Table(name = "ammunition_model")
public class AmmunitionModel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "ammunition_type", length = 50)
    private String ammunitionType;

    @Column(name = "explosive_type", length = 50)
    private String explosiveType;

    @Column(name = "explosive_mass")
    private Double explosiveMass;

    @Column(name = "tnt_equivalent_factor")
    private Double tntEquivalentFactor;

    private Double caliber;

    @Column(name = "projectile_mass")
    private Double projectileMass;

    @Column(name = "fragment_mass")
    private Double fragmentMass;

    @Column(name = "fragment_count")
    private Integer fragmentCount;

    @Column(name = "fragment_velocity")
    private Double fragmentVelocity;

    @Column(name = "penetration_capability")
    private Double penetrationCapability;

    @Column(name = "penetration_coefficient")
    private Double penetrationCoefficient;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public AmmunitionModel() {}

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getAmmunitionType() { return ammunitionType; }
    public void setAmmunitionType(String ammunitionType) { this.ammunitionType = ammunitionType; }
    public String getExplosiveType() { return explosiveType; }
    public void setExplosiveType(String explosiveType) { this.explosiveType = explosiveType; }
    public Double getExplosiveMass() { return explosiveMass; }
    public void setExplosiveMass(Double explosiveMass) { this.explosiveMass = explosiveMass; }
    public Double getTntEquivalentFactor() { return tntEquivalentFactor; }
    public void setTntEquivalentFactor(Double tntEquivalentFactor) { this.tntEquivalentFactor = tntEquivalentFactor; }
    public Double getCaliber() { return caliber; }
    public void setCaliber(Double caliber) { this.caliber = caliber; }
    public Double getProjectileMass() { return projectileMass; }
    public void setProjectileMass(Double projectileMass) { this.projectileMass = projectileMass; }
    public Double getFragmentMass() { return fragmentMass; }
    public void setFragmentMass(Double fragmentMass) { this.fragmentMass = fragmentMass; }
    public Integer getFragmentCount() { return fragmentCount; }
    public void setFragmentCount(Integer fragmentCount) { this.fragmentCount = fragmentCount; }
    public Double getFragmentVelocity() { return fragmentVelocity; }
    public void setFragmentVelocity(Double fragmentVelocity) { this.fragmentVelocity = fragmentVelocity; }
    public Double getPenetrationCapability() { return penetrationCapability; }
    public void setPenetrationCapability(Double penetrationCapability) { this.penetrationCapability = penetrationCapability; }
    public Double getPenetrationCoefficient() { return penetrationCoefficient; }
    public void setPenetrationCoefficient(Double penetrationCoefficient) { this.penetrationCoefficient = penetrationCoefficient; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
