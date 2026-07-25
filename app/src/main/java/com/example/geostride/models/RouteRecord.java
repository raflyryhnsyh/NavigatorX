package com.example.geostride.models;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Merepresentasikan satu sesi rekam jejak (route recording), mirip Strava.
 * Disimpan di: users/{uid}/route_sessions/{sessionId}
 */
public class RouteRecord {

    private String id;
    private double distanceMeters;
    private long durationSeconds;
    private double avgSpeedKmh;
    private long startTimeMillis;
    private long endTimeMillis;
    private String startAddress;
    private String endAddress;
    private List<RoutePoint> points;
    private String status; // "ONGOING" atau "FINISHED"

    public RouteRecord() {
        // Constructor kosong wajib untuk Firebase deserialization
        this.points = new ArrayList<>();
    }

    public RouteRecord(double distanceMeters,
                       long durationSeconds,
                       double avgSpeedKmh,
                       long startTimeMillis,
                       long endTimeMillis,
                       String startAddress,
                       String endAddress,
                       List<RoutePoint> points,
                       String status) {
        this.distanceMeters = distanceMeters;
        this.durationSeconds = durationSeconds;
        this.avgSpeedKmh = avgSpeedKmh;
        this.startTimeMillis = startTimeMillis;
        this.endTimeMillis = endTimeMillis;
        this.startAddress = startAddress;
        this.endAddress = endAddress;
        this.points = points != null ? points : new ArrayList<>();
        this.status = status;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public double getDistanceMeters() { return distanceMeters; }
    public void setDistanceMeters(double distanceMeters) { this.distanceMeters = distanceMeters; }

    public long getDurationSeconds() { return durationSeconds; }
    public void setDurationSeconds(long durationSeconds) { this.durationSeconds = durationSeconds; }

    public double getAvgSpeedKmh() { return avgSpeedKmh; }
    public void setAvgSpeedKmh(double avgSpeedKmh) { this.avgSpeedKmh = avgSpeedKmh; }

    public long getStartTimeMillis() { return startTimeMillis; }
    public void setStartTimeMillis(long startTimeMillis) { this.startTimeMillis = startTimeMillis; }

    public long getEndTimeMillis() { return endTimeMillis; }
    public void setEndTimeMillis(long endTimeMillis) { this.endTimeMillis = endTimeMillis; }

    public String getStartAddress() { return startAddress; }
    public void setStartAddress(String startAddress) { this.startAddress = startAddress; }

    public String getEndAddress() { return endAddress; }
    public void setEndAddress(String endAddress) { this.endAddress = endAddress; }

    public List<RoutePoint> getPoints() { return points; }
    public void setPoints(List<RoutePoint> points) { this.points = points; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    /**
     * Konversi ke Map supaya bisa disimpan lewat setValue() ke Firebase,
     * mengikuti pola yang sama seperti TrackerRecord.toMap().
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        map.put("distanceMeters", distanceMeters);
        map.put("durationSeconds", durationSeconds);
        map.put("avgSpeedKmh", avgSpeedKmh);
        map.put("startTimeMillis", startTimeMillis);
        map.put("endTimeMillis", endTimeMillis);
        map.put("startAddress", startAddress);
        map.put("endAddress", endAddress);
        map.put("status", status);

        List<Map<String, Object>> pointMaps = new ArrayList<>();
        if (points != null) {
            for (RoutePoint p : points) {
                pointMaps.add(p.toMap());
            }
        }
        map.put("points", pointMaps);

        return map;
    }

    /**
     * Titik koordinat tunggal dalam rute.
     */
    public static class RoutePoint {
        private double latitude;
        private double longitude;
        private long timestamp;

        public RoutePoint() {
        }

        public RoutePoint(double latitude, double longitude, long timestamp) {
            this.latitude = latitude;
            this.longitude = longitude;
            this.timestamp = timestamp;
        }

        public double getLatitude() { return latitude; }
        public void setLatitude(double latitude) { this.latitude = latitude; }

        public double getLongitude() { return longitude; }
        public void setLongitude(double longitude) { this.longitude = longitude; }

        public long getTimestamp() { return timestamp; }
        public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("latitude", latitude);
            map.put("longitude", longitude);
            map.put("timestamp", timestamp);
            return map;
        }
    }
}