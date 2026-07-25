package com.example.geostride.activities;

import android.os.Bundle;
import android.util.Patterns;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.geostride.R;
import com.example.geostride.firebase.FirebaseAuthHelper;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;

public class ForgotPasswordActivity extends AppCompatActivity {

    private TextInputEditText etEmail;
    private MaterialButton btnReset;

    private FirebaseAuthHelper authHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_forgot_password);

        authHelper = new FirebaseAuthHelper();

        etEmail = findViewById(R.id.etEmail);
        btnReset = findViewById(R.id.btnReset);

        btnReset.setOnClickListener(v -> resetPassword());
    }

    private void resetPassword() {

        String email = etEmail.getText().toString().trim();

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {

            etEmail.setError("Email tidak valid");
            return;

        }

        btnReset.setEnabled(false);

        authHelper.resetPassword(email,
                new FirebaseAuthHelper.SimpleListener() {

                    @Override
                    public void onSuccess() {

                        btnReset.setEnabled(true);

                        Toast.makeText(
                                ForgotPasswordActivity.this,
                                "Email reset password berhasil dikirim",
                                Toast.LENGTH_LONG
                        ).show();

                        finish();

                    }

                    @Override
                    public void onFailure(String message) {

                        btnReset.setEnabled(true);

                        Snackbar.make(btnReset,
                                message,
                                Snackbar.LENGTH_LONG).show();

                    }

                });

    }
}