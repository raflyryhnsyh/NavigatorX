package com.example.geostride.activities;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.example.geostride.R;
import com.example.geostride.fragments.WeatherFragment;
import com.example.geostride.fragments.RouteFragment;
import com.example.geostride.fragments.HomeFragment;
import com.example.geostride.fragments.ProfileFragment;
import com.example.geostride.fragments.TrackerFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        BottomNavigationView bottomNavigation = findViewById(R.id.bottom_navigation);

        bottomNavigation.setOnItemSelectedListener(item -> {

            int id = item.getItemId();

            if(id == R.id.nav_tracker){
                loadFragment(new TrackerFragment());
                return true;
            }

            if(id == R.id.nav_weather){
                loadFragment(new WeatherFragment());
                return true;
            }

            if(id == R.id.nav_home){
                loadFragment(new HomeFragment());
                return true;
            }

            if(id == R.id.nav_routes){
                loadFragment(new RouteFragment());
                return true;
            }

            if(id == R.id.nav_profile){
                loadFragment(new ProfileFragment());
                return true;
            }

            return false;
        });

// Home dipilih pertama kali
        bottomNavigation.setSelectedItemId(R.id.nav_home);
    }

    private void loadFragment(Fragment fragment){
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commit();
    }
}