package com.example.sampleplant;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.widget.ImageView;
import android.widget.TextView;

import org.tensorflow.lite.Interpreter;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// ... [previous imports]
import android.view.View;
import android.widget.Toast;

public class MainActivity extends Activity {

    private static final int IMAGE_SIZE = 224;
    public static Bitmap bitmapToShow;
    private Interpreter tflite;
    private List<String> labels;

    private ImageView imageView;
    private TextView resultTextView;
    private ImageView bookmarkIcon;

    private Map<String, String> plantDescriptions = new HashMap<>();
    private String currentPredictedPlant = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        imageView = findViewById(R.id.imageView);
        resultTextView = findViewById(R.id.resultTextView);
        bookmarkIcon = findViewById(R.id.bookmarkIcon);
        bookmarkIcon.setVisibility(View.GONE);

        bookmarkIcon.setOnClickListener(v -> toggleBookmark());

        try {
            tflite = new Interpreter(FileUtil.loadModelFile(this, "vgg16_model.tflite"));
            labels = FileUtil.loadLabels(this, "labels.txt");
            loadPlantDescriptions();
        } catch (IOException e) {
            e.printStackTrace();
            resultTextView.setText("Error loading model or labels.");
            return;
        }

        Intent intent = getIntent();
        String uriStr = intent.getStringExtra("imageUri");

        if (uriStr != null) {
            Uri imageUri = Uri.parse(uriStr);
            try {
                Bitmap bitmap = MediaStore.Images.Media.getBitmap(this.getContentResolver(), imageUri);
                imageView.setImageBitmap(bitmap);
                classifyImage(bitmap);
            } catch (IOException e) {
                e.printStackTrace();
                resultTextView.setText("Failed to load selected image.");
            }
        } else {
            resultTextView.setText("No image URI received.");
        }
    }

    private void classifyImage(Bitmap bitmap) {
        Bitmap resized = Bitmap.createScaledBitmap(bitmap, IMAGE_SIZE, IMAGE_SIZE, true);
        ByteBuffer input = convertBitmapToByteBuffer(resized);

        float[][] output = new float[1][labels.size()];
        tflite.run(input, output);

        int maxIdx = getMaxIndex(output[0]);
        currentPredictedPlant = labels.get(maxIdx).trim();
        resultTextView.setText("Predicted Plant: " + currentPredictedPlant);

        String key = currentPredictedPlant.toLowerCase().replace(" ", "_");
        String description = plantDescriptions.get(key);

        if (description != null) {
            resultTextView.append("\n\nDetails:\n" + description);
        } else {
            resultTextView.append("\n\nNo details found for this plant.");
        }

        updateBookmarkIcon(currentPredictedPlant);
        bookmarkIcon.setVisibility(View.VISIBLE);
    }

    private void toggleBookmark() {
        if (currentPredictedPlant == null) return;

        String name = currentPredictedPlant;
        String key = name.toLowerCase().replace(" ", "_");
        String description = plantDescriptions.get(key);
        int imageResId = getResources().getIdentifier(key, "drawable", getPackageName());

        if (description == null) {
            Toast.makeText(this, "No details available to bookmark", Toast.LENGTH_SHORT).show();
            return;
        }

        PlantDao dao = new PlantDao(this);
        boolean isBookmarked = dao.isPlantBookmarked(name);

        if (isBookmarked) {
            dao.deleteBookmarkedPlantByName(name);
            bookmarkIcon.setImageResource(R.drawable.bookmark);
            Toast.makeText(this, "Bookmark removed", Toast.LENGTH_SHORT).show();
        } else {
            dao.bookmarkPlant(name, description, imageResId);
            bookmarkIcon.setImageResource(R.drawable.bookmark_filled);
            Toast.makeText(this, "Plant bookmarked!", Toast.LENGTH_SHORT).show();
        }

        dao.close();
    }

    private void updateBookmarkIcon(String name) {
        PlantDao dao = new PlantDao(this);
        boolean isBookmarked = dao.isPlantBookmarked(name);
        bookmarkIcon.setImageResource(isBookmarked ? R.drawable.bookmark_filled : R.drawable.bookmark);
        dao.close();
    }

    private ByteBuffer convertBitmapToByteBuffer(Bitmap bitmap) {
        ByteBuffer byteBuffer = ByteBuffer.allocateDirect(4 * IMAGE_SIZE * IMAGE_SIZE * 3);
        byteBuffer.order(ByteOrder.nativeOrder());

        int[] pixels = new int[IMAGE_SIZE * IMAGE_SIZE];
        bitmap.getPixels(pixels, 0, IMAGE_SIZE, 0, 0, IMAGE_SIZE, IMAGE_SIZE);

        for (int pixel : pixels) {
            byteBuffer.putFloat(((pixel >> 16) & 0xFF) / 255.0f); // R
            byteBuffer.putFloat(((pixel >> 8) & 0xFF) / 255.0f);  // G
            byteBuffer.putFloat((pixel & 0xFF) / 255.0f);         // B
        }

        return byteBuffer;
    }

    private int getMaxIndex(float[] probabilities) {
        int maxIdx = 0;
        float maxProb = 0;
        for (int i = 0; i < probabilities.length; i++) {
            if (probabilities[i] > maxProb) {
                maxProb = probabilities[i];
                maxIdx = i;
            }
        }
        return maxIdx;
    }

    private void loadPlantDescriptions() {
        PlantDao dao = new PlantDao(this);
        Cursor cursor = dao.getAllPlantNames();

        while (cursor.moveToNext()) {
            String name = cursor.getString(0);
            String key = name.toLowerCase().replace(" ", "_");

            Cursor details = dao.getPlant(name);
            if (details.moveToFirst()) {
                @SuppressLint("Range")
                String desc = "Scientific Name: " + details.getString(details.getColumnIndex("scientific_name")) + "\n\n" +
                        "Description: " + details.getString(details.getColumnIndex("description")) + "\n\n" +
                        "Benefits: " + details.getString(details.getColumnIndex("benefits")) + "\n\n" +
                        "Usage: " + details.getString(details.getColumnIndex("usage")) + "\n\n" +
                        "Precautions: " + details.getString(details.getColumnIndex("precautions"));
                plantDescriptions.put(key, desc);
            }
            details.close();
        }

        cursor.close();
        dao.close();
    }
}
