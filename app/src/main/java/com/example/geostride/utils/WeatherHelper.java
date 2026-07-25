package com.example.geostride.utils;

import com.example.geostride.api.ApiClient;
import com.example.geostride.api.ForecastResponse;
import com.example.geostride.api.WeatherApiService;
import com.example.geostride.api.WeatherResponse;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Helper tipis di atas WeatherApiService supaya Fragment tidak perlu
 * bergaul langsung dengan Retrofit Call/Callback.
 */
public class WeatherHelper {

    public interface OnWeatherLoadedListener {
        void onLoaded(WeatherResponse response);
        void onError(String message);
    }

    public interface OnForecastLoadedListener {
        void onLoaded(ForecastResponse response);
        void onError(String message);
    }

    public static void fetchWeather(double latitude, double longitude,
                                    OnWeatherLoadedListener listener) {

        WeatherApiService service = ApiClient.getWeatherService();

        Call<WeatherResponse> call = service.getCurrentWeather(
                latitude,
                longitude,
                ApiClient.WEATHER_API_KEY,
                "metric",
                "id"
        );

        call.enqueue(new Callback<WeatherResponse>() {
            @Override
            public void onResponse(Call<WeatherResponse> call, Response<WeatherResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    listener.onLoaded(response.body());
                } else {
                    listener.onError("Gagal memuat cuaca (kode: " + response.code() + ")");
                }
            }

            @Override
            public void onFailure(Call<WeatherResponse> call, Throwable t) {
                listener.onError(t.getMessage() != null ? t.getMessage() : "Gagal terhubung ke server cuaca");
            }
        });
    }

    public static void fetchForecast(double latitude, double longitude,
                                     OnForecastLoadedListener listener) {

        WeatherApiService service = ApiClient.getWeatherService();

        Call<ForecastResponse> call = service.getForecast(
                latitude,
                longitude,
                ApiClient.WEATHER_API_KEY,
                "metric",
                "id"
        );

        call.enqueue(new Callback<ForecastResponse>() {
            @Override
            public void onResponse(Call<ForecastResponse> call, Response<ForecastResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    listener.onLoaded(response.body());
                } else {
                    listener.onError("Gagal memuat prakiraan (kode: " + response.code() + ")");
                }
            }

            @Override
            public void onFailure(Call<ForecastResponse> call, Throwable t) {
                listener.onError(t.getMessage() != null ? t.getMessage() : "Gagal terhubung ke server cuaca");
            }
        });
    }
}