package com.example.pilahkita.data.local.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "saved_waste_guides")
public class SavedWasteGuideEntity {
    @PrimaryKey
    @NonNull
    public String id;
    @NonNull public String name;
    @NonNull public String category;
    public String description;
    public String sortingInstructions;
    public String recyclingInfo;
    public String imageUrl;
    public long savedAt;

    public SavedWasteGuideEntity(
            @NonNull String id,
            @NonNull String name,
            @NonNull String category,
            String description,
            String sortingInstructions,
            String recyclingInfo,
            String imageUrl,
            long savedAt
    ) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.description = description;
        this.sortingInstructions = sortingInstructions;
        this.recyclingInfo = recyclingInfo;
        this.imageUrl = imageUrl;
        this.savedAt = savedAt;
    }
}
