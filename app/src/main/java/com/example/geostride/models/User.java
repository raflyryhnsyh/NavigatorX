package com.example.geostride.models;

public class User {

    private String uid;
    private String fullName;
    private String email;
    private long createdAt;
    private int totalSteps;
    private int totalCapture;
    private String profileImage;

    // ==== GOAL / TRACKER FIELDS (baru) ====
    private int targetSteps;              // target langkah harian
    private int targetWaterGlasses;        // target gelas air per hari
    private double weightKg;               // berat badan saat ini (kg)
    private double targetWeightKg;         // target berat badan (kg)
    private int waterGlassesToday;         // jumlah gelas air yang sudah diminum hari ini
    private String waterLastUpdatedDate;   // "yyyy-MM-dd", untuk reset otomatis tiap hari baru

    public User() {
        // Required for Firebase
    }

    public User(
            String uid,
            String fullName,
            String email,
            long createdAt,
            int totalSteps,
            int totalCapture,
            String profileImage) {

        this.uid = uid;
        this.fullName = fullName;
        this.email = email;
        this.createdAt = createdAt;
        this.totalSteps = totalSteps;
        this.totalCapture = totalCapture;
        this.profileImage = profileImage;
    }

    public String getUid() {
        return uid;
    }

    public void setUid(String uid) {
        this.uid = uid;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public int getTotalSteps() {
        return totalSteps;
    }

    public void setTotalSteps(int totalSteps) {
        this.totalSteps = totalSteps;
    }

    public int getTotalCapture() {
        return totalCapture;
    }

    public void setTotalCapture(int totalCapture) {
        this.totalCapture = totalCapture;
    }

    public String getProfileImage() {
        return profileImage;
    }

    public void setProfileImage(String profileImage) {
        this.profileImage = profileImage;
    }

    // ==== GETTER / SETTER GOAL FIELDS ====

    public int getTargetSteps() {
        return targetSteps;
    }

    public void setTargetSteps(int targetSteps) {
        this.targetSteps = targetSteps;
    }

    public int getTargetWaterGlasses() {
        return targetWaterGlasses;
    }

    public void setTargetWaterGlasses(int targetWaterGlasses) {
        this.targetWaterGlasses = targetWaterGlasses;
    }

    public double getWeightKg() {
        return weightKg;
    }

    public void setWeightKg(double weightKg) {
        this.weightKg = weightKg;
    }

    public double getTargetWeightKg() {
        return targetWeightKg;
    }

    public void setTargetWeightKg(double targetWeightKg) {
        this.targetWeightKg = targetWeightKg;
    }

    public int getWaterGlassesToday() {
        return waterGlassesToday;
    }

    public void setWaterGlassesToday(int waterGlassesToday) {
        this.waterGlassesToday = waterGlassesToday;
    }

    public String getWaterLastUpdatedDate() {
        return waterLastUpdatedDate;
    }

    public void setWaterLastUpdatedDate(String waterLastUpdatedDate) {
        this.waterLastUpdatedDate = waterLastUpdatedDate;
    }
}