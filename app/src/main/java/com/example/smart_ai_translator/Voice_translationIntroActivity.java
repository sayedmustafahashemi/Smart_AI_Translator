package com.example.smart_ai_translator;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import android.content.Intent;

public class Voice_translationIntroActivity extends AppCompatActivity {

    Button btnBackVoice, btnNextVoice;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);

        setContentView(R.layout.activity_voice_translation_intro);


        btnBackVoice = findViewById(R.id.btn_back_voice);
        btnNextVoice = findViewById(R.id.btn_next_voice);


        btnBackVoice.setOnClickListener(v -> {
            finish();
        });


        btnNextVoice.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(Voice_translationIntroActivity.this,camera_transIntroActivity.class);
                startActivity(intent);
            }
        });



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
