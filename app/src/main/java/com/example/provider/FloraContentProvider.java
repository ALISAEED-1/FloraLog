package com.example.provider;

import android.content.ContentProvider;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.UriMatcher;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.data.FloraDatabaseHelper;

/**
 * Assignment 4 - Internal ContentProvider backed by FloraLog's SQLite database.
 * Exposes structured CRUD URIs for offline plants and care logs while remaining
 * private to the app (android:exported="false").
 */
public class FloraContentProvider extends ContentProvider {

    public static final String AUTHORITY = "com.aistudio.floralog.kpvntq.provider";
    public static final Uri BASE_CONTENT_URI = Uri.parse("content://" + AUTHORITY);

    public static final String PATH_PLANTS = "plants";
    public static final String PATH_CARE_LOGS = "care_logs";

    public static final Uri CONTENT_URI_PLANTS = BASE_CONTENT_URI.buildUpon().appendPath(PATH_PLANTS).build();
    public static final Uri CONTENT_URI_CARE_LOGS = BASE_CONTENT_URI.buildUpon().appendPath(PATH_CARE_LOGS).build();

    private static final int CODE_PLANTS = 100;
    private static final int CODE_PLANT_ID = 101;
    private static final int CODE_CARE_LOGS = 200;
    private static final int CODE_CARE_LOG_ID = 201;

    private static final UriMatcher URI_MATCHER = new UriMatcher(UriMatcher.NO_MATCH);

    static {
        URI_MATCHER.addURI(AUTHORITY, PATH_PLANTS, CODE_PLANTS);
        URI_MATCHER.addURI(AUTHORITY, PATH_PLANTS + "/#", CODE_PLANT_ID);
        URI_MATCHER.addURI(AUTHORITY, PATH_CARE_LOGS, CODE_CARE_LOGS);
        URI_MATCHER.addURI(AUTHORITY, PATH_CARE_LOGS + "/#", CODE_CARE_LOG_ID);
    }

    private FloraDatabaseHelper dbHelper;

    @Override
    public boolean onCreate() {
        dbHelper = new FloraDatabaseHelper(getContext());
        return true;
    }

    @Nullable
    @Override
    public Cursor query(
            @NonNull Uri uri,
            @Nullable String[] projection,
            @Nullable String selection,
            @Nullable String[] selectionArgs,
            @Nullable String sortOrder
    ) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor;
        switch (URI_MATCHER.match(uri)) {
            case CODE_PLANTS:
                cursor = db.query(FloraDatabaseHelper.TABLE_PLANTS, projection, selection, selectionArgs, null, null, sortOrder);
                break;
            case CODE_PLANT_ID:
                cursor = db.query(
                        FloraDatabaseHelper.TABLE_PLANTS,
                        projection,
                        "id = ?",
                        new String[]{String.valueOf(ContentUris.parseId(uri))},
                        null,
                        null,
                        sortOrder
                );
                break;
            case CODE_CARE_LOGS:
                cursor = db.query(FloraDatabaseHelper.TABLE_CARE_LOGS, projection, selection, selectionArgs, null, null, sortOrder);
                break;
            case CODE_CARE_LOG_ID:
                cursor = db.query(
                        FloraDatabaseHelper.TABLE_CARE_LOGS,
                        projection,
                        "id = ?",
                        new String[]{String.valueOf(ContentUris.parseId(uri))},
                        null,
                        null,
                        sortOrder
                );
                break;
            default:
                throw new IllegalArgumentException("Unknown URI: " + uri);
        }
        if (getContext() != null) {
            cursor.setNotificationUri(getContext().getContentResolver(), uri);
        }
        return cursor;
    }

    @Nullable
    @Override
    public Uri insert(@NonNull Uri uri, @Nullable ContentValues values) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long id;
        Uri returnUri;
        switch (URI_MATCHER.match(uri)) {
            case CODE_PLANTS:
                id = db.insert(FloraDatabaseHelper.TABLE_PLANTS, null, values);
                returnUri = ContentUris.withAppendedId(CONTENT_URI_PLANTS, id);
                break;
            case CODE_CARE_LOGS:
                id = db.insert(FloraDatabaseHelper.TABLE_CARE_LOGS, null, values);
                returnUri = ContentUris.withAppendedId(CONTENT_URI_CARE_LOGS, id);
                break;
            default:
                throw new IllegalArgumentException("Insert not supported for URI: " + uri);
        }
        if (id > 0 && getContext() != null) {
            getContext().getContentResolver().notifyChange(uri, null);
        }
        return id > 0 ? returnUri : null;
    }

    @Override
    public int update(
            @NonNull Uri uri,
            @Nullable ContentValues values,
            @Nullable String selection,
            @Nullable String[] selectionArgs
    ) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        int rows;
        switch (URI_MATCHER.match(uri)) {
            case CODE_PLANTS:
                rows = db.update(FloraDatabaseHelper.TABLE_PLANTS, values, selection, selectionArgs);
                break;
            case CODE_PLANT_ID:
                rows = db.update(
                        FloraDatabaseHelper.TABLE_PLANTS,
                        values,
                        "id = ?",
                        new String[]{String.valueOf(ContentUris.parseId(uri))}
                );
                break;
            case CODE_CARE_LOGS:
                rows = db.update(FloraDatabaseHelper.TABLE_CARE_LOGS, values, selection, selectionArgs);
                break;
            case CODE_CARE_LOG_ID:
                rows = db.update(
                        FloraDatabaseHelper.TABLE_CARE_LOGS,
                        values,
                        "id = ?",
                        new String[]{String.valueOf(ContentUris.parseId(uri))}
                );
                break;
            default:
                throw new IllegalArgumentException("Update not supported for URI: " + uri);
        }
        if (rows > 0 && getContext() != null) {
            getContext().getContentResolver().notifyChange(uri, null);
        }
        return rows;
    }

    @Override
    public int delete(@NonNull Uri uri, @Nullable String selection, @Nullable String[] selectionArgs) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        int rows;
        switch (URI_MATCHER.match(uri)) {
            case CODE_PLANTS:
                rows = db.delete(FloraDatabaseHelper.TABLE_PLANTS, selection, selectionArgs);
                break;
            case CODE_PLANT_ID:
                rows = db.delete(
                        FloraDatabaseHelper.TABLE_PLANTS,
                        "id = ?",
                        new String[]{String.valueOf(ContentUris.parseId(uri))}
                );
                break;
            case CODE_CARE_LOGS:
                rows = db.delete(FloraDatabaseHelper.TABLE_CARE_LOGS, selection, selectionArgs);
                break;
            case CODE_CARE_LOG_ID:
                rows = db.delete(
                        FloraDatabaseHelper.TABLE_CARE_LOGS,
                        "id = ?",
                        new String[]{String.valueOf(ContentUris.parseId(uri))}
                );
                break;
            default:
                throw new IllegalArgumentException("Delete not supported for URI: " + uri);
        }
        if (rows > 0 && getContext() != null) {
            getContext().getContentResolver().notifyChange(uri, null);
        }
        return rows;
    }

    @Nullable
    @Override
    public String getType(@NonNull Uri uri) {
        switch (URI_MATCHER.match(uri)) {
            case CODE_PLANTS:
                return "vnd.android.cursor.dir/vnd." + AUTHORITY + "." + PATH_PLANTS;
            case CODE_PLANT_ID:
                return "vnd.android.cursor.item/vnd." + AUTHORITY + "." + PATH_PLANTS;
            case CODE_CARE_LOGS:
                return "vnd.android.cursor.dir/vnd." + AUTHORITY + "." + PATH_CARE_LOGS;
            case CODE_CARE_LOG_ID:
                return "vnd.android.cursor.item/vnd." + AUTHORITY + "." + PATH_CARE_LOGS;
            default:
                throw new IllegalArgumentException("Unknown URI: " + uri);
        }
    }
}
