package com.example.sampleplant;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    public static final String DATABASE_NAME = "medicinal_plants.db";
    public static final int DATABASE_VERSION = 4;

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE plants (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "name TEXT NOT NULL UNIQUE," +
                "scientific_name TEXT," +
                "description TEXT," +
                "benefits TEXT," +
                "usage TEXT," +
                "precautions TEXT" +
                ")");

        // Updated bookmarked_plants table to store the scientific_name as well
        db.execSQL("CREATE TABLE bookmarked_plants (\n" +
                "    id INTEGER PRIMARY KEY AUTOINCREMENT,\n" +
                "    name TEXT NOT NULL,\n" +
                "    scientific_name TEXT,\n" +
                "    description TEXT,\n" +
                "    benefits TEXT,\n" +
                "    usage TEXT,\n" +
                "    precautions TEXT,\n" +
                "    imageResId INTEGER\n" +
                ");\n");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS plants");
        onCreate(db);
        db.execSQL("DROP TABLE IF EXISTS bookmarked_plants");
        onCreate(db);
    }
}
