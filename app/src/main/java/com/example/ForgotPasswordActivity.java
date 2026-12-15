package com.example;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.data.FloraDatabaseHelper;
import com.example.data.SessionManager;
import com.example.util.EdgeToEdgeHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/**
 * Assignment 2 - Forgot Password Screen:
 * Validates email and initiates a simulated recovery flow navigating to ResetPasswordActivity.
 */
public class ForgotPasswordActivity extends AppCompatActivity {

    public static final String EXTRA_EMAIL = "recovery_email";

    private TextInputLayout tilEmail;
    private TextInputEditText etEmail;
    private FloraDatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        new SessionManager(this).applySavedTheme();
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);
        EdgeToEdgeHelper.enableAndApplyInsets(this, findViewById(R.id.forgot_root));

        dbHelper = new FloraDatabaseHelper(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbar_forgot);
        toolbar.setNavigationOnClickListener(v -> finish());

        tilEmail = findViewById(R.id.til_forgot_email);
        etEmail = findViewById(R.id.et_forgot_email);
        MaterialButton btnSendRecovery = findViewById(R.id.btn_send_recovery);

        btnSendRecovery.setOnClickListener(v -> initiateRecovery());
    }

    private void initiateRecovery() {
        tilEmail.setError(null);
        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";

        if (TextUtils.isEmpty(email)) {
            tilEmail.setError(getString(R.string.err_email_required));
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError(getString(R.string.err_email_invalid));
            return;
        }

        if (!dbHelper.isEmailRegistered(email)) {
            Toast.makeText(this, R.string.err_email_not_found, Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, R.string.recovery_code_banner, Toast.LENGTH_SHORT).show();
        }

        Intent intent = new Intent(ForgotPasswordActivity.this, ResetPasswordActivity.class);
        intent.putExtra(EXTRA_EMAIL, email);
        startActivity(intent);
        finish();
    }
}
