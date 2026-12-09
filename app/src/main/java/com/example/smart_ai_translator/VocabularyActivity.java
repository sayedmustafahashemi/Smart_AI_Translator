
package com.example.smart_ai_translator;

import android.annotation.SuppressLint;
import android.content.pm.PackageManager;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class VocabularyActivity extends AppCompatActivity {

    private Button btnSearch;
    private Button btnSave;
    private EditText editWord;
    private Spinner spinnerSource, spinnerTarget;

    private TextView txtStatus, txtOriginal, txtTranslation;
    private TextView txtGrammar, txtExample, txtSavedCount;



    private LinearLayout resultLayout, savedWordsLayout;

    // Our existing SQLite helper.
    private VocabularyDbHelper dbHelper;

    // Store the latest successful translation for saving.
    private String currentWord;
    private String currentTranslation;
    private String currentSource;
    private String currentTarget;

    private String currentWordType;
    private String currentGrammarNotes;
    private String currentExampleSentence;
    private String currentExampleTranslation;


    // Android 17 local network permission.
    @SuppressLint("SetTextI18n")
    private final ActivityResultLauncher<String> networkPermission =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    granted -> {
                        if (granted) {
                            searchVocabulary();
                        } else {
                            txtStatus.setText(
                                    "Local network permission is required."
                            );
                        }
                    }
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_vocabulary);

        // 1. Connect Java with the existing XML.
        // XML controls.
        Button btnBack = findViewById(R.id.btn_vocab_back);
        btnSearch = findViewById(R.id.btn_vocab_search);
        btnSave = findViewById(R.id.btn_vocab_save);

        editWord = findViewById(R.id.edit_vocab_word);

        spinnerSource = findViewById(R.id.spinner_vocab_source);
        spinnerTarget = findViewById(R.id.spinner_vocab_target);

        txtStatus = findViewById(R.id.txt_vocab_status);
        txtOriginal = findViewById(R.id.txt_vocab_original);
        txtTranslation = findViewById(R.id.txt_vocab_translation);

        txtGrammar = findViewById(R.id.txt_vocab_grammar);
        txtExample = findViewById(R.id.txt_vocab_example);

        txtSavedCount = findViewById(R.id.txt_vocab_saved_count);

        resultLayout = findViewById(R.id.layout_vocab_result);
        savedWordsLayout = findViewById(R.id.layout_saved_words);


        // Connect the Practice button from activity_vocabulary.xml.
        Button btnPractice = findViewById(R.id.btn_vocab_practice);

        // Open the Flashcard Practice screen.
        btnPractice.setOnClickListener(v -> {

            Intent intent = new Intent(
                    VocabularyActivity.this,
                    VocabularyPracticeActivity.class
            );

            startActivity(intent);
        });


        // 2. Open our vocabulary database.
        dbHelper = new VocabularyDbHelper(this);

        // Search is available. Save requires a translation first.
        btnSearch.setEnabled(true);
        btnSave.setEnabled(false);

        resultLayout.setVisibility(View.GONE);

        // Grammar and example generation come in later phases.
        txtGrammar.setVisibility(View.GONE);
        txtExample.setVisibility(View.GONE);

        // 3. Back navigation.
        btnBack.setOnClickListener(v -> finish());

        // 4. Configure supported languages.
        ArrayAdapter<String> adapter = getStringArrayAdapter();

        spinnerSource.setAdapter(adapter);
        spinnerTarget.setAdapter(adapter);

        spinnerSource.setSelection(0); // English
        spinnerTarget.setSelection(1); // Dari

        // 5. Search button connects to NLLB.
        btnSearch.setOnClickListener(v -> searchVocabulary());

        // 6. Save button connects to SQLite.
        btnSave.setOnClickListener(v -> reviewAndSaveWord());

        // 7. Keep content clear of system bars.
        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main),
                (v, insets) -> {
                    Insets bars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    v.setPadding(
                            bars.left,
                            bars.top,
                            bars.right,
                            bars.bottom
                    );

                    return insets;
                }
        );
    }

    @NonNull
    private ArrayAdapter<String> getStringArrayAdapter() {
        String[] languages = {"English", "Dari", "Pashto"};

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                languages
        ) {
            @NonNull
            @Override
            public View getView(
                    int position,
                    View convertView,
                    @NonNull ViewGroup parent
            ) {
                TextView textView = (TextView) super.getView(
                        position, convertView, parent
                );
                textView.setTextColor(Color.WHITE);
                return textView;
            }

            @Override
            public View getDropDownView(
                    int position,
                    View convertView,
                    @NonNull ViewGroup parent
            ) {
                TextView textView = (TextView) super.getDropDownView(
                        position, convertView, parent
                );
                textView.setTextColor(Color.WHITE);
                textView.setBackgroundColor(
                        Color.parseColor("#162238")
                );
                return textView;
            }
        };

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );
        return adapter;
    }

    // ----------------------------------------
    // SEARCH WORD USING OUR EXISTING AI
    // ----------------------------------------
    @SuppressLint("SetTextI18n")
    private void searchVocabulary() {



        String word = editWord.getText().toString().trim();

        String source = spinnerSource.getSelectedItem().toString();
        String target = spinnerTarget.getSelectedItem().toString();

        if (word.isEmpty()) {
            txtStatus.setText("Please enter a word.");
            return;
        }

        if (source.equals(target)) {
            txtStatus.setText(
                    "Select two different languages."
            );
            return;
        }

        // Request local network access on Android 17.
        if (Build.VERSION.SDK_INT >= 37 &&
                checkSelfPermission(
                        "android.permission.ACCESS_LOCAL_NETWORK"
                ) != PackageManager.PERMISSION_GRANTED) {

            networkPermission.launch(
                    "android.permission.ACCESS_LOCAL_NETWORK"
            );
            return;
        }

        // Prevent saving an older translation during a new search.
        btnSearch.setEnabled(false);
        btnSave.setEnabled(false);
        resultLayout.setVisibility(View.GONE);


        currentTranslation = null;

// Clear grammar information from the previous search.
        currentWordType = null;
        currentGrammarNotes = null;
        currentExampleSentence = null;
        currentExampleTranslation = null;

        txtStatus.setText("Translating with AI...");


        // Network requests must not run on the UI thread.
        new Thread(() -> {

            HttpURLConnection connection = null;

            try {

                URL url = new URL(
                        "http://10.0.2.2:8000/vocabulary-details"
                );


                connection =
                        (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("POST");
                connection.setDoOutput(true);

                connection.setConnectTimeout(10000);
                connection.setReadTimeout(60000);

                connection.setRequestProperty(
                        "Content-Type",
                        "application/json; charset=UTF-8"
                );

                // Prepare the FastAPI request.
                JSONObject request = new JSONObject();

                request.put("text", word);
                request.put("source_language", source);
                request.put("target_language", target);

                // Send text to NLLB.
                try (OutputStream output =
                             connection.getOutputStream()) {

                    output.write(
                            request.toString().getBytes(
                                    StandardCharsets.UTF_8
                            )
                    );
                }


                JSONObject result = getVocabularyResult(connection);

                String translatedWord = result.getString("translated_text").trim();

                String wordType = readOptionalField(result, "word_type");
                String grammarNotes = readOptionalField(result, "grammar_notes");
                String exampleSentence = readOptionalField(result, "example_sentence");
                String exampleTranslation = readOptionalField(result, "example_translation");


                // Android views must update on the UI thread.
                runOnUiThread(() -> {

                    currentWord = word;
                    currentTranslation = translatedWord;
                    currentSource = source;
                    currentTarget = target;


                    currentWordType = wordType;
                    currentGrammarNotes = grammarNotes;
                    currentExampleSentence = exampleSentence;
                    currentExampleTranslation = exampleTranslation;


                    txtOriginal.setText(word);
                    txtTranslation.setText(translatedWord);

// Display grammatical information.
                    StringBuilder grammarText = new StringBuilder();

                    if (!wordType.isEmpty()) {
                        grammarText.append("Word type: ").append(wordType);
                    }

                    if (!grammarNotes.isEmpty()) {
                        if (grammarText.length() > 0) {
                            grammarText.append("\n\n");
                        }
                        grammarText.append(grammarNotes);
                    }

                    txtGrammar.setText(grammarText);
                    txtGrammar.setVisibility(
                            grammarText.length() > 0 ? View.VISIBLE : View.GONE
                    );

// Display example sentence and its translation.
                    StringBuilder exampleText = new StringBuilder();

                    if (!exampleSentence.isEmpty()) {
                        exampleText.append("Example: ").append(exampleSentence);
                    }

                    if (!exampleTranslation.isEmpty()) {
                        if (exampleText.length() > 0) {
                            exampleText.append("\n\n");
                        }
                        exampleText.append("Translation: ")
                                .append(exampleTranslation);
                    }

                    txtExample.setText(exampleText);
                    txtExample.setVisibility(
                            exampleText.length() > 0 ? View.VISIBLE : View.GONE
                    );

                    resultLayout.setVisibility(View.VISIBLE);






                    btnSave.setEnabled(true);
                    btnSearch.setEnabled(true);

                    txtStatus.setText(
                            "Translation ready. Review before saving."
                    );
                });

            } catch (Exception e) {

                String message = e.getMessage();

                runOnUiThread(() -> {
                    txtStatus.setText(
                            "Translation failed: " + message
                    );
                    btnSearch.setEnabled(true);
                });

            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }

        }).start();
    }


    @NonNull
    private static JSONObject getVocabularyResult(
            HttpURLConnection connection
    ) throws Exception {

        int responseCode = connection.getResponseCode();

        if (responseCode != HttpURLConnection.HTTP_OK) {
            throw new IOException(
                    "Server returned HTTP " + responseCode
            );
        }

        JSONObject result = getJsonObject(connection);

        String translation = result.optString(
                "translated_text", ""
        ).trim();

        if (translation.isEmpty()) {
            throw new IOException("Empty translation received.");
        }

        return result;
    }

    private static String readOptionalField(
            JSONObject result,
            String key
    ) {
        if (result.isNull(key)) {
            return "";
        }

        return result.optString(key, "").trim();
    }


    // ----------------------------------------
    // REVIEW AND SAVE WORD TO SQLITE
    // ----------------------------------------
    @SuppressLint("SetTextI18n")
    private void reviewAndSaveWord() {

        if (currentTranslation == null) {
            txtStatus.setText("Search for a word first.");
            return;
        }

        // NLLB can return different meanings for isolated words.
        // Let the user correct the meaning before saving.
        EditText editMeaning = new EditText(this);

        editMeaning.setText(currentTranslation);
        editMeaning.setTextDirection(
                View.TEXT_DIRECTION_FIRST_STRONG
        );
        editMeaning.setSelectAllOnFocus(true);

        new AlertDialog.Builder(this)
                .setTitle("Review translation")
                .setMessage(
                        "Check the meaning before adding it to your vocabulary."
                )
                .setView(editMeaning)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (dialog, which) -> {

                    String correctedTranslation =
                            editMeaning.getText()
                                    .toString().trim();

                    if (correctedTranslation.isEmpty()) {
                        txtStatus.setText(
                                "Translation cannot be empty."
                        );
                        return;
                    }

                    try {

                        long savedId = dbHelper.saveWord(
                                currentWord,
                                correctedTranslation,
                                currentSource,
                                currentTarget,
                                currentWordType,
                                currentGrammarNotes,
                                currentExampleSentence,
                                currentExampleTranslation
                        );



                        if (savedId == -1) {
                            throw new Exception("Database insert failed.");
                        }

                        currentTranslation = correctedTranslation;
                        txtTranslation.setText(correctedTranslation);

                        // Prevent saving the same result twice.
                        btnSave.setEnabled(false);

                        txtStatus.setText(
                                "Word saved successfully!"
                        );

                        refreshSavedWords();

                    } catch (Exception e) {
                        txtStatus.setText(
                                "Could not save: " + e.getMessage()
                        );
                    }
                })
                .show();
    }

    // ----------------------------------------
    // DISPLAY SAVED VOCABULARY
    // ----------------------------------------
    @SuppressLint("SetTextI18n")
    private void refreshSavedWords() {


        savedWordsLayout.removeAllViews();

        long count = dbHelper.getWordCount();

        txtSavedCount.setText(count + " saved words");

        if (count == 0) {
            TextView empty = createText(
                    "No vocabulary saved yet.",
                    "#94A3B8",
                    13
            );
            savedWordsLayout.addView(empty);
            return;
        }

        // A Cursor reads rows returned by SQLite.
        try (Cursor cursor = dbHelper.getAllWords()) {

            int wordColumn = cursor.getColumnIndexOrThrow(
                    VocabularyDbHelper.COL_SOURCE
            );

            int translationColumn = cursor.getColumnIndexOrThrow(
                    VocabularyDbHelper.COL_TRANSLATION
            );

            int sourceColumn = cursor.getColumnIndexOrThrow(
                    VocabularyDbHelper.COL_SOURCE_LANG
            );

            int targetColumn = cursor.getColumnIndexOrThrow(
                    VocabularyDbHelper.COL_TARGET_LANG
            );

            while (cursor.moveToNext()) {


// Get the unique ID of the saved vocabulary word.
                long wordId = cursor.getLong(
                        cursor.getColumnIndexOrThrow(
                                VocabularyDbHelper.COL_ID
                        )
                );


                String word = cursor.getString(wordColumn);
                String translation = cursor.getString(
                        translationColumn
                );


                String sourceLang = cursor.getString(sourceColumn);
                String targetLang = cursor.getString(targetColumn);

                String pair = sourceLang + " → " + targetLang;


                // Create one entry for every saved word.
                LinearLayout entry = new LinearLayout(this);
                entry.setOrientation(LinearLayout.VERTICAL);
                entry.setPadding(0, dp(8), 0, dp(14));

                entry.addView(createText(
                        pair,
                        "#38BDF8",
                        11
                ));

                entry.addView(createText(
                        word,
                        "#F8FAFC",
                        16
                ));

                entry.addView(createText(
                        translation,
                        "#94A3B8",
                        15
                ));


                String savedWordType = cursor.getString(
                        cursor.getColumnIndexOrThrow(
                                VocabularyDbHelper.COL_WORD_TYPE
                        )
                );

                String savedGrammar = cursor.getString(
                        cursor.getColumnIndexOrThrow(
                                VocabularyDbHelper.COL_GRAMMAR
                        )
                );

                String savedExample = cursor.getString(
                        cursor.getColumnIndexOrThrow(
                                VocabularyDbHelper.COL_EXAMPLE
                        )
                );

                String savedExampleTranslation = cursor.getString(
                        cursor.getColumnIndexOrThrow(
                                VocabularyDbHelper.COL_EXAMPLE_TRANSLATION
                        )
                );

// Display word type.
                if (savedWordType != null && !savedWordType.isEmpty()) {
                    entry.addView(createText(
                            "Word type: " + savedWordType,
                            "#38BDF8",
                            13
                    ));
                }

// Display grammar explanation.
                if (savedGrammar != null && !savedGrammar.isEmpty()) {
                    entry.addView(createText(
                            savedGrammar,
                            "#94A3B8",
                            13
                    ));
                }

// Display original example sentence.
                if (savedExample != null && !savedExample.isEmpty()) {
                    entry.addView(createText(
                            "Example: " + savedExample,
                            "#F8FAFC",
                            13
                    ));
                }

// Display translated example sentence.
                if (savedExampleTranslation != null &&
                        !savedExampleTranslation.isEmpty()) {

                    entry.addView(createText(
                            savedExampleTranslation,
                            "#38BDF8",
                            13
                    ));
                }



// ----------------------------------------
// EDIT SAVED VOCABULARY
// ----------------------------------------

// Create an Edit button for each saved word.
                Button btnEdit = new Button(this);

                btnEdit.setText("Edit Word");
                btnEdit.setAllCaps(false);
                btnEdit.setTextSize(12);
                btnEdit.setTextColor(Color.WHITE);

// Use our Midnight Navy theme.
                btnEdit.setBackgroundTintList(
                        android.content.res.ColorStateList.valueOf(
                                Color.parseColor("#3B82F6")
                        )
                );

// Open an editing dialog when clicked.
                btnEdit.setOnClickListener(v -> {

                    // Container for the two input fields.
                    LinearLayout editLayout = new LinearLayout(this);

                    editLayout.setOrientation(LinearLayout.VERTICAL);

                    editLayout.setPadding(
                            dp(20), dp(10), dp(20), dp(10)
                    );

                    // Original word input.
                    EditText editOriginal = new EditText(this);

                    editOriginal.setHint("Original word");
                    editOriginal.setText(word);
                    editOriginal.setSingleLine(true);

                    editOriginal.setTextDirection(
                            View.TEXT_DIRECTION_FIRST_STRONG
                    );

                    editLayout.addView(editOriginal);

                    // Translation input.
                    EditText editTranslation = new EditText(this);

                    editTranslation.setHint("Translation");
                    editTranslation.setText(translation);
                    editTranslation.setSingleLine(true);

                    editTranslation.setTextDirection(
                            View.TEXT_DIRECTION_FIRST_STRONG
                    );

                    // Add space between both fields.
                    LinearLayout.LayoutParams translationParams =
                            new LinearLayout.LayoutParams(
                                    LinearLayout.LayoutParams.MATCH_PARENT,
                                    LinearLayout.LayoutParams.WRAP_CONTENT
                            );

                    translationParams.topMargin = dp(12);


                    // ----------------------------------------
                    // TRANSLATE THE EDITED WORD USING NLLB
                    // ----------------------------------------

                    Button btnRetranslate = new Button(this);

                    btnRetranslate.setText("Translate New Word");
                    btnRetranslate.setAllCaps(false);
                    btnRetranslate.setTextColor(Color.WHITE);

                    btnRetranslate.setBackgroundTintList(
                            android.content.res.ColorStateList.valueOf(
                                    Color.parseColor("#3B82F6")
                            )
                    );

                    // Add the new button below the translation field.
                    editLayout.addView(btnRetranslate);


                    // Keep the latest vocabulary details from FastAPI.
                    final String[] fetchedWord = {null};
                    final String[] fetchedDetails = new String[4];


                    btnRetranslate.setOnClickListener(v2 -> {

                        // Read the edited original word.
                        String newWord = editOriginal.getText()
                                .toString().trim();

                        if (newWord.isEmpty()) {
                            editOriginal.setError("Enter a word first");
                            return;
                        }


                        // Clear old details before requesting a new word.
                        fetchedWord[0] = null;

                        for (int i = 0; i < fetchedDetails.length; i++) {
                            fetchedDetails[i] = null;
                        }

                        btnRetranslate.setEnabled(false);
                        btnRetranslate.setText("Translating...");

                        // Call our existing Python backend.
                        new Thread(() -> {

                            HttpURLConnection connection = null;

                            try {
                                URL url = new URL(
                                        "http://10.0.2.2:8000/vocabulary-details"
                                );

                                connection = (HttpURLConnection)
                                        url.openConnection();

                                connection.setRequestMethod("POST");
                                connection.setDoOutput(true);
                                connection.setConnectTimeout(10000);
                                connection.setReadTimeout(60000);

                                connection.setRequestProperty(
                                        "Content-Type",
                                        "application/json; charset=UTF-8"
                                );

                                JSONObject request = new JSONObject();

                                request.put("text", newWord);
                                request.put("source_language", sourceLang);
                                request.put("target_language", targetLang);

                                try (OutputStream output =
                                             connection.getOutputStream()) {

                                    output.write(
                                            request.toString().getBytes(
                                                    StandardCharsets.UTF_8
                                            )
                                    );
                                }


                                // Receive the complete vocabulary response.
                                JSONObject result =
                                        getVocabularyResult(connection);

                                String newMeaning = result
                                        .getString("translated_text").trim();

                                String newWordType =
                                        readOptionalField(result, "word_type");

                                String newGrammar =
                                        readOptionalField(result, "grammar_notes");

                                String newExample =
                                        readOptionalField(result, "example_sentence");

                                String newExampleTranslation =
                                        readOptionalField(result, "example_translation");


                                // Show the new meaning in the Edit popup.
                                runOnUiThread(() -> {

                                    if (newWord.equals(
                                            editOriginal.getText()
                                                    .toString().trim()
                                    )) {
                                        editTranslation.setText(newMeaning);
                                        editTranslation.setError(null);

                                        // Remember which word these details belong to.
                                        fetchedWord[0] = newWord;

                                        fetchedDetails[0] = newWordType;
                                        fetchedDetails[1] = newGrammar;
                                        fetchedDetails[2] = newExample;
                                        fetchedDetails[3] = newExampleTranslation;

                                    } else {
                                        editTranslation.setError(
                                                "Word changed. Translate again."
                                        );
                                    }

                                    btnRetranslate.setEnabled(true);
                                    btnRetranslate.setText(
                                            "Translate New Word"
                                    );
                                });

                            } catch (Exception e) {

                                runOnUiThread(() -> {

                                    editTranslation.setError(
                                            "Translation failed. Check backend."
                                    );

                                    btnRetranslate.setEnabled(true);
                                    btnRetranslate.setText("Try Again");
                                });

                            } finally {
                                if (connection != null) {
                                    connection.disconnect();
                                }
                            }

                        }).start();
                    });


                    editLayout.addView(
                            editTranslation,
                            translationParams
                    );

                    // Create the editing popup.
                    AlertDialog dialog = new AlertDialog.Builder(
                            VocabularyActivity.this
                    )
                            .setTitle("Edit Vocabulary")
                            .setView(editLayout)
                            .setNegativeButton("Cancel", null)
                            .setPositiveButton("Save Changes", null)
                            .create();

                    dialog.setOnShowListener(unused -> {

                        // Save changes only when both fields are valid.
                        dialog.getButton(
                                AlertDialog.BUTTON_POSITIVE
                        ).setOnClickListener(click -> {

                            String newWord = editOriginal.getText()
                                    .toString().trim();

                            String newTranslation = editTranslation.getText()
                                    .toString().trim();

                            // Prevent empty values.
                            if (newWord.isEmpty()) {
                                editOriginal.setError(
                                        "Word cannot be empty"
                                );
                                return;
                            }

                            if (newTranslation.isEmpty()) {
                                editTranslation.setError(
                                        "Translation cannot be empty"
                                );
                                return;
                            }


                            // Do not save while FastAPI is still responding.
                            if (!btnRetranslate.isEnabled()) {
                                editTranslation.setError(
                                        "Wait for translation to finish."
                                );
                                return;
                            }

                            boolean updated;

                            // Save all fresh learning information together.
                            if (newWord.equals(fetchedWord[0])) {

                                updated = dbHelper.updateWordWithDetails(
                                        wordId,
                                        newWord,
                                        newTranslation,
                                        fetchedDetails[0],
                                        fetchedDetails[1],
                                        fetchedDetails[2],
                                        fetchedDetails[3]
                                );

                            } else {

                                // Keep manual editing working.
                                updated = dbHelper.updateWord(
                                        wordId,
                                        newWord,
                                        newTranslation
                                );
                            }


                            if (updated) {

                                txtStatus.setText(
                                        "Vocabulary updated successfully!"
                                );

                                // Reload the saved words from SQLite.
                                refreshSavedWords();

                                dialog.dismiss();

                            } else {

                                txtStatus.setText(
                                        "Could not update vocabulary."
                                );
                            }
                        });
                    });

                    dialog.show();
                });

// Display Edit before Delete.
                entry.addView(btnEdit);




// Create a Delete button for this saved word.
                Button btnDelete = new Button(this);

                btnDelete.setText("Delete Word");
                btnDelete.setAllCaps(false);
                btnDelete.setTextSize(12);
                btnDelete.setTextColor(Color.WHITE);

// Match our Midnight Navy theme.
                btnDelete.setBackgroundTintList(
                        android.content.res.ColorStateList.valueOf(
                                Color.parseColor("#334155")
                        )
                );

// Ask for confirmation before deleting.
                btnDelete.setOnClickListener(v -> new AlertDialog.Builder(VocabularyActivity.this)
                        .setTitle("Delete vocabulary?")
                        .setMessage(
                                "Are you sure you want to delete this word?"
                        )
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Delete", (dialog, which) -> {

                            // Delete the selected record from SQLite.
                            boolean deleted = dbHelper.deleteWord(wordId);

                            if (deleted) {
                                txtStatus.setText("Word deleted successfully.");

                                // Refresh the list and word count.
                                refreshSavedWords();
                            } else {
                                txtStatus.setText("Could not delete the word.");
                            }
                        })
                        .show());

// Display the Delete button under the saved word.
                entry.addView(btnDelete);


                savedWordsLayout.addView(entry);
            }
        }
    }

    @NonNull
    private static String getString(HttpURLConnection connection) throws Exception {
        if (connection.getResponseCode() != 200) {
            throw new Exception(
                    "Backend translation failed"
            );
        }

        JSONObject result = getJsonObject(connection);

        String newMeaning = result.getString(
                "translated_text"
        ).trim();

        if (newMeaning.isEmpty()) {
            throw new Exception(
                    "Empty translation received"
            );
        }
        return newMeaning;
    }

    @NonNull
    private static JSONObject getJsonObject(HttpURLConnection connection) throws IOException, JSONException {
        StringBuilder response = new StringBuilder();

        try (BufferedReader reader =
                     new BufferedReader(
                             new InputStreamReader(
                                     connection.getInputStream(),
                                     StandardCharsets.UTF_8
                             )
                     )) {

            String line;

            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
        }

        return new JSONObject(
                response.toString()
        );
    }

    // Reusable TextView for saved words.
    private TextView createText(
            String value,
            String color,
            int size
    ) {
        TextView textView = new TextView(this);
        textView.setText(value);
        textView.setTextSize(size);
        textView.setTextColor(Color.parseColor(color));
        textView.setTextDirection(
                View.TEXT_DIRECTION_FIRST_STRONG
        );
        textView.setPadding(0, dp(3), 0, dp(3));
        return textView;
    }

    // Convert density-independent pixels to screen pixels.
    private int dp(int value) {
        return Math.round(
                value * getResources().getDisplayMetrics().density
        );
    }

    @Override
    protected void onResume() {
        super.onResume();

        // Reload saved words when returning to this screen.
        if (dbHelper != null) {
            refreshSavedWords();
        }
    }

    @Override
    protected void onDestroy() {
        if (dbHelper != null) {
            dbHelper.close();
        }

        super.onDestroy();
    }
}
