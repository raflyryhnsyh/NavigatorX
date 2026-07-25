package com.example.geostride.models;

import com.google.firebase.database.Exclude;
import com.google.firebase.database.ServerValue;

import java.util.HashMap;
import java.util.Map;

/**
 * Model data satu sesi tracking (mulai - selesai langkah).
 * Disimpan di Realtime Database: users/{uid}/tracker_sessions/{sessionId}
 */
public class TrackerRecord {

    @Exclude
    private String id; // key node, tidak disimpan sebagai field

    private int stepCount;

    private long startTimeMillis;
    private long endTimeMillis;

    private double startLatitude;
    private double startLongitude;
    private String startAddress;

    private double endLatitude;
    private double endLongitude;
    private String endAddress;

    private String status; // "ONGOING" atau "FINISHED"

    private Object createdAt; // diisi ServerValue.TIMESTAMP saat pembuatan

    // Wajib ada constructor kosong untuk deserialization Realtime Database
    public TrackerRecord() {
    }

    public TrackerRecord(int stepCount,
                         long startTimeMillis,
                         long endTimeMillis,
                         double startLatitude,
                         double startLongitude,
                         String startAddress,
                         double endLatitude,
                         double endLongitude,
                         String endAddress,
                         String status) {
        this.stepCount = stepCount;
        this.startTimeMillis = startTimeMillis;
        this.endTimeMillis = endTimeMillis;
        this.startLatitude = startLatitude;
        this.startLongitude = startLongitude;
        this.startAddress = startAddress;
        this.endLatitude = endLatitude;
        this.endLongitude = endLongitude;
        this.endAddress = endAddress;
        this.status = status;
    }

    @Exclude
    public String getId() {
        return id;
    }

    @Exclude
    public void setId(String id) {
        this.id = id;
    }

    public int getStepCount() {
        return stepCount;
    }

    public void setStepCount(int stepCount) {
        this.stepCount = stepCount;
    }

    public long getStartTimeMillis() {
        return startTimeMillis;
    }

    public void setStartTimeMillis(long startTimeMillis) {
        this.startTimeMillis = startTimeMillis;
    }

    public long getEndTimeMillis() {
        return endTimeMillis;
    }

    public void setEndTimeMillis(long endTimeMillis) {
        this.endTimeMillis = endTimeMillis;
    }

    public double getStartLatitude() {
        return startLatitude;
    }

    public void setStartLatitude(double startLatitude) {
        this.startLatitude = startLatitude;
    }

    public double getStartLongitude() {
        return startLongitude;
    }

    public void setStartLongitude(double startLongitude) {
        this.startLongitude = startLongitude;
    }

    public String getStartAddress() {
        return startAddress;
    }

    public void setStartAddress(String startAddress) {
        this.startAddress = startAddress;
    }

    public double getEndLatitude() {
        return endLatitude;
    }

    public void setEndLatitude(double endLatitude) {
        this.endLatitude = endLatitude;
    }

    public double getEndLongitude() {
        return endLongitude;
    }

    public void setEndLongitude(double endLongitude) {
        this.endLongitude = endLongitude;
    }

    public String getEndAddress() {
        return endAddress;
    }

    public void setEndAddress(String endAddress) {
        this.endAddress = endAddress;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Object getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Object createdAt) {
        this.createdAt = createdAt;
    }

    @Exclude
    public long getDurationMillis() {
        if (endTimeMillis <= 0 || startTimeMillis <= 0) return 0;
        return endTimeMillis - startTimeMillis;
    }

    /**
     * Konversi ke Map agar bisa dipakai dengan updateChildren() / setValue()
     * dan otomatis mengisi createdAt dengan server timestamp.
     */
    @Exclude
    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        map.put("stepCount", stepCount);
        map.put("startTimeMillis", startTimeMillis);
        map.put("endTimeMillis", endTimeMillis);
        map.put("startLatitude", startLatitude);
        map.put("startLongitude", startLongitude);
        map.put("startAddress", startAddress);
        map.put("endLatitude", endLatitude);
        map.put("endLongitude", endLongitude);
        map.put("endAddress", endAddress);
        map.put("status", status);
        map.put("createdAt", ServerValue.TIMESTAMP);
        return map;
    }
}