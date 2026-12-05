
package com.example.smart_ai_translator;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class camera_transIntroActivity extends AppCompatActivity {

    Button btnBackCamera, btnNextCamera, btnSkip;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_camera_trans_intro);

        // Initialize buttons.
        btnBackCamera = findViewById(R.id.btn_back_camera);
        btnNextCamera = findViewById(R.id.btn_next_camera);
        btnSkip = findViewById(R.id.btn_skip_intro);

        // BACK: Return to Voice Introduction.
        btnBackCamera.setOnClickListener(v -> {
            finish();
        });

        // NEXT: Open Vocabulary Learning Introduction.
        btnNextCamera.setOnClickListener(v -> {
            Intent intent = new Intent(
                    camera_transIntroActivity.this,
                    conversation_IntroActivity.class
            );

            startActivity(intent);
        });

        // SKIP: Go directly to Home.
        btnSkip.setOnClickListener(v -> {
            Intent intent = new Intent(
                    camera_transIntroActivity.this,
                    HomeActivity.class
            );

            // Remove previous introduction pages.
            intent.addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK |
                            Intent.FLAG_ACTIVITY_CLEAR_TASK
            );

            startActivity(intent);
        });

        // Handle system-bar padding.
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
    }
}
