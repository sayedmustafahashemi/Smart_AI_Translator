package com.example.smart_ai_translator;


import android.content.Context;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

// Manages our local translation history database.
public class TranslationHistoryDbHelper extends SQLiteOpenHelper {

    // Database name stored inside the Android application.
    private static final String DB_NAME = "translation_history.db";

    // Increase this version when the database structure changes.
    private static final int DB_VERSION = 1;

    // Constructor: connects this helper to the Android application.
    public TranslationHistoryDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    // Runs automatically when the database is first created.
    @Override
    public void onCreate(SQLiteDatabase db) {

        // Create a table to store translated sentences.
        db.execSQL(
                "CREATE TABLE history (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "source_language TEXT NOT NULL, " +
                        "target_language TEXT NOT NULL, " +
                        "original_text TEXT NOT NULL, " +
                        "translated_text TEXT NOT NULL, " +
                        "created_at INTEGER NOT NULL)"
        );
    }

    // Runs when we upgrade the database version.
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // No upgrade is needed for version 1.
        // Future versions should preserve existing history.
    }

    // Save a successfully translated sentence into SQLite.
    public long saveTranslation(
            String source,
            String target,
            String original,
            String translated) {

        // ContentValues holds the information to save.
        ContentValues values = new ContentValues();

        values.put("source_language", source);
        values.put("target_language", target);
        values.put("original_text", original);
        values.put("translated_text", translated);

        // Save the current date and time as milliseconds.
        values.put("created_at", System.currentTimeMillis());

        // Insert the record and return its ID (-1 if unsuccessful).
        return getWritableDatabase().insert("history", null, values);
    }

    // Retrieve saved translations, newest first.
    public Cursor getHistory() {

        return getReadableDatabase().query(
                "history",                 // Table name
                null,                      // All columns
                null,                      // No WHERE condition
                null,                      // No arguments
                null,                      // No grouping
                null,                      // No group filtering
                "created_at DESC, id DESC" // Newest records first
        );
    }
}
