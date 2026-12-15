package com.example.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.model.CareLog;
import com.example.model.Plant;
import com.example.model.User;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * SQLiteOpenHelper managing FloraLog's local persistence:
 * - users (Assignment 2 local simulated authentication)
 * - plants (Assignment 3 RecyclerView + TabLayout data source)
 * - care_logs (Assignment 3 ListView + Context Menu data source)
 */
public class FloraDatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "floralog.db";
    private static final int DATABASE_VERSION = 1;

    // Users table
    public static final String TABLE_USERS = "users";
    private static final String COL_USER_ID = "id";
    private static final String COL_USER_NAME = "name";
    private static final String COL_USER_EMAIL = "email";
    private static final String COL_USER_PASSWORD = "password";
    private static final String COL_USER_CREATED = "created_at";

    // Plants table
    public static final String TABLE_PLANTS = "plants";
    private static final String COL_PLANT_ID = "id";
    private static final String COL_PLANT_NAME = "name";
    private static final String COL_PLANT_SPECIES = "species";
    private static final String COL_PLANT_LOCATION = "location";
    private static final String COL_PLANT_SUNLIGHT = "sunlight";
    private static final String COL_PLANT_WATER_DAYS = "watering_days";
    private static final String COL_PLANT_LAST_WATERED = "last_watered_days_ago";
    private static final String COL_PLANT_NOTES = "notes";
    private static final String COL_PLANT_FAVORITE = "is_favorite";

    // Care Logs table
    public static final String TABLE_CARE_LOGS = "care_logs";
    private static final String COL_LOG_ID = "id";
    private static final String COL_LOG_PLANT_ID = "plant_id";
    private static final String COL_LOG_PLANT_NAME = "plant_name";
    private static final String COL_LOG_ACTION = "action_type";
    private static final String COL_LOG_NOTE = "note";
    private static final String COL_LOG_TIMESTAMP = "timestamp";

    public static final String DEMO_EMAIL = "maya@floralog.app";
    public static final String DEMO_PASSWORD = "Flora123!";

    public FloraDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(
                "CREATE TABLE " + TABLE_USERS + " ("
                        + COL_USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                        + COL_USER_NAME + " TEXT NOT NULL, "
                        + COL_USER_EMAIL + " TEXT NOT NULL UNIQUE, "
                        + COL_USER_PASSWORD + " TEXT NOT NULL, "
                        + COL_USER_CREATED + " TEXT NOT NULL)"
        );

        db.execSQL(
                "CREATE TABLE " + TABLE_PLANTS + " ("
                        + COL_PLANT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                        + COL_PLANT_NAME + " TEXT NOT NULL, "
                        + COL_PLANT_SPECIES + " TEXT NOT NULL, "
                        + COL_PLANT_LOCATION + " TEXT NOT NULL, "
                        + COL_PLANT_SUNLIGHT + " TEXT NOT NULL, "
                        + COL_PLANT_WATER_DAYS + " INTEGER NOT NULL DEFAULT 7, "
                        + COL_PLANT_LAST_WATERED + " INTEGER NOT NULL DEFAULT 0, "
                        + COL_PLANT_NOTES + " TEXT, "
                        + COL_PLANT_FAVORITE + " INTEGER NOT NULL DEFAULT 0)"
        );

        db.execSQL(
                "CREATE TABLE " + TABLE_CARE_LOGS + " ("
                        + COL_LOG_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                        + COL_LOG_PLANT_ID + " INTEGER, "
                        + COL_LOG_PLANT_NAME + " TEXT NOT NULL, "
                        + COL_LOG_ACTION + " TEXT NOT NULL, "
                        + COL_LOG_NOTE + " TEXT, "
                        + COL_LOG_TIMESTAMP + " TEXT NOT NULL)"
        );

        seedInitialData(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_CARE_LOGS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_PLANTS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
        onCreate(db);
    }

    private void seedInitialData(SQLiteDatabase db) {
        // Seed demo gardener account
        ContentValues user = new ContentValues();
        user.put(COL_USER_NAME, "Maya Lin");
        user.put(COL_USER_EMAIL, DEMO_EMAIL);
        user.put(COL_USER_PASSWORD, DEMO_PASSWORD);
        user.put(COL_USER_CREATED, "Oct 2026");
        db.insert(TABLE_USERS, null, user);

        // Seed botanical plant catalog
        insertSeedPlant(db, "Monstera Deliciosa", "Swiss Cheese Plant", "Living Room Window", "Bright Indirect", 7, 8, "Wipe dust off broad leaves weekly; rotate pot quarterly.", 1);
        insertSeedPlant(db, "Boston Fern", "Nephrolepis exaltata", "Bathroom Shelf", "Medium Filtered", 3, 4, "Loves steamy humidity; mist fronds every other morning.", 1);
        insertSeedPlant(db, "Peace Lily", "Spathiphyllum wallisii", "Study Desk", "Low to Medium", 5, 5, "Leaves droop slightly when thirsty; bounces back within hours.", 0);
        insertSeedPlant(db, "Snake Plant", "Dracaena trifasciata", "Bedroom Corner", "Low Indirect", 14, 5, "Let soil dry completely between deep waterings.", 1);
        insertSeedPlant(db, "Fiddle Leaf Fig", "Ficus lyrata", "Sunroom Arch", "Bright Direct AM", 7, 3, "Avoid cold drafts; consistent weekly watering schedule.", 0);
        insertSeedPlant(db, "String of Pearls", "Curio rowleyanus", "Kitchen Sill", "Bright Sunny", 10, 11, "Bottom-water terracotta pot to keep pearls plump.", 1);
        insertSeedPlant(db, "Rosemary Herb", "Salvia rosmarinus", "Balcony Box", "Full Sun", 4, 2, "Pinch woody tips to encourage bushy fragrant growth.", 0);
        insertSeedPlant(db, "Calathea Orbifolia", "Prayer Plant", "Reading Nook", "Gentle Shade", 6, 7, "Use filtered water to prevent crispy leaf edges.", 0);

        // Seed care history logs
        insertSeedLog(db, 1, "Monstera Deliciosa", "Watered", "Deep soak until drainage saucer filled; new fenestrated leaf unfurling.", "Today • 08:30 AM");
        insertSeedLog(db, 2, "Boston Fern", "Misted", "Light morning mist with filtered water for lush frond tips.", "Yesterday • 06:15 PM");
        insertSeedLog(db, 4, "Snake Plant", "Fertilized", "Half-strength organic liquid houseplant feed.", "2 days ago • 10:00 AM");
        insertSeedLog(db, 5, "Fiddle Leaf Fig", "Rotated", "Turned 90 degrees clockwise for even canopy growth.", "3 days ago • 04:45 PM");
        insertSeedLog(db, 7, "Rosemary Herb", "Pruned", "Harvested two fresh sprigs and trimmed lower stem.", "5 days ago • 09:20 AM");
    }

    private void insertSeedPlant(
            SQLiteDatabase db,
            String name,
            String species,
            String location,
            String sunlight,
            int waterDays,
            int lastWatered,
            String notes,
            int favorite
    ) {
        ContentValues cv = new ContentValues();
        cv.put(COL_PLANT_NAME, name);
        cv.put(COL_PLANT_SPECIES, species);
        cv.put(COL_PLANT_LOCATION, location);
        cv.put(COL_PLANT_SUNLIGHT, sunlight);
        cv.put(COL_PLANT_WATER_DAYS, waterDays);
        cv.put(COL_PLANT_LAST_WATERED, lastWatered);
        cv.put(COL_PLANT_NOTES, notes);
        cv.put(COL_PLANT_FAVORITE, favorite);
        db.insert(TABLE_PLANTS, null, cv);
    }

    private void insertSeedLog(SQLiteDatabase db, long plantId, String plantName, String action, String note, String timestamp) {
        ContentValues cv = new ContentValues();
        cv.put(COL_LOG_PLANT_ID, plantId);
        cv.put(COL_LOG_PLANT_NAME, plantName);
        cv.put(COL_LOG_ACTION, action);
        cv.put(COL_LOG_NOTE, note);
        cv.put(COL_LOG_TIMESTAMP, timestamp);
        db.insert(TABLE_CARE_LOGS, null, cv);
    }

    // ===================== USER AUTH OPERATIONS =====================

    public User authenticateUser(String email, String password) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(
                TABLE_USERS,
                null,
                COL_USER_EMAIL + " = ? AND " + COL_USER_PASSWORD + " = ?",
                new String[]{email.trim().toLowerCase(Locale.US), password},
                null,
                null,
                null
        );
        try {
            if (cursor.moveToFirst()) {
                return readUser(cursor);
            }
            return null;
        } finally {
            cursor.close();
        }
    }

    public boolean isEmailRegistered(String email) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(
                TABLE_USERS,
                new String[]{COL_USER_ID},
                COL_USER_EMAIL + " = ?",
                new String[]{email.trim().toLowerCase(Locale.US)},
                null,
                null,
                null
        );
        try {
            return cursor.moveToFirst();
        } finally {
            cursor.close();
        }
    }

    public User getUserByEmail(String email) {
        if (email == null) return null;
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(
                TABLE_USERS,
                null,
                COL_USER_EMAIL + " = ?",
                new String[]{email.trim().toLowerCase(Locale.US)},
                null,
                null,
                null
        );
        try {
            if (cursor.moveToFirst()) {
                return readUser(cursor);
            }
            return null;
        } finally {
            cursor.close();
        }
    }

    public long registerUser(String name, String email, String password) {
        SQLiteDatabase db = getWritableDatabase();
        String monthYear = new SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(new Date());
        ContentValues cv = new ContentValues();
        cv.put(COL_USER_NAME, name.trim());
        cv.put(COL_USER_EMAIL, email.trim().toLowerCase(Locale.US));
        cv.put(COL_USER_PASSWORD, password);
        cv.put(COL_USER_CREATED, monthYear);
        return db.insert(TABLE_USERS, null, cv);
    }

    public boolean updatePassword(String email, String newPassword) {
        SQLiteDatabase db = getWritableDatabase();
        String normalizedEmail = email.trim().toLowerCase(Locale.US);
        ContentValues cv = new ContentValues();
        cv.put(COL_USER_PASSWORD, newPassword);
        int rows = db.update(TABLE_USERS, cv, COL_USER_EMAIL + " = ?", new String[]{normalizedEmail});
        if (rows == 0) {
            // If user tested Forgot Password with an unregistered email, create a local entry so flow succeeds smoothly
            String fallbackName = normalizedEmail.contains("@")
                    ? normalizedEmail.substring(0, normalizedEmail.indexOf('@'))
                    : "Gardener";
            return registerUser(fallbackName, normalizedEmail, newPassword) != -1;
        }
        return true;
    }

    public boolean updateUserName(String email, String newName) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_USER_NAME, newName.trim());
        return db.update(TABLE_USERS, cv, COL_USER_EMAIL + " = ?", new String[]{email.trim().toLowerCase(Locale.US)}) > 0;
    }

    private User readUser(Cursor cursor) {
        return new User(
                cursor.getLong(cursor.getColumnIndexOrThrow(COL_USER_ID)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_USER_NAME)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_USER_EMAIL)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_USER_PASSWORD)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_USER_CREATED))
        );
    }

    // ===================== PLANT CRUD OPERATIONS =====================

    public List<Plant> getAllPlants(String searchQuery, boolean sortByUrgency) {
        List<Plant> result = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        String selection = null;
        String[] selectionArgs = null;

        if (searchQuery != null && !searchQuery.trim().isEmpty()) {
            String like = "%" + searchQuery.trim() + "%";
            selection = COL_PLANT_NAME + " LIKE ? OR " + COL_PLANT_SPECIES + " LIKE ? OR " + COL_PLANT_LOCATION + " LIKE ?";
            selectionArgs = new String[]{like, like, like};
        }

        String orderBy = sortByUrgency
                ? "(" + COL_PLANT_WATER_DAYS + " - " + COL_PLANT_LAST_WATERED + ") ASC, " + COL_PLANT_NAME + " ASC"
                : COL_PLANT_NAME + " COLLATE NOCASE ASC";

        Cursor cursor = db.query(TABLE_PLANTS, null, selection, selectionArgs, null, null, orderBy);
        try {
            while (cursor.moveToNext()) {
                result.add(readPlant(cursor));
            }
        } finally {
            cursor.close();
        }
        return result;
    }

    public List<Plant> getPlantsByFilter(int filterMode, String searchQuery, boolean sortByUrgency) {
        // filterMode: 0 = ALL, 1 = NEEDS_WATER, 2 = FAVORITES
        List<Plant> all = getAllPlants(searchQuery, sortByUrgency);
        if (filterMode == 0) {
            return all;
        }
        List<Plant> filtered = new ArrayList<>();
        for (Plant plant : all) {
            if (filterMode == 1 && plant.needsWater()) {
                filtered.add(plant);
            } else if (filterMode == 2 && plant.isFavorite()) {
                filtered.add(plant);
            }
        }
        return filtered;
    }

    public long addPlant(String name, String species, String location, String sunlight, int wateringDays, String notes) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_PLANT_NAME, name.trim());
        cv.put(COL_PLANT_SPECIES, species.trim().isEmpty() ? "Houseplant" : species.trim());
        cv.put(COL_PLANT_LOCATION, location.trim().isEmpty() ? "Indoor Shelf" : location.trim());
        cv.put(COL_PLANT_SUNLIGHT, sunlight.trim().isEmpty() ? "Bright Indirect" : sunlight.trim());
        cv.put(COL_PLANT_WATER_DAYS, Math.max(1, wateringDays));
        cv.put(COL_PLANT_LAST_WATERED, 0);
        cv.put(COL_PLANT_NOTES, notes != null ? notes.trim() : "");
        cv.put(COL_PLANT_FAVORITE, 0);
        long id = db.insert(TABLE_PLANTS, null, cv);
        if (id != -1) {
            addCareLog(id, name.trim(), "Added", "Joined the conservatory in " + cv.getAsString(COL_PLANT_LOCATION) + ".");
        }
        return id;
    }

    public boolean updatePlant(long plantId, String name, String species, String location, String sunlight, int wateringDays, String notes) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_PLANT_NAME, name.trim());
        cv.put(COL_PLANT_SPECIES, species.trim().isEmpty() ? "Houseplant" : species.trim());
        cv.put(COL_PLANT_LOCATION, location.trim().isEmpty() ? "Indoor Shelf" : location.trim());
        cv.put(COL_PLANT_SUNLIGHT, sunlight.trim().isEmpty() ? "Bright Indirect" : sunlight.trim());
        cv.put(COL_PLANT_WATER_DAYS, Math.max(1, wateringDays));
        cv.put(COL_PLANT_NOTES, notes != null ? notes.trim() : "");
        return db.update(TABLE_PLANTS, cv, COL_PLANT_ID + " = ?", new String[]{String.valueOf(plantId)}) > 0;
    }

    public boolean markPlantWatered(Plant plant) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_PLANT_LAST_WATERED, 0);
        int rows = db.update(TABLE_PLANTS, cv, COL_PLANT_ID + " = ?", new String[]{String.valueOf(plant.getId())});
        if (rows > 0) {
            addCareLog(plant.getId(), plant.getName(), "Watered", "Refreshed soil moisture (" + plant.getLocation() + ").");
            return true;
        }
        return false;
    }

    public int waterAllDuePlants() {
        List<Plant> duePlants = getPlantsByFilter(1, "", true);
        int count = 0;
        for (Plant p : duePlants) {
            if (markPlantWatered(p)) {
                count++;
            }
        }
        return count;
    }

    public boolean togglePlantFavorite(long plantId, boolean newFavoriteState) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_PLANT_FAVORITE, newFavoriteState ? 1 : 0);
        return db.update(TABLE_PLANTS, cv, COL_PLANT_ID + " = ?", new String[]{String.valueOf(plantId)}) > 0;
    }

    public boolean deletePlant(long plantId) {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(TABLE_PLANTS, COL_PLANT_ID + " = ?", new String[]{String.valueOf(plantId)}) > 0;
    }

    private Plant readPlant(Cursor cursor) {
        return new Plant(
                cursor.getLong(cursor.getColumnIndexOrThrow(COL_PLANT_ID)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_PLANT_NAME)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_PLANT_SPECIES)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_PLANT_LOCATION)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_PLANT_SUNLIGHT)),
                cursor.getInt(cursor.getColumnIndexOrThrow(COL_PLANT_WATER_DAYS)),
                cursor.getInt(cursor.getColumnIndexOrThrow(COL_PLANT_LAST_WATERED)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_PLANT_NOTES)),
                cursor.getInt(cursor.getColumnIndexOrThrow(COL_PLANT_FAVORITE)) == 1
        );
    }

    // ===================== CARE LOG CRUD OPERATIONS =====================

    public List<CareLog> getAllCareLogs() {
        List<CareLog> logs = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_CARE_LOGS, null, null, null, null, null, COL_LOG_ID + " DESC");
        try {
            while (cursor.moveToNext()) {
                logs.add(new CareLog(
                        cursor.getLong(cursor.getColumnIndexOrThrow(COL_LOG_ID)),
                        cursor.getLong(cursor.getColumnIndexOrThrow(COL_LOG_PLANT_ID)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_LOG_PLANT_NAME)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_LOG_ACTION)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_LOG_NOTE)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_LOG_TIMESTAMP))
                ));
            }
        } finally {
            cursor.close();
        }
        return logs;
    }

    public long addCareLog(long plantId, String plantName, String actionType, String note) {
        SQLiteDatabase db = getWritableDatabase();
        String now = new SimpleDateFormat("MMM d • hh:mm a", Locale.getDefault()).format(new Date());
        ContentValues cv = new ContentValues();
        cv.put(COL_LOG_PLANT_ID, plantId);
        cv.put(COL_LOG_PLANT_NAME, plantName.trim());
        cv.put(COL_LOG_ACTION, actionType.trim().isEmpty() ? "Watered" : actionType.trim());
        cv.put(COL_LOG_NOTE, note != null ? note.trim() : "");
        cv.put(COL_LOG_TIMESTAMP, now);
        return db.insert(TABLE_CARE_LOGS, null, cv);
    }

    public boolean updateCareLog(long logId, String plantName, String actionType, String note) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_LOG_PLANT_NAME, plantName.trim());
        cv.put(COL_LOG_ACTION, actionType.trim());
        cv.put(COL_LOG_NOTE, note != null ? note.trim() : "");
        return db.update(TABLE_CARE_LOGS, cv, COL_LOG_ID + " = ?", new String[]{String.valueOf(logId)}) > 0;
    }

    public boolean deleteCareLog(long logId) {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(TABLE_CARE_LOGS, COL_LOG_ID + " = ?", new String[]{String.valueOf(logId)}) > 0;
    }

    // ===================== SUMMARY COUNTS =====================

    public int getTotalPlantCount() {
        return getAllPlants("", false).size();
    }

    public int getDueWaterPlantCount() {
        return getPlantsByFilter(1, "", false).size();
    }

    public int getFavoritePlantCount() {
        return getPlantsByFilter(2, "", false).size();
    }

    public int getCareLogCount() {
        return getAllCareLogs().size();
    }
}
