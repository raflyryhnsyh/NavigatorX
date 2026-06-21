package com.example.navigatorx.utils;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;

import androidx.core.app.ActivityCompat;

public class LocationHelper {

    private final Context context;

    private LocationManager locationManager;
    private LocationListener locationListener;

    public interface LocationCallback {
        void onLocationReceived(Location location);
    }

    public LocationHelper(Context context) {
        this.context = context;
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

        Location lastKnownLocation =
                locationManager.getLastKnownLocation(
                        LocationManager.GPS_PROVIDER
                );

        if (lastKnownLocation != null) {
            callback.onLocationReceived(lastKnownLocation);
        }

        locationListener = callback::onLocationReceived;

        locationManager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                1000,
                1,
                locationListener
        );
    }

    public void stopLocationUpdates() {

        if (locationManager != null &&
                locationListener != null) {

            locationManager.removeUpdates(
                    locationListener
            );
        }
    }
}