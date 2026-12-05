
package com.example.smart_ai_translator;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class LearningHubActivity extends AppCompatActivity {

    // Dashboard navigation.
    private Button btnLearningBack;

    // Dashboard statistics.
    private TextView txtWordsCount;
    private TextView txtQuizCount;
    private TextView txtLessonsCount;

    // Our existing Vocabulary SQLite database.
    private VocabularyDbHelper vocabularyDb;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);

        // STEP 1: Load the Learning Hub XML.
        setContentView(R.layout.activity_learning_hub);

        // STEP 2: Connect Java to the XML elements.
        btnLearningBack = findViewById(R.id.btn_learning_back);

        txtWordsCount = findViewById(R.id.txt_words_count);
        txtQuizCount = findViewById(R.id.txt_quiz_count);
        txtLessonsCount = findViewById(R.id.txt_lessons_count);

        // STEP 3: Initialize the existing vocabulary database.
        vocabularyDb = new VocabularyDbHelper(this);

        // STEP 4: Back button returns to Home.
        btnLearningBack.setOnClickListener(v -> {
            finish();
        });

        // STEP 5: Open Vocabulary Learning.
        findViewById(R.id.card_vocabulary).setOnClickListener(v -> {

            Intent intent = new Intent(
                    LearningHubActivity.this,
                    VocabularyActivity.class
            );

            startActivity(intent);
        });

        // STEP 6: Other statistics remain zero until
        // their real database features are implemented.
        txtQuizCount.setText("0");
        txtLessonsCount.setText("0");

        // STEP 7: Keep content clear of system bars.
        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main),
                (view, insets) -> {

                    Insets bars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    view.setPadding(
                            bars.left,
                            bars.top,
                            bars.right,
                            bars.bottom
                    );

                    return insets;
                }
        );
    }

    // STEP 8: Refresh statistics when this screen appears.
    @Override
    protected void onResume() {
        super.onResume();

        updateLearningStatistics();
    }

    // STEP 9: Read the real number of saved vocabulary words.
    private void updateLearningStatistics() {

        if (vocabularyDb != null) {

            long savedWords = vocabularyDb.getWordCount();

            txtWordsCount.setText(
                    String.valueOf(savedWords)
            );
        }
    }

    // STEP 10: Close the database helper when finished.
    @Override
    protected void onDestroy() {

        if (vocabularyDb != null) {
            vocabularyDb.close();
        }

        super.onDestroy();
    }
}
