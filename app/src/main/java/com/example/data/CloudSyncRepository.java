package com.example.data;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;

import com.example.R;
import com.example.model.CareLog;
import com.example.model.Plant;
import com.example.provider.FloraContentProvider;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Assignment 4 - Synchronizes offline ContentProvider/SQLite records with Firebase Firestore
 * using the provisioned named database ID and Google-authenticated user isolation.
 */
public class CloudSyncRepository {

    public interface SyncCallback {
        void onSuccess(String summaryMessage, int cloudPlants, int cloudLogs);
        void onError(String message);
    }

    public interface CloudCountsCallback {
        void onLoaded(int cloudPlants, int cloudLogs);
        void onError(String message);
    }

    private final Context appContext;
    private final FirebaseFirestore db;
    private final FirebaseAuth auth;

    public CloudSyncRepository(Context context) {
        this.appContext = context.getApplicationContext();
        // CRITICAL: Always pass R.string.firestore_database_id (never parameterless getInstance())
        String databaseId = appContext.getString(R.string.firestore_database_id);
        this.db = FirebaseFirestore.getInstance(databaseId);
        this.auth = FirebaseAuth.getInstance();
    }

    public FirebaseUser getCurrentGoogleUser() {
        return auth.getCurrentUser();
    }

    private String requireUserId() {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null || user.getUid().trim().isEmpty()) {
            throw new IllegalStateException("Please sign in with Google before syncing with Firestore.");
        }
        return user.getUid();
    }

    /**
     * Reads all local plants via Android ContentResolver (FloraContentProvider).
     */
    public List<Plant> readLocalPlantsViaContentProvider() {
        List<Plant> plants = new ArrayList<>();
        ContentResolver resolver = appContext.getContentResolver();
        Cursor cursor = resolver.query(FloraContentProvider.CONTENT_URI_PLANTS, null, null, null, "id ASC");
        if (cursor == null) return plants;
        try {
            while (cursor.moveToNext()) {
                plants.add(new Plant(
                        cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                        cursor.getString(cursor.getColumnIndexOrThrow("name")),
                        cursor.getString(cursor.getColumnIndexOrThrow("species")),
                        cursor.getString(cursor.getColumnIndexOrThrow("location")),
                        cursor.getString(cursor.getColumnIndexOrThrow("sunlight")),
                        cursor.getInt(cursor.getColumnIndexOrThrow("watering_days")),
                        cursor.getInt(cursor.getColumnIndexOrThrow("last_watered_days_ago")),
                        cursor.getString(cursor.getColumnIndexOrThrow("notes")),
                        cursor.getInt(cursor.getColumnIndexOrThrow("is_favorite")) == 1
                ));
            }
        } finally {
            cursor.close();
        }
        return plants;
    }

    /**
     * Reads all local care logs via Android ContentResolver (FloraContentProvider).
     */
    public List<CareLog> readLocalCareLogsViaContentProvider() {
        List<CareLog> logs = new ArrayList<>();
        ContentResolver resolver = appContext.getContentResolver();
        Cursor cursor = resolver.query(FloraContentProvider.CONTENT_URI_CARE_LOGS, null, null, null, "id DESC");
        if (cursor == null) return logs;
        try {
            while (cursor.moveToNext()) {
                logs.add(new CareLog(
                        cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                        cursor.getLong(cursor.getColumnIndexOrThrow("plant_id")),
                        cursor.getString(cursor.getColumnIndexOrThrow("plant_name")),
                        cursor.getString(cursor.getColumnIndexOrThrow("action_type")),
                        cursor.getString(cursor.getColumnIndexOrThrow("note")),
                        cursor.getString(cursor.getColumnIndexOrThrow("timestamp"))
                ));
            }
        } finally {
            cursor.close();
        }
        return logs;
    }

    public void fetchCloudCounts(CloudCountsCallback callback) {
        final String uid;
        try {
            uid = requireUserId();
        } catch (IllegalStateException e) {
            callback.onError(e.getMessage());
            return;
        }

        String plantsPath = "users/" + uid + "/plants";
        String logsPath = "users/" + uid + "/care_logs";

        db.collection("users").document(uid).collection("plants").get()
                .addOnSuccessListener(plantSnap ->
                        db.collection("users").document(uid).collection("care_logs").get()
                                .addOnSuccessListener(logSnap ->
                                        callback.onLoaded(plantSnap.size(), logSnap.size()))
                                .addOnFailureListener(e -> {
                                    FirestoreErrorHandler.handleFirestoreError(e, FirestoreErrorHandler.OperationType.LIST, logsPath);
                                    callback.onError(e.getLocalizedMessage() != null ? e.getLocalizedMessage() : "Failed to load cloud logs.");
                                }))
                .addOnFailureListener(e -> {
                    FirestoreErrorHandler.handleFirestoreError(e, FirestoreErrorHandler.OperationType.LIST, plantsPath);
                    callback.onError(e.getLocalizedMessage() != null ? e.getLocalizedMessage() : "Failed to load cloud plants.");
                });
    }

    /**
     * Pushes all local ContentProvider/SQLite records to Firestore under users/{uid}/plants and care_logs.
     */
    public void pushLocalToCloud(SyncCallback callback) {
        final String uid;
        try {
            uid = requireUserId();
        } catch (IllegalStateException e) {
            callback.onError(e.getMessage());
            return;
        }

        List<Plant> localPlants = readLocalPlantsViaContentProvider();
        List<CareLog> localLogs = readLocalCareLogsViaContentProvider();

        String plantsPath = "users/" + uid + "/plants";
        String logsPath = "users/" + uid + "/care_logs";

        db.collection("users").document(uid).collection("plants").get()
                .addOnSuccessListener(existingPlantSnap -> {
                    Set<String> existingPlantIds = new HashSet<>();
                    for (DocumentSnapshot doc : existingPlantSnap.getDocuments()) {
                        existingPlantIds.add(doc.getId());
                    }

                    db.collection("users").document(uid).collection("care_logs").get()
                            .addOnSuccessListener(existingLogSnap -> {
                                Set<String> existingLogIds = new HashSet<>();
                                for (DocumentSnapshot doc : existingLogSnap.getDocuments()) {
                                    existingLogIds.add(doc.getId());
                                }

                                List<Task<?>> writeTasks = new ArrayList<>();
                                for (Plant p : localPlants) {
                                    String docId = "plant_" + p.getId();
                                    DocumentReference ref = db.collection("users").document(uid)
                                            .collection("plants").document(docId);
                                    if (existingPlantIds.contains(docId)) {
                                        writeTasks.add(ref.update(buildPlantUpdateMap(p)));
                                    } else {
                                        writeTasks.add(ref.set(buildPlantCreateMap(uid, p)));
                                    }
                                }

                                for (CareLog log : localLogs) {
                                    String docId = "log_" + log.getId();
                                    DocumentReference ref = db.collection("users").document(uid)
                                            .collection("care_logs").document(docId);
                                    if (existingLogIds.contains(docId)) {
                                        writeTasks.add(ref.update(buildCareLogUpdateMap(log)));
                                    } else {
                                        writeTasks.add(ref.set(buildCareLogCreateMap(uid, log)));
                                    }
                                }

                                Tasks.whenAllComplete(writeTasks)
                                        .addOnSuccessListener(results -> {
                                            for (Task<?> t : results) {
                                                if (!t.isSuccessful() && t.getException() != null) {
                                                    FirestoreErrorHandler.handleFirestoreError(
                                                            t.getException(),
                                                            FirestoreErrorHandler.OperationType.WRITE,
                                                            plantsPath
                                                    );
                                                    callback.onError("Cloud sync encountered an error: "
                                                            + t.getException().getLocalizedMessage());
                                                    return;
                                                }
                                            }
                                            fetchCloudCounts(new CloudCountsCallback() {
                                                @Override
                                                public void onLoaded(int cloudPlants, int cloudLogs) {
                                                    callback.onSuccess(
                                                            "Synced " + localPlants.size() + " plants & " + localLogs.size() + " care logs to Firestore.",
                                                            cloudPlants,
                                                            cloudLogs
                                                    );
                                                }

                                                @Override
                                                public void onError(String message) {
                                                    callback.onSuccess(
                                                            "Synced " + localPlants.size() + " plants & " + localLogs.size() + " logs.",
                                                            localPlants.size(),
                                                            localLogs.size()
                                                    );
                                                }
                                            });
                                        })
                                        .addOnFailureListener(e -> {
                                            FirestoreErrorHandler.handleFirestoreError(e, FirestoreErrorHandler.OperationType.WRITE, plantsPath);
                                            callback.onError(e.getLocalizedMessage() != null ? e.getLocalizedMessage() : "Sync failed.");
                                        });
                            })
                            .addOnFailureListener(e -> {
                                FirestoreErrorHandler.handleFirestoreError(e, FirestoreErrorHandler.OperationType.LIST, logsPath);
                                callback.onError(e.getLocalizedMessage() != null ? e.getLocalizedMessage() : "Could not read cloud care logs.");
                            });
                })
                .addOnFailureListener(e -> {
                    FirestoreErrorHandler.handleFirestoreError(e, FirestoreErrorHandler.OperationType.LIST, plantsPath);
                    callback.onError(e.getLocalizedMessage() != null ? e.getLocalizedMessage() : "Could not read cloud plants.");
                });
    }

    /**
     * Pulls remote Firestore records and merges any missing items into local ContentProvider/SQLite.
     */
    public void pullCloudToLocal(SyncCallback callback) {
        final String uid;
        try {
            uid = requireUserId();
        } catch (IllegalStateException e) {
            callback.onError(e.getMessage());
            return;
        }

        String plantsPath = "users/" + uid + "/plants";
        String logsPath = "users/" + uid + "/care_logs";

        db.collection("users").document(uid).collection("plants").get()
                .addOnSuccessListener(plantSnap -> {
                    Set<String> existingNames = new HashSet<>();
                    for (Plant local : readLocalPlantsViaContentProvider()) {
                        existingNames.add(local.getName().trim().toLowerCase(Locale.US));
                    }

                    int importedPlants = 0;
                    ContentResolver resolver = appContext.getContentResolver();
                    for (DocumentSnapshot doc : plantSnap.getDocuments()) {
                        String name = doc.getString("name");
                        if (name == null || name.trim().isEmpty()) continue;
                        if (existingNames.contains(name.trim().toLowerCase(Locale.US))) continue;

                        ContentValues cv = new ContentValues();
                        cv.put("name", name.trim());
                        cv.put("species", safeString(doc.getString("species"), "Houseplant"));
                        cv.put("location", safeString(doc.getString("location"), "Indoor Shelf"));
                        cv.put("sunlight", safeString(doc.getString("sunlight"), "Bright Indirect"));
                        cv.put("watering_days", safeInt(doc.get("wateringDays"), 7));
                        cv.put("last_watered_days_ago", safeInt(doc.get("lastWateredDaysAgo"), 0));
                        cv.put("notes", safeString(doc.getString("notes"), ""));
                        Boolean fav = doc.getBoolean("favorite");
                        cv.put("is_favorite", Boolean.TRUE.equals(fav) ? 1 : 0);

                        if (resolver.insert(FloraContentProvider.CONTENT_URI_PLANTS, cv) != null) {
                            importedPlants++;
                            existingNames.add(name.trim().toLowerCase(Locale.US));
                        }
                    }

                    final int finalImportedPlants = importedPlants;
                    db.collection("users").document(uid).collection("care_logs").get()
                            .addOnSuccessListener(logSnap -> {
                                Set<String> existingLogKeys = new HashSet<>();
                                for (CareLog local : readLocalCareLogsViaContentProvider()) {
                                    existingLogKeys.add((local.getPlantName() + "|" + local.getActionType() + "|" + local.getTimestamp()).toLowerCase(Locale.US));
                                }

                                int importedLogs = 0;
                                for (DocumentSnapshot doc : logSnap.getDocuments()) {
                                    String plantName = doc.getString("plantName");
                                    String actionType = doc.getString("actionType");
                                    String ts = doc.getString("timestampText");
                                    if (plantName == null || actionType == null || ts == null) continue;
                                    String key = (plantName + "|" + actionType + "|" + ts).toLowerCase(Locale.US);
                                    if (existingLogKeys.contains(key)) continue;

                                    ContentValues cv = new ContentValues();
                                    cv.put("plant_id", 0);
                                    cv.put("plant_name", plantName);
                                    cv.put("action_type", actionType);
                                    cv.put("note", safeString(doc.getString("note"), ""));
                                    cv.put("timestamp", ts);
                                    if (resolver.insert(FloraContentProvider.CONTENT_URI_CARE_LOGS, cv) != null) {
                                        importedLogs++;
                                        existingLogKeys.add(key);
                                    }
                                }

                                callback.onSuccess(
                                        "Cloud pull complete: merged " + finalImportedPlants + " new plants & " + importedLogs + " logs into local storage.",
                                        plantSnap.size(),
                                        logSnap.size()
                                );
                            })
                            .addOnFailureListener(e -> {
                                FirestoreErrorHandler.handleFirestoreError(e, FirestoreErrorHandler.OperationType.LIST, logsPath);
                                callback.onError(e.getLocalizedMessage() != null ? e.getLocalizedMessage() : "Failed to pull cloud logs.");
                            });
                })
                .addOnFailureListener(e -> {
                    FirestoreErrorHandler.handleFirestoreError(e, FirestoreErrorHandler.OperationType.LIST, plantsPath);
                    callback.onError(e.getLocalizedMessage() != null ? e.getLocalizedMessage() : "Failed to pull cloud plants.");
                });
    }

    private Map<String, Object> buildPlantCreateMap(String uid, Plant p) {
        Map<String, Object> map = new HashMap<>();
        map.put("userId", uid);
        map.put("localId", (int) p.getId());
        map.put("name", trimLimit(p.getName(), 100, "Plant"));
        map.put("species", trimLimit(p.getSpecies(), 120, ""));
        map.put("location", trimLimit(p.getLocation(), 100, ""));
        map.put("sunlight", trimLimit(p.getSunlight(), 80, ""));
        map.put("wateringDays", clamp(p.getWateringDays(), 1, 365));
        map.put("lastWateredDaysAgo", clamp(p.getLastWateredDaysAgo(), 0, 365));
        map.put("notes", trimLimit(p.getNotes(), 500, ""));
        map.put("favorite", p.isFavorite());
        map.put("createdAt", FieldValue.serverTimestamp());
        map.put("updatedAt", FieldValue.serverTimestamp());
        return map;
    }

    private Map<String, Object> buildPlantUpdateMap(Plant p) {
        Map<String, Object> map = new HashMap<>();
        map.put("localId", (int) p.getId());
        map.put("name", trimLimit(p.getName(), 100, "Plant"));
        map.put("species", trimLimit(p.getSpecies(), 120, ""));
        map.put("location", trimLimit(p.getLocation(), 100, ""));
        map.put("sunlight", trimLimit(p.getSunlight(), 80, ""));
        map.put("wateringDays", clamp(p.getWateringDays(), 1, 365));
        map.put("lastWateredDaysAgo", clamp(p.getLastWateredDaysAgo(), 0, 365));
        map.put("notes", trimLimit(p.getNotes(), 500, ""));
        map.put("favorite", p.isFavorite());
        map.put("updatedAt", FieldValue.serverTimestamp());
        return map;
    }

    private Map<String, Object> buildCareLogCreateMap(String uid, CareLog log) {
        Map<String, Object> map = new HashMap<>();
        map.put("userId", uid);
        map.put("localId", (int) log.getId());
        map.put("plantName", trimLimit(log.getPlantName(), 100, "Plant"));
        map.put("actionType", trimLimit(log.getActionType(), 60, "Care"));
        map.put("note", trimLimit(log.getNote(), 500, ""));
        map.put("timestampText", trimLimit(log.getTimestamp(), 60, "Recent"));
        map.put("createdAt", FieldValue.serverTimestamp());
        map.put("updatedAt", FieldValue.serverTimestamp());
        return map;
    }

    private Map<String, Object> buildCareLogUpdateMap(CareLog log) {
        Map<String, Object> map = new HashMap<>();
        map.put("localId", (int) log.getId());
        map.put("plantName", trimLimit(log.getPlantName(), 100, "Plant"));
        map.put("actionType", trimLimit(log.getActionType(), 60, "Care"));
        map.put("note", trimLimit(log.getNote(), 500, ""));
        map.put("timestampText", trimLimit(log.getTimestamp(), 60, "Recent"));
        map.put("updatedAt", FieldValue.serverTimestamp());
        return map;
    }

    private static String trimLimit(String value, int maxLen, String fallback) {
        String s = value != null ? value.trim() : "";
        if (s.isEmpty()) s = fallback;
        return s.length() > maxLen ? s.substring(0, maxLen) : s;
    }

    private static String safeString(String value, String fallback) {
        return value != null ? value : fallback;
    }

    private static int safeInt(Object value, int fallback) {
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        return fallback;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
