package com.example;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.example.adapter.PlantTabsPagerAdapter;
import com.example.data.FloraDatabaseHelper;
import com.example.data.SessionManager;
import com.example.model.Plant;
import com.example.util.EdgeToEdgeHelper;
import com.example.util.FloraNotificationHelper;
import com.example.util.PlantDialogHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.navigation.NavigationView;

import java.util.List;

/**
 * Assignment 2, 3 & 4 - Landing / Dashboard Screen:
 * - GridLayout module cards & 3-column summary stats (Assignment 2)
 * - Navigation Drawer & Options Menu (Assignment 3)
 * - Connected Tools: ContentProvider + Firestore Cloud Sync, Botanical REST API,
 *   WebView Mini-Browser, Instant Notification Broadcast, and ML Kit OCR Scanner (Assignment 4)
 */
public class DashboardActivity extends AppCompatActivity implements NavigationView.OnNavigationItemSelectedListener {

    private DrawerLayout drawerLayout;
    private NavigationView navigationView;
    private FloraDatabaseHelper dbHelper;
    private SessionManager sessionManager;

    private TextView tvGreeting;
    private TextView tvStatPlants;
    private TextView tvStatDue;
    private TextView tvStatLogs;
    private TextView tvUrgentTitle;
    private TextView tvUrgentList;

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    dispatchWateringAlertBroadcast();
                } else {
                    Toast.makeText(this, R.string.msg_notification_denied, Toast.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        sessionManager = new SessionManager(this);
        sessionManager.applySavedTheme();
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        FloraNotificationHelper.ensureChannel(this);

        drawerLayout = findViewById(R.id.drawer_layout);
        View contentRoot = findViewById(R.id.dashboard_content_root);
        EdgeToEdgeHelper.enableAndApplyInsets(this, contentRoot);

        dbHelper = new FloraDatabaseHelper(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbar_dashboard);
        setSupportActionBar(toolbar);

        navigationView = findViewById(R.id.nav_view);
        navigationView.setNavigationItemSelectedListener(this);

        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this,
                drawerLayout,
                toolbar,
                R.string.nav_open,
                R.string.nav_close
        );
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        tvGreeting = findViewById(R.id.tv_dashboard_greeting);
        tvStatPlants = findViewById(R.id.tv_stat_plants);
        tvStatDue = findViewById(R.id.tv_stat_due);
        tvStatLogs = findViewById(R.id.tv_stat_logs);
        tvUrgentTitle = findViewById(R.id.tv_urgent_title);
        tvUrgentList = findViewById(R.id.tv_urgent_list);

        MaterialCardView cardPlants = findViewById(R.id.card_module_plants);
        MaterialCardView cardCare = findViewById(R.id.card_module_care);
        MaterialCardView cardAdd = findViewById(R.id.card_module_add);
        MaterialCardView cardProfile = findViewById(R.id.card_module_profile);
        MaterialCardView cardUrgent = findViewById(R.id.card_urgent_summary);
        MaterialCardView cardSync = findViewById(R.id.card_module_sync);
        MaterialCardView cardApi = findViewById(R.id.card_module_api);
        MaterialCardView cardWeb = findViewById(R.id.card_module_web);
        MaterialCardView cardOcr = findViewById(R.id.card_module_ocr);

        cardPlants.setOnClickListener(v -> openCatalog(PlantTabsPagerAdapter.TAB_ALL));
        cardCare.setOnClickListener(v -> startActivity(new Intent(this, CareScheduleActivity.class)));
        cardAdd.setOnClickListener(v -> openAddPlantDialog());
        cardProfile.setOnClickListener(v -> startActivity(new Intent(this, ProfileActivity.class)));
        cardUrgent.setOnClickListener(v -> openCatalog(PlantTabsPagerAdapter.TAB_NEEDS_WATER));
        cardSync.setOnClickListener(v -> startActivity(new Intent(this, CloudSyncActivity.class)));
        cardApi.setOnClickListener(v -> startActivity(new Intent(this, PlantLookupActivity.class)));
        cardWeb.setOnClickListener(v -> startActivity(new Intent(this, WebGuideActivity.class)));
        cardOcr.setOnClickListener(v -> startActivity(new Intent(this, OcrScannerActivity.class)));

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    drawerLayout.closeDrawer(GravityCompat.START);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshDashboardData();
        navigationView.setCheckedItem(R.id.nav_dashboard);
    }

    private void refreshDashboardData() {
        String userName = sessionManager.getUserName();
        String userEmail = sessionManager.getUserEmail();
        tvGreeting.setText(getString(R.string.dashboard_greeting, userName));

        // Update Navigation Drawer Header
        View headerView = navigationView.getHeaderView(0);
        if (headerView != null) {
            TextView tvNavName = headerView.findViewById(R.id.tv_nav_user_name);
            TextView tvNavEmail = headerView.findViewById(R.id.tv_nav_user_email);
            tvNavName.setText(userName);
            tvNavEmail.setText(userEmail);
        }

        int totalPlants = dbHelper.getTotalPlantCount();
        List<Plant> duePlants = dbHelper.getPlantsByFilter(PlantTabsPagerAdapter.TAB_NEEDS_WATER, "", true);
        int totalLogs = dbHelper.getCareLogCount();

        tvStatPlants.setText(String.valueOf(totalPlants));
        tvStatDue.setText(String.valueOf(duePlants.size()));
        tvStatLogs.setText(String.valueOf(totalLogs));

        if (duePlants.isEmpty()) {
            tvUrgentTitle.setText(R.string.dashboard_all_watered);
            tvUrgentList.setText("Tap to browse all " + totalPlants + " plants in your conservatory.");
        } else {
            tvUrgentTitle.setText(duePlants.size() + " plant" + (duePlants.size() == 1 ? "" : "s") + " ready for water");
            StringBuilder names = new StringBuilder();
            int limit = Math.min(3, duePlants.size());
            for (int i = 0; i < limit; i++) {
                if (i > 0) names.append(", ");
                names.append(duePlants.get(i).getName());
            }
            if (duePlants.size() > limit) {
                names.append(" +").append(duePlants.size() - limit).append(" more");
            }
            tvUrgentList.setText(names.toString());
        }
    }

    private void openCatalog(int initialTab) {
        Intent intent = new Intent(this, PlantCatalogActivity.class);
        intent.putExtra(PlantCatalogActivity.EXTRA_INITIAL_TAB, initialTab);
        startActivity(intent);
    }

    private void openAddPlantDialog() {
        PlantDialogHelper.showPlantFormDialog(this, dbHelper, null, this::refreshDashboardData);
    }

    private void triggerInstantWateringAlert() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            return;
        }
        dispatchWateringAlertBroadcast();
    }

    private void dispatchWateringAlertBroadcast() {
        List<Plant> duePlants = dbHelper.getPlantsByFilter(PlantTabsPagerAdapter.TAB_NEEDS_WATER, "", true);
        String title;
        String message;
        if (duePlants.isEmpty()) {
            title = "FloraLog Conservatory Check";
            message = "All " + dbHelper.getTotalPlantCount() + " plants are hydrated and thriving today!";
        } else {
            title = "Watering Due: " + duePlants.size() + " Plant" + (duePlants.size() == 1 ? "" : "s");
            StringBuilder sb = new StringBuilder("Needs water: ");
            int count = Math.min(3, duePlants.size());
            for (int i = 0; i < count; i++) {
                if (i > 0) sb.append(", ");
                sb.append(duePlants.get(i).getName());
            }
            message = sb.toString();
        }
        FloraNotificationHelper.broadcastAlert(this, title, message);
        Toast.makeText(this, R.string.msg_alert_sent, Toast.LENGTH_SHORT).show();
    }

    private void performLogout() {
        sessionManager.logout();
        Toast.makeText(this, R.string.msg_logged_out, Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    // ===================== OPTIONS MENU (Assignment 3 & 4) =====================

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_dashboard_options, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_add_plant) {
            openAddPlantDialog();
            return true;
        } else if (id == R.id.action_send_alert) {
            triggerInstantWateringAlert();
            return true;
        } else if (id == R.id.action_toggle_night) {
            sessionManager.toggleNightMode();
            return true;
        } else if (id == R.id.action_logout) {
            performLogout();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    // ===================== NAVIGATION DRAWER (Assignment 3 & 4) =====================

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.nav_dashboard) {
            // Already on Dashboard
        } else if (id == R.id.nav_my_plants) {
            openCatalog(PlantTabsPagerAdapter.TAB_ALL);
        } else if (id == R.id.nav_care_history) {
            startActivity(new Intent(this, CareScheduleActivity.class));
        } else if (id == R.id.nav_add_plant) {
            openAddPlantDialog();
        } else if (id == R.id.nav_profile) {
            startActivity(new Intent(this, ProfileActivity.class));
        } else if (id == R.id.nav_cloud_sync) {
            startActivity(new Intent(this, CloudSyncActivity.class));
        } else if (id == R.id.nav_api_lookup) {
            startActivity(new Intent(this, PlantLookupActivity.class));
        } else if (id == R.id.nav_web_guide) {
            startActivity(new Intent(this, WebGuideActivity.class));
        } else if (id == R.id.nav_ocr_scanner) {
            startActivity(new Intent(this, OcrScannerActivity.class));
        } else if (id == R.id.nav_send_alert) {
            triggerInstantWateringAlert();
        } else if (id == R.id.nav_toggle_theme) {
            sessionManager.toggleNightMode();
        } else if (id == R.id.nav_logout) {
            performLogout();
        }
        drawerLayout.closeDrawer(GravityCompat.START);
        return true;
    }
}
