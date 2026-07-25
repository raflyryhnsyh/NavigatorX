package com.example.geostride.fragments;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.location.Address;
import android.location.Geocoder;

import com.example.geostride.R;
import com.example.geostride.models.RouteRecord;
import com.example.geostride.repository.RouteRepository;
import com.example.geostride.utils.LocationHelper;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.PolylineOptions;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Fragment rekam jejak (route recording) ala Strava.
 * Versi foreground-only: rekaman otomatis berhenti kalau fragment tidak aktif (onPause),
 * karena tidak menggunakan foreground service.
 */
public class RouteFragment extends Fragment implements OnMapReadyCallback {

    private GoogleMap googleMap;
    private LocationHelper locationHelper;
    private RouteRepository routeRepository;

    private MaterialButton btnStartRoute;
    private MaterialButton btnFinishRoute;
    private TextView txtRouteStatus;
    private TextView txtDistance;
    private TextView txtDuration;
    private TextView txtAvgSpeed;

    private boolean isRecording = false;
    private long sessionStartTime = 0;
    private double totalDistanceMeters = 0;

    private final List<LatLng> routePoints = new ArrayList<>();
    private LatLng lastPoint = null;

    private double startLatitude = 0;
    private double startLongitude = 0;
    private String startAddress = "-";

    private double lastLatitude = 0;
    private double lastLongitude = 0;
    private String lastAddress = "-";

    // Update UI durasi tiap detik selama recording
    private final android.os.Handler durationHandler = new android.os.Handler();
    private Runnable durationRunnable;

    // Lokasi saya (FAB)
    private FusedLocationProviderClient fusedLocationClient;
    private FloatingActionButton btnMyLocation;
    private ActivityResultLauncher<String> requestPermissionLauncher;

    public RouteFragment() {
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Wajib didaftarkan sebelum fragment mencapai STARTED, jadi taruh di onCreate().
        requestPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) {
                        goToMyLocation();
                    } else {
                        if (isAdded()) {
                            Toast.makeText(requireContext(),
                                    "Izin lokasi ditolak, fitur ini butuh izin lokasi",
                                    Toast.LENGTH_SHORT).show();
                        }
                    }
                }
        );
    }

    @Nullable
    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_route, container, false);

        txtRouteStatus = view.findViewById(R.id.txtRouteStatus);
        txtDistance = view.findViewById(R.id.txtDistance);
        txtDuration = view.findViewById(R.id.txtDuration);
        txtAvgSpeed = view.findViewById(R.id.txtAvgSpeed);
        btnStartRoute = view.findViewById(R.id.btnStartRoute);
        btnFinishRoute = view.findViewById(R.id.btnFinishRoute);

        btnMyLocation = view.findViewById(R.id.btnMyLocation);
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireContext());
        btnMyLocation.setOnClickListener(v -> goToMyLocation());

        routeRepository = new RouteRepository();
        locationHelper = new LocationHelper(requireContext());

        SupportMapFragment mapFragment = (SupportMapFragment)
                getChildFragmentManager().findFragmentById(R.id.mapRoute);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        btnStartRoute.setOnClickListener(v -> startRoute());
        btnFinishRoute.setOnClickListener(v -> finishRoute());
        btnFinishRoute.setEnabled(false);

        return view;
    }

    private void goToMyLocation() {
        if (!isAdded()) return;

        if (googleMap == null) {
            Toast.makeText(requireContext(), "Peta belum siap, coba lagi", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean hasFineLocation = ContextCompat.checkSelfPermission(requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;

        if (!hasFineLocation) {
            // Minta izin secara runtime (sebelumnya cuma dicek lalu diam kalau ditolak)
            requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION);
            return;
        }

        try {
            googleMap.setMyLocationEnabled(true);

            fusedLocationClient.getLastLocation()
                    .addOnSuccessListener(location -> {
                        if (!isAdded() || googleMap == null) return;

                        if (location != null) {
                            LatLng current = new LatLng(location.getLatitude(), location.getLongitude());
                            googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(current, 17f));
                        } else {
                            Toast.makeText(requireContext(),
                                    "Lokasi belum tersedia, coba lagi",
                                    Toast.LENGTH_SHORT).show();
                        }
                    })
                    .addOnFailureListener(e -> {
                        if (!isAdded()) return;
                        Toast.makeText(requireContext(),
                                "Gagal mengambil lokasi: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    });

        } catch (SecurityException e) {
            // Jaga-jaga kalau izin dicabut tepat di antara pengecekan dan pemanggilan
            if (isAdded()) {
                Toast.makeText(requireContext(), "Izin lokasi tidak tersedia", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    public void onMapReady(@NonNull GoogleMap map) {
        this.googleMap = map;
        googleMap.getUiSettings().setZoomControlsEnabled(true);
    }

    private void startRoute() {

        if (isRecording) return;

        isRecording = true;
        totalDistanceMeters = 0;
        sessionStartTime = System.currentTimeMillis();
        routePoints.clear();
        lastPoint = null;

        if (googleMap != null) {
            googleMap.clear();
        }

        txtDistance.setText("0 m");
        txtAvgSpeed.setText("0 km/j");
        txtRouteStatus.setText("Sedang merekam jejak...");

        btnStartRoute.setEnabled(false);
        btnFinishRoute.setEnabled(true);

        Toast.makeText(requireContext(), "Perekaman dimulai. Jangan tutup aplikasi.",
                Toast.LENGTH_SHORT).show();

        locationHelper.startLocationUpdates(location -> {

            if (!isRecording) return;

            double lat = location.getLatitude();
            double lng = location.getLongitude();
            LatLng current = new LatLng(lat, lng);

            lastLatitude = lat;
            lastLongitude = lng;
            lastAddress = getAddress(lat, lng);

            if (routePoints.isEmpty()) {
                // Titik pertama = titik awal sesi
                startLatitude = lat;
                startLongitude = lng;
                startAddress = lastAddress;

                if (googleMap != null) {
                    googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(current, 17f));
                }
            }

            if (lastPoint != null) {
                float[] results = new float[1];
                android.location.Location.distanceBetween(
                        lastPoint.latitude, lastPoint.longitude,
                        current.latitude, current.longitude,
                        results);
                totalDistanceMeters += results[0];

                if (googleMap != null) {
                    googleMap.addPolyline(new PolylineOptions()
                            .add(lastPoint, current)
                            .width(8f)
                            .color(0xFF2196F3));
                }
            }

            lastPoint = current;
            routePoints.add(current);

            txtDistance.setText(formatDistance(totalDistanceMeters));
        });

        startDurationTicker();
    }

    private void finishRoute() {

        if (!isRecording) return;

        isRecording = false;
        locationHelper.stopLocationUpdates();
        stopDurationTicker();

        long endTime = System.currentTimeMillis();
        long durationSeconds = (endTime - sessionStartTime) / 1000;
        double avgSpeedKmh = durationSeconds > 0
                ? (totalDistanceMeters / 1000.0) / (durationSeconds / 3600.0)
                : 0;

        List<RouteRecord.RoutePoint> pointList = new ArrayList<>();
        for (LatLng p : routePoints) {
            pointList.add(new RouteRecord.RoutePoint(p.latitude, p.longitude, System.currentTimeMillis()));
        }

        RouteRecord record = new RouteRecord(
                totalDistanceMeters,
                durationSeconds,
                avgSpeedKmh,
                sessionStartTime,
                endTime,
                startAddress,
                lastAddress,
                pointList,
                "FINISHED"
        );

        btnFinishRoute.setEnabled(false);

        routeRepository.saveSession(record, new RouteRepository.OnRecordSavedListener() {
            @Override
            public void onSaved(String sessionId) {
                if (!isAdded()) return;

                btnStartRoute.setEnabled(true);
                txtRouteStatus.setText("Belum dimulai");

                Toast.makeText(requireContext(),
                        "Jejak tersimpan (" + formatDistance(totalDistanceMeters) + ")",
                        Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(Exception e) {
                if (!isAdded()) return;

                btnFinishRoute.setEnabled(true);

                Toast.makeText(requireContext(),
                        "Gagal menyimpan jejak: " + e.getMessage(),
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void startDurationTicker() {
        durationRunnable = new Runnable() {
            @Override
            public void run() {
                if (!isRecording) return;

                long elapsedSeconds = (System.currentTimeMillis() - sessionStartTime) / 1000;
                txtDuration.setText(formatDuration(elapsedSeconds));

                double avgSpeedKmh = elapsedSeconds > 0
                        ? (totalDistanceMeters / 1000.0) / (elapsedSeconds / 3600.0)
                        : 0;
                txtAvgSpeed.setText(String.format(Locale.getDefault(), "%.1f km/j", avgSpeedKmh));

                durationHandler.postDelayed(this, 1000);
            }
        };
        durationHandler.post(durationRunnable);
    }

    private void stopDurationTicker() {
        if (durationRunnable != null) {
            durationHandler.removeCallbacks(durationRunnable);
        }
    }

    private String formatDistance(double meters) {
        if (meters < 1000) {
            return String.format(Locale.getDefault(), "%.0f m", meters);
        }
        return String.format(Locale.getDefault(), "%.2f km", meters / 1000.0);
    }

    private String formatDuration(long totalSeconds) {
        long h = totalSeconds / 3600;
        long m = (totalSeconds % 3600) / 60;
        long s = totalSeconds % 60;
        if (h > 0) {
            return String.format(Locale.getDefault(), "%02d:%02d:%02d", h, m, s);
        }
        return String.format(Locale.getDefault(), "%02d:%02d", m, s);
    }

    private String getAddress(double latitude, double longitude) {
        Geocoder geocoder = new Geocoder(requireContext(), Locale.getDefault());
        try {
            List<Address> addresses = geocoder.getFromLocation(latitude, longitude, 1);
            if (addresses != null && !addresses.isEmpty()) {
                return addresses.get(0).getAddressLine(0);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return "Lokasi tidak ditemukan";
    }

    @Override
    public void onPause() {
        super.onPause();

        // Versi foreground-only: rekaman otomatis berhenti kalau fragment tidak aktif.
        if (isRecording) {
            Toast.makeText(requireContext(),
                    "Perekaman dihentikan karena keluar dari halaman ini",
                    Toast.LENGTH_SHORT).show();
            finishRoute();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        stopDurationTicker();
        if (locationHelper != null) {
            locationHelper.stopLocationUpdates();
        }
    }
}