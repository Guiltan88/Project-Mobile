package com.example.pilahkita.data.local.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "collection_requests_cache",
    indices = {@Index(value = {"userId"}), @Index(value = {"collectionPointId"})}
)
public class CollectionRequestCacheEntity {
    @PrimaryKey @NonNull public String id = "";
    @NonNull public String userId = "";
    public String collectionPointId;
    public String serviceType;
    public String scheduledAt;
    public String address;
    public Double latitude;
    public Double longitude;
    public String notes;
    public String status;
    public String createdAt;
    public String updatedAt;
    public long cachedAt;
}
