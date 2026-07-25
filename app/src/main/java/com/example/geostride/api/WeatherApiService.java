package com.example.geostride.api;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface WeatherApiService {

    /**
     * Ambil cuaca saat ini berdasarkan koordinat.
     * units=metric supaya suhu dalam Celsius.
     */
    @GET("data/2.5/weather")
    Call<WeatherResponse> getCurrentWeather(
            @Query("lat") double latitude,
            @Query("lon") double longitude,
            @Query("appid") String apiKey,
            @Query("units") String units,
            @Query("lang") String lang
    );

    /**
     * Prakiraan cuaca tiap 3 jam untuk ~5 hari ke depan.
     * Endpoint ini gratis, tidak perlu subscription One Call API 3.0.
     */
    @GET("data/2.5/forecast")
    Call<ForecastResponse> getForecast(
            @Query("lat") double latitude,
            @Query("lon") double longitude,
            @Query("appid") String apiKey,
            @Query("units") String units,
            @Query("lang") String lang
    );
}