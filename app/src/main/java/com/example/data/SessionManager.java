package com.example.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

/**
 * Manages local login session state and persisted Night Mode preference via SharedPreferences.
 */
public class SessionManager {
    private static final String PREFS_NAME = "floralog_prefs";
    private static final String KEY_LOGGED_IN = "is_logged_in";
    private static final String KEY_USER_NAME = "user_name";
    private static final String KEY_USER_EMAIL = "user_email";
    private static final String KEY_USER_CREATED = "user_created";
    private static final String KEY_NIGHT_MODE = "night_mode";
    private static final String KEY_LAST_SYNC = "last_sync_time";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public void createSession(String name, String email, String createdAt) {
        prefs.edit()
                .putBoolean(KEY_LOGGED_IN, true)
                .putString(KEY_USER_NAME, name)
                .putString(KEY_USER_EMAIL, email)
                .putString(KEY_USER_CREATED, createdAt)
                .apply();
    }

    public void updateName(String name) {
        prefs.edit().putString(KEY_USER_NAME, name).apply();
    }

    public boolean isLoggedIn() {
        return prefs.getBoolean(KEY_LOGGED_IN, false);
    }

    public String getUserName() {
        return prefs.getString(KEY_USER_NAME, "Maya Lin");
    }

    public String getUserEmail() {
        return prefs.getString(KEY_USER_EMAIL, FloraDatabaseHelper.DEMO_EMAIL);
    }

    public String getUserCreatedAt() {
        return prefs.getString(KEY_USER_CREATED, "Oct 2026");
    }

    public void logout() {
        prefs.edit()
                .putBoolean(KEY_LOGGED_IN, false)
                .remove(KEY_USER_NAME)
                .remove(KEY_USER_EMAIL)
                .remove(KEY_USER_CREATED)
                .apply();
    }

    public boolean isNightModeEnabled() {
        return prefs.getBoolean(KEY_NIGHT_MODE, false);
    }

    public void setNightModeEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_NIGHT_MODE, enabled).apply();
        applySavedTheme();
    }

    public void toggleNightMode() {
        setNightModeEnabled(!isNightModeEnabled());
    }

    public void applySavedTheme() {
        AppCompatDelegate.setDefaultNightMode(
                isNightModeEnabled()
                        ? AppCompatDelegate.MODE_NIGHT_YES
                        : AppCompatDelegate.MODE_NIGHT_NO
        );
    }

    public String getLastSyncTime() {
        return prefs.getString(KEY_LAST_SYNC, "Not synced yet");
    }

    public void setLastSyncTime(String timestamp) {
        prefs.edit().putString(KEY_LAST_SYNC, timestamp).apply();
    }
}
