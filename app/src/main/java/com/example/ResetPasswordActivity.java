package com.example;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.TextView;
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
 * Assignment 2 - Reset Password Screen:
 * Validates new password & confirmation, updates SQLite credentials, and returns to LoginActivity.
 */
public class ResetPasswordActivity extends AppCompatActivity {

    private TextInputLayout tilPassword;
    private TextInputLayout tilConfirm;
    private TextInputEditText etPassword;
    private TextInputEditText etConfirm;
    private String recoveryEmail;
    private FloraDatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        new SessionManager(this).applySavedTheme();
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reset_password);
        EdgeToEdgeHelper.enableAndApplyInsets(this, findViewById(R.id.reset_root));

        dbHelper = new FloraDatabaseHelper(this);
        recoveryEmail = getIntent().getStringExtra(ForgotPasswordActivity.EXTRA_EMAIL);
        if (TextUtils.isEmpty(recoveryEmail)) {
            recoveryEmail = FloraDatabaseHelper.DEMO_EMAIL;
        }

        MaterialToolbar toolbar = findViewById(R.id.toolbar_reset);
        toolbar.setNavigationOnClickListener(v -> finish());

        TextView tvSubtitle = findViewById(R.id.tv_reset_subtitle);
        tvSubtitle.setText(getString(R.string.reset_subtitle, recoveryEmail));

        tilPassword = findViewById(R.id.til_reset_password);
        tilConfirm = findViewById(R.id.til_reset_confirm);
        etPassword = findViewById(R.id.et_reset_password);
        etConfirm = findViewById(R.id.et_reset_confirm);

        MaterialButton btnUpdate = findViewById(R.id.btn_update_password);
        btnUpdate.setOnClickListener(v -> updatePassword());
    }

    private void updatePassword() {
        tilPassword.setError(null);
        tilConfirm.setError(null);

        String newPass = etPassword.getText() != null ? etPassword.getText().toString() : "";
        String confirmPass = etConfirm.getText() != null ? etConfirm.getText().toString() : "";

        boolean valid = true;
        if (TextUtils.isEmpty(newPass)) {
            tilPassword.setError(getString(R.string.err_password_required));
            valid = false;
        } else if (newPass.length() < 6) {
            tilPassword.setError(getString(R.string.err_password_short));
            valid = false;
        }

        if (!newPass.equals(confirmPass)) {
            tilConfirm.setError(getString(R.string.err_password_mismatch));
            valid = false;
        }

        if (!valid) {
            return;
        }

        dbHelper.updatePassword(recoveryEmail, newPass);
        Toast.makeText(this, R.string.msg_password_reset_success, Toast.LENGTH_LONG).show();

        Intent intent = new Intent(ResetPasswordActivity.this, LoginActivity.class);
        intent.putExtra("prefill_email", recoveryEmail);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }
}
