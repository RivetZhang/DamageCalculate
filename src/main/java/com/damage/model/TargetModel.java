package com.damage.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Entity
@Table(name = "target_model")
public class TargetModel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "target_type", length = 50)
    private String targetType;

    @Column(name = "equivalent_steel_thickness")
    private Double equivalentSteelThickness;

    @Column(name = "target_strength")
    private Double targetStrength;

    @Column(name = "vulnerability_class", length = 20)
    private String vulnerabilityClass;

    @Column(name = "length_dim")
    private Double lengthDim;

    @Column(name = "width_dim")
    private Double widthDim;

    @Column(name = "height_dim")
    private Double heightDim;

    @Column(name = "exposed_area")
    private Double exposedArea;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public TargetModel() {}

    @PrePersist
    protected void onCreate() { createdAt = LocalDateTime.now(); updatedAt = LocalDateTime.now(); }
    @PreUpdate
    protected void onUpdate() { updatedAt = LocalDateTime.now(); }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getTargetType() { return targetType; }
    public void setTargetType(String targetType) { this.targetType = targetType; }
    public Double getEquivalentSteelThickness() { return equivalentSteelThickness; }
    public void setEquivalentSteelThickness(Double equivalentSteelThickness) { this.equivalentSteelThickness = equivalentSteelThickness; }
    public Double getTargetStrength() { return targetStrength; }
    public void setTargetStrength(Double targetStrength) { this.targetStrength = targetStrength; }
    public String getVulnerabilityClass() { return vulnerabilityClass; }
    public void setVulnerabilityClass(String vulnerabilityClass) { this.vulnerabilityClass = vulnerabilityClass; }
    public Double getLengthDim() { return lengthDim; }
    public void setLengthDim(Double lengthDim) { this.lengthDim = lengthDim; }
    public Double getWidthDim() { return widthDim; }
    public void setWidthDim(Double widthDim) { this.widthDim = widthDim; }
    public Double getHeightDim() { return heightDim; }
    public void setHeightDim(Double heightDim) { this.heightDim = heightDim; }
    public Double getExposedArea() { return exposedArea; }
    public void setExposedArea(Double exposedArea) { this.exposedArea = exposedArea; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
