package com.example.geostride.api;

import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ApiClient {

    private static final String BASE_URL = "https://api.openweathermap.org/";

    // TODO: pindahkan ke local.properties / BuildConfig, jangan hardcode di source
    // untuk production. Untuk sekarang cukup taruh di sini dulu.
    public static final String WEATHER_API_KEY = "ca5e0ea5dd329a3209f654f6aa784ad8";

    private static Retrofit retrofit;

    private ApiClient() {
    }

    public static Retrofit getClient() {
        if (retrofit == null) {
            retrofit = new Retrofit.Builder()
                    .baseUrl(BASE_URL)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return retrofit;
    }

    public static WeatherApiService getWeatherService() {
        return getClient().create(WeatherApiService.class);
    }
}