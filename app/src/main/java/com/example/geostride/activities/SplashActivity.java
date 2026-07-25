package com.example.geostride.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;

import androidx.appcompat.app.AppCompatActivity;

import com.example.geostride.R;
import com.example.geostride.firebase.FirebaseAuthHelper;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        FirebaseAuthHelper authHelper = new FirebaseAuthHelper();

        new Handler().postDelayed(() -> {

            Intent intent;

            if (authHelper.isLoggedIn()) {

                intent = new Intent(
                        SplashActivity.this,
                        MainActivity.class);

            } else {

                intent = new Intent(
                        SplashActivity.this,
                        LoginActivity.class);

            }

            startActivity(intent);

            finish();

        },2000);
    }
}