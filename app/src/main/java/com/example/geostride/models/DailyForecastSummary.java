package com.example.geostride.models;

/**
 * Ringkasan prakiraan cuaca untuk satu hari, hasil pengelompokan data
 * 3-jaman dari endpoint /forecast berdasarkan tanggal.
 */
public class DailyForecastSummary {

    public final String dayLabel;   // contoh: "Senin, 28 Jul"
    public final double minTemp;
    public final double maxTemp;
    public final String iconUrl;
    public final String description;

    public DailyForecastSummary(String dayLabel, double minTemp, double maxTemp,
                                String iconUrl, String description) {
        this.dayLabel = dayLabel;
        this.minTemp = minTemp;
        this.maxTemp = maxTemp;
        this.iconUrl = iconUrl;
        this.description = description;
    }
}