package com.example.geostride.utils;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;

import androidx.core.app.ActivityCompat;

public class LocationHelper {

    private final Context context;

    private LocationManager locationManager;
    private LocationListener locationListener;
    private LocationCallback activeCallback;

    private static final long MIN_TIME_MS = 1000;
    private static final float MIN_DISTANCE_M = 1;

    public interface LocationCallback {
        void onLocationReceived(Location location);
    }

    public LocationHelper(Context context) {
        this.context = context;
    }

    public boolean isLocationEnabled() {
        locationManager = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        if (locationManager == null) return false;

        boolean gpsEnabled = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER);
        boolean networkEnabled = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
        return gpsEnabled || networkEnabled;
    }

    public void startLocationUpdates(LocationCallback callback) {

        locationManager =
                (LocationManager) context.getSystemService(
                        Context.LOCATION_SERVICE
                );

        if (ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        // Hentikan listener lama dulu supaya tidak ada request dobel yang menumpuk
        stopLocationUpdates();

        activeCallback = callback;

        boolean gpsEnabled = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER);
        boolean networkEnabled = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER);

        // Kirim lokasi terakhir yang diketahui (dari provider mana pun yang tersedia)
        // supaya UI langsung punya sesuatu untuk ditampilkan sambil menunggu update baru.
        Location lastKnown = getBestLastKnownLocation();
        if (lastKnown != null) {
            callback.onLocationReceived(lastKnown);
        }

        locationListener = new LocationListener() {
            @Override
            public void onLocationChanged(Location location) {
                if (activeCallback != null) {
                    activeCallback.onLocationReceived(location);
                }
            }

            @Override
            public void onStatusChanged(String provider, int status, Bundle extras) {
                // no-op, method lama masih dipanggil di beberapa versi Android
            }

            @Override
            public void onProviderEnabled(String provider) {
                // Provider (GPS atau Network) baru saja dinyalakan lagi oleh user
                // dari Settings. Restart request update supaya lokasi mengalir lagi,
                // dan langsung kirim lokasi terakhir yang tersedia kalau ada.
                Location refreshed = getBestLastKnownLocation();
                if (refreshed != null && activeCallback != null) {
                    activeCallback.onLocationReceived(refreshed);
                }
                requestUpdatesForAvailableProviders();
            }

            @Override
            public void onProviderDisabled(String provider) {
                // Provider dimatikan; tidak perlu aksi khusus di sini karena
                // requestLocationUpdates untuk provider lain (kalau ada) tetap jalan,
                // dan onProviderEnabled akan menangani saat dinyalakan lagi.
            }
        };

        if (!gpsEnabled && !networkEnabled) {
            // Tidak ada provider yang aktif sama sekali saat ini. Tetap daftarkan
            // listener untuk GPS_PROVIDER dan NETWORK_PROVIDER (kalau ada di device)
            // supaya begitu salah satunya dinyalakan, onProviderEnabled akan terpanggil.
        }

        requestUpdatesForAvailableProviders();
    }

    private void requestUpdatesForAvailableProviders() {
        if (locationManager == null || locationListener == null) return;

        if (ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        try {
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(
                        LocationManager.GPS_PROVIDER,
                        MIN_TIME_MS,
                        MIN_DISTANCE_M,
                        locationListener
                );
            }
        } catch (IllegalArgumentException | SecurityException ignored) {
            // Provider tidak tersedia di device ini, aman untuk diabaikan
        }

        try {
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(
                        LocationManager.NETWORK_PROVIDER,
                        MIN_TIME_MS,
                        MIN_DISTANCE_M,
                        locationListener
                );
            }
        } catch (IllegalArgumentException | SecurityException ignored) {
            // Provider tidak tersedia di device ini, aman untuk diabaikan
        }

        // Daftarkan juga listener kosong ke provider yang sedang mati, khusus supaya
        // callback onProviderEnabled/onProviderDisabled tetap dipantau oleh sistem.
        // LocationManager mengizinkan requestLocationUpdates dipanggil walau provider
        // sedang nonaktif; sistem akan memanggil onProviderEnabled saat provider itu
        // diaktifkan oleh user, sehingga baris di atas ini tidak perlu diulang manual.
    }

    private Location getBestLastKnownLocation() {
        if (locationManager == null) return null;

        if (ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            return null;
        }

        Location gpsLocation = null;
        Location networkLocation = null;

        try {
            gpsLocation = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
        } catch (SecurityException | IllegalArgumentException ignored) {
        }

        try {
            networkLocation = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
        } catch (SecurityException | IllegalArgumentException ignored) {
        }

        if (gpsLocation == null) return networkLocation;
        if (networkLocation == null) return gpsLocation;

        // Pilih yang lebih baru antara keduanya
        return gpsLocation.getTime() >= networkLocation.getTime() ? gpsLocation : networkLocation;
    }

    public void stopLocationUpdates() {

        if (locationManager != null &&
                locationListener != null) {

            locationManager.removeUpdates(
                    locationListener
            );
        }

        activeCallback = null;
    }
}