
package com.example.smart_ai_translator;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class Voice_translationIntroActivity extends AppCompatActivity {

    Button btnBackVoice, btnNextVoice, btnSkip;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);

        // Load the Voice Translation introduction layout.
        setContentView(R.layout.activity_voice_translation_intro);

        // Initialize buttons.
        btnBackVoice = findViewById(R.id.btn_back_voice);
        btnNextVoice = findViewById(R.id.btn_next_voice);
        btnSkip = findViewById(R.id.btn_skip_intro);

        // BACK: Return to Text Translation introduction.
        btnBackVoice.setOnClickListener(v -> {
            finish();
        });

        // NEXT: Open Vocabulary Learning introduction.
        btnNextVoice.setOnClickListener(v -> {

            Intent intent = new Intent(
                    Voice_translationIntroActivity.this,
                    camera_transIntroActivity.class
            );

            startActivity(intent);
        });

        // SKIP: Open Home directly.
        btnSkip.setOnClickListener(v -> {

            Intent intent = new Intent(
                    Voice_translationIntroActivity.this,
                    HomeActivity.class
            );

            // Remove previous introduction pages.
            intent.addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK |
                            Intent.FLAG_ACTIVITY_CLEAR_TASK
            );

            startActivity(intent);
        });

        // Preserve the existing system-bar padding.
        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main),
                (view, insets) -> {

                    Insets bars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    int padding = Math.round(
                            24 * getResources()
                                    .getDisplayMetrics().density
                    );

                    view.setPadding(
                            padding + bars.left,
                            padding + bars.top,
                            padding + bars.right,
                            padding + bars.bottom
                    );

                    return insets;
                }
        );
    }
}
