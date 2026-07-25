package com.example.geostride.fragments;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.LocationManager;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.geostride.R;
import com.example.geostride.models.TrackerRecord;
import com.example.geostride.models.User;
import com.example.geostride.repository.TrackerRepository;
import com.example.geostride.repository.UserRepository;
import com.example.geostride.utils.LocationHelper;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet;
import com.google.android.material.button.MaterialButton;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class HomeFragment extends Fragment {

    private LineChart lineChartSteps;
    private TextView txtChartEmpty;

    private LocationHelper locationHelper;
    private TrackerRepository trackerRepository;
    private UserRepository userRepository;

    private static final int DAYS_TO_SHOW = 7;
    private static final int DEFAULT_TARGET_STEPS = 3000;
    private static final int REQUEST_CODE_LOCATION_PERMISSION = 2001;

    private TextView txtStepsToday;
    private TextView txtStepsAverage;
    private TextView txtStepsGoalInfo;

    // Water tracker
    private TextView txtWaterGlasses;
    private MaterialButton btnWaterPlus;
    private MaterialButton btnWaterMinus;

    // Cached current user goal state
    private int currentTargetSteps = DEFAULT_TARGET_STEPS;
    private int currentStepsToday = 0;
    private int currentWaterGlassesToday = 0;

    // Supaya dialog "Location Services mati" tidak muncul dobel bertumpuk
    private AlertDialog gpsSettingsDialog;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        lineChartSteps = view.findViewById(R.id.lineChartSteps);
        txtChartEmpty = view.findViewById(R.id.txtChartEmpty);

        trackerRepository = new TrackerRepository();
        userRepository = new UserRepository();
        locationHelper = new LocationHelper(requireContext());

        txtStepsToday = view.findViewById(R.id.txtStepsToday);
        txtStepsAverage = view.findViewById(R.id.txtStepsAverage);
        txtStepsGoalInfo = view.findViewById(R.id.txtStepsGoalInfo);

        txtWaterGlasses = view.findViewById(R.id.txtWaterGlasses);
        btnWaterPlus = view.findViewById(R.id.btnWaterPlus);
        btnWaterMinus = view.findViewById(R.id.btnWaterMinus);

        setupChartAppearance();
        loadStepChart();
        loadUserGoals();

        btnWaterPlus.setOnClickListener(v -> changeWaterGlasses(1));
        btnWaterMinus.setOnClickListener(v -> changeWaterGlasses(-1));

        return view;
    }

    // ---------------- GPS / LOCATION CHECK ----------------

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private boolean isLocationServicesEnabled() {
        LocationManager locationManager =
                (LocationManager) requireContext().getSystemService(android.content.Context.LOCATION_SERVICE);
        if (locationManager == null) return false;

        boolean gpsEnabled = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER);
        boolean networkEnabled = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
        return gpsEnabled || networkEnabled;
    }

    /**
     * Dipanggil setiap kali Dashboard tampil (onResume). Hanya mengganggu user
     * (menampilkan dialog) kalau memang ada masalah izin atau GPS mati.
     */
    private void checkGpsAvailability() {
        if (!hasLocationPermission()) {
            requestLocationPermission();
            return;
        }

        if (!isLocationServicesEnabled()) {
            showEnableLocationServicesDialog();
        }
    }

    private void requestLocationPermission() {
        ActivityCompat.requestPermissions(
                requireActivity(),
                new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                },
                REQUEST_CODE_LOCATION_PERMISSION
        );
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode != REQUEST_CODE_LOCATION_PERMISSION) return;
        if (!isAdded()) return;

        boolean granted = grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;

        if (granted) {
            // Izin baru diberikan, lanjut cek apakah GPS/Location Services perangkat menyala
            if (!isLocationServicesEnabled()) {
                showEnableLocationServicesDialog();
            }
        } else {
            Toast.makeText(requireContext(),
                    "Izin lokasi diperlukan agar fitur tracker dapat berjalan",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void showEnableLocationServicesDialog() {
        // Hindari dialog dobel kalau sebelumnya masih tampil
        if (gpsSettingsDialog != null && gpsSettingsDialog.isShowing()) return;

        gpsSettingsDialog = new AlertDialog.Builder(requireContext())
                .setTitle("Aktifkan Lokasi")
                .setMessage("Location Services di perangkatmu sedang mati. Aktifkan agar fitur tracker dapat berjalan dengan baik.")
                .setCancelable(false)
                .setPositiveButton("Buka Pengaturan", (dialog, which) -> {
                    Intent intent = new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS);
                    startActivity(intent);
                })
                .setNegativeButton("Nanti", (dialog, which) -> dialog.dismiss())
                .show();
    }

    private String capitalize(String text) {
        if (text == null || text.isEmpty()) return text;
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    private String todayKey() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new java.util.Date());
    }

    private void loadUserGoals() {
        userRepository.loadUser(new UserRepository.OnUserLoadedListener() {
            @Override
            public void onLoaded(User user) {
                if (!isAdded()) return;

                // Kalau user belum pernah set target (0 / belum ada field), pakai default 3000
                currentTargetSteps = user.getTargetSteps() > 0 ? user.getTargetSteps() : DEFAULT_TARGET_STEPS;

                // Reset counter air jika tanggal terakhir update bukan hari ini
                String today = todayKey();
                if (today.equals(user.getWaterLastUpdatedDate())) {
                    currentWaterGlassesToday = user.getWaterGlassesToday();
                } else {
                    currentWaterGlassesToday = 0;
                }

                updateWaterUi();
                updateStepsTodayUi();
            }

            @Override
            public void onError(Exception e) {
                if (!isAdded()) return;
                currentTargetSteps = DEFAULT_TARGET_STEPS;
                updateWaterUi();
                updateStepsTodayUi();
            }
        });
    }

    /**
     * Tampilkan "Langkah Hari Ini" dalam format "15/3000".
     */
    private void updateStepsTodayUi() {
        txtStepsToday.setText(currentStepsToday + "/" + currentTargetSteps);
        if (txtStepsGoalInfo != null) {
            txtStepsGoalInfo.setText("Target: " + currentTargetSteps);
        }
    }

    private void changeWaterGlasses(int delta) {
        int newValue = currentWaterGlassesToday + delta;
        if (newValue < 0) newValue = 0;

        currentWaterGlassesToday = newValue;
        updateWaterUi();

        userRepository.updateWaterProgress(currentWaterGlassesToday, todayKey(),
                new UserRepository.OnSaveCompleteListener() {
                    @Override
                    public void onSuccess() {
                        // no-op, UI sudah diupdate optimis di atas
                    }

                    @Override
                    public void onError(Exception e) {
                        if (!isAdded()) return;
                        Toast.makeText(requireContext(), "Gagal menyimpan progres air: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void updateWaterUi() {
        txtWaterGlasses.setText(String.valueOf(currentWaterGlassesToday));
    }

    private void setupChartAppearance() {
        lineChartSteps.getDescription().setEnabled(false);
        lineChartSteps.setDrawGridBackground(false);
        lineChartSteps.setNoDataText("Belum ada data langkah");
        lineChartSteps.setTouchEnabled(true);
        lineChartSteps.setPinchZoom(false);
        lineChartSteps.setScaleEnabled(false);

        XAxis xAxis = lineChartSteps.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setDrawGridLines(false);

        lineChartSteps.getAxisRight().setEnabled(false);
        lineChartSteps.getAxisLeft().setAxisMinimum(0f);
        lineChartSteps.getLegend().setEnabled(false);
    }

    private void loadStepChart() {

        trackerRepository.loadHistory(new TrackerRepository.OnHistoryLoadedListener() {
            @Override
            public void onLoaded(List<TrackerRecord> records) {
                if (!isAdded()) return;
                renderStepChart(records);
            }

            @Override
            public void onError(Exception e) {
                if (!isAdded()) return;
                txtChartEmpty.setVisibility(View.VISIBLE);
                txtChartEmpty.setText("Gagal memuat grafik: " + e.getMessage());
                lineChartSteps.setVisibility(View.GONE);
            }
        });
    }

    /**
     * Agregasi total langkah per hari untuk DAYS_TO_SHOW hari terakhir,
     * lalu tampilkan sebagai line chart. Hanya sesi FINISHED yang dihitung.
     */
    private void renderStepChart(List<TrackerRecord> records) {

        Map<String, Integer> dailySteps = buildLastNDaysMap(DAYS_TO_SHOW);
        SimpleDateFormat keyFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

        for (TrackerRecord record : records) {
            if (!"FINISHED".equals(record.getStatus())) {
                continue;
            }
            String dayKey = keyFormat.format(record.getStartTimeMillis());
            if (dailySteps.containsKey(dayKey)) {
                int existing = dailySteps.get(dayKey);
                dailySteps.put(dayKey, existing + record.getStepCount());
            }
        }

        boolean hasAnyStep = false;
        int totalInWindow = 0;
        List<Entry> entries = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        int index = 0;
        String todayKey = keyFormat.format(new java.util.Date());
        int todaySteps = 0;

        for (Map.Entry<String, Integer> entry : dailySteps.entrySet()) {
            entries.add(new Entry(index, entry.getValue()));
            labels.add(formatLabelFromKey(entry.getKey()));
            totalInWindow += entry.getValue();
            if (entry.getValue() > 0) hasAnyStep = true;
            if (entry.getKey().equals(todayKey)) todaySteps = entry.getValue();
            index++;
        }

        currentStepsToday = todaySteps;
        updateStepsTodayUi();
        txtStepsAverage.setText(String.valueOf(totalInWindow / DAYS_TO_SHOW));

        if (!hasAnyStep) {
            txtChartEmpty.setVisibility(View.VISIBLE);
            lineChartSteps.setVisibility(View.GONE);
            return;
        }

        txtChartEmpty.setVisibility(View.GONE);
        lineChartSteps.setVisibility(View.VISIBLE);

        LineDataSet dataSet = new LineDataSet(entries, "Langkah");
        dataSet.setColor(ContextCompat.getColor(requireContext(), R.color.primary));
        dataSet.setCircleColor(ContextCompat.getColor(requireContext(), R.color.primary));
        dataSet.setLineWidth(2f);
        dataSet.setCircleRadius(4f);
        dataSet.setDrawCircleHole(false);
        dataSet.setValueTextSize(10f);
        dataSet.setDrawFilled(true);
        dataSet.setFillColor(ContextCompat.getColor(requireContext(), R.color.primary));
        dataSet.setFillAlpha(40);
        dataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);

        List<ILineDataSet> dataSets = new ArrayList<>();
        dataSets.add(dataSet);

        LineData lineData = new LineData(dataSets);

        lineChartSteps.setData(lineData);
        lineChartSteps.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));
        lineChartSteps.invalidate();
    }

    /**
     * Buat map kosong berisi DAYS_TO_SHOW hari terakhir (termasuk hari ini),
     * diurutkan dari yang paling lama ke yang paling baru, semua nilai awal 0.
     */
    private Map<String, Integer> buildLastNDaysMap(int days) {

        Map<String, Integer> map = new LinkedHashMap<>();
        SimpleDateFormat keyFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_YEAR, -(days - 1));

        for (int i = 0; i < days; i++) {
            map.put(keyFormat.format(calendar.getTime()), 0);
            calendar.add(Calendar.DAY_OF_YEAR, 1);
        }

        return map;
    }

    private String formatLabelFromKey(String dayKey) {
        try {
            SimpleDateFormat keyFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            SimpleDateFormat labelFormat = new SimpleDateFormat("EEE", new Locale("id", "ID"));
            return labelFormat.format(keyFormat.parse(dayKey));
        } catch (Exception e) {
            return dayKey;
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        checkGpsAvailability(); // cek permission & GPS/Location Services tiap kali Home tampil
        loadStepChart();
        loadUserGoals();
    }

    @Override
    public void onPause() {
        super.onPause();
        if (locationHelper != null) {
            locationHelper.stopLocationUpdates();
        }
        if (gpsSettingsDialog != null && gpsSettingsDialog.isShowing()) {
            gpsSettingsDialog.dismiss();
        }
    }
}