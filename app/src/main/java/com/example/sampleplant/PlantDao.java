package com.example.sampleplant;

import android.annotation.SuppressLint;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;

public class PlantDao {
    private final SQLiteDatabase db;

    public PlantDao(Context context) {
        DatabaseHelper dbHelper = new DatabaseHelper(context);
        db = dbHelper.getWritableDatabase();
    }

    public void insertPlant(String name, String scientific, String description,
                            String benefits, String usage, String precautions) {
        name = name.trim();

        ContentValues values = new ContentValues();
        values.put("name", name);
        values.put("scientific_name", scientific);
        values.put("description", description);
        values.put("benefits", benefits);
        values.put("usage", usage);
        values.put("precautions", precautions);

        long result = db.insertWithOnConflict("plants", null, values, SQLiteDatabase.CONFLICT_IGNORE);
        Log.d("PlantDao", "Inserting plant: " + name + " (result=" + result + ")");
    }

    public Cursor getPlant(String name) {
        name = name.trim();
        Log.d("PlantDao", "Querying for plant: " + name);  // Log the query
        return db.rawQuery("SELECT * FROM plants WHERE name = ?", new String[]{name});
    }


    public Cursor getAllPlantNames() {
        return db.rawQuery("SELECT name FROM plants", null);
    }

    public void close() {
        db.close();
    }

    public void bookmarkPlant(String name, String description, int imageResId) {
        name = name.trim();
        ContentValues values = new ContentValues();
        values.put("name", name);
        values.put("description", description);
        values.put("imageResId", imageResId);

        long result = db.insertWithOnConflict("bookmarked_plants", null, values, SQLiteDatabase.CONFLICT_REPLACE);
        Log.d("PlantDao", "Bookmarked plant: " + name + " (result=" + result + ")");
    }

    public Cursor getAllBookmarkedPlants() {
        return db.rawQuery("SELECT * FROM bookmarked_plants", null);
    }

    public void deleteBookmarkedPlantById(int id) {
        int rows = db.delete("bookmarked_plants", "id = ?", new String[]{String.valueOf(id)});
        Log.d("PlantDao", "Deleted bookmark by ID: " + id + " (rows=" + rows + ")");
    }

    public void deleteBookmarkedPlantByName(String name) {
        name = name.trim();
        int rows = db.delete("bookmarked_plants", "name = ?", new String[]{name});
        Log.d("PlantDao", "Deleted bookmark: " + name + " (rows=" + rows + ")");
    }

    public boolean isPlantBookmarked(String name) {
        name = name.trim();
        Cursor cursor = db.rawQuery("SELECT id FROM bookmarked_plants WHERE name = ?", new String[]{name});
        boolean exists = cursor.moveToFirst();
        cursor.close();
        Log.d("PlantDao", "Checked if bookmarked: " + name + " = " + exists);
        return exists;
    }

    // Optional: For debugging all saved bookmarks
    public void logAllBookmarks() {
        Cursor cursor = db.rawQuery("SELECT * FROM bookmarked_plants", null);
        while (cursor.moveToNext()) {
            @SuppressLint("Range") String name = cursor.getString(cursor.getColumnIndex("name"));
            @SuppressLint("Range") String description = cursor.getString(cursor.getColumnIndex("description"));
            Log.d("Bookmarks", "Saved: " + name + " | Description: " + description);
        }
        cursor.close();
    }
}
