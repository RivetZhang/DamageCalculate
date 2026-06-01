package com.damage.config;

import com.damage.model.*;
import com.damage.repository.*;
import com.damage.service.DamageCalculationService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class DataInitializer implements CommandLineRunner {

    private final AmmunitionRepository ammoRepo;
    private final TargetModelRepository targetRepo;
    private final TargetLocationRepository locationRepo;
    private final StrikeEventRepository eventRepo;
    private final DamageResultRepository resultRepo;
    private final DamageCalculationService calcService;

    public DataInitializer(AmmunitionRepository ammoRepo, TargetModelRepository targetRepo,
                           TargetLocationRepository locationRepo, StrikeEventRepository eventRepo,
                           DamageResultRepository resultRepo, DamageCalculationService calcService) {
        this.ammoRepo = ammoRepo;
        this.targetRepo = targetRepo;
        this.locationRepo = locationRepo;
        this.eventRepo = eventRepo;
        this.resultRepo = resultRepo;
        this.calcService = calcService;
    }

    @Override
    public void run(String... args) {
        if (ammoRepo.count() > 0) return;

        // ===== AMMUNITION =====
        AmmunitionModel ammo1 = new AmmunitionModel();
        ammo1.setName("155mm 榴弹"); ammo1.setAmmunitionType("榴弹");
        ammo1.setExplosiveType("TNT"); ammo1.setExplosiveMass(8.6);
        ammo1.setCaliber(155.0); ammo1.setProjectileMass(43.0);
        ammo1.setFragmentMass(5.0); ammo1.setFragmentCount(2000);
        ammo1.setFragmentVelocity(1200.0); ammo1.setPenetrationCoefficient(0.012);
        ammo1 = ammoRepo.save(ammo1);

        AmmunitionModel ammo2 = new AmmunitionModel();
        ammo2.setName("122mm 火箭弹"); ammo2.setAmmunitionType("火箭弹");
        ammo2.setExplosiveType("RDX"); ammo2.setExplosiveMass(18.0);
        ammo2.setTntEquivalentFactor(1.6); ammo2.setCaliber(122.0);
        ammo2.setProjectileMass(66.0); ammo2.setFragmentMass(3.0);
        ammo2.setFragmentCount(3000); ammo2.setFragmentVelocity(1400.0);
        ammo2.setPenetrationCoefficient(0.01);
        ammo2 = ammoRepo.save(ammo2);

        AmmunitionModel ammo3 = new AmmunitionModel();
        ammo3.setName("GBU-28 钻地弹"); ammo3.setAmmunitionType("钻地弹");
        ammo3.setExplosiveType("TNT"); ammo3.setExplosiveMass(286.0);
        ammo3.setCaliber(203.0); ammo3.setProjectileMass(2130.0);
        ammo3.setFragmentMass(10.0); ammo3.setFragmentCount(500);
        ammo3.setFragmentVelocity(800.0); ammo3.setPenetrationCoefficient(0.02);
        ammoRepo.save(ammo3);

        // ===== TARGETS =====
        TargetModel t1 = new TargetModel();
        t1.setName("M60A3 主战坦克"); t1.setTargetType("装甲车辆");
        t1.setEquivalentSteelThickness(450.0); t1.setTargetStrength(450.0);
        t1.setVulnerabilityClass("坚固");
        t1.setLengthDim(9.5); t1.setWidthDim(3.6); t1.setHeightDim(3.2); t1.setExposedArea(24.0);
        t1 = targetRepo.save(t1);

        TargetModel t2 = new TargetModel();
        t2.setName("加固指挥所"); t2.setTargetType("工事");
        t2.setEquivalentSteelThickness(200.0); t2.setTargetStrength(300.0);
        t2.setVulnerabilityClass("一般");
        t2.setLengthDim(15.0); t2.setWidthDim(10.0); t2.setHeightDim(3.0); t2.setExposedArea(50.0);
        t2 = targetRepo.save(t2);

        TargetModel t3 = new TargetModel();
        t3.setName("AN/TPS-59 雷达站"); t3.setTargetType("雷达站");
        t3.setEquivalentSteelThickness(10.0); t3.setTargetStrength(100.0);
        t3.setVulnerabilityClass("极脆弱");
        t3.setLengthDim(8.0); t3.setWidthDim(5.0); t3.setHeightDim(4.0); t3.setExposedArea(30.0);
        t3 = targetRepo.save(t3);

        TargetModel t4 = new TargetModel();
        t4.setName("步兵集结地"); t4.setTargetType("人员");
        t4.setEquivalentSteelThickness(0.0); t4.setTargetStrength(0.0);
        t4.setVulnerabilityClass("极脆弱");
        t4.setLengthDim(40.0); t4.setWidthDim(25.0); t4.setHeightDim(1.8); t4.setExposedArea(80.0);
        targetRepo.save(t4);

        // ===== LOCATIONS (Taiwan - Hualien/Taitung area ~23.5N 121.3E) =====
        double baseLon = 121.3500;
        double baseLat = 23.5200;

        TargetLocation loc1 = new TargetLocation();
        loc1.setTarget(t1); loc1.setName("坦克阵地-花莲北");
        loc1.setLongitude(baseLon); loc1.setLatitude(baseLat); loc1.setAltitude(15.0);
        locationRepo.save(loc1);

        TargetLocation loc2 = new TargetLocation();
        loc2.setTarget(t2); loc2.setName("指挥所-花莲港");
        loc2.setLongitude(baseLon + 0.015); loc2.setLatitude(baseLat + 0.008); loc2.setAltitude(20.0);
        locationRepo.save(loc2);

        TargetLocation loc3 = new TargetLocation();
        loc3.setTarget(t3); loc3.setName("雷达站-台东南");
        loc3.setLongitude(baseLon + 0.025); loc3.setLatitude(baseLat - 0.018); loc3.setAltitude(50.0);
        locationRepo.save(loc3);

        TargetLocation loc4 = new TargetLocation();
        loc4.setTarget(t4); loc4.setName("步兵-花莲机场西");
        loc4.setLongitude(baseLon - 0.010); loc4.setLatitude(baseLat + 0.003); loc4.setAltitude(8.0);
        locationRepo.save(loc4);

        TargetLocation loc5 = new TargetLocation();
        loc5.setTarget(t1); loc5.setName("坦克阵地-台东");
        loc5.setLongitude(baseLon + 0.040); loc5.setLatitude(baseLat - 0.025); loc5.setAltitude(12.0);
        locationRepo.save(loc5);

        // ===== STRIKE EVENTS =====
        // Event 1: Direct hit on tank position (close - 摧毁)
        StrikeEvent evt1 = new StrikeEvent();
        evt1.setEventTime(LocalDateTime.now().minusHours(2));
        evt1.setAmmunition(ammo1);
        evt1.setBurstLongitude(baseLon + 0.0003); evt1.setBurstLatitude(baseLat + 0.0002);
        evt1.setBurstAltitude(0.0);
        evt1.setTrajectoryType("高弹道"); evt1.setImpactAngle(65.0); evt1.setImpactVelocity(900.0);
        evt1.setBurstHeightType("触地");
        evt1.setStatus("completed");
        evt1 = eventRepo.save(evt1);

        // Event 2: Medium distance (~250m) - 重度/中度
        StrikeEvent evt2 = new StrikeEvent();
        evt2.setEventTime(LocalDateTime.now().minusHours(1));
        evt2.setAmmunition(ammo2);
        evt2.setBurstLongitude(baseLon + 0.007); evt2.setBurstLatitude(baseLat + 0.004);
        evt2.setBurstAltitude(0.0);
        evt2.setTrajectoryType("低伸弹道"); evt2.setImpactAngle(30.0); evt2.setImpactVelocity(1100.0);
        evt2.setBurstHeightType("触地");
        evt2.setStatus("completed");
        evt2 = eventRepo.save(evt2);

        // Event 3: Far distance (~3.5km) - 轻度/无毁伤
        StrikeEvent evt3 = new StrikeEvent();
        evt3.setEventTime(LocalDateTime.now().minusMinutes(30));
        evt3.setAmmunition(ammo3);
        evt3.setBurstLongitude(baseLon + 0.050); evt3.setBurstLatitude(baseLat + 0.035);
        evt3.setBurstAltitude(0.0);
        evt3.setTrajectoryType("高弹道"); evt3.setImpactAngle(70.0); evt3.setImpactVelocity(600.0);
        evt3.setBurstHeightType("钻地");
        evt3.setStatus("completed");
        evt3 = eventRepo.save(evt3);

        // Compute results
        List<TargetLocation> allLocs = locationRepo.findAll();
        Map<Long, TargetModel> targetMap = targetRepo.findAll().stream()
                .collect(Collectors.toMap(TargetModel::getId, t -> t));

        resultRepo.saveAll(calcService.calculateDamage(evt1, ammo1, allLocs, targetMap));
        resultRepo.saveAll(calcService.calculateDamage(evt2, ammo2, allLocs, targetMap));
        resultRepo.saveAll(calcService.calculateDamage(evt3, ammo3, allLocs, targetMap));

        System.out.println(">>> Test data (Taiwan area): " + ammoRepo.count() + " ammo, "
                + targetRepo.count() + " targets, " + locationRepo.count() + " locations, "
                + eventRepo.count() + " events, " + resultRepo.count() + " results");
    }
}
