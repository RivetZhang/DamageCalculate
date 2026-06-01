package com.damage.service;

import com.damage.model.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.CompletableFuture;

@Service
public class DamageCalculationService {

    private static final Logger log = LoggerFactory.getLogger(DamageCalculationService.class);

    private static final Map<String, Double> TNT_EQUIVALENTS = Map.of(
        "TNT", 1.0, "RDX", 1.6, "HMX", 1.7, "PETN", 1.4,
        "Tetryl", 1.25, "COMPB", 1.33, "COMPC4", 1.37
    );

    private static final double EARTH_RADIUS = 6_371_000.0;
    private static final double FRAGMENT_KILL_CONSTANT = 0.00015;
    private static final double MAX_DAMAGE_RADIUS = 5000.0;

    public List<DamageResult> calculateDamage(StrikeEvent event, AmmunitionModel ammo,
                                               List<TargetLocation> locations,
                                               Map<Long, TargetModel> targetMap) {
        double tntEquivalent = getTntEquivalent(ammo);
        double burstLat = event.getBurstLatitude();
        double burstLon = event.getBurstLongitude();
        double burstAlt = event.getBurstAltitude() != null ? event.getBurstAltitude() : 0.0;
        double impactVelocity = event.getImpactVelocity() != null ? event.getImpactVelocity() : 800.0;
        double impactAngle = event.getImpactAngle() != null ? Math.toRadians(event.getImpactAngle()) : Math.toRadians(60.0);

        List<CompletableFuture<DamageResult>> futures = locations.stream()
            .map(loc -> CompletableFuture.supplyAsync(() ->
                computeSingleTargetDamage(event, ammo, loc, targetMap.get(loc.getTarget().getId()),
                    tntEquivalent, burstLat, burstLon, burstAlt, impactVelocity, impactAngle)))
            .toList();

        return futures.stream().map(CompletableFuture::join).toList();
    }

    private DamageResult computeSingleTargetDamage(StrikeEvent event, AmmunitionModel ammo,
                                                     TargetLocation loc, TargetModel target,
                                                     double tntEquivalent,
                                                     double burstLat, double burstLon,
                                                     double burstAlt,
                                                     double impactVelocity, double impactAngle) {
        double distance = haversineDistance(burstLat, burstLon, loc.getLatitude(), loc.getLongitude());

        DamageResult result = new DamageResult();
        result.setEvent(event);
        result.setTarget(target);
        result.setTargetLocation(loc);
        result.setTargetName(target.getName());
        result.setTargetType(target.getTargetType());
        result.setDistance(distance);

        if (distance <= MAX_DAMAGE_RADIUS) {
            result.setHitFlag(true);

            ShockwaveResult shock = computeShockwaveDamage(tntEquivalent, distance, burstAlt);
            result.setShockwaveOverpressure(shock.overpressure);
            result.setShockwaveDamageLevel(shock.damageLevel);

            PenetrationResult pen = computePenetrationDamage(ammo, target, distance, impactVelocity, impactAngle);
            result.setPenetrationDepth(pen.depth);
            result.setPenetrationDamageLevel(pen.damageLevel);

            FragmentResult frag = computeFragmentDamage(ammo, target, distance);
            result.setFragmentHitCount(frag.hitCount);
            result.setFragmentKillProbability(frag.killProbability);
            result.setFragmentDamageLevel(frag.damageLevel);

            result.setDamageLevel(worstDamageLevel(shock.damageLevel, pen.damageLevel, frag.damageLevel));
            result.setOverallDamageScore(computeOverallScore(shock, pen, frag));
        } else {
            result.setHitFlag(false);
            result.setDamageLevel("无毁伤");
            result.setOverallDamageScore(0.0);
            result.setShockwaveDamageLevel("无毁伤");
            result.setPenetrationDamageLevel("无毁伤");
            result.setFragmentDamageLevel("无毁伤");
        }

        return result;
    }

    private static class ShockwaveResult {
        final double overpressure;
        final String damageLevel;
        ShockwaveResult(double o, String d) { overpressure = o; damageLevel = d; }
    }

    private ShockwaveResult computeShockwaveDamage(double tntEquivalentKg, double distanceM, double burstAltM) {
        double r = Math.sqrt(distanceM * distanceM + burstAltM * burstAltM);
        double z = r / Math.cbrt(tntEquivalentKg);
        double deltaP;

        if (z <= 0.88) {
            deltaP = (1.07 / (z * z * z) - 0.1) * 1000;
        } else if (z <= 2.5) {
            deltaP = (0.076 / z + 0.255 / (z * z) + 0.65 / (z * z * z)) * 1000;
        } else if (z <= 15.0) {
            deltaP = (0.084 / z + 0.27 / (z * z) + 0.7 / (z * z * z)) * 1000;
        } else {
            deltaP = 0.0;
        }
        deltaP = Math.max(0, deltaP);

        String level;
        if (deltaP > 100) level = "摧毁";
        else if (deltaP > 50) level = "重度";
        else if (deltaP > 20) level = "中度";
        else if (deltaP > 10) level = "轻度";
        else level = "无毁伤";

        return new ShockwaveResult(Math.round(deltaP * 100.0) / 100.0, level);
    }

    private static class PenetrationResult {
        final double depth;
        final String damageLevel;
        PenetrationResult(double d, String l) { depth = d; damageLevel = l; }
    }

    private PenetrationResult computePenetrationDamage(AmmunitionModel ammo, TargetModel target,
                                                         double distanceM, double impactVelocity, double impactAngleDeg) {
        Double projMass = ammo.getProjectileMass();
        Double caliber = ammo.getCaliber();
        Double penCoeff = ammo.getPenetrationCoefficient();

        if (projMass == null || caliber == null) {
            return new PenetrationResult(0.0, "无毁伤");
        }

        double vEffective = impactVelocity * Math.cos(impactAngleDeg) * Math.exp(-0.00005 * distanceM);
        if (vEffective < 100) vEffective = 0;

        double coeff = penCoeff != null ? penCoeff : 0.012;
        double penetrationDepth = coeff * Math.sqrt(projMass) * vEffective / Math.sqrt(caliber);

        double equivThickness = target.getEquivalentSteelThickness() != null ? target.getEquivalentSteelThickness() : 500.0;
        double ratio = equivThickness > 0 ? penetrationDepth / equivThickness : 0;

        String level;
        if (ratio > 1.5) level = "摧毁";
        else if (ratio > 1.0) level = "重度";
        else if (ratio > 0.5) level = "中度";
        else if (ratio > 0.3) level = "轻度";
        else level = "无毁伤";

        return new PenetrationResult(Math.round(penetrationDepth * 100.0) / 100.0, level);
    }

    private static class FragmentResult {
        final int hitCount;
        final double killProbability;
        final String damageLevel;
        FragmentResult(int h, double k, String d) { hitCount = h; killProbability = k; damageLevel = d; }
    }

    private FragmentResult computeFragmentDamage(AmmunitionModel ammo, TargetModel target, double distanceM) {
        Double fragMass = ammo.getFragmentMass();
        Integer fragCount = ammo.getFragmentCount();
        Double fragVelocity = ammo.getFragmentVelocity();

        if (fragMass == null || fragCount == null || fragVelocity == null || distanceM < 0.1) {
            return new FragmentResult(0, 0.0, "无毁伤");
        }

        double exposedArea = target.getExposedArea() != null ? target.getExposedArea() : 10.0;
        double effectiveVelocity = fragVelocity * Math.exp(-0.0001 * distanceM);
        double areaFactor = exposedArea / (2.0 * Math.PI * distanceM * distanceM);
        int expectedHits = (int) Math.round(fragCount * areaFactor);

        double singleKillProb = 1.0 - Math.exp(-FRAGMENT_KILL_CONSTANT * fragMass * effectiveVelocity * effectiveVelocity);
        double totalKillProb = 1.0 - Math.pow(1.0 - singleKillProb, Math.max(0, expectedHits));
        totalKillProb = Math.min(1.0, Math.max(0.0, totalKillProb));

        String level;
        if (totalKillProb > 0.9) level = "摧毁";
        else if (totalKillProb > 0.5) level = "重度";
        else if (totalKillProb > 0.2) level = "中度";
        else if (totalKillProb > 0.1) level = "轻度";
        else level = "无毁伤";

        return new FragmentResult(expectedHits, Math.round(totalKillProb * 10000.0) / 10000.0, level);
    }

    private double getTntEquivalent(AmmunitionModel ammo) {
        Double explosiveMass = ammo.getExplosiveMass();
        if (explosiveMass == null) return 1.0;
        Double factor = ammo.getTntEquivalentFactor();
        if (factor != null) return explosiveMass * factor;
        String type = ammo.getExplosiveType();
        double eqFactor = TNT_EQUIVALENTS.getOrDefault(type, 1.0);
        return explosiveMass * eqFactor;
    }

    private double haversineDistance(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                   Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                   Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * EARTH_RADIUS * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    private String worstDamageLevel(String... levels) {
        List<String> order = List.of("无毁伤", "轻度", "中度", "重度", "摧毁");
        return Arrays.stream(levels).max(Comparator.comparingInt(order::indexOf)).orElse("无毁伤");
    }

    private double computeOverallScore(ShockwaveResult shock, PenetrationResult pen, FragmentResult frag) {
        double shockScore = levelToScore(shock.damageLevel);
        double penScore = levelToScore(pen.damageLevel);
        double fragScore = levelToScore(frag.damageLevel);
        double raw = shockScore * 0.3 + penScore * 0.35 + fragScore * 0.35;
        return Math.round(raw * 100.0) / 100.0;
    }

    private double levelToScore(String level) {
        return switch (level) {
            case "摧毁" -> 100.0;
            case "重度" -> 75.0;
            case "中度" -> 50.0;
            case "轻度" -> 25.0;
            default -> 0.0;
        };
    }
}
