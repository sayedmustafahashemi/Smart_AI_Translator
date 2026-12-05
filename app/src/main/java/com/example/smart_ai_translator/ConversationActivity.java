package com.example.smart_ai_translator;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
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



public class ConversationActivity extends AppCompatActivity {

    private Spinner spinnerA, spinnerB;
    private EditText inputA, inputB;
    private Button sendA, sendB;
    private TextView status, emptyMessage;
    private LinearLayout messageContainer;
    private ScrollView messageScroll;

    // Keep the pending message if Android requests permission.
    private String pendingText;
    private boolean pendingPersonA;

    // Handle Android 17 local network permission.
    private final ActivityResultLauncher<String> permissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    granted -> {

                        if (granted && pendingText != null) {
                            sendMessage(pendingText, pendingPersonA);
                        } else {
                            status.setText(
                                    "Local network permission is required."
                            );
                        }

                        pendingText = null;
                    }
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_conversation);

        // Connect Java with existing XML views.
        Button backButton = findViewById(R.id.btn_back_conversation);

        spinnerA = findViewById(R.id.spinner_conversation_a);
        spinnerB = findViewById(R.id.spinner_conversation_b);

        inputA = findViewById(R.id.edit_message_a);
        inputB = findViewById(R.id.edit_message_b);

        sendA = findViewById(R.id.btn_send_a);
        sendB = findViewById(R.id.btn_send_b);

        status = findViewById(R.id.txt_conversation_status);
        emptyMessage = findViewById(R.id.txt_conversation_empty);

        messageContainer = findViewById(R.id.conversation_messages);
        messageScroll = findViewById(R.id.scroll_conversation);

        // Return to Home.
        backButton.setOnClickListener(v -> finish());

        // -----------------------------------------
        // LANGUAGE SELECTION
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

        spinnerA.setAdapter(adapter);
        spinnerB.setAdapter(adapter);

        // Default conversation: English ↔ Dari.
        spinnerA.setSelection(0);
        spinnerB.setSelection(1);

        // Person A sends a message.
        sendA.setOnClickListener(v -> {

            String message = inputA.getText().toString().trim();

            sendMessage(message, true);
        });

        // Person B sends a message.
        sendB.setOnClickListener(v -> {

            String message = inputB.getText().toString().trim();

            sendMessage(message, false);
        });
    }

    // -----------------------------------------
    // SEND A MESSAGE FOR TRANSLATION
    // -----------------------------------------

    private void sendMessage(String message, boolean isPersonA) {

        // Prevent empty messages.
        if (message.isEmpty()) {
            status.setText("Please type a message.");
            return;
        }

        String languageA = spinnerA.getSelectedItem().toString();
        String languageB = spinnerB.getSelectedItem().toString();

        // Both people must use different languages.
        if (languageA.equals(languageB)) {
            status.setText("Please select two different languages.");
            return;
        }

        // Check Android 17 local network permission.
        if (Build.VERSION.SDK_INT >= 37 &&
                checkSelfPermission(
                        "android.permission.ACCESS_LOCAL_NETWORK"
                ) != PackageManager.PERMISSION_GRANTED) {

            pendingText = message;
            pendingPersonA = isPersonA;

            permissionLauncher.launch(
                    "android.permission.ACCESS_LOCAL_NETWORK"
            );

            return;
        }

        // Choose the translation direction automatically.
        String sourceLanguage = isPersonA ? languageA : languageB;
        String targetLanguage = isPersonA ? languageB : languageA;

        // Prevent repeated requests while translating.
        sendA.setEnabled(false);
        sendB.setEnabled(false);

        status.setText("Translating...");

        // Networking must run outside the Android UI thread.
        new Thread(() -> {

            HttpURLConnection connection = null;

            try {

                // Emulator connects to our existing Python FastAPI server.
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

                // Prepare the request expected by NLLB backend.
                JSONObject request = new JSONObject();

                request.put("text", message);
                request.put("source_language", sourceLanguage);
                request.put("target_language", targetLanguage);

                // Send the user's message to FastAPI.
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

                // Read the AI translation.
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

                String translation =
                        jsonResponse.getString("translated_text");

                // Update the conversation on the Android UI thread.
                runOnUiThread(() -> {

                    addConversationMessage(
                            message,
                            translation,
                            sourceLanguage,
                            targetLanguage,
                            isPersonA
                    );

                    // Clear only the sender's input after success.
                    if (isPersonA) {
                        inputA.setText("");
                    } else {
                        inputB.setText("");
                    }

                    status.setText("Translation completed.");

                    sendA.setEnabled(true);
                    sendB.setEnabled(true);
                });

            } catch (Exception e) {

                String errorMessage = e.getMessage();

                runOnUiThread(() -> {

                    // Preserve the input so the user can retry.
                    status.setText(
                            "Translation failed: " + errorMessage
                    );

                    sendA.setEnabled(true);
                    sendB.setEnabled(true);
                });

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }

        }).start();
    }

    // -----------------------------------------
    // DISPLAY CONVERSATION MESSAGES
    // -----------------------------------------

    private void addConversationMessage(
            String original,
            String translated,
            String source,
            String target,
            boolean isPersonA
    ) {

        // Hide the empty-conversation message.
        emptyMessage.setVisibility(View.GONE);

        // Main message card.
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);

        card.setPadding(
                dp(14), dp(12), dp(14), dp(12)
        );

        // Different colors distinguish Person A and Person B.
        GradientDrawable background = new GradientDrawable();

        background.setColor(
                Color.parseColor(
                        isPersonA ? "#162238" : "#1E3A5F"
                )
        );

        background.setCornerRadius(dp(14));

        card.setBackground(background);

        // Align Person A on the left, Person B on the right.
        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        cardParams.gravity = isPersonA
                ? Gravity.START
                : Gravity.END;

        cardParams.bottomMargin = dp(12);


// Limit the conversation card width to 300dp.
        cardParams.width = dp(300);

// Apply the layout parameters to the card.
        card.setLayoutParams(cardParams);


        // Show who sent the message and in which language.
        TextView sender = createText(
                (isPersonA ? "PERSON A" : "PERSON B")
                        + " · " + source,
                "#38BDF8",
                12
        );

        card.addView(sender);

        // Display original text.
        TextView originalView = createText(
                original,
                "#F8FAFC",
                16
        );

        originalView.setPadding(0, dp(8), 0, dp(10));
        card.addView(originalView);

        // Indicate the target language.
        TextView targetLabel = createText(
                "TRANSLATED TO " + target.toUpperCase(),
                "#94A3B8",
                11
        );

        card.addView(targetLabel);

        // Display the NLLB translation.
        TextView translationView = createText(
                translated,
                "#F8FAFC",
                16
        );

        translationView.setPadding(0, dp(6), 0, 0);
        card.addView(translationView);

        messageContainer.addView(card);

        // Automatically scroll to the latest message.
        messageScroll.post(() ->
                messageScroll.fullScroll(View.FOCUS_DOWN)
        );
    }

    // Reusable text component for conversation cards.
    private TextView createText(
            String value,
            String color,
            int size
    ) {

        TextView textView = new TextView(this);

        textView.setText(value);
        textView.setTextSize(size);
        textView.setTextColor(Color.parseColor(color));

        textView.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);
        textView.setTextIsSelectable(true);

        return textView;
    }

    // Convert dp to pixels.
    private int dp(int value) {
        return Math.round(
                value * getResources().getDisplayMetrics().density
        );
    }
}