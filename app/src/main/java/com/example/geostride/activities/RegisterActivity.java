package com.example.geostride.activities;

import android.os.Bundle;
import android.util.Patterns;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.geostride.R;
import com.example.geostride.firebase.FirebaseAuthHelper;
import com.example.geostride.firebase.FirebaseDatabaseHelper;
import com.example.geostride.models.User;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseUser;

public class RegisterActivity extends AppCompatActivity {

    private TextInputEditText etName, etEmail, etPassword, etConfirmPassword;
    private MaterialButton btnRegister;
    private TextView tvLogin;
    private FirebaseDatabaseHelper databaseHelper;
    private FirebaseAuthHelper authHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_register);

        authHelper = new FirebaseAuthHelper();
        databaseHelper = new FirebaseDatabaseHelper();

        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);

        btnRegister = findViewById(R.id.btnRegister);
        tvLogin = findViewById(R.id.tvLogin);

        btnRegister.setOnClickListener(v -> registerUser());

        tvLogin.setOnClickListener(v -> finish());
    }

    private boolean validateInput() {

        String name = etName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        String confirm = etConfirmPassword.getText().toString().trim();

        if (name.isEmpty()) {
            etName.setError("Nama wajib diisi");
            return false;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError("Email tidak valid");
            return false;
        }

        if (password.length() < 6) {
            etPassword.setError("Minimal 6 karakter");
            return false;
        }

        if (!password.equals(confirm)) {
            etConfirmPassword.setError("Password tidak sama");
            return false;
        }

        return true;
    }

    private void registerUser() {

        if (!validateInput())
            return;

        btnRegister.setEnabled(false);

        authHelper.register(
                etEmail.getText().toString().trim(),
                etPassword.getText().toString().trim(),
                new FirebaseAuthHelper.AuthListener() {

                    @Override
                    public void onSuccess(@NonNull FirebaseUser firebaseUser) {

                        User user = new User(
                                firebaseUser.getUid(),
                                etName.getText().toString().trim(),
                                firebaseUser.getEmail(),
                                System.currentTimeMillis(),
                                0,
                                0,
                                ""
                        );

                        databaseHelper.saveUser(user,
                                new FirebaseDatabaseHelper.DatabaseListener() {

                                    @Override
                                    public void onSuccess() {

                                        btnRegister.setEnabled(true);

                                        Toast.makeText(
                                                RegisterActivity.this,
                                                "Register berhasil",
                                                Toast.LENGTH_SHORT
                                        ).show();

                                        finish();

                                    }

                                    @Override
                                    public void onFailure(String message) {

                                        btnRegister.setEnabled(true);

                                        Snackbar.make(
                                                btnRegister,
                                                message,
                                                Snackbar.LENGTH_LONG
                                        ).show();

                                    }

                                });

                    }

                    @Override
                    public void onFailure(String message) {

                        btnRegister.setEnabled(true);

                        Snackbar.make(btnRegister,
                                message,
                                Snackbar.LENGTH_LONG).show();

                    }
                });
    }
}