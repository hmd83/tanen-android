package eu.tanen.firehd8.model;

import java.util.ArrayList;
import java.util.List;
import org.json.JSONObject;

public final class Models {

    public static class UserProfile {
        public int id;
        public String name = "";
        public String email = "";
        public String apiToken = "";
        public String locale = "ar";
    }

    public static class Apiary {
        public int id;
        public String name = "";
        public String city = "";
        public String countryCode = "";
        public int hiveCount;
    }

    public static class HiveItem {
        public int id;
        public int locationId;
        public String name = "";
        public String locationName = "";
        public String typeName = "";
        public String color = "#F0A500";
        public Integer attention;
        public Integer impression;
        public int inspectionCount;
        public String lastInspectionDate = "";
        public String queenColor = "";
        public String queenBirthDate = "";
        public String queenName = "";
        public final List<Integer> deviceIds = new ArrayList<Integer>();

        // Attached latest sensor snapshot for fast Hives grid display
        public SensorSnapshot snapshot;
    }

    public static class DeviceItem {
        public int id;
        public int hiveId;
        public String name = "";
        public String key = "";
        public String hiveName = "";
        public String locationName = "";
        public Double batteryVoltage;
        public String lastMessageReceived = "";
        public String firmwareVersion = "";
        public Integer measurementIntervalMin;
    }

    public static class SensorSnapshot {
        public int deviceId;
        public Double weightKg;
        public Double netWeightKg;
        public Double tempOut;
        public Double tempIn;
        public Double humidity;
        public Double batteryV;
        public Double rssi;
        public Double snr;
        public String time = "";
    }

    public static class SensorPoint {
        public String time = "";
        public Double weightKg;
        public Double tempOut;
        public Double tempIn;
        public Double humidity;
        public Double batteryV;
    }

    public static class SensorSeries {
        public int deviceId;
        public String interval = "day";
        public String resolution = "";
        public final List<SensorPoint> points = new ArrayList<SensorPoint>();
        public Double minWeight;
        public Double maxWeight;
        public Double avgWeight;
        public Double deltaWeight;
        public Double latestWeight;
        public Double latestTempIn;
        public Double latestTempOut;
        public Double latestHumidity;
        public Double latestBatteryV;
        public String latestTime = "";
    }

    public static class ChecklistCategory {
        public int id;
        public String name = "";
        public String input = "";
        public boolean required;
        public String description = "";
        public String unit = "";
        public JSONObject trans;
        public final List<ChecklistCategory> children = new ArrayList<ChecklistCategory>();
    }

    public static class ChecklistSpec {
        public int id;
        public String name = "";
        public boolean owner;
        public final List<Integer> categoryIds = new ArrayList<Integer>();
        public final List<ChecklistCategory> categories = new ArrayList<ChecklistCategory>();
    }

    public static class InspectionSummary {
        public int id;
        public String localPendingId; // non-null if queued offline
        public int hiveId;
        public int locationId;
        public int checklistId;
        public String createdAt = "";
        public Integer impression;
        public Integer attention;
        public String notes = "";
        public String reminder = "";
        public String reminderDate = "";
        public final List<String> itemLines = new ArrayList<String>();
        public JSONObject rawPayload;
    }

    public static class TlsDiagnostic {
        public boolean success;
        public String url = "";
        public int httpCode;
        public String protocol = "";
        public String cipherSuite = "";
        public String peerSubject = "";
        public String peerIssuer = "";
        public long elapsedMs;
        public String error = "";
        public String bodyPreview = "";
    }
}
