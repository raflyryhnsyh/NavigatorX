package com.example.geostride.fragments;

import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.bumptech.glide.Glide;
import com.example.geostride.R;
import com.example.geostride.adapters.DailyForecastAdapter;
import com.example.geostride.adapters.HourlyForecastAdapter;
import com.example.geostride.api.ForecastResponse;
import com.example.geostride.api.WeatherResponse;
import com.example.geostride.models.DailyForecastSummary;
import com.example.geostride.utils.LocationHelper;
import com.example.geostride.utils.WeatherHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Menampilkan cuaca hari ini, prakiraan beberapa jam ke depan, dan
 * prakiraan beberapa hari ke depan berdasarkan lokasi pengguna saat ini.
 *
 * Sumber data: OpenWeatherMap (endpoint /weather untuk cuaca sekarang,
 * dan /forecast untuk data 3-jaman selama ~5 hari ke depan).
 */
public class WeatherFragment extends Fragment {

    private TextView txtCityName, txtCurrentDate, txtCurrentTemp, txtCurrentDesc;
    private TextView txtFeelsLike, txtHumidity, txtWindSpeed, txtWeatherStatus;
    private ImageView imgCurrentIcon;
    private RecyclerView rvHourlyForecast, rvDailyForecast;

    private LocationHelper locationHelper;
    private boolean weatherRequested = false; // supaya cuaca cuma di-fetch sekali, bukan tiap update lokasi

    public WeatherFragment() {
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_weather, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        txtCityName = view.findViewById(R.id.txtCityName);
        txtCurrentDate = view.findViewById(R.id.txtCurrentDate);
        txtCurrentTemp = view.findViewById(R.id.txtCurrentTemp);
        txtCurrentDesc = view.findViewById(R.id.txtCurrentDesc);
        txtFeelsLike = view.findViewById(R.id.txtFeelsLike);
        txtHumidity = view.findViewById(R.id.txtHumidity);
        txtWindSpeed = view.findViewById(R.id.txtWindSpeed);
        txtWeatherStatus = view.findViewById(R.id.txtWeatherStatus);
        imgCurrentIcon = view.findViewById(R.id.imgCurrentIcon);

        rvHourlyForecast = view.findViewById(R.id.rvHourlyForecast);
        rvHourlyForecast.setLayoutManager(
                new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));

        rvDailyForecast = view.findViewById(R.id.rvDailyForecast);
        rvDailyForecast.setLayoutManager(new LinearLayoutManager(requireContext()));

        SimpleDateFormat dateFormat = new SimpleDateFormat("EEEE, dd MMMM yyyy", new Locale("id", "ID"));
        txtCurrentDate.setText(dateFormat.format(new Date()));

        if (getContext() != null) {
            locationHelper = new LocationHelper(requireContext());
            startLocationAndLoadWeather();
        }
    }

    private void startLocationAndLoadWeather() {
        if (locationHelper == null) return;

        txtWeatherStatus.setText("Mengambil lokasi...");

        locationHelper.startLocationUpdates(location -> {
            if (!isAdded() || weatherRequested) return;

            weatherRequested = true;
            locationHelper.stopLocationUpdates(); // cukup sekali untuk data cuaca

            double lat = location.getLatitude();
            double lon = location.getLongitude();

            loadCurrentWeather(lat, lon);
            loadForecast(lat, lon);
        });
    }

    private void loadCurrentWeather(double lat, double lon) {
        txtWeatherStatus.setText("Memuat cuaca hari ini...");

        WeatherHelper.fetchWeather(lat, lon, new WeatherHelper.OnWeatherLoadedListener() {
            @Override
            public void onLoaded(WeatherResponse response) {
                if (!isAdded()) return;
                bindCurrentWeather(response);
                txtWeatherStatus.setText("");
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                txtWeatherStatus.setText("Gagal memuat cuaca: " + message);
            }
        });
    }

    private void loadForecast(double lat, double lon) {
        WeatherHelper.fetchForecast(lat, lon, new WeatherHelper.OnForecastLoadedListener() {
            @Override
            public void onLoaded(ForecastResponse response) {
                if (!isAdded()) return;
                bindHourlyForecast(response);
                bindDailyForecast(response);
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                Toast.makeText(requireContext(),
                        "Gagal memuat prakiraan: " + message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void bindCurrentWeather(WeatherResponse response) {
        txtCityName.setText(response.getCityName() != null ? response.getCityName() : "-");

        if (response.getMain() != null) {
            txtCurrentTemp.setText(Math.round(response.getMain().getTemperature()) + "°");
            txtFeelsLike.setText(Math.round(response.getMain().getFeelsLike()) + "°");
            txtHumidity.setText(response.getMain().getHumidity() + "%");
        }

        if (response.getWind() != null) {
            txtWindSpeed.setText(String.format(Locale.getDefault(), "%.1f m/s", response.getWind().getSpeed()));
        }

        if (response.getWeatherList() != null && !response.getWeatherList().isEmpty()) {
            WeatherResponse.Weather w = response.getWeatherList().get(0);
            txtCurrentDesc.setText(capitalize(w.getDescription()));
            Glide.with(imgCurrentIcon.getContext())
                    .load(w.getIconUrl())
                    .placeholder(android.R.drawable.ic_menu_report_image)
                    .error(android.R.drawable.ic_menu_report_image)
                    .into(imgCurrentIcon);
        }
    }

    private void bindHourlyForecast(ForecastResponse response) {
        if (response.getList() == null || response.getList().isEmpty()) return;

        // Ambil 8 slot ke depan (tiap slot = 3 jam, jadi kira-kira 24 jam ke depan)
        int limit = Math.min(8, response.getList().size());
        List<ForecastResponse.ForecastItem> hourlyItems = response.getList().subList(0, limit);

        rvHourlyForecast.setAdapter(new HourlyForecastAdapter(hourlyItems));
    }

    private void bindDailyForecast(ForecastResponse response) {
        if (response.getList() == null || response.getList().isEmpty()) return;

        // Endpoint /forecast cuma menyediakan data ~5 hari ke depan (bukan 7,
        // itu perlu subscription One Call API 3.0 terpisah). Di sini data 3-jaman
        // dikelompokkan per tanggal supaya jadi ringkasan per hari.
        Map<String, List<ForecastResponse.ForecastItem>> groupedByDate = new LinkedHashMap<>();
        SimpleDateFormat dateKeyFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

        for (ForecastResponse.ForecastItem item : response.getList()) {
            String key = dateKeyFormat.format(new Date(item.getDt() * 1000L));
            List<ForecastResponse.ForecastItem> bucket = groupedByDate.get(key);
            if (bucket == null) {
                bucket = new ArrayList<>();
                groupedByDate.put(key, bucket);
            }
            bucket.add(item);
        }

        SimpleDateFormat dayLabelFormat = new SimpleDateFormat("EEEE, dd MMM", new Locale("id", "ID"));
        List<DailyForecastSummary> summaries = new ArrayList<>();

        for (Map.Entry<String, List<ForecastResponse.ForecastItem>> entry : groupedByDate.entrySet()) {
            List<ForecastResponse.ForecastItem> dayItems = entry.getValue();
            if (dayItems.isEmpty()) continue;

            double minTemp = Double.MAX_VALUE;
            double maxTemp = -Double.MAX_VALUE;

            for (ForecastResponse.ForecastItem item : dayItems) {
                if (item.getMain() == null) continue;
                minTemp = Math.min(minTemp, item.getMain().getTempMin());
                maxTemp = Math.max(maxTemp, item.getMain().getTempMax());
            }

            // Representasi ikon/deskripsi diambil dari slot tengah hari (mendekati siang)
            ForecastResponse.ForecastItem representative = dayItems.get(dayItems.size() / 2);

            String iconUrl = "";
            String description = "-";
            if (representative.getWeather() != null && !representative.getWeather().isEmpty()) {
                iconUrl = representative.getWeather().get(0).getIconUrl();
                description = capitalize(representative.getWeather().get(0).getDescription());
            }

            Date dayDate = new Date(dayItems.get(0).getDt() * 1000L);
            summaries.add(new DailyForecastSummary(
                    dayLabelFormat.format(dayDate), minTemp, maxTemp, iconUrl, description));
        }

        rvDailyForecast.setAdapter(new DailyForecastAdapter(summaries));
    }

    private String capitalize(String text) {
        if (text == null || text.isEmpty()) return "-";
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    @Override
    public void onPause() {
        super.onPause();
        if (locationHelper != null) {
            locationHelper.stopLocationUpdates();
        }
    }
}