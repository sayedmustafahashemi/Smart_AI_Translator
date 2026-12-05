package com.example.smart_ai_translator;

import android.annotation.SuppressLint;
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

public class text_tranlationIntroActivity extends AppCompatActivity {
    Button btnBack,btnNext,btn_skip_intro;
    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_text_tranlation_intro);
         btnBack = findViewById(R.id.btn_back);
         btnNext = findViewById(R.id.btn_next);
         btn_skip_intro = findViewById(R.id.btn_skip_intro);


// Skip the remaining introduction pages and open Home.
        Button btnSkip = findViewById(R.id.btn_skip_intro);

        btnSkip.setOnClickListener(v -> {
            Intent intent = new Intent(
                    text_tranlationIntroActivity.this,
                    HomeActivity.class
            );

            intent.addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK |
                            Intent.FLAG_ACTIVITY_CLEAR_TASK
            );

            startActivity(intent);
        });



        btnNext.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(text_tranlationIntroActivity.this,Voice_translationIntroActivity.class);
                startActivity(intent);
            }
        });
        btnBack.setOnClickListener(v -> {
            finish();
        });

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }
}