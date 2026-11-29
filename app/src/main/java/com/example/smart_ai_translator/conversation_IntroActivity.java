
package com.example.smart_ai_translator;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class conversation_IntroActivity extends AppCompatActivity {

    Button btnBackConversation, btnNextConversation;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_conversation_intro);

        btnBackConversation = findViewById(R.id.btn_back_conversation);
        btnNextConversation = findViewById(R.id.btn_next_conversation);

        btnBackConversation.setOnClickListener(v -> {
            finish();
        });

        btnNextConversation.setOnClickListener(v -> {

            Toast.makeText(
                    conversation_IntroActivity.this,
                    "Next feature coming soon",
                    Toast.LENGTH_SHORT
            ).show();

        });

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }
}
