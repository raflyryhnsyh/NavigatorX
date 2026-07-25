package com.example.geostride.api;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/**
 * Model response dari OpenWeatherMap "5 Day / 3 Hour Forecast" API (gratis, tanpa subscription).
 * https://openweathermap.org/forecast5
 */
public class ForecastResponse {

    @SerializedName("list")
    private List<ForecastItem> list;

    @SerializedName("city")
    private City city;

    public List<ForecastItem> getList() {
        return list;
    }

    public City getCity() {
        return city;
    }

    public static class City {
        @SerializedName("name")
        private String name;

        public String getName() {
            return name;
        }
    }

    public static class ForecastItem {
        @SerializedName("dt")
        private long dt; // unix timestamp (UTC, detik)

        @SerializedName("dt_txt")
        private String dtText; // contoh: "2026-07-25 15:00:00"

        @SerializedName("main")
        private WeatherResponse.Main main;

        @SerializedName("weather")
        private List<WeatherResponse.Weather> weather;

        public long getDt() {
            return dt;
        }

        public String getDtText() {
            return dtText;
        }

        public WeatherResponse.Main getMain() {
            return main;
        }

        public List<WeatherResponse.Weather> getWeather() {
            return weather;
        }
    }
}