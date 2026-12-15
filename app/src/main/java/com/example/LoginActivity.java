package com.example;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.data.FloraDatabaseHelper;
import com.example.data.SessionManager;
import com.example.model.User;
import com.example.util.EdgeToEdgeHelper;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/**
 * Assignment 2 - Login Screen:
 * Validates email & password against local SQLite users table and navigates to Dashboard,
 * Register, or Forgot Password via explicit Intents.
 */
public class LoginActivity extends AppCompatActivity {

    private TextInputLayout tilEmail;
    private TextInputLayout tilPassword;
    private TextInputEditText etEmail;
    private TextInputEditText etPassword;
    private FloraDatabaseHelper dbHelper;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        sessionManager = new SessionManager(this);
        sessionManager.applySavedTheme();
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        EdgeToEdgeHelper.enableAndApplyInsets(this, findViewById(R.id.login_root));

        dbHelper = new FloraDatabaseHelper(this);

        tilEmail = findViewById(R.id.til_login_email);
        tilPassword = findViewById(R.id.til_login_password);
        etEmail = findViewById(R.id.et_login_email);
        etPassword = findViewById(R.id.et_login_password);

        MaterialButton btnLogin = findViewById(R.id.btn_login);
        MaterialButton btnDemoFill = findViewById(R.id.btn_demo_fill);
        MaterialButton btnRegister = findViewById(R.id.btn_go_register);
        MaterialButton btnForgot = findViewById(R.id.btn_forgot_password);

        // Pre-fill email if returning from Reset Password
        String prefilledEmail = getIntent().getStringExtra("prefill_email");
        if (!TextUtils.isEmpty(prefilledEmail)) {
            etEmail.setText(prefilledEmail);
        }

        btnLogin.setOnClickListener(v -> attemptLogin());

        btnDemoFill.setOnClickListener(v -> {
            etEmail.setText(FloraDatabaseHelper.DEMO_EMAIL);
            etPassword.setText(FloraDatabaseHelper.DEMO_PASSWORD);
            tilEmail.setError(null);
            tilPassword.setError(null);
            attemptLogin();
        });

        btnRegister.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
            startActivity(intent);
        });

        btnForgot.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, ForgotPasswordActivity.class);
            startActivity(intent);
        });
    }

    private void attemptLogin() {
        tilEmail.setError(null);
        tilPassword.setError(null);

        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        String password = etPassword.getText() != null ? etPassword.getText().toString() : "";

        boolean valid = true;
        if (TextUtils.isEmpty(email)) {
            tilEmail.setError(getString(R.string.err_email_required));
            valid = false;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError(getString(R.string.err_email_invalid));
            valid = false;
        }

        if (TextUtils.isEmpty(password)) {
            tilPassword.setError(getString(R.string.err_password_required));
            valid = false;
        } else if (password.length() < 6) {
            tilPassword.setError(getString(R.string.err_password_short));
            valid = false;
        }

        if (!valid) {
            return;
        }

        User authenticated = dbHelper.authenticateUser(email, password);
        if (authenticated != null) {
            sessionManager.createSession(
                    authenticated.getName(),
                    authenticated.getEmail(),
                    authenticated.getCreatedAt()
            );
            Intent intent = new Intent(LoginActivity.this, DashboardActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        } else {
            tilPassword.setError(getString(R.string.err_invalid_credentials));
            Toast.makeText(this, R.string.err_invalid_credentials, Toast.LENGTH_SHORT).show();
        }
    }
}
