package com.example.navigatorx;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.example.navigatorx.fragments.CaptureFragment;
import com.example.navigatorx.fragments.CompassFragment;
import com.example.navigatorx.fragments.TrackerFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        BottomNavigationView bottomNavigation =
                findViewById(R.id.bottom_navigation);

        loadFragment(new TrackerFragment());

        bottomNavigation.setOnItemSelectedListener(item -> {

            int id = item.getItemId();

            if(id == R.id.nav_tracker){
                loadFragment(new TrackerFragment());
                return true;
            }

            if(id == R.id.nav_capture){
                loadFragment(new CaptureFragment());
                return true;
            }

            if(id == R.id.nav_compass){
                loadFragment(new CompassFragment());
                return true;
            }

            return false;
        });
    }

    private void loadFragment(Fragment fragment){
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commit();
    }
}