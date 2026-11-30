package com.example.smart_ai_translator;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.view.View;
import android.view.ViewGroup;
import android.graphics.Color;

import android.widget.Button;
import android.widget.Toast;

import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;


public class txt_translationActivity extends AppCompatActivity {
    Button btn_back_translation;
    Button btn_swap_lang;
    Spinner spinnerFrom, spinnerTo;
    EditText edit_input_text;
    Button btn_translate;
    TextView txt_translation_result;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_txt_translation);
        btn_back_translation = findViewById(R.id.btn_back_translation);
        spinnerFrom = findViewById(R.id.spinner_from_language);
        spinnerTo = findViewById(R.id.spinner_to_language);
        btn_swap_lang = findViewById(R.id.btn_swap_lang);
        edit_input_text = findViewById(R.id.edit_input_text);
        btn_translate = findViewById(R.id.btn_translate);

        txt_translation_result = findViewById(R.id.txt_translation_result);

        btn_translate.setOnClickListener(v -> {

            String inputText = edit_input_text.getText().toString().trim();
            String fromLanguage = spinnerFrom.getSelectedItem().toString();
            String toLanguage = spinnerTo.getSelectedItem().toString();

            if (inputText.isEmpty()) {
                edit_input_text.setError("Please enter some text");
                return;
            }

            if (fromLanguage.equals(toLanguage)) {
                txt_translation_result.setText("Please select two different languages.");
                return;
            }

            txt_translation_result.setText(
                    "From: " + fromLanguage +
                            "\nTo: " + toLanguage +
                            "\n\nInput: " + inputText +
                            "\n\nTranslation engine not connected yet."
            );

        });


        btn_swap_lang.setOnClickListener(v -> {

            int fromIndex = spinnerFrom.getSelectedItemPosition();
            int toIndex = spinnerTo.getSelectedItemPosition();

            spinnerFrom.setSelection(toIndex);
            spinnerTo.setSelection(fromIndex);

        });


        btn_swap_lang.setOnClickListener(v -> {

            int fromIndex = spinnerFrom.getSelectedItemPosition();
            int toIndex = spinnerTo.getSelectedItemPosition();

            spinnerFrom.setSelection(toIndex);
            spinnerTo.setSelection(fromIndex);

        });


        Spinner spinnerFrom = findViewById(R.id.spinner_from_language);

        String[] languages = {"English", "Dari", "Pashto"};

        ArrayAdapter<String> adapter = new ArrayAdapter<String>(
                this,
                android.R.layout.simple_spinner_item,
                languages
        ) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView textView = (TextView) super.getView(position, convertView, parent);
                textView.setTextColor(Color.parseColor("#F8FAFC"));
                return textView;
            }

            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                TextView textView = (TextView) super.getDropDownView(position, convertView, parent);
                textView.setTextColor(Color.parseColor("#F8FAFC"));
                textView.setBackgroundColor(Color.parseColor("#162238"));
                return textView;
            }
        };

        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerFrom.setAdapter(adapter);

        Spinner spinnerTo = findViewById(R.id.spinner_to_language);

        spinnerTo.setAdapter(adapter);

        spinnerTo.setSelection(1);

        spinnerFrom.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view,
                                       int position, long id) {

                String selectedLanguage = parent.getItemAtPosition(position).toString();

                Toast.makeText(txt_translationActivity.this,
                        "Selected: " + selectedLanguage,
                        Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {

            }
        });



        btn_back_translation = findViewById(R.id.btn_back_translation);
        btn_back_translation.setOnClickListener(v -> {
            finish();
        });
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }
}