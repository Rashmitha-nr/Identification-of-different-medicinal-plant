package com.example.sampleplant;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.database.Cursor;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.HashMap;
import java.util.Map;

public class SearchResultActivity extends Activity {

    private Map<String, String> plantDescriptions = new HashMap<>();
    private ImageView plantImageView;
    private TextView resultTextView;
    private Button btnYes, btnNo;
    private String suggestedPlantKey = null;
    private ImageView bookmarkIcon;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search_result);

        plantImageView = findViewById(R.id.searchPlantImage);
        resultTextView = findViewById(R.id.searchResultTextView);
        btnYes = findViewById(R.id.btnYes);
        btnNo = findViewById(R.id.btnNo);
        bookmarkIcon = findViewById(R.id.bookmarkIcon);

        bookmarkIcon.setVisibility(View.VISIBLE);
        bookmarkIcon.setOnClickListener(v -> toggleBookmark());

        String searchText = getIntent().getStringExtra("searchText");

        loadPlantDescriptions();

        if (searchText != null && !searchText.trim().isEmpty()) {
            resultTextView.setText("You searched: " + searchText);
            String bestMatch = findBestMatch(searchText.trim());

            if (bestMatch != null) {
                suggestedPlantKey = bestMatch;
                String readableMatch = bestMatch.replace("_", " ");
                int distance = calculateLevenshteinDistance(searchText.toLowerCase(), readableMatch.toLowerCase());

                if (distance >= 1) {
                    resultTextView.append("\n\nDid you mean: " + readableMatch + "?");

                    btnYes.setVisibility(View.VISIBLE);
                    btnNo.setVisibility(View.VISIBLE);

                    btnYes.setOnClickListener(v -> {
                        btnYes.setVisibility(View.GONE);
                        btnNo.setVisibility(View.GONE);
                        showPlantDetails(suggestedPlantKey);
                    });

                    btnNo.setOnClickListener(v -> {
                        btnYes.setVisibility(View.GONE);
                        btnNo.setVisibility(View.GONE);
                        resultTextView.append("\n\nNo results found.");
                    });
                } else {
                    showPlantDetails(suggestedPlantKey);
                }
            } else {
                resultTextView.append("\n\nNo match found in database.");
            }
        } else {
            resultTextView.setText("Empty search query.");
        }
    }

    private void toggleBookmark() {
        if (suggestedPlantKey == null) return;

        String readableName = suggestedPlantKey.replace("_", " ").trim();
        String description = plantDescriptions.get(suggestedPlantKey);
        int imageResId = getResources().getIdentifier(suggestedPlantKey, "drawable", getPackageName());

        if (description == null) {
            Toast.makeText(this, "No description available to bookmark", Toast.LENGTH_SHORT).show();
            return;
        }

        PlantDao dao = new PlantDao(this);
        boolean isBookmarked = dao.isPlantBookmarked(readableName);

        if (isBookmarked) {
            dao.deleteBookmarkedPlantByName(readableName);
            bookmarkIcon.setImageResource(R.drawable.bookmark);
            Toast.makeText(this, "Bookmark removed", Toast.LENGTH_SHORT).show();
        } else {
            dao.bookmarkPlant(readableName, description, imageResId);
            bookmarkIcon.setImageResource(R.drawable.bookmark_filled);
            Toast.makeText(this, "Plant bookmarked!", Toast.LENGTH_SHORT).show();
        }

        dao.close();
    }

    private void showPlantDetails(String key) {
        suggestedPlantKey = key;
        String readableName = key.replace("_", " ").trim();

        resultTextView.setText("Showing results for: " + readableName);

        int imageResId = getResources().getIdentifier(key, "drawable", getPackageName());
        if (imageResId != 0) {
            plantImageView.setImageResource(imageResId);
        } else {
            resultTextView.append("\nNo image found.");
        }

        String description = plantDescriptions.get(key);
        if (description != null) {
            resultTextView.append("\n\nDetails:\n" + description);
        } else {
            resultTextView.append("\n\nNo details available.");
        }

        updateBookmarkIcon(readableName);
    }

    private void updateBookmarkIcon(String readableName) {
        PlantDao dao = new PlantDao(this);
        boolean isBookmarked = dao.isPlantBookmarked(readableName);
        bookmarkIcon.setImageResource(isBookmarked ? R.drawable.bookmark_filled : R.drawable.bookmark);
        dao.close();
    }

    private void loadPlantDescriptions() {
        PlantDao dao = new PlantDao(this);
        Cursor cursor = dao.getAllPlantNames();

        while (cursor.moveToNext()) {
            String name = cursor.getString(0).trim();
            String key = name.toLowerCase().replace(" ", "_");

            Cursor detailCursor = dao.getPlant(name);
            if (detailCursor.moveToFirst()) {
                @SuppressLint("Range") String description =
                        "Scientific Name: " + detailCursor.getString(detailCursor.getColumnIndex("scientific_name")) + "\n\n" +
                                "Description: " + detailCursor.getString(detailCursor.getColumnIndex("description")) + "\n\n" +
                                "Benefits: " + detailCursor.getString(detailCursor.getColumnIndex("benefits")) + "\n\n" +
                                "Usage: " + detailCursor.getString(detailCursor.getColumnIndex("usage")) + "\n\n" +
                                "Precautions: " + detailCursor.getString(detailCursor.getColumnIndex("precautions"));
                plantDescriptions.put(key, description);
            }
            detailCursor.close();
        }

        cursor.close();
        dao.close();
    }

    private String findBestMatch(String searchText) {
        int bestDistance = Integer.MAX_VALUE;
        String bestKey = null;

        for (String plantKey : plantDescriptions.keySet()) {
            if (plantKey == null) continue;
            String readable = plantKey.replace("_", " ");
            int distance = calculateLevenshteinDistance(searchText.toLowerCase(), readable.toLowerCase());

            if (distance < bestDistance) {
                bestDistance = distance;
                bestKey = plantKey;
            }
        }

        return bestKey;
    }

    private int calculateLevenshteinDistance(String a, String b) {
        int[][] dp = new int[a.length() + 1][b.length() + 1];

        for (int i = 0; i <= a.length(); i++) {
            for (int j = 0; j <= b.length(); j++) {
                if (i == 0) dp[i][j] = j;
                else if (j == 0) dp[i][j] = i;
                else if (a.charAt(i - 1) == b.charAt(j - 1)) dp[i][j] = dp[i - 1][j - 1];
                else dp[i][j] = 1 + Math.min(dp[i - 1][j - 1],
                            Math.min(dp[i - 1][j], dp[i][j - 1]));
            }
        }

        return dp[a.length()][b.length()];
    }
}