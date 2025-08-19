package com.example.sampleplant;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.util.Log;
import android.widget.ImageView;
import android.widget.TextView;

public class SavedPlantDetailActivity extends Activity {

    private TextView textDetails;
    private ImageView plantImage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_saved_plant_detail);

        // Initialize the views
        textDetails = findViewById(R.id.plantDetailText);
        plantImage = findViewById(R.id.plantDetailImage);

        // Get the plant's name and image resource ID passed from SavedPlantsActivity
        String plantName = getIntent().getStringExtra("name");
        int imageResId = getIntent().getIntExtra("imageResId", 0);
        Log.d("SavedPlantDetail", "Received name: " + plantName + ", imageResId: " + imageResId);
        SQLiteDatabase db = new DatabaseHelper(this).getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM bookmarked_plants WHERE name = ?", new String[]{plantName});

        // Set the image if the resource ID is valid
        if (imageResId != 0) {
            plantImage.setImageResource(imageResId);
        }

        // Show the full details of the plant
        showFullPlantDetails(plantName);
    }

    private void showFullPlantDetails(String plantName) {
        PlantDao dao = new PlantDao(this);
        Cursor cursor = dao.getAllPlantNames();

        while (cursor.moveToNext()) {
            String name = cursor.getString(0).trim();
            if (name.equalsIgnoreCase(plantName.trim())) {
                Cursor detailCursor = dao.getPlant(name);  // Can also change to rawQuery here if needed
                if (detailCursor.moveToFirst()) {
                    @SuppressLint("Range") String scientific = detailCursor.getString(detailCursor.getColumnIndex("scientific_name"));
                    @SuppressLint("Range") String desc = detailCursor.getString(detailCursor.getColumnIndex("description"));
                    @SuppressLint("Range") String benefits = detailCursor.getString(detailCursor.getColumnIndex("benefits"));
                    @SuppressLint("Range") String usage = detailCursor.getString(detailCursor.getColumnIndex("usage"));
                    @SuppressLint("Range") String precautions = detailCursor.getString(detailCursor.getColumnIndex("precautions"));

                    String details = "Name: " + plantName + "\n\n" +
                            "Scientific Name: " + (scientific != null ? scientific : "N/A") + "\n\n" +
                            "Description: " + (desc != null ? desc : "No description available") + "\n\n" +
                            "Benefits: " + (benefits != null ? benefits : "No benefits listed") + "\n\n" +
                            "Usage: " + (usage != null ? usage : "No usage info") + "\n\n" +
                            "Precautions: " + (precautions != null ? precautions : "No precautions listed");

                    textDetails.setText(details);
                    detailCursor.close();
                    cursor.close();
                    dao.close();
                    return;
                }
                detailCursor.close();
            }
        }

        // If nothing matched
        textDetails.setText("No details found.");
        cursor.close();
        dao.close();
    }
}