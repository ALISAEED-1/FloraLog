package com.example;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.example.data.SessionManager;
import com.example.util.EdgeToEdgeHelper;

/**
 * Assignment 2 - Splash Screen:
 * Displays FloraLog logo, brand title, and smoothly navigates via explicit Intent to LoginActivity.
 */
public class SplashActivity extends AppCompatActivity {

    private static final long SPLASH_DELAY_MS = 1600L;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable launchNextTask;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SessionManager sessionManager = new SessionManager(this);
        sessionManager.applySavedTheme();
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);
        EdgeToEdgeHelper.enableAndApplyInsets(this, findViewById(R.id.splash_root));

        // Gentle fade-in animation for logo and brand typography
        View logoCard = findViewById(R.id.splash_logo_card);
        View appName = findViewById(R.id.splash_app_name);
        logoCard.setAlpha(0f);
        logoCard.setScaleX(0.88f);
        logoCard.setScaleY(0.88f);
        logoCard.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(600).start();

        appName.setAlpha(0f);
        appName.animate().alpha(1f).setStartDelay(200).setDuration(500).start();

        launchNextTask = () -> {
            Intent intent = sessionManager.isLoggedIn()
                    ? new Intent(SplashActivity.this, DashboardActivity.class)
                    : new Intent(SplashActivity.this, LoginActivity.class);
            startActivity(intent);
            finish();
        };
        handler.postDelayed(launchNextTask, SPLASH_DELAY_MS);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (launchNextTask != null) {
            handler.removeCallbacks(launchNextTask);
        }
    }
}
