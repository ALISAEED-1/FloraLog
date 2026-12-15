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
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/**
 * Assignment 2 - Registration Screen:
 * Collects Full Name, Email, Password, and Confirm Password with strict validation,
 * persists the user in SQLite, and navigates directly to DashboardActivity.
 */
public class RegisterActivity extends AppCompatActivity {

    private TextInputLayout tilName;
    private TextInputLayout tilEmail;
    private TextInputLayout tilPassword;
    private TextInputLayout tilConfirm;
    private TextInputEditText etName;
    private TextInputEditText etEmail;
    private TextInputEditText etPassword;
    private TextInputEditText etConfirm;

    private FloraDatabaseHelper dbHelper;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        sessionManager = new SessionManager(this);
        sessionManager.applySavedTheme();
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        EdgeToEdgeHelper.enableAndApplyInsets(this, findViewById(R.id.register_root));

        dbHelper = new FloraDatabaseHelper(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbar_register);
        toolbar.setNavigationOnClickListener(v -> finish());

        tilName = findViewById(R.id.til_reg_name);
        tilEmail = findViewById(R.id.til_reg_email);
        tilPassword = findViewById(R.id.til_reg_password);
        tilConfirm = findViewById(R.id.til_reg_confirm);

        etName = findViewById(R.id.et_reg_name);
        etEmail = findViewById(R.id.et_reg_email);
        etPassword = findViewById(R.id.et_reg_password);
        etConfirm = findViewById(R.id.et_reg_confirm);

        MaterialButton btnRegister = findViewById(R.id.btn_register_submit);
        MaterialButton btnBackToLogin = findViewById(R.id.btn_back_to_login);

        btnRegister.setOnClickListener(v -> attemptRegistration());
        btnBackToLogin.setOnClickListener(v -> finish());
    }

    private void attemptRegistration() {
        tilName.setError(null);
        tilEmail.setError(null);
        tilPassword.setError(null);
        tilConfirm.setError(null);

        String name = etName.getText() != null ? etName.getText().toString().trim() : "";
        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        String password = etPassword.getText() != null ? etPassword.getText().toString() : "";
        String confirm = etConfirm.getText() != null ? etConfirm.getText().toString() : "";

        boolean valid = true;
        if (TextUtils.isEmpty(name)) {
            tilName.setError(getString(R.string.err_name_required));
            valid = false;
        }
        if (TextUtils.isEmpty(email)) {
            tilEmail.setError(getString(R.string.err_email_required));
            valid = false;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError(getString(R.string.err_email_invalid));
            valid = false;
        } else if (dbHelper.isEmailRegistered(email)) {
            tilEmail.setError(getString(R.string.err_email_exists));
            valid = false;
        }

        if (TextUtils.isEmpty(password)) {
            tilPassword.setError(getString(R.string.err_password_required));
            valid = false;
        } else if (password.length() < 6) {
            tilPassword.setError(getString(R.string.err_password_short));
            valid = false;
        }

        if (!password.equals(confirm)) {
            tilConfirm.setError(getString(R.string.err_password_mismatch));
            valid = false;
        }

        if (!valid) {
            return;
        }

        long id = dbHelper.registerUser(name, email, password);
        if (id != -1) {
            User created = dbHelper.getUserByEmail(email);
            if (created != null) {
                sessionManager.createSession(created.getName(), created.getEmail(), created.getCreatedAt());
            }
            Toast.makeText(this, R.string.msg_registration_success, Toast.LENGTH_SHORT).show();
            Intent intent = new Intent(RegisterActivity.this, DashboardActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        }
    }
}
