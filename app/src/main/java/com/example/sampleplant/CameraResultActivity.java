package com.example.sampleplant;

import android.app.Activity;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;

import org.tensorflow.lite.Interpreter;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;

public class CameraResultActivity extends Activity {

    private static final int IMAGE_SIZE = 224;
    private Interpreter tflite;
    private List<String> labels;

    private ImageView imageView;
    private TextView resultTextView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_camera_result);

        imageView = findViewById(R.id.cameraImageView);
        resultTextView = findViewById(R.id.cameraResultTextView);

        Bitmap bitmap = MainActivity.bitmapToShow;
        if (bitmap != null) {
            // ✅ Show original full-size captured image (no resizing for display)
            imageView.setImageBitmap(bitmap);

            try {
                tflite = new Interpreter(FileUtil.loadModelFile(this, "vgg16_model.tflite"));
                labels = FileUtil.loadLabels(this, "labels.txt");

                // ✅ Create a resized version ONLY for the model input
                Bitmap resized = Bitmap.createScaledBitmap(bitmap, IMAGE_SIZE, IMAGE_SIZE, true);
                ByteBuffer input = convertBitmapToByteBuffer(resized);

                float[][] output = new float[1][labels.size()];
                tflite.run(input, output);

                showTopPredictions(output[0]);
            } catch (IOException e) {
                resultTextView.setText("Error loading model or labels.");
                e.printStackTrace();
            }
        } else {
            resultTextView.setText("No image captured.");
        }
    }

    private ByteBuffer convertBitmapToByteBuffer(Bitmap bitmap) {
        ByteBuffer byteBuffer = ByteBuffer.allocateDirect(4 * IMAGE_SIZE * IMAGE_SIZE * 3);
        byteBuffer.order(ByteOrder.nativeOrder());

        int[] pixels = new int[IMAGE_SIZE * IMAGE_SIZE];
        bitmap.getPixels(pixels, 0, IMAGE_SIZE, 0, 0, IMAGE_SIZE, IMAGE_SIZE);

        for (int pixel : pixels) {
            byteBuffer.putFloat(((pixel >> 16) & 0xFF) / 255.0f); // Red
            byteBuffer.putFloat(((pixel >> 8) & 0xFF) / 255.0f);  // Green
            byteBuffer.putFloat((pixel & 0xFF) / 255.0f);         // Blue
        }
        return byteBuffer;
    }

    private void showTopPredictions(float[] probs) {
        int[] topIndices = getTopKIndices(probs, 4); // ✅ Top 4 results
        StringBuilder result = new StringBuilder();

        for (int idx : topIndices) {
            result.append(labels.get(idx))
                    .append(": ")
                    .append(String.format("%.2f", probs[idx] * 100))
                    .append("%\n");
        }

        resultTextView.setText(result.toString());
    }

    private int[] getTopKIndices(float[] probs, int k) {
        int[] indices = new int[k];
        for (int i = 0; i < k; i++) {
            int maxIdx = -1;
            float maxProb = -1;
            for (int j = 0; j < probs.length; j++) {
                boolean alreadySelected = false;
                for (int l = 0; l < i; l++) {
                    if (indices[l] == j) {
                        alreadySelected = true;
                        break;
                    }
                }
                if (!alreadySelected && probs[j] > maxProb) {
                    maxIdx = j;
                    maxProb = probs[j];
                }
            }
            indices[i] = maxIdx;
        }
        return indices;
    }
}

