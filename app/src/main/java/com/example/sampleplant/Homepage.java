package com.example.sampleplant;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.speech.RecognizerIntent;
import android.util.Log;
import android.view.inputmethod.EditorInfo;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Locale;

public class Homepage extends AppCompatActivity {

    private static final int REQUEST_IMAGE_CAPTURE = 1;
    private static final int REQUEST_IMAGE_UPLOAD = 2;
    private static final int REQUEST_VOICE_SEARCH = 3;
    private static final int REQUEST_CAMERA_PERMISSION = 100;

    AutoCompleteTextView searchBar;
    CardView uploadImageCard, captureImageCard, voiceSearchCard,BookmarkCard;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_homepage);

        searchBar = findViewById(R.id.searchBar1);
        uploadImageCard = findViewById(R.id.uploadImageCard1);
        captureImageCard = findViewById(R.id.captureImageCard1);
        voiceSearchCard = findViewById(R.id.voiceSearchCard1);
        BookmarkCard=findViewById(R.id.bookmarkicon);
        BookmarkCard.setOnClickListener(v -> {
            Intent intent = new Intent(Homepage.this, SavedPlantsActivity.class);
            startActivity(intent);
        });
        // One-time migration from details1.txt to SQLite
        migrateToDatabaseIfNeeded();

        // Load plant names from database into the autocomplete suggestions
        loadAutocompleteSuggestions();

        // Upload image
        uploadImageCard.setOnClickListener(v -> {
            Intent uploadIntent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            startActivityForResult(uploadIntent, REQUEST_IMAGE_UPLOAD);
        });

        // Capture image
        captureImageCard.setOnClickListener(v -> {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.CAMERA},
                        REQUEST_CAMERA_PERMISSION);
            } else {
                openCamera();
            }
        });

        // Voice search
        voiceSearchCard.setOnClickListener(v -> {
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());
            intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak the plant name...");

            try {
                startActivityForResult(intent, REQUEST_VOICE_SEARCH);
            } catch (Exception e) {
                Toast.makeText(this, "Voice search not supported", Toast.LENGTH_SHORT).show();
            }
        });

        // Search bar text input
        searchBar.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                String query = searchBar.getText().toString().trim();
                if (!query.isEmpty()) {
                    Intent intent = new Intent(this, SearchResultActivity.class);
                    intent.putExtra("searchText", query);
                    startActivity(intent);
                } else {
                    Toast.makeText(this, "Enter a plant name", Toast.LENGTH_SHORT).show();
                }
                return true;
            }
            return false;
        });
    }

    private void openCamera() {
        Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (takePictureIntent.resolveActivity(getPackageManager()) != null) {
            startActivityForResult(takePictureIntent, REQUEST_IMAGE_CAPTURE);
        } else {
            Toast.makeText(this, "Camera not available", Toast.LENGTH_SHORT).show();
        }
    }

    private void loadAutocompleteSuggestions() {
        ArrayList<String> plantNames = new ArrayList<>();
        PlantDao dao = new PlantDao(this);

        try {
            android.database.Cursor cursor = dao.getAllPlantNames();
            while (cursor.moveToNext()) {
                String name = cursor.getString(0);
                plantNames.add(name);
            }
            cursor.close();
        } catch (Exception e) {
            Log.e("DB", "Failed to load plant names", e);
        } finally {
            dao.close();
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                plantNames
        );

        searchBar.setAdapter(adapter);
        searchBar.setThreshold(1);
    }

    private void migrateToDatabaseIfNeeded() {
        PlantDao dao = new PlantDao(this);
        try {
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(getAssets().open("details1.txt"))
            );
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split("\\|");
                if (parts.length >= 3) {
                    String name = parts[0].trim();
                    String sci = parts[1].trim();
                    String desc = parts[2].trim();
                    String benefits = parts.length > 3 ? parts[3].trim() : "N/A";
                    String usage = parts.length > 4 ? parts[4].trim() : "N/A";
                    String precautions = parts.length > 5 ? parts[5].trim() : "N/A";

                    dao.insertPlant(name, sci, desc, benefits, usage, precautions);
                    Log.d("DB_INSERT", "Inserted: " + name);
                }
            }
            reader.close();
        } catch (IOException e) {
            Log.e("DB", "Error migrating plant data", e);
        } finally {
            dao.close();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode == RESULT_OK && data != null) {
            switch (requestCode) {
                case REQUEST_IMAGE_UPLOAD:
                    Uri selectedImageUri = data.getData();
                    if (selectedImageUri != null) {
                        Intent intent = new Intent(this, MainActivity.class);
                        intent.putExtra("imageUri", selectedImageUri.toString());
                        intent.putExtra("source", "upload");
                        startActivity(intent);
                    } else {
                        Toast.makeText(this, "No image selected", Toast.LENGTH_SHORT).show();
                    }
                    break;

                case REQUEST_IMAGE_CAPTURE:
                    Bundle extras = data.getExtras();
                    if (extras != null) {
                        Bitmap capturedImage = (Bitmap) extras.get("data");
                        MainActivity.bitmapToShow = capturedImage;
                        Intent intent = new Intent(this, CameraResultActivity.class);
                        startActivity(intent);
                    }
                    break;

                case REQUEST_VOICE_SEARCH:
                    ArrayList<String> results = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
                    if (results != null && !results.isEmpty()) {
                        String spokenText = results.get(0);
                        Intent intent = new Intent(this, VoiceResultActivity.class);
                        intent.putExtra("voiceText", spokenText);
                        startActivity(intent);
                    }
                    break;
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CAMERA_PERMISSION) {
            if (grantResults.length > 0 &&
                    grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openCamera();
            } else {
                Toast.makeText(this, "Camera permission denied", Toast.LENGTH_SHORT).show();
            }
        }
    }
}
