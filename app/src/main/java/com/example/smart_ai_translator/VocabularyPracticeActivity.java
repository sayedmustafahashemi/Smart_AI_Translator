
package com.example.smart_ai_translator;

import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;

public class VocabularyPracticeActivity extends AppCompatActivity {

    private VocabularyDbHelper dbHelper;

    private TextView txtWord, txtTranslation, txtLanguage;
    private TextView txtProgress, txtExample, txtStatus;

    private LinearLayout answerLayout, actionLayout;
    private Button btnReveal;

    private final ArrayList<Flashcard> cards = new ArrayList<>();

    private int totalWords = 0;
    private int rememberedWords = 0;

    // One card contains one saved vocabulary entry.
    private static class Flashcard {
        String word;
        String translation;
        String languagePair;
        String example;
        String exampleTranslation;

        Flashcard(
                String word,
                String translation,
                String languagePair,
                String example,
                String exampleTranslation
        ) {
            this.word = word;
            this.translation = translation;
            this.languagePair = languagePair;
            this.example = example;
            this.exampleTranslation = exampleTranslation;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_vocabulary_practice);

        txtWord = findViewById(R.id.txt_practice_word);
        txtTranslation = findViewById(R.id.txt_practice_translation);
        txtLanguage = findViewById(R.id.txt_practice_language);
        txtProgress = findViewById(R.id.txt_practice_progress);
        txtExample = findViewById(R.id.txt_practice_example);
        txtStatus = findViewById(R.id.txt_practice_status);

        answerLayout = findViewById(R.id.layout_practice_answer);
        actionLayout = findViewById(R.id.layout_practice_actions);

        btnReveal = findViewById(R.id.btn_practice_reveal);

        Button btnAgain = findViewById(R.id.btn_practice_again);
        Button btnRemembered = findViewById(R.id.btn_practice_remembered);
        Button btnBack = findViewById(R.id.btn_practice_back);

        dbHelper = new VocabularyDbHelper(this);

        btnBack.setOnClickListener(v -> finish());

        btnReveal.setOnClickListener(v -> {
            answerLayout.setVisibility(View.VISIBLE);
            actionLayout.setVisibility(View.VISIBLE);
            btnReveal.setVisibility(View.GONE);
            txtStatus.setText("Did you remember correctly?");
        });

        btnAgain.setOnClickListener(v -> {
            if (!cards.isEmpty()) {
                Flashcard card = cards.remove(0);
                cards.add(card);
                showCard();
            }
        });

        btnRemembered.setOnClickListener(v -> {
            if (!cards.isEmpty()) {
                cards.remove(0);
                rememberedWords++;
                showCard();
            }
        });

        loadSavedWords();
        showCard();
    }

    // Read vocabulary directly from our existing SQLite database.
    private void loadSavedWords() {

        cards.clear();

        try (Cursor cursor = dbHelper.getAllWords()) {

            int wordCol = cursor.getColumnIndexOrThrow(
                    VocabularyDbHelper.COL_SOURCE
            );

            int translationCol = cursor.getColumnIndexOrThrow(
                    VocabularyDbHelper.COL_TRANSLATION
            );

            int sourceCol = cursor.getColumnIndexOrThrow(
                    VocabularyDbHelper.COL_SOURCE_LANG
            );

            int targetCol = cursor.getColumnIndexOrThrow(
                    VocabularyDbHelper.COL_TARGET_LANG
            );

            int exampleCol = cursor.getColumnIndexOrThrow(
                    VocabularyDbHelper.COL_EXAMPLE
            );

            int exampleTranslationCol = cursor.getColumnIndexOrThrow(
                    VocabularyDbHelper.COL_EXAMPLE_TRANSLATION
            );

            while (cursor.moveToNext()) {

                String word = cursor.getString(wordCol);
                String translation = cursor.getString(translationCol);

                String pair = cursor.getString(sourceCol)
                        + " → " + cursor.getString(targetCol);

                String example = cursor.getString(exampleCol);
                String exampleTranslation =
                        cursor.getString(exampleTranslationCol);

                cards.add(new Flashcard(
                        word,
                        translation,
                        pair,
                        example,
                        exampleTranslation
                ));
            }
        }

        totalWords = cards.size();
        rememberedWords = 0;
    }

    // Display the next card without revealing its answer.
    private void showCard() {

        answerLayout.setVisibility(View.GONE);
        actionLayout.setVisibility(View.GONE);

        if (cards.isEmpty()) {

            btnReveal.setVisibility(View.GONE);
            txtLanguage.setText("");
            txtTranslation.setText("");
            txtExample.setText("");

            if (totalWords == 0) {
                txtWord.setText("No saved words yet");
                txtProgress.setText("0 vocabulary cards");
                txtStatus.setText(
                        "Save some vocabulary words before practising."
                );
            } else {
                txtWord.setText("Practice complete!");
                txtProgress.setText(
                        "Remembered " + rememberedWords
                                + " of " + totalWords
                );
                txtStatus.setText(
                        "Excellent! You completed this practice session."
                );
            }

            return;
        }

        Flashcard card = cards.get(0);

        txtWord.setText(card.word);
        txtTranslation.setText(card.translation);
        txtLanguage.setText(card.languagePair);

        StringBuilder exampleText = new StringBuilder();

        if (card.example != null && !card.example.isEmpty()) {
            exampleText.append(card.example);
        }

        if (card.exampleTranslation != null
                && !card.exampleTranslation.isEmpty()) {

            if (exampleText.length() > 0) {
                exampleText.append("\n\n");
            }

            exampleText.append(card.exampleTranslation);
        }

        txtExample.setText(exampleText.toString());
        txtExample.setVisibility(
                exampleText.length() > 0 ? View.VISIBLE : View.GONE
        );

        txtProgress.setText(
                "Remembered " + rememberedWords + " of " + totalWords
                        + "  |  Remaining: " + cards.size()
        );

        txtStatus.setText("Remember the meaning before revealing it.");

        btnReveal.setVisibility(View.VISIBLE);
    }

    @Override
    protected void onDestroy() {
        if (dbHelper != null) {
            dbHelper.close();
        }
        super.onDestroy();
    }
}
