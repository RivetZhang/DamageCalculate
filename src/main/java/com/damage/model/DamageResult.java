package com.damage.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Entity
@Table(name = "damage_result", indexes = {
    @Index(name = "idx_damage_result_event", columnList = "event_id")
})
public class DamageResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_id")
    private StrikeEvent event;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "target_id")
    private TargetModel target;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "target_location_id")
    private TargetLocation targetLocation;

    @Column(name = "target_name", length = 100)
    private String targetName;

    @Column(name = "target_type", length = 50)
    private String targetType;

    @Column(name = "hit_flag")
    private Boolean hitFlag;

    private Double distance;

    @Column(name = "damage_level", length = 20)
    private String damageLevel;

    @Column(name = "shockwave_overpressure")
    private Double shockwaveOverpressure;

    @Column(name = "shockwave_damage_level", length = 20)
    private String shockwaveDamageLevel;

    @Column(name = "penetration_depth")
    private Double penetrationDepth;

    @Column(name = "penetration_damage_level", length = 20)
    private String penetrationDamageLevel;

    @Column(name = "fragment_hit_count")
    private Integer fragmentHitCount;

    @Column(name = "fragment_kill_probability")
    private Double fragmentKillProbability;

    @Column(name = "fragment_damage_level", length = 20)
    private String fragmentDamageLevel;

    @Column(name = "overall_damage_score")
    private Double overallDamageScore;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    public DamageResult() {}

    @PrePersist
    protected void onCreate() { createdAt = LocalDateTime.now(); }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public StrikeEvent getEvent() { return event; }
    public void setEvent(StrikeEvent event) { this.event = event; }
    public TargetModel getTarget() { return target; }
    public void setTarget(TargetModel target) { this.target = target; }
    public TargetLocation getTargetLocation() { return targetLocation; }
    public void setTargetLocation(TargetLocation targetLocation) { this.targetLocation = targetLocation; }
    public String getTargetName() { return targetName; }
    public void setTargetName(String targetName) { this.targetName = targetName; }
    public String getTargetType() { return targetType; }
    public void setTargetType(String targetType) { this.targetType = targetType; }
    public Boolean getHitFlag() { return hitFlag; }
    public void setHitFlag(Boolean hitFlag) { this.hitFlag = hitFlag; }
    public Double getDistance() { return distance; }
    public void setDistance(Double distance) { this.distance = distance; }
    public String getDamageLevel() { return damageLevel; }
    public void setDamageLevel(String damageLevel) { this.damageLevel = damageLevel; }
    public Double getShockwaveOverpressure() { return shockwaveOverpressure; }
    public void setShockwaveOverpressure(Double shockwaveOverpressure) { this.shockwaveOverpressure = shockwaveOverpressure; }
    public String getShockwaveDamageLevel() { return shockwaveDamageLevel; }
    public void setShockwaveDamageLevel(String shockwaveDamageLevel) { this.shockwaveDamageLevel = shockwaveDamageLevel; }
    public Double getPenetrationDepth() { return penetrationDepth; }
    public void setPenetrationDepth(Double penetrationDepth) { this.penetrationDepth = penetrationDepth; }
    public String getPenetrationDamageLevel() { return penetrationDamageLevel; }
    public void setPenetrationDamageLevel(String penetrationDamageLevel) { this.penetrationDamageLevel = penetrationDamageLevel; }
    public Integer getFragmentHitCount() { return fragmentHitCount; }
    public void setFragmentHitCount(Integer fragmentHitCount) { this.fragmentHitCount = fragmentHitCount; }
    public Double getFragmentKillProbability() { return fragmentKillProbability; }
    public void setFragmentKillProbability(Double fragmentKillProbability) { this.fragmentKillProbability = fragmentKillProbability; }
    public String getFragmentDamageLevel() { return fragmentDamageLevel; }
    public void setFragmentDamageLevel(String fragmentDamageLevel) { this.fragmentDamageLevel = fragmentDamageLevel; }
    public Double getOverallDamageScore() { return overallDamageScore; }
    public void setOverallDamageScore(Double overallDamageScore) { this.overallDamageScore = overallDamageScore; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
