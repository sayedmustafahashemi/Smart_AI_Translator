package com.example.smart_ai_translator;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import android.graphics.Color;
import android.os.Bundle;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;
import android.content.Intent;
import android.os.Build;
import android.speech.RecognizerIntent;
import android.speech.RecognitionSupport;
import android.speech.RecognitionSupportCallback;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import java.util.ArrayList;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.speech.RecognitionSupport;
import android.speech.RecognitionSupportCallback;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Locale;
import android.util.Log;



public class VoiceTranslationActivity extends AppCompatActivity {

    private TextToSpeech textToSpeech;
    private SpeechRecognizer languageChecker;

    private TextView voiceStatus;
    private TextView recognizedText;
    private TextView translatedText;

    private Spinner fromSpinner;
    private Spinner toSpinner;

    private Button microphoneButton;

    // Keep the recognized sentence if Android requests network permission.
    private String pendingText;
    private String pendingSource;
    private String pendingTarget;


    // Request local network permission on Android 17 when necessary.
    private final ActivityResultLauncher<String> networkPermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    granted -> {

                        if (granted && pendingText != null) {

                            // Continue the translation after permission is granted.
                            translateSpeech(
                                    pendingText,
                                    pendingSource,
                                    pendingTarget
                            );

                        } else {
                            voiceStatus.setText(
                                    "Local network access is required for translation."
                            );
                            microphoneButton.setEnabled(true);
                        }

                        pendingText = null;
                        pendingSource = null;
                        pendingTarget = null;
                    }
            );


    // Receive recognized speech from Google's speech input screen.
    private final ActivityResultLauncher<Intent> speechLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {

                        if (result.getResultCode() != Activity.RESULT_OK
                                || result.getData() == null) {

                            voiceStatus.setText(
                                    "Speech was cancelled or not recognized."
                            );
                            return;
                        }

                        ArrayList<String> words =
                                result.getData().getStringArrayListExtra(
                                        RecognizerIntent.EXTRA_RESULTS
                                );

                        if (words == null || words.isEmpty()) {
                            voiceStatus.setText("No speech detected.");
                            return;
                        }

                        // Get the recognized English sentence.
                        String spokenText = words.get(0).trim();

                        if (spokenText.isEmpty()) {
                            voiceStatus.setText("No speech detected.");
                            return;
                        }

                        // Display the recognized speech.
                        recognizedText.setText(spokenText);

                        // Read the selected languages.
                        String sourceLanguage =
                                fromSpinner.getSelectedItem().toString();

                        String targetLanguage =
                                toSpinner.getSelectedItem().toString();

                        // Do not translate between identical languages.
                        if (sourceLanguage.equals(targetLanguage)) {
                            translatedText.setText(
                                    "Please select two different languages."
                            );
                            voiceStatus.setText("Select different languages.");
                            return;
                        }

                        // NEW: Send the recognized text to our existing AI.
                        translateSpeech(
                                spokenText,
                                sourceLanguage,
                                targetLanguage
                        );
                    }
            );


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_voice_translation);

        // Connect Java variables to the existing XML.
        Button backButton = findViewById(R.id.btn_back_voice);

        microphoneButton = findViewById(R.id.btn_start_voice);

        fromSpinner = findViewById(R.id.spinner_voice_from);
        toSpinner = findViewById(R.id.spinner_voice_to);

        voiceStatus = findViewById(R.id.txt_voice_status);

        recognizedText = findViewById(R.id.txt_recognized_speech);
        translatedText = findViewById(R.id.txt_voice_translation);

        Button playButton =
                findViewById(R.id.btn_play_translation);

        // Playback will be implemented separately.
        playButton.setEnabled(false);

        // Back button.
        backButton.setOnClickListener(v -> finish());


        // -----------------------------------------
        // LANGUAGE SPINNERS — EXISTING FUNCTIONALITY
        // -----------------------------------------

        String[] languages = {"English", "Dari", "Pashto"};

        ArrayAdapter<String> adapter = new ArrayAdapter<String>(
                this,
                android.R.layout.simple_spinner_item,
                languages
        ) {

            @Override
            public View getView(
                    int position,
                    View convertView,
                    ViewGroup parent
            ) {
                TextView view = (TextView) super.getView(
                        position, convertView, parent
                );

                view.setTextColor(Color.WHITE);
                return view;
            }

            @Override
            public View getDropDownView(
                    int position,
                    View convertView,
                    ViewGroup parent
            ) {
                TextView view = (TextView) super.getDropDownView(
                        position, convertView, parent
                );

                view.setTextColor(Color.WHITE);

                view.setBackgroundColor(
                        Color.parseColor("#162238")
                );

                return view;
            }
        };

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        fromSpinner.setAdapter(adapter);
        toSpinner.setAdapter(adapter);

        // English → Dari by default.
        toSpinner.setSelection(1);


        // -----------------------------------------
        // CHECK SPEECH RECOGNITION CAPABILITIES
        // -----------------------------------------

        boolean recognitionAvailable =
                SpeechRecognizer.isRecognitionAvailable(this);

        if (recognitionAvailable && Build.VERSION.SDK_INT >= 33) {

            recognizedText.setText(
                    "Checking recognition languages..."
            );

            Intent supportIntent = new Intent(
                    RecognizerIntent.ACTION_RECOGNIZE_SPEECH
            );

            supportIntent.putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            );

            try {

                languageChecker =
                        SpeechRecognizer.createSpeechRecognizer(this);

                languageChecker.checkRecognitionSupport(
                        supportIntent,
                        getMainExecutor(),
                        new RecognitionSupportCallback() {

                            @Override
                            public void onSupportResult(
                                    RecognitionSupport support
                            ) {

                                // Display the recognizer's reported languages.
                                recognizedText.setText(
                                        "Installed on device:\n" +
                                                support.getInstalledOnDeviceLanguages() +
                                                "\n\nOnline languages:\n" +
                                                support.getOnlineLanguages() +
                                                "\n\nAvailable for download:\n" +
                                                support.getSupportedOnDeviceLanguages()
                                );
                            }

                            @Override
                            public void onError(int error) {

                                recognizedText.setText(
                                        "Language support check unavailable. Code: "
                                                + error
                                );
                            }
                        }
                );

            } catch (Exception e) {

                recognizedText.setText(
                        "Could not check recognition languages: "
                                + e.getMessage()
                );
            }
        }


        // -----------------------------------------
        // MICROPHONE — EXISTING WORKING FUNCTIONALITY
        // -----------------------------------------

        microphoneButton.setOnClickListener(v -> {

            String sourceLanguage =
                    fromSpinner.getSelectedItem().toString();

            String targetLanguage =
                    toSpinner.getSelectedItem().toString();

            if (sourceLanguage.equals(targetLanguage)) {
                voiceStatus.setText(
                        "Please select two different languages."
                );
                return;
            }

            // Only English recognition was verified on this emulator.
            if (!sourceLanguage.equals("English")) {

                voiceStatus.setText(
                        "Dari and Pashto speech recognition are not available yet."
                );

                return;
            }

            Intent speechIntent = new Intent(
                    RecognizerIntent.ACTION_RECOGNIZE_SPEECH
            );

            speechIntent.putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            );

            speechIntent.putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE,
                    "en-US"
            );

            try {

                // Open the same Google microphone that already worked.
                speechLauncher.launch(speechIntent);

            } catch (ActivityNotFoundException e) {

                voiceStatus.setText(
                        "No compatible speech input application is installed."
                );
            }
        });


        // -----------------------------------------
        // TEXT-TO-SPEECH CAPABILITY CHECK
        // -----------------------------------------

        voiceStatus.setText("Checking speech capabilities...");

        textToSpeech = new TextToSpeech(this, result -> {

            String recognitionMessage = recognitionAvailable
                    ? "Speech recognition service: Available"
                    : "Speech recognition service: Not available";

            if (result != TextToSpeech.SUCCESS) {

                voiceStatus.setText(
                        recognitionMessage +
                                "\nText-to-speech engine: Unavailable"
                );

                return;
            }

            String english = checkTtsLanguage(
                    Locale.forLanguageTag("en-US")
            );

            String dari = checkTtsLanguage(
                    Locale.forLanguageTag("prs-AF")
            );

            String afghanPersian = checkTtsLanguage(
                    Locale.forLanguageTag("fa-AF")
            );

            String pashto = checkTtsLanguage(
                    Locale.forLanguageTag("ps-AF")
            );

            voiceStatus.setText(
                    recognitionMessage +
                            "\nTTS English: " + english +
                            "\nTTS Dari (prs-AF): " + dari +
                            "\nTTS Persian Afghanistan (fa-AF): " + afghanPersian +
                            "\nTTS Pashto: " + pashto
            );
        });

    } // End of onCreate()


    // -----------------------------------------
    // NEW: TRANSLATE RECOGNIZED SPEECH
    // -----------------------------------------

    private void translateSpeech(
            String spokenText,
            String sourceLanguage,
            String targetLanguage
    ) {

        // Android 17 requires permission for local network access.
        if (Build.VERSION.SDK_INT >= 37 &&
                checkSelfPermission(
                        "android.permission.ACCESS_LOCAL_NETWORK"
                ) != PackageManager.PERMISSION_GRANTED) {

            // Store the sentence until the user grants permission.
            pendingText = spokenText;
            pendingSource = sourceLanguage;
            pendingTarget = targetLanguage;

            voiceStatus.setText(
                    "Please allow local network access."
            );

            networkPermissionLauncher.launch(
                    "android.permission.ACCESS_LOCAL_NETWORK"
            );

            return;
        }

        // Disable the microphone while translating.
        microphoneButton.setEnabled(false);

        voiceStatus.setText("Translating with AI...");
        translatedText.setText("Translating...");

        // Keep network operations off the main UI thread.
        new Thread(() -> {

            HttpURLConnection connection = null;

            try {

                // 10.0.2.2 connects the emulator to our laptop.
                URL url = new URL(
                        "http://10.0.2.2:8000/translate"
                );

                connection =
                        (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("POST");

                connection.setRequestProperty(
                        "Content-Type",
                        "application/json; charset=UTF-8"
                );

                connection.setConnectTimeout(10000);
                connection.setReadTimeout(60000);
                connection.setDoOutput(true);


                // Send the exact JSON expected by FastAPI.
                JSONObject request = new JSONObject();

                request.put("text", spokenText);
                request.put("source_language", sourceLanguage);
                request.put("target_language", targetLanguage);

                try (OutputStream output =
                             connection.getOutputStream()) {

                    output.write(
                            request.toString().getBytes(
                                    StandardCharsets.UTF_8
                            )
                    );
                }


                int responseCode = connection.getResponseCode();

                if (responseCode != 200) {
                    throw new Exception(
                            "Server error: HTTP " + responseCode
                    );
                }


                // Read the translation returned by our Python backend.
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

                JSONObject jsonResponse =
                        new JSONObject(response.toString());

                String resultText =
                        jsonResponse.getString("translated_text");


// Save successful voice translations to SQLite.
// This runs on the existing background thread.
                TranslationHistoryDbHelper historyDb =
                        new TranslationHistoryDbHelper(getApplicationContext());

                try {
                    long savedId = historyDb.saveTranslation(
                            sourceLanguage,
                            targetLanguage,
                            spokenText,
                            resultText
                    );

                    if (savedId == -1) {
                        Log.w("VoiceHistory", "Translation was not saved");
                    }

                } catch (Exception e) {
                    // A history error must not interrupt translation.
                    Log.e("VoiceHistory", "Database error", e);

                } finally {
                    // Release the database helper.
                    historyDb.close();
                }



                // Display the real AI translation.
                runOnUiThread(() -> {

                    translatedText.setText(resultText);

                    voiceStatus.setText("Translation completed.");

                    microphoneButton.setEnabled(true);
                });

            } catch (Exception e) {

                String errorMessage = e.getMessage();

                runOnUiThread(() -> {

                    translatedText.setText(
                            "Translation failed.\n" + errorMessage
                    );

                    voiceStatus.setText(
                            "Could not connect to the translation server."
                    );

                    microphoneButton.setEnabled(true);
                });

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }

        }).start();

    } // End of translateSpeech()


    // Check whether the installed TTS engine supports a language.
    private String checkTtsLanguage(Locale locale) {

        if (textToSpeech == null) {
            return "Unknown";
        }

        int result = textToSpeech.isLanguageAvailable(locale);

        if (result == TextToSpeech.LANG_COUNTRY_AVAILABLE ||
                result == TextToSpeech.LANG_COUNTRY_VAR_AVAILABLE) {

            return "Language and region supported";
        }

        if (result == TextToSpeech.LANG_AVAILABLE) {
            return "Language supported; region unconfirmed";
        }

        return "Unavailable";
    }


    @Override
    protected void onDestroy() {

        // Release the existing speech services.
        if (textToSpeech != null) {
            textToSpeech.shutdown();
        }

        if (languageChecker != null) {
            languageChecker.destroy();
        }

        super.onDestroy();
    }
}