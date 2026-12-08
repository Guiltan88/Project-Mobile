package com.example.pilahkita.data.local.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "collection_points_cache")
public class CollectionPointCacheEntity {
    @PrimaryKey @NonNull public String id = "";
    public String externalId;
    @NonNull public String name = "";
    public String address;
    public String city;
    public Double latitude;
    public Double longitude;
    public String phone;
    public String openingHours;
    public String acceptedMaterialsJson;
    public boolean isActive = true;
    public long cachedAt;
}
