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
import android.content.Intent;
import android.widget.Button;


public class HomeActivity extends AppCompatActivity {
    Button btn_txtHome,btn_voice_home,btn_camera_home,btn_conversation_home,btn_assistant_home,btn_history_home;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_home);



        btn_txtHome = findViewById(R.id.btn_txtHome);
        btn_voice_home = findViewById(R.id.btn_voice_home);
        btn_camera_home = findViewById(R.id.btn_camera_home);
        btn_conversation_home = findViewById(R.id.btn_conversation_home);
        btn_assistant_home = findViewById(R.id.btn_assistant_home);
        btn_history_home = findViewById(R.id.btn_history_home);

        btn_history_home.setOnClickListener(v -> {
            Intent intent = new Intent(
                    HomeActivity.this,
                    HistoryActivity.class
            );
            startActivity(intent);
        });

        btn_txtHome.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(HomeActivity.this,txt_translationActivity.class);
                startActivity(intent);
            }
        });



        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }
}