package com.example.geostride.api;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/**
 * Model response dari OpenWeatherMap "Current Weather Data" API.
 * https://openweathermap.org/current
 */
public class WeatherResponse {

    @SerializedName("weather")
    private List<Weather> weatherList;

    @SerializedName("main")
    private Main main;

    @SerializedName("wind")
    private Wind wind;

    @SerializedName("name")
    private String cityName;

    public List<Weather> getWeatherList() {
        return weatherList;
    }

    public Main getMain() {
        return main;
    }

    public Wind getWind() {
        return wind;
    }

    public String getCityName() {
        return cityName;
    }

    public static class Weather {
        @SerializedName("main")
        private String main; // contoh: "Rain", "Clear"

        @SerializedName("description")
        private String description; // contoh: "light rain"

        @SerializedName("icon")
        private String icon; // contoh: "10d"

        public String getMain() {
            return main;
        }

        public String getDescription() {
            return description;
        }

        public String getIcon() {
            return icon;
        }

        /**
         * URL icon cuaca dari OpenWeatherMap, siap dipakai dengan Glide/Coil.
         */
        public String getIconUrl() {
            return "https://openweathermap.org/img/wn/" + icon + "@2x.png";
        }
    }

    public static class Main {
        @SerializedName("temp")
        private double temperature;

        @SerializedName("feels_like")
        private double feelsLike;

        @SerializedName("humidity")
        private int humidity;

        @SerializedName("temp_min")
        private double tempMin;

        @SerializedName("temp_max")
        private double tempMax;

        public double getTemperature() {
            return temperature;
        }

        public double getFeelsLike() {
            return feelsLike;
        }

        public int getHumidity() {
            return humidity;
        }

        public double getTempMin() {
            return tempMin;
        }

        public double getTempMax() {
            return tempMax;
        }
    }

    public static class Wind {
        @SerializedName("speed")
        private double speed;

        public double getSpeed() {
            return speed;
        }
    }
}