package com.example;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.data.FloraDatabaseHelper;
import com.example.data.SessionManager;
import com.example.util.EdgeToEdgeHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;

/**
 * Assignment 2 - Profile Screen:
 * Displays user account information, SQLite conservatory stats, Night Mode toggle,
 * display name editing, and Logout action.
 */
public class ProfileActivity extends AppCompatActivity {

    private SessionManager sessionManager;
    private FloraDatabaseHelper dbHelper;
    private TextView tvName;
    private TextView tvEmail;
    private TextView tvJoined;
    private TextView tvStatPlants;
    private TextView tvStatFavs;
    private TextView tvStatLogs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        sessionManager = new SessionManager(this);
        sessionManager.applySavedTheme();
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);
        EdgeToEdgeHelper.enableAndApplyInsets(this, findViewById(R.id.profile_root));

        dbHelper = new FloraDatabaseHelper(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbar_profile);
        toolbar.setNavigationOnClickListener(v -> finish());

        tvName = findViewById(R.id.tv_profile_name);
        tvEmail = findViewById(R.id.tv_profile_email);
        tvJoined = findViewById(R.id.tv_profile_joined);
        tvStatPlants = findViewById(R.id.tv_profile_stat_plants);
        tvStatFavs = findViewById(R.id.tv_profile_stat_favs);
        tvStatLogs = findViewById(R.id.tv_profile_stat_logs);

        MaterialSwitch switchNight = findViewById(R.id.switch_night_mode);
        switchNight.setChecked(sessionManager.isNightModeEnabled());
        switchNight.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked != sessionManager.isNightModeEnabled()) {
                sessionManager.setNightModeEnabled(isChecked);
            }
        });

        MaterialButton btnEditName = findViewById(R.id.btn_edit_profile_name);
        btnEditName.setOnClickListener(v -> showEditNameDialog());

        MaterialButton btnLogout = findViewById(R.id.btn_profile_logout);
        btnLogout.setOnClickListener(v -> {
            sessionManager.logout();
            Toast.makeText(this, R.string.msg_logged_out, Toast.LENGTH_SHORT).show();
            Intent intent = new Intent(ProfileActivity.this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });

        bindProfileData();
    }

    @Override
    protected void onResume() {
        super.onResume();
        bindProfileData();
    }

    private void bindProfileData() {
        tvName.setText(sessionManager.getUserName());
        tvEmail.setText(sessionManager.getUserEmail());
        tvJoined.setText(getString(R.string.profile_member_since, sessionManager.getUserCreatedAt()));

        tvStatPlants.setText(String.valueOf(dbHelper.getTotalPlantCount()));
        tvStatFavs.setText(String.valueOf(dbHelper.getFavoritePlantCount()));
        tvStatLogs.setText(String.valueOf(dbHelper.getCareLogCount()));
    }

    private void showEditNameDialog() {
        EditText input = new EditText(this);
        input.setText(sessionManager.getUserName());
        input.setSelection(input.getText().length());

        FrameLayout container = new FrameLayout(this);
        int padding = (int) (20 * getResources().getDisplayMetrics().density);
        container.setPadding(padding, padding / 2, padding, 0);
        container.addView(input);

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialog_edit_name_title)
                .setView(container)
                .setNegativeButton(R.string.btn_cancel, null)
                .setPositiveButton(R.string.btn_save, (dialog, which) -> {
                    String updated = input.getText().toString().trim();
                    if (!TextUtils.isEmpty(updated)) {
                        dbHelper.updateUserName(sessionManager.getUserEmail(), updated);
                        sessionManager.updateName(updated);
                        bindProfileData();
                    }
                })
                .show();
    }
}
