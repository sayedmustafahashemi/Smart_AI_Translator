
package com.example.smart_ai_translator;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class VocabularyDbHelper extends SQLiteOpenHelper {

    // Database name and version.
    private static final String DATABASE_NAME = "learning_hub.db";
    private static final int DATABASE_VERSION = 1;

    // Table name.
    public static final String TABLE_VOCABULARY = "vocabulary";

    // Column names.
    public static final String COL_ID = "id";
    public static final String COL_SOURCE = "source_text";
    public static final String COL_TRANSLATION = "translated_text";
    public static final String COL_SOURCE_LANG = "source_language";
    public static final String COL_TARGET_LANG = "target_language";

    public static final String COL_WORD_TYPE = "word_type";
    public static final String COL_GRAMMAR = "grammar_notes";
    public static final String COL_EXAMPLE = "example_sentence";
    public static final String COL_EXAMPLE_TRANSLATION =
            "example_translation";

    public static final String COL_REVIEW_LEVEL = "review_level";
    public static final String COL_NEXT_REVIEW = "next_review_at";
    public static final String COL_CORRECT = "correct_count";
    public static final String COL_WRONG = "wrong_count";
    public static final String COL_CREATED_AT = "created_at";

    // Constructor: connects this helper to the database.
    public VocabularyDbHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    // Runs automatically the first time the database is created.
    @Override
    public void onCreate(SQLiteDatabase db) {

        String createTable =
                "CREATE TABLE " + TABLE_VOCABULARY + " (" +
                        COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        COL_SOURCE + " TEXT NOT NULL, " +
                        COL_TRANSLATION + " TEXT NOT NULL, " +
                        COL_SOURCE_LANG + " TEXT NOT NULL, " +
                        COL_TARGET_LANG + " TEXT NOT NULL, " +
                        COL_WORD_TYPE + " TEXT, " +
                        COL_GRAMMAR + " TEXT, " +
                        COL_EXAMPLE + " TEXT, " +
                        COL_EXAMPLE_TRANSLATION + " TEXT, " +
                        COL_REVIEW_LEVEL + " INTEGER DEFAULT 0, " +
                        COL_NEXT_REVIEW + " INTEGER DEFAULT 0, " +
                        COL_CORRECT + " INTEGER DEFAULT 0, " +
                        COL_WRONG + " INTEGER DEFAULT 0, " +
                        COL_CREATED_AT + " INTEGER NOT NULL" +
                        ")";

        db.execSQL(createTable);
    }

    // Future changes must use a migration to preserve saved data.
    @Override
    public void onUpgrade(
            SQLiteDatabase db,
            int oldVersion,
            int newVersion
    ) {
        // Version 1: no migration is needed yet.
        // Do not delete the table when adding new features.
    }

    // Save a vocabulary word and its available learning information.
    public long saveWord(
            String sourceText,
            String translatedText,
            String sourceLanguage,
            String targetLanguage,
            String wordType,
            String grammarNotes,
            String exampleSentence,
            String exampleTranslation
    ) {

        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put(COL_SOURCE, sourceText);
        values.put(COL_TRANSLATION, translatedText);
        values.put(COL_SOURCE_LANG, sourceLanguage);
        values.put(COL_TARGET_LANG, targetLanguage);

        values.put(COL_WORD_TYPE, wordType);
        values.put(COL_GRAMMAR, grammarNotes);
        values.put(COL_EXAMPLE, exampleSentence);
        values.put(COL_EXAMPLE_TRANSLATION, exampleTranslation);

        // A newly saved word starts at review level zero.
        values.put(COL_REVIEW_LEVEL, 0);
        values.put(COL_NEXT_REVIEW, 0);
        values.put(COL_CORRECT, 0);
        values.put(COL_WRONG, 0);

        // Store the time the word was saved.
        values.put(
                COL_CREATED_AT,
                System.currentTimeMillis()
        );

        // Returns the new row ID, or -1 if insertion fails.
        return db.insert(
                TABLE_VOCABULARY,
                null,
                values
        );
    }

    // Retrieve saved vocabulary, newest first.
    public Cursor getAllWords() {

        SQLiteDatabase db = getReadableDatabase();

        return db.query(
                TABLE_VOCABULARY,
                null,
                null,
                null,
                null,
                null,
                COL_CREATED_AT + " DESC, " + COL_ID + " DESC"
        );

        // The caller must close the returned Cursor.
    }

    // Count the number of saved words.
    public long getWordCount() {

        SQLiteDatabase db = getReadableDatabase();

        return DatabaseUtils.queryNumEntries(
                db,
                TABLE_VOCABULARY
        );
    }

    // Delete a vocabulary word using its unique ID.
    public boolean deleteWord(long wordId) {

        SQLiteDatabase db = getWritableDatabase();

        int deletedRows = db.delete(
                TABLE_VOCABULARY,
                COL_ID + "=?",
                new String[]{String.valueOf(wordId)}
        );

        return deletedRows > 0;
    }


    // ----------------------------------------
    // UPDATE AN EXISTING VOCABULARY WORD
    // ----------------------------------------

    public boolean updateWord(
            long wordId,
            String sourceText,
            String translatedText
    ) {

        SQLiteDatabase db = getWritableDatabase();

        // Read the original saved word before updating.
        String oldWord;

        try (Cursor cursor = db.query(
                TABLE_VOCABULARY,
                new String[]{COL_SOURCE},
                COL_ID + "=?",
                new String[]{String.valueOf(wordId)},
                null,
                null,
                null
        )) {

            if (!cursor.moveToFirst()) {
                return false;
            }

            oldWord = cursor.getString(0);
        }

        ContentValues values = new ContentValues();

        // Update the word and its translation.
        values.put(COL_SOURCE, sourceText);
        values.put(COL_TRANSLATION, translatedText);

        // If the original word changed, its previous
        // grammar and examples may no longer be correct.
        boolean wordChanged = !oldWord.trim()
                .equalsIgnoreCase(sourceText.trim());

        if (wordChanged) {

            values.putNull(COL_WORD_TYPE);
            values.putNull(COL_GRAMMAR);
            values.putNull(COL_EXAMPLE);
            values.putNull(COL_EXAMPLE_TRANSLATION);
        }

        // Update only the selected vocabulary record.
        int updatedRows = db.update(
                TABLE_VOCABULARY,
                values,
                COL_ID + "=?",
                new String[]{String.valueOf(wordId)}
        );

        return updatedRows > 0;
    }


    public boolean updateWordWithDetails(
            long wordId,
            String sourceText,
            String translatedText,
            String wordType,
            String grammarNotes,
            String exampleSentence,
            String exampleTranslation
    ) {
        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();

        // Update the word and its translation.
        values.put(COL_SOURCE, sourceText);
        values.put(COL_TRANSLATION, translatedText);

        // Update the learning information together.
        values.put(COL_WORD_TYPE, wordType);
        values.put(COL_GRAMMAR, grammarNotes);
        values.put(COL_EXAMPLE, exampleSentence);
        values.put(COL_EXAMPLE_TRANSLATION, exampleTranslation);

        int updatedRows = db.update(
                TABLE_VOCABULARY,
                values,
                COL_ID + "=?",
                new String[]{String.valueOf(wordId)}
        );

        return updatedRows > 0;
    }




}
