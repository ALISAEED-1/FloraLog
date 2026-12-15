package com.example;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.data.CloudSyncRepository;
import com.example.data.SessionManager;
import com.example.provider.FloraContentProvider;
import com.example.util.EdgeToEdgeHelper;
import com.example.util.FloraNotificationHelper;
import com.example.util.GoogleSignInHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.firebase.auth.FirebaseUser;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Assignment 4 - Offline ContentProvider + Firebase Firestore Cloud Sync Screen:
 * Demonstrates querying local SQLite through FloraContentProvider (ContentResolver)
 * and synchronizing records to Firebase Firestore behind Google Sign-In.
 */
public class CloudSyncActivity extends AppCompatActivity {

    private CloudSyncRepository syncRepository;
    private SessionManager sessionManager;

    private TextView tvProviderUri;
    private TextView tvLocalCounts;
    private TextView tvLastSync;
    private TextView tvCloudAccount;
    private TextView tvCloudCounts;
    private TextView tvSyncStatus;
    private LinearProgressIndicator progressSync;
    private MaterialButton btnGoogleSignIn;
    private LinearLayout layoutSyncActions;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        sessionManager = new SessionManager(this);
        sessionManager.applySavedTheme();
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cloud_sync);
        EdgeToEdgeHelper.enableAndApplyInsets(this, findViewById(R.id.cloud_sync_root));

        syncRepository = new CloudSyncRepository(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbar_cloud_sync);
        toolbar.setNavigationOnClickListener(v -> finish());

        tvProviderUri = findViewById(R.id.tv_provider_uri);
        tvLocalCounts = findViewById(R.id.tv_local_counts);
        tvLastSync = findViewById(R.id.tv_last_sync);
        tvCloudAccount = findViewById(R.id.tv_cloud_account);
        tvCloudCounts = findViewById(R.id.tv_cloud_counts);
        tvSyncStatus = findViewById(R.id.tv_sync_status);
        progressSync = findViewById(R.id.progress_sync);
        btnGoogleSignIn = findViewById(R.id.btn_google_sign_in);
        layoutSyncActions = findViewById(R.id.layout_sync_actions);

        MaterialButton btnPush = findViewById(R.id.btn_push_cloud);
        MaterialButton btnPull = findViewById(R.id.btn_pull_cloud);
        MaterialButton btnDisconnect = findViewById(R.id.btn_disconnect_google);

        tvProviderUri.setText("URI: " + FloraContentProvider.CONTENT_URI_PLANTS);

        btnGoogleSignIn.setOnClickListener(v -> startGoogleSignIn());
        btnPush.setOnClickListener(v -> runPushSync());
        btnPull.setOnClickListener(v -> runPullSync());
        btnDisconnect.setOnClickListener(v -> {
            setBusy(true);
            GoogleSignInHelper.signOut(this, () -> {
                setBusy(false);
                updateAuthUi();
                showStatusBanner("Disconnected Google cloud session. Offline SQLite remains intact.");
            });
        });

        refreshLocalCounts();
        updateAuthUi();
    }

    private void refreshLocalCounts() {
        int localPlants = syncRepository.readLocalPlantsViaContentProvider().size();
        int localLogs = syncRepository.readLocalCareLogsViaContentProvider().size();
        tvLocalCounts.setText("Offline ContentProvider: " + localPlants + " plants • " + localLogs + " care logs");
        tvLastSync.setText("Last Cloud Sync: " + sessionManager.getLastSyncTime());
    }

    private void updateAuthUi() {
        FirebaseUser user = syncRepository.getCurrentGoogleUser();
        if (user == null) {
            tvCloudAccount.setText(R.string.sync_sign_in_prompt);
            tvCloudCounts.setText("Cloud status: Sign in with Google to view synced counts.");
            btnGoogleSignIn.setVisibility(View.VISIBLE);
            layoutSyncActions.setVisibility(View.GONE);
        } else {
            String label = user.getEmail() != null ? user.getEmail() : user.getUid();
            tvCloudAccount.setText("Connected Google Account: " + label);
            btnGoogleSignIn.setVisibility(View.GONE);
            layoutSyncActions.setVisibility(View.VISIBLE);
            loadCloudCounts();
        }
    }

    private void loadCloudCounts() {
        setBusy(true);
        syncRepository.fetchCloudCounts(new CloudSyncRepository.CloudCountsCallback() {
            @Override
            public void onLoaded(int cloudPlants, int cloudLogs) {
                setBusy(false);
                tvCloudCounts.setText("Firestore Cloud: " + cloudPlants + " plants • " + cloudLogs + " care logs");
            }

            @Override
            public void onError(String message) {
                setBusy(false);
                tvCloudCounts.setText("Firestore Cloud: unavailable");
                showStatusBanner(message);
            }
        });
    }

    private void startGoogleSignIn() {
        setBusy(true);
        GoogleSignInHelper.signInWithGoogle(this, new GoogleSignInHelper.SignInCallback() {
            @Override
            public void onSuccess(FirebaseUser user) {
                setBusy(false);
                updateAuthUi();
                showStatusBanner("Signed in with Google! Ready to sync your conservatory.");
            }

            @Override
            public void onCancelled() {
                setBusy(false);
                Toast.makeText(CloudSyncActivity.this, "Google Sign-In cancelled.", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(String message) {
                setBusy(false);
                showStatusBanner(message);
            }
        });
    }

    private void runPushSync() {
        setBusy(true);
        syncRepository.pushLocalToCloud(new CloudSyncRepository.SyncCallback() {
            @Override
            public void onSuccess(String summaryMessage, int cloudPlants, int cloudLogs) {
                setBusy(false);
                recordSyncTimestamp();
                refreshLocalCounts();
                tvCloudCounts.setText("Firestore Cloud: " + cloudPlants + " plants • " + cloudLogs + " care logs");
                showStatusBanner(summaryMessage);
                FloraNotificationHelper.sendInstantAlert(
                        CloudSyncActivity.this,
                        "FloraLog Cloud Sync Complete",
                        summaryMessage
                );
            }

            @Override
            public void onError(String message) {
                setBusy(false);
                showStatusBanner(message);
            }
        });
    }

    private void runPullSync() {
        setBusy(true);
        syncRepository.pullCloudToLocal(new CloudSyncRepository.SyncCallback() {
            @Override
            public void onSuccess(String summaryMessage, int cloudPlants, int cloudLogs) {
                setBusy(false);
                recordSyncTimestamp();
                refreshLocalCounts();
                tvCloudCounts.setText("Firestore Cloud: " + cloudPlants + " plants • " + cloudLogs + " care logs");
                showStatusBanner(summaryMessage);
            }

            @Override
            public void onError(String message) {
                setBusy(false);
                showStatusBanner(message);
            }
        });
    }

    private void recordSyncTimestamp() {
        String now = new SimpleDateFormat("MMM d, hh:mm a", Locale.getDefault()).format(new Date());
        sessionManager.setLastSyncTime(now);
    }

    private void setBusy(boolean busy) {
        progressSync.setVisibility(busy ? View.VISIBLE : View.GONE);
        btnGoogleSignIn.setEnabled(!busy);
    }

    private void showStatusBanner(String message) {
        tvSyncStatus.setText(message);
        tvSyncStatus.setVisibility(View.VISIBLE);
    }
}
