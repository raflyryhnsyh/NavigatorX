package com.example.geostride.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.geostride.R;
import com.example.geostride.firebase.FirebaseAuthHelper;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseUser;

public class LoginActivity extends AppCompatActivity {

    private TextInputEditText etEmail;
    private TextInputEditText etPassword;
    private MaterialButton btnLogin;
    private TextView tvRegister;
    private TextView tvForgotPassword;
    private FirebaseAuthHelper authHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);

        authHelper = new FirebaseAuthHelper();

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);

        btnLogin = findViewById(R.id.btnLogin);

        tvRegister = findViewById(R.id.tvRegister);
        tvForgotPassword = findViewById(R.id.tvForgotPassword);

        btnLogin.setOnClickListener(v -> loginUser());

        tvRegister.setOnClickListener(v -> {

            Intent intent =
                    new Intent(LoginActivity.this,
                            RegisterActivity.class);

            startActivity(intent);

        });

        tvForgotPassword.setOnClickListener(v -> {

            Intent intent =
                    new Intent(LoginActivity.this,
                            ForgotPasswordActivity.class);

            startActivity(intent);

        });

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }

    private boolean validateInput() {

        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (email.isEmpty()) {

            etEmail.setError("Email wajib diisi");
            return false;

        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {

            etEmail.setError("Format email tidak valid");
            return false;

        }

        if (password.isEmpty()) {

            etPassword.setError("Password wajib diisi");
            return false;

        }

        if (password.length() < 6) {

            etPassword.setError("Password minimal 6 karakter");
            return false;

        }

        return true;

    }

    private void loginUser() {

        if (!validateInput())
            return;

        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        btnLogin.setEnabled(false);

        authHelper.login(email, password,
                new FirebaseAuthHelper.AuthListener() {

                    @Override
                    public void onSuccess(@NonNull FirebaseUser user) {

                        btnLogin.setEnabled(true);

                        Toast.makeText(
                                LoginActivity.this,
                                "Login berhasil",
                                Toast.LENGTH_SHORT
                        ).show();

                        Intent intent =
                                new Intent(LoginActivity.this,
                                        MainActivity.class);

                        startActivity(intent);

                        finish();

                    }

                    @Override
                    public void onFailure(String message) {

                        btnLogin.setEnabled(true);

                        Snackbar.make(
                                btnLogin,
                                message,
                                Snackbar.LENGTH_LONG
                        ).show();

                    }

                });
    }
}