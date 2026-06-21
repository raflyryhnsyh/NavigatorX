package com.example.navigatorx.fragments;


import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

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

import java.io.IOException;
import java.util.List;
import java.util.Locale;

import com.example.navigatorx.utils.LocationHelper;

import com.example.navigatorx.R;

public class TrackerFragment extends Fragment implements SensorEventListener {

    private TextView txtLatitude;
    private TextView txtLongitude;
    private TextView txtAddress;
    private SensorManager sensorManager;
    private Sensor accelerometerSensor;

    private TextView txtStep;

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

    public TrackerFragment() {
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_tracker, container, false);

        txtLatitude = view.findViewById(R.id.txtLatitude);
        txtLongitude = view.findViewById(R.id.txtLongitude);
        txtAddress = view.findViewById(R.id.txtAddress);

        locationHelper = new LocationHelper(requireContext());

        startLocation();

        txtStep = view.findViewById(R.id.txtStep);

        sensorManager =
                (SensorManager) requireActivity()
                        .getSystemService(requireContext().SENSOR_SERVICE);

        accelerometerSensor =
                sensorManager.getDefaultSensor(
                        Sensor.TYPE_ACCELEROMETER
                );

        if(accelerometerSensor != null){

            isStepCounterPresent = true;

        }else{

            txtStep.setText(
                    "Sensor langkah tidak tersedia"
            );
        }

        return view;
    }

    private void startLocation() {

        locationHelper.startLocationUpdates(location -> {

            double latitude =
                    location.getLatitude();

            double longitude =
                    location.getLongitude();

            txtLatitude.setText(String.valueOf(latitude));

            txtLongitude.setText(String.valueOf(longitude));

            txtAddress.setText(getAddress(latitude,longitude)
            );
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

        if(locationHelper != null){
            startLocation();
        }
    }

    private String getAddress(double latitude, double longitude){

        Geocoder geocoder =
                new Geocoder(requireContext(), Locale.getDefault());

        try {

            List<Address> addresses =
                    geocoder.getFromLocation(
                            latitude,
                            longitude,
                            1
                    );

            if(addresses != null && !addresses.isEmpty()){

                Address address = addresses.get(0);

                return address.getAddressLine(0);

            }

        } catch (IOException e) {
            e.printStackTrace();
        }

        return "Lokasi tidak ditemukan";
    }

    @Override
    public void onResume() {
        super.onResume();

        if(isStepCounterPresent){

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

        if(isStepCounterPresent){
            sensorManager.unregisterListener(this);
        }

        if(locationHelper != null){
            locationHelper.stopLocationUpdates();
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
                        "Langkah : " + stepCount
                );

                lastStepTime = currentTime;
            }

            wasAboveThreshold = true;

        } else {

            wasAboveThreshold = false;
        }
    }
}