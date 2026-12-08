package com.example.pilahkita.data.local.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "waste_catalog_cache")
public class WasteGuideCacheEntity {
    @PrimaryKey @NonNull public String id = "";
    @NonNull public String name = "";
    @NonNull public String category = "";
    public String description;
    public String sortingInstructions;
    public String recyclingInfo;
    public String imageUrl;
    public boolean isActive = true;
    public long cachedAt;
}
