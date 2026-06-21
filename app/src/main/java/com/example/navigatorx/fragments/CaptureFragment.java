package com.example.navigatorx.fragments;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.location.Address;
import android.location.Geocoder;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.navigatorx.R;
import com.example.navigatorx.utils.LocationHelper;
import com.google.android.material.button.MaterialButton;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class CaptureFragment extends Fragment {

    private ImageView imgCapture;
    private MaterialButton btnCapture;
    private TextView txtCapLatitude, txtCapLongitude, txtCapAddress, txtDate, txtTime;
    
    private double currentLatitude = 0;
    private double currentLongitude = 0;
    private LocationHelper locationHelper;

    private final ActivityResultLauncher<Intent> cameraLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                            Bundle extras = result.getData().getExtras();
                            if (extras != null) {
                                Bitmap bitmap = (Bitmap) extras.get("data");
                                if (imgCapture != null) {
                                    imgCapture.setPadding(0, 0, 0, 0);
                                    imgCapture.setScaleType(ImageView.ScaleType.CENTER_CROP);
                                    imgCapture.setImageBitmap(bitmap);
                                };
                                updateDateTime();
                                updateLocationInfo();
                            }
                        }
                    });

    public CaptureFragment() {}

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_capture, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Inisialisasi View dengan ID yang sesuai di fragment_capture.xml
        imgCapture = view.findViewById(R.id.imgCapture);
        btnCapture = view.findViewById(R.id.btnCapture);
        txtCapLatitude = view.findViewById(R.id.txtCapLatitude);
        txtCapLongitude = view.findViewById(R.id.txtCapLongitude);
        txtCapAddress = view.findViewById(R.id.txtCapAddress);
        txtDate = view.findViewById(R.id.txtDate);
        txtTime = view.findViewById(R.id.txtTime);

        if (getContext() != null) {
            locationHelper = new LocationHelper(requireContext());
            startLocation();
        }

        btnCapture.setOnClickListener(v -> {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.CAMERA}, 200);
            } else {
                openCamera();
            }
        });
    }

    private void startLocation() {
        if (locationHelper == null) return;
        locationHelper.startLocationUpdates(location -> {
            if (!isAdded() || getView() == null) return;
            currentLatitude = location.getLatitude();
            currentLongitude = location.getLongitude();
            updateLocationInfo();
        });
    }

    private void openCamera() {
        try {
            Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            cameraLauncher.launch(intent);
        } catch (Exception e) {
            Toast.makeText(getContext(), "Gagal membuka kamera", Toast.LENGTH_SHORT).show();
        }
    }

    private void updateLocationInfo() {
        if (!isAdded() || txtCapLatitude == null) return;
        txtCapLatitude.setText(String.format(Locale.getDefault(), "%.6f", currentLatitude));
        txtCapLongitude.setText(String.format(Locale.getDefault(), "%.6f", currentLongitude));
        txtCapAddress.setText(getAddress(currentLatitude, currentLongitude));
    }

    private String getAddress(double latitude, double longitude) {
        if (!isAdded() || getContext() == null) return "-";
        Geocoder geocoder = new Geocoder(requireContext(), Locale.getDefault());
        try {
            List<Address> addresses = geocoder.getFromLocation(latitude, longitude, 1);
            if (addresses != null && !addresses.isEmpty()) {
                return addresses.get(0).getAddressLine(0);
            }
        } catch (IOException e) {
            return "Gagal mengambil alamat";
        }
        return "Lokasi tidak ditemukan";
    }

    private void updateDateTime() {
        if (!isAdded() || txtDate == null) return;
        Date now = new Date();
        txtDate.setText(new SimpleDateFormat("dd MMMM yyyy", Locale.getDefault()).format(now));
        txtTime.setText(new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(now));
    }

    @Override
    public void onPause() {
        super.onPause();
        if (locationHelper != null) {
            locationHelper.stopLocationUpdates();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        if (requestCode == 200 && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            openCamera();
        }
    }
}