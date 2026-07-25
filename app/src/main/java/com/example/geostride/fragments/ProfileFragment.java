package com.example.geostride.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.example.geostride.R;
import com.example.geostride.activities.LoginActivity;
import com.example.geostride.firebase.FirebaseAuthHelper;
import com.example.geostride.firebase.FirebaseDatabaseHelper;
import com.example.geostride.models.User;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseUser;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ProfileFragment extends Fragment {

    private View rootView;

    private TextView txtName;
    private TextView txtEmail;
    private TextView txtCreatedAt;

    private MaterialButton btnLogout;

    private FirebaseAuthHelper authHelper;
    private FirebaseDatabaseHelper databaseHelper;

    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            ViewGroup container,
            Bundle savedInstanceState) {

        rootView = inflater.inflate(
                R.layout.fragment_profile,
                container,
                false);

        initViews();

        authHelper = new FirebaseAuthHelper();
        databaseHelper = new FirebaseDatabaseHelper();

        loadProfile();

        btnLogout.setOnClickListener(v -> logout());

        return rootView;
    }

    private void initViews() {

        txtName = rootView.findViewById(R.id.txtName);
        txtEmail = rootView.findViewById(R.id.txtEmail);
        txtCreatedAt = rootView.findViewById(R.id.txtCreatedAt);

        btnLogout = rootView.findViewById(R.id.btnLogout);

    }

    private void loadProfile() {

        FirebaseUser firebaseUser = authHelper.getCurrentUser();

        if (firebaseUser == null) {
            logout();
            return;
        }

        databaseHelper.getUser(
                firebaseUser.getUid(),
                new FirebaseDatabaseHelper.UserListener() {

                    @Override
                    public void onSuccess(User user) {

                        if (!isAdded() || user == null)
                            return;

                        txtName.setText(user.getFullName());
                        txtEmail.setText(user.getEmail());

                        SimpleDateFormat sdf =
                                new SimpleDateFormat(
                                        "dd MMM yyyy",
                                        Locale.getDefault());

                        txtCreatedAt.setText(
                                sdf.format(
                                        new Date(user.getCreatedAt())
                                ));
                    }

                    @Override
                    public void onFailure(String message) {

                        if (!isAdded())
                            return;

                        Snackbar.make(
                                rootView,
                                message,
                                Snackbar.LENGTH_LONG
                        ).show();

                    }

                });

    }

    private void logout() {

        authHelper.logout();

        Intent intent =
                new Intent(
                        requireActivity(),
                        LoginActivity.class);

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK);

        startActivity(intent);

        requireActivity().finish();

    }

}