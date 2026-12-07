package com.example.smart_ai_translator;

import android.annotation.SuppressLint;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import android.content.ContentValues;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

public class CameraTranslationActivity extends AppCompatActivity {

    private ImageView imagePreview;
    private TextView imagePlaceholder, cameraStatus;

    // Keep the selected full-resolution image URI for OCR later.
    private Uri selectedImageUri;
    private Uri pendingCameraUri;

    // Receive a full-resolution photo from Android's camera.
    @SuppressLint("SetTextI18n")
    private final ActivityResultLauncher<Uri> cameraLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.TakePicture(),
                    success -> {

                        if (success && pendingCameraUri != null) {
                            showSelectedImage(pendingCameraUri);
                        } else {
                            // Remove the empty image entry if canceled.
                            if (pendingCameraUri != null) {
                                getContentResolver().delete(
                                        pendingCameraUri, null, null
                                );
                            }
                            cameraStatus.setText("Photo cancelled.");
                        }

                        pendingCameraUri = null;
                    }
            );

    // Open the device's image picker.
    @SuppressLint("SetTextI18n")
    private final ActivityResultLauncher<String> galleryLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.GetContent(),
                    uri -> {

                        if (uri != null) {
                            showSelectedImage(uri);
                        } else {
                            cameraStatus.setText("No image selected.");
                        }
                    }
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_camera_translation);

        // Connect Java components to the existing XML.
        Button backButton = findViewById(R.id.btn_back_camera);
        Button takePhotoButton = findViewById(R.id.btn_take_photo);
        Button chooseImageButton = findViewById(R.id.btn_choose_image);

        imagePreview = findViewById(R.id.img_camera_preview);
        imagePlaceholder = findViewById(R.id.txt_image_placeholder);
        cameraStatus = findViewById(R.id.txt_camera_status);

        Spinner fromSpinner = findViewById(R.id.spinner_camera_from);
        Spinner toSpinner = findViewById(R.id.spinner_camera_to);

        // OCR and translation will be connected in the next stages.
        findViewById(R.id.btn_extract_text).setEnabled(false);
        findViewById(R.id.btn_translate_camera).setEnabled(false);

        // Go back to Home.
        backButton.setOnClickListener(v -> finish());

        // Set up English, Dari and Pashto language selection.
        ArrayAdapter<String> adapter = getStringArrayAdapter();

        fromSpinner.setAdapter(adapter);
        toSpinner.setAdapter(adapter);
        toSpinner.setSelection(1);

        // Restore the image reference after screen recreation.
        if (savedInstanceState != null) {
            String pending = savedInstanceState.getString("pending_photo");
            String selected = savedInstanceState.getString("selected_photo");

            if (pending != null) {
                pendingCameraUri = Uri.parse(pending);
            }

            if (selected != null) {
                showSelectedImage(Uri.parse(selected));
            }
        }

        // TAKE PHOTO BUTTON
        takePhotoButton.setOnClickListener(v -> takePhoto());

        // CHOOSE IMAGE BUTTON
        chooseImageButton.setOnClickListener(v -> galleryLauncher.launch("image/*"));
    }

    @NonNull
    private ArrayAdapter<String> getStringArrayAdapter() {
        String[] languages = {"English", "Dari", "Pashto"};

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                languages
        ) {
            @NonNull
            @Override
            public View getView(
                    int position, View convertView, @NonNull ViewGroup parent
            ) {
                TextView view = (TextView) super.getView(
                        position, convertView, parent
                );
                view.setTextColor(Color.WHITE);
                return view;
            }

            @Override
            public View getDropDownView(
                    int position, View convertView, @NonNull ViewGroup parent
            ) {
                TextView view = (TextView) super.getDropDownView(
                        position, convertView, parent
                );
                view.setTextColor(Color.WHITE);
                view.setBackgroundColor(Color.parseColor("#162238"));
                return view;
            }
        };

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );
        return adapter;
    }

    // Create a location where the camera saves its full-size image.
    @SuppressLint("SetTextI18n")
    private void takePhoto() {
        try {
            ContentValues values = new ContentValues();

            values.put(
                    MediaStore.Images.Media.DISPLAY_NAME,
                    "translator_" + System.currentTimeMillis() + ".jpg"
            );

            values.put(
                    MediaStore.Images.Media.MIME_TYPE,
                    "image/jpeg"
            );

            // Supported on our Android 17 emulator.
            if (Build.VERSION.SDK_INT >= 29) {
                values.put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        Environment.DIRECTORY_PICTURES + "/SmartAITranslator"
                );
            }

            pendingCameraUri = getContentResolver().insert(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    values
            );

            if (pendingCameraUri == null) {
                cameraStatus.setText("Unable to create photo.");
                return;
            }

            // Open the camera and save the image at this URI.
            cameraLauncher.launch(pendingCameraUri);

        } catch (Exception e) {
            cameraStatus.setText("Camera unavailable: " + e.getMessage());
        }
    }

    // Display an image captured by the camera or chosen from storage.
    @SuppressLint("SetTextI18n")
    private void showSelectedImage(Uri uri) {

        selectedImageUri = uri;

        imagePreview.setImageURI(uri);
        imagePlaceholder.setVisibility(View.GONE);

        cameraStatus.setText(
                "Image selected successfully."
        );

        // Keep OCR disabled until text extraction is implemented.
        Toast.makeText(
                this,
                "Image ready for text extraction",
                Toast.LENGTH_SHORT
        ).show();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);

        if (pendingCameraUri != null) {
            outState.putString(
                    "pending_photo", pendingCameraUri.toString()
            );
        }

        if (selectedImageUri != null) {
            outState.putString(
                    "selected_photo", selectedImageUri.toString()
            );
        }
    }
}