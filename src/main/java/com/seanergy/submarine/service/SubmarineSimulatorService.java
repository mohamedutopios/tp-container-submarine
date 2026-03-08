package com.seanergy.submarine.service;

import com.seanergy.submarine.model.SubmarineStatus;
import com.seanergy.submarine.model.SubmarineStatus.Alert;
import com.seanergy.submarine.model.SubmarineStatus.SonarContact;
import lombok.Getter;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Service
public class SubmarineSimulatorService {

    private final Random rng = new Random();

    @Getter
    private SubmarineStatus currentStatus;

    private double depth        = 250.0;
    private double speed        = 12.5;
    private double heading      = 45.0;
    private int    reactorPower = 72;
    private double oxygenLevel  = 20.8;
    private double co2Level     = 0.42;
    private int    battery      = 87;
    private double coolantTemp  = 287.0;
    private int    tick         = 0;
    private String scenario     = "PATROL";

    public SubmarineSimulatorService() {
        currentStatus = buildStatus();
    }

    @Scheduled(fixedRate = 1000)
    public void tick() {
        tick++;
        updateScenario();
        simulatePhysics();
        currentStatus = buildStatus();
    }

    private void updateScenario() {
        if (tick % 120 == 0)   scenario = "DIVE";
        if (tick % 120 == 40)  scenario = "PATROL";
        if (tick % 120 == 80)  scenario = "SURFACE";
        if (tick % 200 == 150) scenario = "ALERT";
        if (tick % 200 == 170) scenario = "PATROL";
    }

    private void simulatePhysics() {
        switch (scenario) {
            case "DIVE"    -> depth = clamp(depth + gauss(2.0, 1.0),  50, 400);
            case "SURFACE" -> depth = clamp(depth - gauss(2.0, 1.0),  10, 400);
            default        -> depth = clamp(depth + gauss(0.0, 0.5),  10, 400);
        }
        speed        = clamp(speed        + gauss(0, 0.3),  0,   25);
        heading      = (heading           + gauss(0, 0.8) + 360) % 360;
        reactorPower = (int) clamp(reactorPower + gauss(0, 1), 10, 100);
        coolantTemp  = clamp(280 + reactorPower * 0.9 + gauss(0, 1.5), 270, 340);
        oxygenLevel  = clamp(oxygenLevel  + gauss(0, 0.05), 19.0, 21.5);
        co2Level     = clamp(co2Level     + gauss(0, 0.02),  0.3,  0.9);
        double battDelta = (reactorPower > 50) ? 0.05 : -0.1;
        battery = (int) clamp(battery + battDelta + gauss(0, 0.2), 5, 100);
    }

    private SubmarineStatus buildStatus() {
        List<Alert> alerts = buildAlerts();
        return SubmarineStatus.builder()
            .submarineName("S621 — AMÉTHYSTE")
            .submarineId("SNA-S621")
            .missionName("OPÉRATION POSÉIDON — PHASE " + (tick / 120 + 1))
            .globalStatus(computeGlobalStatus(alerts))
            .depth(round(depth, 1))
            .maxDepth(500.0)
            .speed(round(speed, 1))
            .heading(round(heading, 1))
            .latitude(43.2965  + Math.sin(tick * 0.01) * 2.5)
            .longitude(5.3698  + Math.cos(tick * 0.01) * 3.0)
            .navigationMode(scenario.equals("ALERT") ? "SILENT" : "AUTO")
            .reactorPower(reactorPower)
            .reactorStatus(coolantTemp > 320 ? "WARNING" : "NOMINAL")
            .turbineRpm((int)(reactorPower * 42 + gauss(0, 50)))
            .coolantTemp(round(coolantTemp, 1))
            .oxygenLevel(round(oxygenLevel, 2))
            .co2Level(round(co2Level, 3))
            .hullPressure(round(1.0 + depth * 0.1 + gauss(0, 0.05), 2))
            .internalTemp(round(21.5 + gauss(0, 0.3), 1))
            .humidity(round(55 + gauss(0, 2), 1))
            .batteryLevel(battery)
            .powerConsumption(round(reactorPower * 2.8 + speed * 12 + gauss(0, 5), 1))
            .powerGeneration(round(reactorPower * 3.2 + gauss(0, 3), 1))
            .powerSource(battery < 20 ? "BATTERY" : reactorPower > 60 ? "REACTOR" : "HYBRID")
            .commStatus(depth > 300 || scenario.equals("ALERT") ? "SILENT" : "CONNECTED")
            .lastContact(LocalDateTime.now().minusMinutes((long)(depth / 50)).toString().substring(11, 19))
            .signalStrength(depth > 250 ? (int)(100 - depth / 5) : rng.nextInt(20) + 75)
            .sonarActive(!scenario.equals("SURFACE"))
            .sonarRange((int)(1500 - depth * 0.5))
            .sonarContacts(buildSonarContacts())
            .torpedoesLoaded(4)
            .torpedoesTotal(12)
            .weaponSystemsArmed(scenario.equals("ALERT"))
            .activeAlerts(alerts)
            .timestamp(LocalDateTime.now())
            .build();
    }

    private List<Alert> buildAlerts() {
        List<Alert> alerts = new ArrayList<>();
        String now = LocalDateTime.now().toString().substring(11, 19);
        if (coolantTemp > 315)
            alerts.add(Alert.builder().code("RX-TEMP").message("Température circuit primaire élevée")
                .severity("WARNING").system("Réacteur").time(now).build());
        if (co2Level > 0.75)
            alerts.add(Alert.builder().code("ATMO-CO2").message("Taux CO₂ cabine en hausse")
                .severity("WARNING").system("Atmosphère").time(now).build());
        if (battery < 25)
            alerts.add(Alert.builder().code("BATT-LOW").message("Niveau batterie critique")
                .severity("CRITICAL").system("Énergie").time(now).build());
        if (oxygenLevel < 19.5)
            alerts.add(Alert.builder().code("ATMO-O2").message("Niveau O₂ bas — vérifier électrolyse")
                .severity("CRITICAL").system("Atmosphère").time(now).build());
        if (depth > 380)
            alerts.add(Alert.builder().code("NAV-DEPTH").message("Approche profondeur maximale certifiée")
                .severity("CRITICAL").system("Navigation").time(now).build());
        if (scenario.equals("ALERT"))
            alerts.add(Alert.builder().code("TAC-CONTACT").message("Contact sonar non identifié — EMCON actif")
                .severity("WARNING").system("Tactique").time(now).build());
        if (tick % 60 == 0)
            alerts.add(Alert.builder().code("SYS-DIAG").message("Diagnostic automatique périodique")
                .severity("INFO").system("Système").time(now).build());
        return alerts;
    }

    private List<SonarContact> buildSonarContacts() {
        List<SonarContact> contacts = new ArrayList<>();
        int count = (scenario.equals("ALERT") ? 3 : 1) + rng.nextInt(2);
        String[] types   = {"SURFACE", "SURFACE", "UNKNOWN", "SUBMARINE"};
        String[] threats = {"NONE", "LOW", "LOW", "MEDIUM", "HIGH"};
        for (int i = 0; i < count; i++) {
            contacts.add(SonarContact.builder()
                .id("C" + String.format("%03d", tick % 100 + i))
                .type(types[rng.nextInt(types.length)])
                .bearing(round((heading + 30 + i * 90 + gauss(0, 10)) % 360, 1))
                .distance(round(500 + rng.nextDouble() * 8000, 0))
                .threat(threats[rng.nextInt(threats.length)])
                .build());
        }
        return contacts;
    }

    private String computeGlobalStatus(List<Alert> alerts) {
        long critical = alerts.stream().filter(a -> "CRITICAL".equals(a.getSeverity())).count();
        long warnings = alerts.stream().filter(a -> "WARNING".equals(a.getSeverity())).count();
        if (critical >= 2) return "EMERGENCY";
        if (critical >= 1) return "CRITICAL";
        if (warnings >= 2) return "WARNING";
        return "NOMINAL";
    }

    private double gauss(double mean, double stddev) {
        return mean + rng.nextGaussian() * stddev;
    }

    private double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }

    private double round(double v, int decimals) {
        double factor = Math.pow(10, decimals);
        return Math.round(v * factor) / factor;
    }
}
