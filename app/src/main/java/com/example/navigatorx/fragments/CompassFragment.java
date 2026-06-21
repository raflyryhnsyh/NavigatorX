package com.example.navigatorx.fragments;

import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;

import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.RotateAnimation;
import android.widget.ImageView;
import android.widget.TextView;

import com.example.navigatorx.R;

public class CompassFragment extends Fragment
        implements SensorEventListener {

    private TextView txtDirection;
    private TextView txtDegree;
    private ImageView imgCompass;

    private SensorManager sensorManager;

    private Sensor accelerometer;
    private Sensor magnetometer;

    private float[] gravityData;
    private float[] magneticData;

    private float currentDegree = 0f;

    public CompassFragment() {
    }

    @Override
    public View onCreateView(
            LayoutInflater inflater,
            ViewGroup container,
            Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_compass,
                container,
                false);

        txtDirection =
                view.findViewById(R.id.txtDirection);

        txtDegree =
                view.findViewById(R.id.txtDegree);

        imgCompass =
                view.findViewById(R.id.imgCompass);

        sensorManager =
                (SensorManager) requireActivity()
                        .getSystemService(
                                requireContext().SENSOR_SERVICE
                        );

        accelerometer =
                sensorManager.getDefaultSensor(
                        Sensor.TYPE_ACCELEROMETER
                );

        magnetometer =
                sensorManager.getDefaultSensor(
                        Sensor.TYPE_MAGNETIC_FIELD
                );

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();

        if (accelerometer != null) {
            sensorManager.registerListener(
                    this,
                    accelerometer,
                    SensorManager.SENSOR_DELAY_UI
            );
        }

        if (magnetometer != null) {
            sensorManager.registerListener(
                    this,
                    magnetometer,
                    SensorManager.SENSOR_DELAY_UI
            );
        }
    }

    @Override
    public void onPause() {
        super.onPause();

        sensorManager.unregisterListener(this);
    }

    @Override
    public void onSensorChanged(SensorEvent event) {

        if (event.sensor.getType()
                == Sensor.TYPE_ACCELEROMETER) {

            gravityData = event.values.clone();
        }

        if (event.sensor.getType()
                == Sensor.TYPE_MAGNETIC_FIELD) {

            magneticData = event.values.clone();
        }

        if (gravityData != null &&
                magneticData != null) {

            float[] rotationMatrix =
                    new float[9];

            float[] orientation =
                    new float[3];

            boolean success =
                    SensorManager.getRotationMatrix(
                            rotationMatrix,
                            null,
                            gravityData,
                            magneticData
                    );

            if (success) {

                SensorManager.getOrientation(
                        rotationMatrix,
                        orientation
                );

                float azimuth =
                        (float) Math.toDegrees(
                                orientation[0]
                        );

                azimuth =
                        (azimuth + 360) % 360;

                updateCompass(azimuth);
            }
        }
    }

    private void updateCompass(float azimuth) {

        txtDegree.setText(
                String.format("%.0f°", azimuth)
        );

        txtDirection.setText(
                getDirection(azimuth)
        );

        RotateAnimation rotateAnimation =
                new RotateAnimation(
                        currentDegree,
                        -azimuth,
                        RotateAnimation.RELATIVE_TO_SELF,
                        0.5f,
                        RotateAnimation.RELATIVE_TO_SELF,
                        0.5f
                );

        rotateAnimation.setDuration(300);
        rotateAnimation.setFillAfter(true);

        imgCompass.startAnimation(
                rotateAnimation
        );

        currentDegree = -azimuth;
    }

    private String getDirection(float degree) {

        if (degree >= 337.5 || degree < 22.5)
            return "Utara";

        if (degree < 67.5)
            return "Timur Laut";

        if (degree < 112.5)
            return "Timur";

        if (degree < 157.5)
            return "Tenggara";

        if (degree < 202.5)
            return "Selatan";

        if (degree < 247.5)
            return "Barat Daya";

        if (degree < 292.5)
            return "Barat";

        return "Barat Laut";
    }

    @Override
    public void onAccuracyChanged(
            Sensor sensor,
            int accuracy) {

    }
}