package com.damage.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Entity
@Table(name = "strike_event")
public class StrikeEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_time", nullable = false)
    private LocalDateTime eventTime;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ammunition_id")
    private AmmunitionModel ammunition;

    @Column(name = "burst_longitude", nullable = false)
    private Double burstLongitude;

    @Column(name = "burst_latitude", nullable = false)
    private Double burstLatitude;

    @Column(name = "burst_altitude")
    private Double burstAltitude;

    @Column(name = "trajectory_type", length = 50)
    private String trajectoryType;

    @Column(name = "impact_angle")
    private Double impactAngle;

    @Column(name = "impact_velocity")
    private Double impactVelocity;

    @Column(name = "burst_height_type", length = 20)
    private String burstHeightType;

    @Column(length = 20)
    private String status = "pending";

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    public StrikeEvent() {}

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (eventTime == null) eventTime = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public LocalDateTime getEventTime() { return eventTime; }
    public void setEventTime(LocalDateTime eventTime) { this.eventTime = eventTime; }
    public AmmunitionModel getAmmunition() { return ammunition; }
    public void setAmmunition(AmmunitionModel ammunition) { this.ammunition = ammunition; }
    public Double getBurstLongitude() { return burstLongitude; }
    public void setBurstLongitude(Double burstLongitude) { this.burstLongitude = burstLongitude; }
    public Double getBurstLatitude() { return burstLatitude; }
    public void setBurstLatitude(Double burstLatitude) { this.burstLatitude = burstLatitude; }
    public Double getBurstAltitude() { return burstAltitude; }
    public void setBurstAltitude(Double burstAltitude) { this.burstAltitude = burstAltitude; }
    public String getTrajectoryType() { return trajectoryType; }
    public void setTrajectoryType(String trajectoryType) { this.trajectoryType = trajectoryType; }
    public Double getImpactAngle() { return impactAngle; }
    public void setImpactAngle(Double impactAngle) { this.impactAngle = impactAngle; }
    public Double getImpactVelocity() { return impactVelocity; }
    public void setImpactVelocity(Double impactVelocity) { this.impactVelocity = impactVelocity; }
    public String getBurstHeightType() { return burstHeightType; }
    public void setBurstHeightType(String burstHeightType) { this.burstHeightType = burstHeightType; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
