package com.example.geostride.fragments;

import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.location.Address;
import android.location.Geocoder;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

import com.example.geostride.adapter.TrackerAdapter;
import com.example.geostride.models.TrackerRecord;
import com.example.geostride.repository.TrackerRepository;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.database.ValueEventListener;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

import com.example.geostride.utils.LocationHelper;

import com.example.geostride.R;

public class TrackerFragment extends Fragment implements SensorEventListener {

    private SensorManager sensorManager;
    private Sensor accelerometerSensor;

    private TextView txtStep;
    private TextView txtTotalSteps;
    private TextView txtTrackerStatus;
    private TextView txtHistoryEmpty;
    private TextView txtViewAllHistory;
    private MaterialButton btnStartTracking;
    private MaterialButton btnFinishTracking;
    private RecyclerView recyclerHistory;

    private ValueEventListener totalStepsListener;

    private static final int COLLAPSED_HISTORY_COUNT = 2;
    private List<TrackerRecord> allHistoryRecords = new java.util.ArrayList<>();

    private boolean isStepCounterPresent = false;
    private int stepCount = 0;

    private long lastStepTime = 0;

    private static final float STEP_THRESHOLD = 1.7f;
    private static final long STEP_DELAY_MS = 250;
    private boolean wasAboveThreshold = false;

    private float gravityX = 0;
    private float gravityY = 0;
    private float gravityZ = 0;
    private LocationHelper locationHelper;

    // --- Tracker session state ---
    private boolean isTracking = false;
    private String currentSessionId = null;
    private long sessionStartTime = 0;
    private int stepCountAtSessionStart = 0;

    private double lastKnownLatitude = 0;
    private double lastKnownLongitude = 0;
    private String lastKnownAddress = "-";

    private double sessionStartLatitude = 0;
    private double sessionStartLongitude = 0;
    private String sessionStartAddress = "-";

    private TrackerRepository trackerRepository;
    private TrackerAdapter trackerAdapter;

    // Sesi ONGOING yang lebih tua dari ini dianggap "hangus" dan tidak di-resume,
    // melainkan otomatis ditutup sebagai FINISHED dengan data yang ada.
    private static final long MAX_ONGOING_SESSION_AGE_MS = 6 * 60 * 60 * 1000L; // 6 jam

    public TrackerFragment() {
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_tracker, container, false);

        txtTrackerStatus = view.findViewById(R.id.txtTrackerStatus);
        txtHistoryEmpty = view.findViewById(R.id.txtHistoryEmpty);
        txtViewAllHistory = view.findViewById(R.id.txtViewAllHistory);

        txtViewAllHistory.setOnClickListener(v -> openFullHistory());

        btnStartTracking = view.findViewById(R.id.btnStartTracking);
        btnFinishTracking = view.findViewById(R.id.btnFinishTracking);
        recyclerHistory = view.findViewById(R.id.recyclerHistory);

        trackerRepository = new TrackerRepository();

        trackerAdapter = new TrackerAdapter();
        recyclerHistory.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerHistory.setAdapter(trackerAdapter);

        locationHelper = new LocationHelper(requireContext());

        startLocation();

        txtStep = view.findViewById(R.id.txtStep);
        txtTotalSteps = view.findViewById(R.id.txtTotalSteps);

        sensorManager =
                (SensorManager) requireActivity()
                        .getSystemService(requireContext().SENSOR_SERVICE);

        accelerometerSensor =
                sensorManager.getDefaultSensor(
                        Sensor.TYPE_ACCELEROMETER
                );

        if (accelerometerSensor != null) {

            isStepCounterPresent = true;

        } else {

            txtStep.setText(
                    "Sensor langkah tidak tersedia"
            );
        }

        setupTrackingButtons();
        resumeOngoingSessionIfAny();
        startListeningTotalSteps();

        return view;
    }

    private void openFullHistory() {

        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, new TrackerHistoryFragment())
                .addToBackStack("tracker_history")
                .commit();
    }

    private void autoCloseStaleSession(TrackerRecord staleRecord) {

        TrackerRecord closingRecord = new TrackerRecord(
                staleRecord.getStepCount(),
                staleRecord.getStartTimeMillis(),
                staleRecord.getStartTimeMillis(), // endTime = startTime, karena durasi aslinya tidak diketahui
                staleRecord.getStartLatitude(),
                staleRecord.getStartLongitude(),
                staleRecord.getStartAddress(),
                staleRecord.getStartLatitude(),
                staleRecord.getStartLongitude(),
                staleRecord.getStartAddress(),
                "FINISHED"
        );

        trackerRepository.finishSession(staleRecord.getId(), closingRecord,
                new TrackerRepository.OnRecordUpdatedListener() {
                    @Override
                    public void onUpdated() {
                        if (!isAdded()) return;
                        loadHistory(); // refresh supaya sesi lama muncul di histori
                    }

                    @Override
                    public void onError(Exception e) {
                        // Diamkan; tidak kritikal kalau gagal auto-close
                    }
                });
    }

    private void startListeningTotalSteps() {

        totalStepsListener = trackerRepository.listenTotalSteps(
                new TrackerRepository.OnTotalStepsLoadedListener() {
                    @Override
                    public void onLoaded(long totalSteps) {
                        if (!isAdded()) return;
                        txtTotalSteps.setText(String.valueOf(totalSteps));
                    }

                    @Override
                    public void onError(Exception e) {
                        // Diamkan; tidak kritikal kalau gagal memuat total langkah
                    }
                }
        );
    }

    private void resumeOngoingSessionIfAny() {

        trackerRepository.checkOngoingSession(new TrackerRepository.OnOngoingSessionCheckedListener() {
            @Override
            public void onChecked(@Nullable TrackerRecord ongoingRecord) {

                if (!isAdded()) return;

                if (ongoingRecord == null) {
                    // Tidak ada sesi yang tertinggal, tampilan default "Belum dimulai"
                    loadHistory();
                    return;
                }

                long sessionAge = System.currentTimeMillis() - ongoingRecord.getStartTimeMillis();

                if (sessionAge > MAX_ONGOING_SESSION_AGE_MS) {
                    // Sesi sudah terlalu lama (kemungkinan sisa testing / device mati lama),
                    // tutup otomatis sebagai FINISHED alih-alih di-resume ke user.
                    // loadHistory() dipanggil di dalam autoCloseStaleSession setelah selesai.
                    autoCloseStaleSession(ongoingRecord);
                    return;
                }

                // Lanjutkan sesi yang masih ONGOING
                currentSessionId = ongoingRecord.getId();
                isTracking = true;

                sessionStartTime = ongoingRecord.getStartTimeMillis();
                sessionStartLatitude = ongoingRecord.getStartLatitude();
                sessionStartLongitude = ongoingRecord.getStartLongitude();
                sessionStartAddress = ongoingRecord.getStartAddress();

                // Lanjutkan hitungan langkah dari yang tersimpan terakhir di database
                stepCount = ongoingRecord.getStepCount();
                txtStep.setText(String.valueOf(stepCount));

                btnStartTracking.setEnabled(false);
                btnFinishTracking.setEnabled(true);
                txtTrackerStatus.setText("Sedang melacak...");

                loadHistory();
            }

            @Override
            public void onError(Exception e) {
                // Tetap coba tampilkan histori walau pengecekan sesi ongoing gagal
                if (!isAdded()) return;
                loadHistory();
            }
        });
    }

    private void setupTrackingButtons() {

        btnStartTracking.setOnClickListener(v -> startTrackingSession());

        btnFinishTracking.setOnClickListener(v -> finishTrackingSession());
    }

    private void startTrackingSession() {

        if (isTracking) {
            return;
        }

        // Reset hitungan langkah untuk sesi baru
        stepCount = 0;
        stepCountAtSessionStart = 0;
        txtStep.setText("0");

        sessionStartTime = System.currentTimeMillis();
        sessionStartLatitude = lastKnownLatitude;
        sessionStartLongitude = lastKnownLongitude;
        sessionStartAddress = lastKnownAddress;

        TrackerRecord record = new TrackerRecord(
                0,
                sessionStartTime,
                0,
                sessionStartLatitude,
                sessionStartLongitude,
                sessionStartAddress,
                0,
                0,
                "",
                "ONGOING"
        );

        btnStartTracking.setEnabled(false);

        trackerRepository.startSession(record, new TrackerRepository.OnRecordSavedListener() {
            @Override
            public void onSaved(String sessionId) {

                if (!isAdded()) return;

                currentSessionId = sessionId;
                isTracking = true;

                btnFinishTracking.setEnabled(true);
                txtTrackerStatus.setText("Sedang melacak...");

                Toast.makeText(requireContext(),
                        "Tracking dimulai",
                        Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(Exception e) {

                if (!isAdded()) return;

                btnStartTracking.setEnabled(true);

                Toast.makeText(requireContext(),
                        "Gagal memulai tracking: " + e.getMessage(),
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void finishTrackingSession() {

        if (!isTracking || currentSessionId == null) {
            return;
        }

        long endTime = System.currentTimeMillis();

        TrackerRecord record = new TrackerRecord(
                stepCount,
                sessionStartTime,
                endTime,
                sessionStartLatitude,
                sessionStartLongitude,
                sessionStartAddress,
                lastKnownLatitude,
                lastKnownLongitude,
                lastKnownAddress,
                "FINISHED"
        );

        btnFinishTracking.setEnabled(false);

        trackerRepository.finishSession(currentSessionId, record, new TrackerRepository.OnRecordUpdatedListener() {
            @Override
            public void onUpdated() {

                if (!isAdded()) return;

                isTracking = false;
                currentSessionId = null;

                btnStartTracking.setEnabled(true);
                txtTrackerStatus.setText("Belum dimulai");

                Toast.makeText(requireContext(),
                        "Tracking selesai & tersimpan",
                        Toast.LENGTH_SHORT).show();

                loadHistory();
            }

            @Override
            public void onError(Exception e) {

                if (!isAdded()) return;

                btnFinishTracking.setEnabled(true);

                Toast.makeText(requireContext(),
                        "Gagal menyimpan hasil tracking: " + e.getMessage(),
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadHistory() {

        trackerRepository.loadHistory(new TrackerRepository.OnHistoryLoadedListener() {
            @Override
            public void onLoaded(List<TrackerRecord> records) {

                if (!isAdded()) return;

                allHistoryRecords = records;

                renderHistory();
            }

            @Override
            public void onError(Exception e) {

                if (!isAdded()) return;

                Toast.makeText(requireContext(),
                        "Gagal memuat histori: " + e.getMessage(),
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void renderHistory() {

        txtHistoryEmpty.setVisibility(
                allHistoryRecords.isEmpty() ? View.VISIBLE : View.GONE
        );

        boolean needsViewAll = allHistoryRecords.size() > COLLAPSED_HISTORY_COUNT;

        txtViewAllHistory.setVisibility(needsViewAll ? View.VISIBLE : View.GONE);

        List<TrackerRecord> visibleRecords = needsViewAll
                ? allHistoryRecords.subList(0, COLLAPSED_HISTORY_COUNT)
                : allHistoryRecords;

        trackerAdapter.setRecords(visibleRecords);
    }

    private void startLocation() {

        locationHelper.startLocationUpdates(location -> {

            double latitude =
                    location.getLatitude();

            double longitude =
                    location.getLongitude();

            lastKnownLatitude = latitude;
            lastKnownLongitude = longitude;

            String address = getAddress(latitude, longitude);

            lastKnownAddress = address;
        });
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            @NonNull String[] permissions,
            @NonNull int[] grantResults) {

        super.onRequestPermissionsResult(
                requestCode,
                permissions,
                grantResults);

        if (locationHelper != null) {
            startLocation();
        }
    }

    private String getAddress(double latitude, double longitude) {

        Geocoder geocoder =
                new Geocoder(requireContext(), Locale.getDefault());

        try {

            List<Address> addresses =
                    geocoder.getFromLocation(
                            latitude,
                            longitude,
                            1
                    );

            if (addresses != null && !addresses.isEmpty()) {

                Address address = addresses.get(0);

                return address.getAddressLine(0);

            }

        } catch (IOException e) {
            e.printStackTrace();
        }

        return "Lokasi tidak ditemukan";
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();

        if (totalStepsListener != null) {
            trackerRepository.removeTotalStepsListener(totalStepsListener);
            totalStepsListener = null;
        }
    }

    @Override
    public void onResume() {
        super.onResume();

        if (isStepCounterPresent) {

            sensorManager.registerListener(
                    this,
                    accelerometerSensor,
                    SensorManager.SENSOR_DELAY_UI
            );
        }
    }

    @Override
    public void onPause() {
        super.onPause();

        if (isStepCounterPresent) {
            sensorManager.unregisterListener(this);
        }

        if (locationHelper != null) {
            locationHelper.stopLocationUpdates();
        }

        // Simpan langkah terakhir ke Firebase sebelum fragment hilang,
        // supaya progres tidak hilang saat pindah ke fitur lain.
        if (isTracking && currentSessionId != null) {
            trackerRepository.updateStepCount(currentSessionId, stepCount);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {

    }

    @Override
    public void onSensorChanged(SensorEvent event) {

        if (event.sensor.getType() != Sensor.TYPE_ACCELEROMETER) {
            return;
        }

        // Hanya hitung langkah kalau sesi tracking sedang berjalan
        if (!isTracking) {
            return;
        }

        float alpha = 0.8f;

        gravityX = alpha * gravityX + (1 - alpha) * event.values[0];
        gravityY = alpha * gravityY + (1 - alpha) * event.values[1];
        gravityZ = alpha * gravityZ + (1 - alpha) * event.values[2];

        float linearX = event.values[0] - gravityX;
        float linearY = event.values[1] - gravityY;
        float linearZ = event.values[2] - gravityZ;

        double magnitude = Math.sqrt(
                linearX * linearX +
                        linearY * linearY +
                        linearZ * linearZ
        );

        long currentTime = System.currentTimeMillis();

        if (magnitude > STEP_THRESHOLD) {

            if (!wasAboveThreshold &&
                    currentTime - lastStepTime > STEP_DELAY_MS) {

                stepCount++;

                txtStep.setText(
                        String.valueOf(stepCount)
                );

                lastStepTime = currentTime;

                // Simpan progres langkah ke Firebase secara berkala (tiap 5 langkah)
                // supaya tidak hilang kalau fragment di-destroy sebelum sesi selesai.
                if (stepCount % 5 == 0 && currentSessionId != null) {
                    trackerRepository.updateStepCount(currentSessionId, stepCount);
                }
            }

            wasAboveThreshold = true;

        } else {

            wasAboveThreshold = false;
        }
    }
}