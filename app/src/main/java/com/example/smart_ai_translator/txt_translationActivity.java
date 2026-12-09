
package com.example.smart_ai_translator;

import android.annotation.SuppressLint;
import android.content.pm.PackageManager;
import androidx.appcompat.app.AlertDialog;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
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

import android.content.ClipData;
import android.content.ClipboardManager;



public class txt_translationActivity extends AppCompatActivity {

    Button btn_back_translation;
    Button btn_swap_lang;
    Spinner spinnerFrom, spinnerTo;
    EditText edit_input_text;
    Button btn_translate;
    TextView txt_translation_result;

    // Manages saved translations in the local SQLite database.
    private TranslationHistoryDbHelper historyDb;

    // Tracks whether a successful translation is available to copy.
    private boolean hasValidTranslation = false;


    // Learning controls from our translation XML.
    private Button btnLearnWord;
    private View learningLayout;


    private TextView txtLearnDetails;
    private Button btnSaveLearnedWord;

    // Remember the last successfully translated input.
    private String lastTranslatedWord;
    private String lastSourceLanguage;
    private String lastTargetLanguage;


    // Store the vocabulary details returned by FastAPI.
    private JSONObject learningResponse;

    // Remember which word and language pair the details belong to.
    private String learningWord;
    private String learningSource;
    private String learningTarget;





    @SuppressLint("SetTextI18n")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_txt_translation);

        // Prepare the local translation history database.
        historyDb = new TranslationHistoryDbHelper(this);


        btn_back_translation = findViewById(R.id.btn_back_translation);
        spinnerFrom = findViewById(R.id.spinner_from_language);
        spinnerTo = findViewById(R.id.spinner_to_language);
        btn_swap_lang = findViewById(R.id.btn_swap_lang);
        edit_input_text = findViewById(R.id.edit_input_text);
        btn_translate = findViewById(R.id.btn_translate);
        txt_translation_result = findViewById(R.id.txt_translation_result);

        // Connect the vocabulary learning section.
        btnLearnWord = findViewById(R.id.btn_learn_word);
        learningLayout = findViewById(R.id.layout_word_learning);


        txtLearnDetails = findViewById(R.id.txt_learn_word_details);
        btnSaveLearnedWord = findViewById(R.id.btn_save_learned_word);

// We will connect saving after testing the learning details.
        btnSaveLearnedWord.setVisibility(View.GONE);

// Retrieve vocabulary information when clicked.
        btnLearnWord.setOnClickListener(v -> loadWordLearning());


        // Save reviewed vocabulary details to our existing SQLite database.
        btnSaveLearnedWord.setOnClickListener(v -> saveLearnedWord());



        // Keep learning hidden until translation succeeds.
        btnLearnWord.setVisibility(View.GONE);
        learningLayout.setVisibility(View.GONE);


// Connect the Copy and Clear buttons to our XML layout.
        Button btn_copy_translation = findViewById(R.id.btn_copy_translation);
        Button btn_clear_translation = findViewById(R.id.btn_clear_translation);


// CLEAR BUTTON: Remove input and displayed translation.
        btn_clear_translation.setOnClickListener(v -> {

            // Prevent clearing while an AI request is running.
            if (!btn_translate.isEnabled()) {
                Toast.makeText(this, "Translation in progress", Toast.LENGTH_SHORT).show();
                return;
            }

            // Clear the user's input.
            edit_input_text.setText("");

            // Restore the initial result message.
            txt_translation_result.setText("Your translation will appear here...");

            // Prevent copying the placeholder.
            hasValidTranslation = false;

            learningResponse = null;
            btnSaveLearnedWord.setVisibility(View.GONE);

            lastTranslatedWord = null;


            // Hide the learning section when clearing translation.
            btnLearnWord.setVisibility(View.GONE);
            learningLayout.setVisibility(View.GONE);



            // Hide previous learning information.
            btnLearnWord.setVisibility(View.GONE);
            learningLayout.setVisibility(View.GONE);


            // Existing SQLite history is NOT deleted.
        });


// COPY BUTTON: Copy only a successful translation.
        btn_copy_translation.setOnClickListener(v -> {

            // Do not copy placeholders, errors, or loading messages.
            if (!hasValidTranslation || !btn_translate.isEnabled()) {
                Toast.makeText(this, "No translation to copy", Toast.LENGTH_SHORT).show();
                return;
            }

            // Access Android's clipboard service.
            ClipboardManager clipboard =
                    (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);

            // Copy the actual translated text.
            if (clipboard != null) {
                ClipData clip = ClipData.newPlainText(
                        "Translated text",
                        txt_translation_result.getText().toString()
                );

                clipboard.setPrimaryClip(clip);

                Toast.makeText(this, "Translation copied", Toast.LENGTH_SHORT).show();
            }
        });



        btn_translate.setOnClickListener(v -> {

            String inputText = edit_input_text.getText().toString().trim();
            String fromLanguage = spinnerFrom.getSelectedItem().toString();
            String toLanguage = spinnerTo.getSelectedItem().toString();

            // Prevent translation when the input is empty.
            if (inputText.isEmpty()) {
                edit_input_text.setError("Please enter some text");
                return;
            }

            // Prevent selecting identical source and target languages.
            if (fromLanguage.equals(toLanguage)) {
                txt_translation_result.setText(
                        "Please select two different languages."
                );
                return;
            }

            // Android 17 requires permission to access our local Python server.
            if (Build.VERSION.SDK_INT >= 37 &&
                    checkSelfPermission(
                            "android.permission.ACCESS_LOCAL_NETWORK"
                    ) != PackageManager.PERMISSION_GRANTED) {

                txt_translation_result.setText(
                        "Please allow local network access, then tap Translate again."
                );

                // Ask the user for local network permission.
                requestPermissions(
                        new String[]{
                                "android.permission.ACCESS_LOCAL_NETWORK"
                        },
                        101
                );

                return;
            }

            // Start the real AI translation after permission is granted.
            translateWithAI(inputText, fromLanguage, toLanguage);

        });


        // Swap the selected FROM and TO languages.
        btn_swap_lang.setOnClickListener(v -> {

            int fromIndex = spinnerFrom.getSelectedItemPosition();
            int toIndex = spinnerTo.getSelectedItemPosition();

            spinnerFrom.setSelection(toIndex);
            spinnerTo.setSelection(fromIndex);

        });


        // Define the three languages supported by our application.
        ArrayAdapter<String> adapter = getStringArrayAdapter();

        spinnerFrom.setAdapter(adapter);
        spinnerTo.setAdapter(adapter);

        // Select English to Dari by default.
        spinnerTo.setSelection(1);


        // Show a message when the source language changes.
        spinnerFrom.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id
                    ) {

                        String selectedLanguage = parent
                                .getItemAtPosition(position)
                                .toString();

                        Toast.makeText(
                                txt_translationActivity.this,
                                "Selected: " + selectedLanguage,
                                Toast.LENGTH_SHORT
                        ).show();
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {
                    }
                }
        );


        btn_back_translation.setOnClickListener(v -> finish());


        // Apply system bar insets to the root layout.
        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main),
                (v, insets) -> {

                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    v.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom
                    );

                    return insets;
                }
        );

    } // End of onCreate()

    @NonNull
    private ArrayAdapter<String> getStringArrayAdapter() {
        String[] languages = {"English", "Dari", "Pashto"};

        // Create the language spinner adapter with our dark theme colors.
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

                textView.setTextColor(
                        Color.parseColor("#F8FAFC")
                );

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

                textView.setTextColor(
                        Color.parseColor("#F8FAFC")
                );

                textView.setBackgroundColor(
                        Color.parseColor("#162238")
                );

                return textView;
            }
        };


        // Apply the same adapter to both language spinners.
        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );
        return adapter;
    }


    // Send text to the Python FastAPI server and receive AI translation.
    @SuppressLint("SetTextI18n")
    private void translateWithAI(
            String inputText,
            String fromLanguage,
            String toLanguage
    ) {
// A new translation request has started.
        hasValidTranslation = false;

        lastTranslatedWord = null;
        learningResponse = null;

        btnLearnWord.setVisibility(View.GONE);
        learningLayout.setVisibility(View.GONE);
        btnSaveLearnedWord.setVisibility(View.GONE);
        // Show loading text and disable repeated Translate clicks.
        btn_translate.setEnabled(false);
        txt_translation_result.setText("Translating with AI...");

        // Run networking in a background thread to keep Android responsive.
        new Thread(() -> {

            HttpURLConnection connection = null;

            try {

                // The Android emulator reaches our laptop through 10.0.2.2.
                URL url = new URL(
                        "http://10.0.2.2:8000/translate"
                );

                // Open the connection and configure the HTTP POST request.
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("POST");

                connection.setRequestProperty(
                        "Content-Type",
                        "application/json; charset=UTF-8"
                );

                connection.setConnectTimeout(10000);
                connection.setReadTimeout(60000);
                connection.setDoOutput(true);


                // Create the JSON data expected by our FastAPI backend.
                JSONObject request = new JSONObject();

                request.put("text", inputText);
                request.put("source_language", fromLanguage);
                request.put("target_language", toLanguage);


                // Send the JSON request to Python using UTF-8 encoding.
                try (OutputStream output = connection.getOutputStream()) {

                    output.write(
                            request.toString().getBytes(
                                    StandardCharsets.UTF_8
                            )
                    );

                }


                // Check whether FastAPI returned a successful response.
                String translatedText = getString(connection);


                // ============================================
                // NEW FEATURE: SAVE TRANSLATION TO SQLITE
                // ============================================

                boolean historySaved = false;

                try {

                    // Save only after the AI translation succeeds.
                    // SQLite runs in this background thread,
                    // so it does not block the Android interface.
                    long savedId = historyDb.saveTranslation(
                            fromLanguage,
                            toLanguage,
                            inputText,
                            translatedText
                    );

                    // SQLite returns -1 if insertion fails.
                    historySaved = savedId != -1;

                } catch (Exception dbError) {

                    // A database error must not hide a valid translation.
                    Log.e(
                            "TranslationHistory",
                            "Failed to save translation",
                            dbError
                    );

                }

                // Make this result available inside the UI callback.
                boolean finalHistorySaved = historySaved;

                // ============================================
                // END OF NEW SQLITE CODE
                // ============================================


                // Display the real translation on Android's main UI thread.
                runOnUiThread(() -> {

                    txt_translation_result.setText(translatedText);
                    btn_translate.setEnabled(true);

                    // The AI returned a valid translation, so copying is allowed.
                    hasValidTranslation = true;

                    lastTranslatedWord = inputText;
                    lastSourceLanguage = fromLanguage;
                    lastTargetLanguage = toLanguage;



                    // Learning is available for single English words.
                    boolean canLearn =
                            fromLanguage.equals("English")
                                    && !toLanguage.equals("English")
                                    && inputText.matches("[A-Za-z]+")
                                    && inputText.equals(
                                    edit_input_text.getText()
                                            .toString().trim()
                            )
                                    && fromLanguage.equals(
                                    spinnerFrom.getSelectedItem().toString()
                            )
                                    && toLanguage.equals(
                                    spinnerTo.getSelectedItem().toString()
                            );

                    btnLearnWord.setVisibility(
                            canLearn ? View.VISIBLE : View.GONE
                    );


                    // Warn only if the translation could not be saved.
                    if (!finalHistorySaved) {
                        Toast.makeText(
                                txt_translationActivity.this,
                                "Translation completed, but history was not saved.",
                                Toast.LENGTH_SHORT
                        ).show();
                    }

                });

            } catch (Exception e) {

                // Show a readable message if the server connection fails.
                String errorMessage = e.getMessage();

                runOnUiThread(() -> {

                    txt_translation_result.setText(
                            "Translation failed.\n" + errorMessage
                    );

                    btn_translate.setEnabled(true);

                });

            } finally {

                // Close the network connection after completing the request.
                if (connection != null) {
                    connection.disconnect();
                }

            }

        }).start();

    } // End of translateWithAI()

    @NonNull
    private static String getString(HttpURLConnection connection) throws Exception {
        int responseCode = connection.getResponseCode();

        if (responseCode != 200) {
            throw new Exception(
                    "Server error: HTTP " + responseCode
            );
        }


        // Read the translation response returned by FastAPI.
        JSONObject jsonResponse = getJsonObject(connection);

        return jsonResponse.getString(
                "translated_text"
        );
    }

    @NonNull
    private static JSONObject getJsonObject(HttpURLConnection connection) throws IOException, JSONException {
        StringBuilder response = new StringBuilder();

        try (BufferedReader reader = new BufferedReader(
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


        // Extract the translated text from the JSON response.
        return new JSONObject(
                response.toString()
        );
    }

    private void loadWordLearning() {

        String word = edit_input_text.getText().toString().trim();

        String source = spinnerFrom.getSelectedItem().toString();
        String target = spinnerTo.getSelectedItem().toString();

        // Only support a successfully translated English word.
        if (!hasValidTranslation
                || lastTranslatedWord == null
                || !word.equals(lastTranslatedWord)
                || !source.equals(lastSourceLanguage)
                || !target.equals(lastTargetLanguage)
                || !source.equals("English")
                || !word.matches("[A-Za-z]+")) {

            Toast.makeText(
                    this,
                    "Translate an English word first.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }
        learningResponse = null;
        btnLearnWord.setEnabled(false);
        learningLayout.setVisibility(View.VISIBLE);
        btnSaveLearnedWord.setVisibility(View.GONE);

        txtLearnDetails.setText("Loading learning information...");

        // Do not block Android's main thread.
        new Thread(() -> {

            HttpURLConnection connection = null;

            try {

                URL url = new URL(
                        "http://10.0.2.2:8000/vocabulary-details"
                );

                connection = (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("POST");
                connection.setDoOutput(true);
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(60000);

                connection.setRequestProperty(
                        "Content-Type",
                        "application/json; charset=UTF-8"
                );

                JSONObject request = new JSONObject();

                request.put("text", word);
                request.put("source_language", source);
                request.put("target_language", target);

                try (OutputStream output = connection.getOutputStream()) {
                    output.write(
                            request.toString().getBytes(
                                    StandardCharsets.UTF_8
                            )
                    );
                }

                if (connection.getResponseCode() != 200) {
                    throw new IOException("Vocabulary request failed.");
                }

                JSONObject result = getJsonObject(connection);

                if (!"success".equals(result.optString("status"))) {
                    throw new IOException("Vocabulary lookup failed.");
                }

                String meaning =
                        result.optString("translated_text", "");

                String wordType = result.isNull("word_type")
                        ? "" : result.optString("word_type", "");

                String grammar = result.isNull("grammar_notes")
                        ? "" : result.optString("grammar_notes", "");

                String example = result.isNull("example_sentence")
                        ? "" : result.optString("example_sentence", "");

                String exampleTranslation =
                        result.isNull("example_translation")
                                ? "" : result.optString("example_translation", "");

                StringBuilder details = new StringBuilder();

                details.append("Vocabulary meaning: ")
                        .append(meaning);

                if (!wordType.isEmpty()) {
                    details.append("\n\nWord type: ")
                            .append(wordType);
                }

                if (!grammar.isEmpty()) {
                    details.append("\n\nGrammar:\n")
                            .append(grammar);
                }

                if (!example.isEmpty()) {
                    details.append("\n\nExample:\n")
                            .append(example);
                }

                if (!exampleTranslation.isEmpty()) {
                    details.append("\n\nTranslation:\n")
                            .append(exampleTranslation);
                }

                runOnUiThread(() -> {

                    // Don't display an outdated response.
                    if (lastTranslatedWord == null
                            || !word.equals(lastTranslatedWord)
                            || !word.equals(
                            edit_input_text.getText().toString().trim()
                    )
                            || !source.equals(
                            spinnerFrom.getSelectedItem().toString()
                    )
                            || !target.equals(
                            spinnerTo.getSelectedItem().toString()
                    )) {
                        learningLayout.setVisibility(View.GONE);
                        btnLearnWord.setEnabled(true);
                        return;
                    }


                    // Keep the successful FastAPI response for saving.
                    learningResponse = result;

                    learningWord = word;
                    learningSource = source;
                    learningTarget = target;

                    // Allow the user to review and save this vocabulary entry.
                    btnSaveLearnedWord.setEnabled(true);
                    btnSaveLearnedWord.setVisibility(View.VISIBLE);


                    txtLearnDetails.setText(details.toString());
                    btnLearnWord.setEnabled(true);
                });

            } catch (Exception e) {

                runOnUiThread(() -> {
                    txtLearnDetails.setText(
                            "Could not load learning information. Check FastAPI."
                    );
                    btnLearnWord.setEnabled(true);
                });

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }

        }).start();
    }

    // ----------------------------------------
    // SAVE LEARNED WORD TO SQLITE
    // ----------------------------------------
    private void saveLearnedWord() {

        String currentInput =
                edit_input_text.getText().toString().trim();

        String currentSource =
                spinnerFrom.getSelectedItem().toString();

        String currentTarget =
                spinnerTo.getSelectedItem().toString();

        // 1. Check that the learning information is still valid.
        if (!hasValidTranslation
                || learningResponse == null
                || !currentInput.equals(learningWord)
                || !currentInput.equals(lastTranslatedWord)
                || !currentSource.equals(learningSource)
                || !currentTarget.equals(learningTarget)) {

            Toast.makeText(
                    this,
                    "Please translate and learn this word again.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        // 2. Remember the exact vocabulary response.
        final JSONObject response = learningResponse;
        final String word = learningWord;
        final String source = learningSource;
        final String target = learningTarget;

        String suggestedMeaning = response
                .optString("translated_text", "").trim();

        if (suggestedMeaning.isEmpty()) {
            Toast.makeText(
                    this,
                    "No vocabulary meaning available.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        // 3. Allow the user to review the translation.
        EditText editMeaning = new EditText(this);

        editMeaning.setText(suggestedMeaning);
        editMeaning.setSelectAllOnFocus(true);
        editMeaning.setTextDirection(
                View.TEXT_DIRECTION_FIRST_STRONG
        );

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Save to My Vocabulary")
                .setMessage("Review the meaning before saving.")
                .setView(editMeaning)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", null)
                .create();

        dialog.setOnShowListener(unused -> {

            dialog.getButton(
                    AlertDialog.BUTTON_POSITIVE
            ).setOnClickListener(v -> {

                String correctedMeaning = editMeaning.getText()
                        .toString().trim();

                if (correctedMeaning.isEmpty()) {
                    editMeaning.setError("Meaning cannot be empty");
                    return;
                }

                // Avoid saving details belonging to an older word.
                if (!hasValidTranslation
                        || learningResponse != response
                        || !word.equals(
                        edit_input_text.getText().toString().trim()
                )
                        || !source.equals(
                        spinnerFrom.getSelectedItem().toString()
                )
                        || !target.equals(
                        spinnerTo.getSelectedItem().toString()
                )) {

                    Toast.makeText(
                            this,
                            "Translation changed. Learn the word again.",
                            Toast.LENGTH_SHORT
                    ).show();

                    dialog.dismiss();
                    return;
                }

                // 4. Read the grammar and examples.
                String wordType = response.isNull("word_type")
                        ? null : response.optString("word_type");

                String grammar = response.isNull("grammar_notes")
                        ? null : response.optString("grammar_notes");

                String example = response.isNull("example_sentence")
                        ? null : response.optString("example_sentence");

                String exampleTranslation =
                        response.isNull("example_translation")
                                ? null : response.optString("example_translation");

                // If the meaning changes, avoid attaching
                // potentially unrelated grammar or examples.
                if (!correctedMeaning.equals(suggestedMeaning)) {
                    wordType = null;
                    grammar = null;
                    example = null;
                    exampleTranslation = null;
                }

                // 5. Save using our existing SQLite helper.
                VocabularyDbHelper db =
                        new VocabularyDbHelper(this);

                try {

                    long savedId = db.saveWord(
                            word,
                            correctedMeaning,
                            source,
                            target,
                            wordType,
                            grammar,
                            example,
                            exampleTranslation
                    );

                    if (savedId == -1) {
                        throw new Exception(
                                "Database insertion failed"
                        );
                    }

                    btnSaveLearnedWord.setEnabled(false);

                    Toast.makeText(
                            this,
                            "Word saved to My Vocabulary!",
                            Toast.LENGTH_SHORT
                    ).show();

                    dialog.dismiss();

                } catch (Exception e) {

                    Toast.makeText(
                            this,
                            "Could not save: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();

                } finally {
                    db.close();
                }
            });
        });

        dialog.show();
    }



} // End of txt_translationActivity class
