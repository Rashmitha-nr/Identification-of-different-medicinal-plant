package com.example.sampleplant;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import android.view.LayoutInflater;

public class SavedPlantsActivity extends Activity {

    private LinearLayout savedPlantsContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_saved_plants);

        savedPlantsContainer = findViewById(R.id.savedPlantsContainer);

        LayoutInflater inflater = LayoutInflater.from(this);

        // Database interaction to get all bookmarked plants
        PlantDao dao = new PlantDao(this);
        Cursor cursor = dao.getAllBookmarkedPlants();

        while (cursor.moveToNext()) {
            @SuppressLint("Range") int id = cursor.getInt(cursor.getColumnIndex("id"));
            @SuppressLint("Range") String name = cursor.getString(cursor.getColumnIndex("name"));
            @SuppressLint("Range") int imageResId = cursor.getInt(cursor.getColumnIndex("imageResId"));

            Log.d("Saved Plant", "Name: " + name);

            // Inflate the saved_plant_item layout for each plant dynamically
            View itemView = inflater.inflate(R.layout.saved_plant_item, savedPlantsContainer, false);

            ImageView imageView = itemView.findViewById(R.id.plantImage);
            TextView textView = itemView.findViewById(R.id.plantName);
            Button deleteBtn = itemView.findViewById(R.id.deleteButton);

            imageView.setImageResource(imageResId);
            textView.setText(name);

            // Open detail on click
            itemView.setOnClickListener(v -> {
                Intent intent = new Intent(SavedPlantsActivity.this, SavedPlantDetailActivity.class);
                intent.putExtra("name", name);
                intent.putExtra("imageResId", imageResId);
                startActivity(intent);
            });

            // Delete action
            deleteBtn.setOnClickListener(v -> {
                PlantDao deleteDao = new PlantDao(SavedPlantsActivity.this);
                deleteDao.deleteBookmarkedPlantById(id);  // Delete the plant by its ID from the database
                deleteDao.close();

                // Remove the item from the layout
                savedPlantsContainer.removeView(itemView);
            });

            // Add the dynamically created item view to the container
            savedPlantsContainer.addView(itemView);
        }

        cursor.close();  // Always close the cursor when done
        dao.close();  // Close the database connection
    }
}
