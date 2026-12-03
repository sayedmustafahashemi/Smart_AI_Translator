package com.example.smart_ai_translator;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.text.DateFormat;
import java.util.Date;

public class HistoryActivity extends AppCompatActivity {
    Button btn_back_history;

    private TranslationHistoryDbHelper historyDb;
    private LinearLayout historyContainer;
    private TextView historyCount, emptyHistory;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_history);

        // Connect the Java variables to our XML views.
        btn_back_history = findViewById(R.id.btn_back_history);
        historyContainer = findViewById(R.id.history_container);
        historyCount = findViewById(R.id.history_count);
        emptyHistory = findViewById(R.id.text_empty_history);

        // Open the same SQLite database used by Text Translation.
        historyDb = new TranslationHistoryDbHelper(this);

        // Return to the previous screen.
        btn_back_history.setOnClickListener(v -> finish());

        // Preserve XML padding while accounting for system bars.
        View root = findViewById(R.id.main);

        int left = root.getPaddingLeft();
        int top = root.getPaddingTop();
        int right = root.getPaddingRight();
        int bottom = root.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars()
            );

            v.setPadding(
                    left + bars.left,
                    top + bars.top,
                    right + bars.right,
                    bottom + bars.bottom
            );

            return insets;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();

        // Refresh records whenever this screen is opened.
        loadHistory();
    }

    private void loadHistory() {

        // Remove previously displayed records.
        historyContainer.removeAllViews();

        try (Cursor cursor = historyDb.getHistory()) {

            int total = cursor.getCount();
            historyCount.setText("Saved translations: " + total);

            // Show the empty message if there are no records.
            emptyHistory.setVisibility(
                    total == 0 ? View.VISIBLE : View.GONE
            );

            // Locate the required SQLite columns.
            int sourceIndex = cursor.getColumnIndexOrThrow(
                    "source_language"
            );
            int targetIndex = cursor.getColumnIndexOrThrow(
                    "target_language"
            );
            int originalIndex = cursor.getColumnIndexOrThrow(
                    "original_text"
            );
            int translatedIndex = cursor.getColumnIndexOrThrow(
                    "translated_text"
            );
            int dateIndex = cursor.getColumnIndexOrThrow(
                    "created_at"
            );

            // Read each saved translation.
            while (cursor.moveToNext()) {

                String source = cursor.getString(sourceIndex);
                String target = cursor.getString(targetIndex);
                String original = cursor.getString(originalIndex);
                String translated = cursor.getString(translatedIndex);
                long savedAt = cursor.getLong(dateIndex);

                // Display the record as a styled card.
                addHistoryCard(
                        source, target, original, translated, savedAt
                );
            }

        } catch (Exception e) {

            // Report database errors without crashing the screen.
            Log.e("TranslationHistory", "Cannot read history", e);
            historyCount.setText("History unavailable");
            emptyHistory.setText("Unable to load translations.");
            emptyHistory.setVisibility(View.VISIBLE);
        }
    }

    private void addHistoryCard(
            String source,
            String target,
            String original,
            String translated,
            long savedAt
    ) {

        // Create a card with our Midnight Navy colors.
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(14), dp(16), dp(14));

        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.parseColor("#162238"));
        background.setCornerRadius(dp(14));

        card.setBackground(background);

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        cardParams.bottomMargin = dp(12);
        card.setLayoutParams(cardParams);

        // Show the translation direction.
        TextView languages = createText(
                source + " → " + target,
                "#38BDF8",
                14
        );
        languages.setTypeface(null, Typeface.BOLD);
        card.addView(languages);

        // Show the original sentence.
        TextView originalView = createText(
                original,
                "#F8FAFC",
                16
        );
        originalView.setPadding(0, dp(12), 0, dp(8));
        card.addView(originalView);

        // Show the translated sentence.
        TextView translatedView = createText(
                translated,
                "#F8FAFC",
                16
        );
        card.addView(translatedView);

        // Format and display the saved date.
        String date = DateFormat.getDateTimeInstance(
                DateFormat.SHORT,
                DateFormat.SHORT
        ).format(new Date(savedAt));

        TextView dateView = createText(
                date,
                "#94A3B8",
                12
        );
        dateView.setPadding(0, dp(12), 0, 0);
        card.addView(dateView);

        // Add the completed card to the scrollable list.
        historyContainer.addView(card);
    }

    // Create a reusable TextView for history records.
    private TextView createText(
            String value,
            String color,
            int textSize
    ) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(textSize);
        view.setTextColor(Color.parseColor(color));
        return view;
    }

    // Convert density-independent pixels into screen pixels.
    private int dp(int value) {
        return Math.round(
                value * getResources().getDisplayMetrics().density
        );
    }

    @Override
    protected void onDestroy() {
        // Close the database helper when the screen is destroyed.
        historyDb.close();
        super.onDestroy();
    }
}