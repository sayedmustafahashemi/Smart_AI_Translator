
package com.example.smart_ai_translator;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class conversation_IntroActivity extends AppCompatActivity {

    Button btnBackConversation, btnNextConversation, btnSkip;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);

        // Vocabulary introduction uses our existing layout name.
        setContentView(R.layout.activity_conversation_intro);

        // Initialize buttons.
        btnBackConversation =
                findViewById(R.id.btn_back_conversation);

        btnNextConversation =
                findViewById(R.id.btn_next_conversation);

        btnSkip =
                findViewById(R.id.btn_skip_intro);

        // BACK: Return to Voice Introduction.
        btnBackConversation.setOnClickListener(v -> {
            finish();
        });

        // NEXT: Open Home (existing behavior).
        btnNextConversation.setOnClickListener(v -> {

            Intent intent = new Intent(
                    conversation_IntroActivity.this,
                    HomeActivity.class
            );

            startActivity(intent);
        });

        // SKIP: Open Home and remove introduction pages.
        btnSkip.setOnClickListener(v -> {

            Intent intent = new Intent(
                    conversation_IntroActivity.this,
                    HomeActivity.class
            );

            intent.addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK |
                            Intent.FLAG_ACTIVITY_CLEAR_TASK
            );

            startActivity(intent);
        });

        // Keep the system-bar padding.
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
}
