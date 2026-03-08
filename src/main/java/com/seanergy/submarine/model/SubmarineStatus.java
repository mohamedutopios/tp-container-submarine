package com.seanergy.submarine.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SubmarineStatus {

    private String submarineName;
    private String submarineId;
    private String missionName;
    private String globalStatus; // NOMINAL | WARNING | CRITICAL | EMERGENCY

    private double depth;
    private double maxDepth;
    private double speed;
    private double heading;
    private double latitude;
    private double longitude;
    private String navigationMode; // MANUAL | AUTO | SILENT

    private int    reactorPower;
    private String reactorStatus; // NOMINAL | WARNING | SCRAM
    private int    turbineRpm;
    private double coolantTemp;

    private double oxygenLevel;
    private double co2Level;
    private double hullPressure;
    private double internalTemp;
    private double humidity;

    private int    batteryLevel;
    private double powerConsumption;
    private double powerGeneration;
    private String powerSource; // REACTOR | BATTERY | HYBRID

    private String commStatus; // CONNECTED | SILENT | DISRUPTED
    private String lastContact;
    private int    signalStrength;

    private boolean sonarActive;
    private int     sonarRange;
    private List<SonarContact> sonarContacts;

    private int     torpedoesLoaded;
    private int     torpedoesTotal;
    private boolean weaponSystemsArmed;

    private List<Alert> activeAlerts;
    private LocalDateTime timestamp;

    public String getFormattedTimestamp() {
        if (timestamp == null) return "--";
        return timestamp.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));
    }

    public int getDepthPercent() {
        if (maxDepth == 0) return 0;
        return (int) Math.min(100, (depth / maxDepth) * 100);
    }

    public int getAlertCount() {
        return activeAlerts == null ? 0 : activeAlerts.size();
    }

    public int getCriticalAlertCount() {
        if (activeAlerts == null) return 0;
        return (int) activeAlerts.stream().filter(a -> "CRITICAL".equals(a.getSeverity())).count();
    }

    @Data @Builder @AllArgsConstructor @NoArgsConstructor
    public static class SonarContact {
        private String id;
        private String type;    // SURFACE | SUBMARINE | UNKNOWN
        private double bearing;
        private double distance;
        private String threat;  // NONE | LOW | MEDIUM | HIGH
    }

    @Data @Builder @AllArgsConstructor @NoArgsConstructor
    public static class Alert {
        private String code;
        private String message;
        private String severity; // INFO | WARNING | CRITICAL
        private String system;
        private String time;
    }
}
