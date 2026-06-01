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
    // Kill constant: α for fragment mass in GRAMS
    private static final double FRAGMENT_K_CONST = 0.00015;
    private static final double MAX_DAMAGE_RADIUS = 8000.0;

    public List<DamageResult> calculateDamage(StrikeEvent event, AmmunitionModel ammo,
                                               List<TargetLocation> locations,
                                               Map<Long, TargetModel> targetMap) {
        double tntEq = getTntEquivalent(ammo);
        double bLat = event.getBurstLatitude(), bLon = event.getBurstLongitude();
        double bAlt = event.getBurstAltitude() != null ? event.getBurstAltitude() : 0.0;
        double impV = event.getImpactVelocity() != null ? event.getImpactVelocity() : 800.0;
        double impA = event.getImpactAngle() != null ? Math.toRadians(event.getImpactAngle()) : Math.toRadians(60.0);

        List<CompletableFuture<DamageResult>> futures = locations.stream()
            .map(loc -> CompletableFuture.supplyAsync(() ->
                compute(event, ammo, loc, targetMap.get(loc.getTarget().getId()), tntEq, bLat, bLon, bAlt, impV, impA)))
            .toList();
        return futures.stream().map(CompletableFuture::join).toList();
    }

    private DamageResult compute(StrikeEvent event, AmmunitionModel ammo, TargetLocation loc,
                                  TargetModel target, double tntEq, double bLat, double bLon,
                                  double bAlt, double impV, double impA) {
        double dist = haversine(bLat, bLon, loc.getLatitude(), loc.getLongitude());
        DamageResult r = new DamageResult();
        r.setEvent(event); r.setTarget(target); r.setTargetLocation(loc);
        r.setTargetName(target.getName()); r.setTargetType(target.getTargetType());
        r.setDistance(dist); r.setPreIntegrity(100.0);

        if (dist > MAX_DAMAGE_RADIUS) {
            r.setHitFlag(false); r.setDamageLevel("无毁伤"); r.setOverallDamageScore(0.0);
            r.setShockwaveDamageLevel("无毁伤"); r.setPenetrationDamageLevel("无毁伤");
            r.setFragmentDamageLevel("无毁伤"); r.setPostIntegrity(100.0);
            r.setExplanation(String.format("目标距离炸点 %.0fm，超出最大毁伤半径 %.0fm，无任何毁伤效应。", dist, MAX_DAMAGE_RADIUS));
            return r;
        }
        r.setHitFlag(true);

        StringBuilder exp = new StringBuilder();
        exp.append(String.format("【炸点距目标 %.0f 米】\n", dist));

        // 1. Shock wave
        double z = Math.sqrt(dist*dist + bAlt*bAlt) / Math.cbrt(tntEq);
        double deltaP = shockOverpressure(z);
        String swLevel = shockLevel(deltaP);
        r.setShockwaveOverpressure(Math.round(deltaP*100.0)/100.0);
        r.setShockwaveDamageLevel(swLevel);
        exp.append(String.format("• 冲击波：比例距离 Z=%.2f，超压 ΔP=%.2f kPa → %s\n", z, r.getShockwaveOverpressure(), swLevel));

        // 2. Penetration
        double penDepth = 0; String penLevel = "无毁伤";
        Double projM = ammo.getProjectileMass(), cal = ammo.getCaliber();
        if (projM != null && cal != null) {
            double vEff = impV * Math.cos(impA) * Math.exp(-0.00005 * dist);
            if (vEff >= 100) {
                double coeff = ammo.getPenetrationCoefficient() != null ? ammo.getPenetrationCoefficient() : 0.012;
                penDepth = coeff * Math.sqrt(projM) * vEff / Math.sqrt(cal);
            }
            double eqThick = target.getEquivalentSteelThickness() != null ? target.getEquivalentSteelThickness() : 500.0;
            double ratio = eqThick > 0 ? penDepth / eqThick : 0;
            penLevel = penLevel(ratio);
            r.setPenetrationDepth(Math.round(penDepth*100.0)/100.0);
            r.setPenetrationDamageLevel(penLevel);
            exp.append(String.format("• 侵彻：穿深 %.1fmm vs 等效钢板 %.0fmm (比 %.2f)，着速衰减至 %.0fm/s → %s\n",
                penDepth, eqThick, ratio, Math.max(0, impV*Math.cos(impA)*Math.exp(-0.00005*dist)), penLevel));
        } else {
            r.setPenetrationDamageLevel("无毁伤");
            exp.append("• 侵彻：弹药无侵彻参数，跳过\n");
        }

        // 3. Fragments (mass in GRAMS)
        double fragExpHits = 0, totalKillP = 0; String fragLevel = "无毁伤";
        Double fMass = ammo.getFragmentMass(), fVel = ammo.getFragmentVelocity();
        Integer fCnt = ammo.getFragmentCount();
        if (fMass != null && fCnt != null && fVel != null && dist > 0.1) {
            double expArea = target.getExposedArea() != null ? target.getExposedArea() : 10.0;
            double vEff = fVel * Math.exp(-0.0001 * dist);
            // area factor: hemisphere surface at distance
            double areaF = expArea / (2.0 * Math.PI * dist * dist);
            // expected hits (keep as double, don't round)
            fragExpHits = fCnt * areaF;
            // Single fragment kill prob (mass in grams, constant calibrated for grams)
            double singlePk = 1.0 - Math.exp(-FRAGMENT_K_CONST * fMass * vEff * vEff);
            // Total kill probability from fragment field
            if (fragExpHits > 0) {
                totalKillP = 1.0 - Math.pow(1.0 - singlePk, fragExpHits);
            } else {
                totalKillP = 0;
            }
            totalKillP = Math.min(1.0, Math.max(0.0, totalKillP));
            fragLevel = fragLevel(totalKillP);
            r.setFragmentHitCount(Math.round(fragExpHits*100.0)/100.0);
            r.setFragmentKillProbability(Math.round(totalKillP*10000.0)/10000.0);
            r.setFragmentDamageLevel(fragLevel);
            exp.append(String.format("• 破片：期望命中 %.2f 枚 (共%d枚, 面积%.0fm²)，单枚杀伤概率 %.1f%%，总杀伤概率 %.1f%% → %s\n",
                fragExpHits, fCnt, expArea, singlePk*100, totalKillP*100, fragLevel));
        } else {
            r.setFragmentDamageLevel("无毁伤");
            exp.append("• 破片：弹药无破片参数，跳过\n");
        }

        // Overall
        String worst = worstOf(swLevel, penLevel, fragLevel);
        r.setDamageLevel(worst);
        r.setOverallDamageScore(overallScore(swLevel, penLevel, fragLevel));
        r.setPostIntegrity(integrityFromLevel(worst));
        exp.append(String.format("→ 综合毁伤等级：%s，完好度 %.0f%% → %.0f%%",
            worst, r.getPreIntegrity(), r.getPostIntegrity()));
        r.setExplanation(exp.toString());

        return r;
    }

    // === Shock wave (Sadovskyi) ===
    private double shockOverpressure(double z) {
        if (z <= 0.88) return Math.max(0, (1.07/(z*z*z) - 0.1) * 1000);
        else if (z <= 2.5) return Math.max(0, (0.076/z + 0.255/(z*z) + 0.65/(z*z*z)) * 1000);
        else if (z <= 15.0) return Math.max(0, (0.084/z + 0.27/(z*z) + 0.7/(z*z*z)) * 1000);
        return 0.0;
    }
    private String shockLevel(double p) {
        if (p > 100) return "摧毁"; else if (p > 50) return "重度";
        else if (p > 20) return "中度"; else if (p > 10) return "轻度";
        return "无毁伤";
    }

    // === Penetration ===
    private String penLevel(double ratio) {
        if (ratio > 1.5) return "摧毁"; else if (ratio > 1.0) return "重度";
        else if (ratio > 0.5) return "中度"; else if (ratio > 0.3) return "轻度";
        return "无毁伤";
    }

    // === Fragment ===
    private String fragLevel(double pk) {
        if (pk > 0.9) return "摧毁"; else if (pk > 0.5) return "重度";
        else if (pk > 0.2) return "中度"; else if (pk > 0.1) return "轻度";
        return "无毁伤";
    }

    // === Helpers ===
    private double getTntEquivalent(AmmunitionModel ammo) {
        Double m = ammo.getExplosiveMass(); if (m == null) return 1.0;
        Double f = ammo.getTntEquivalentFactor(); if (f != null) return m * f;
        return m * TNT_EQUIVALENTS.getOrDefault(ammo.getExplosiveType(), 1.0);
    }

    private double haversine(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1), dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat/2)*Math.sin(dLat/2) + Math.cos(Math.toRadians(lat1))*Math.cos(Math.toRadians(lat2))*Math.sin(dLon/2)*Math.sin(dLon/2);
        return 2 * EARTH_RADIUS * Math.atan2(Math.sqrt(a), Math.sqrt(1-a));
    }

    private String worstOf(String... levels) {
        List<String> order = List.of("无毁伤","轻度","中度","重度","摧毁");
        return Arrays.stream(levels).max(Comparator.comparingInt(order::indexOf)).orElse("无毁伤");
    }

    private double overallScore(String sw, String pen, String frag) {
        return Math.round((levelScore(sw)*0.3 + levelScore(pen)*0.35 + levelScore(frag)*0.35)*100.0)/100.0;
    }

    private double levelScore(String l) {
        return switch(l) { case "摧毁"->100.0; case "重度"->75.0; case "中度"->50.0; case "轻度"->25.0; default->0.0; };
    }

    public static double integrityFromLevel(String level) {
        return switch(level) { case "摧毁"->5.0; case "重度"->20.0; case "中度"->45.0; case "轻度"->75.0; default->100.0; };
    }
}
