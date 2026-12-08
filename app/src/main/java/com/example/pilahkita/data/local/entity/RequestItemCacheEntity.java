package com.example.pilahkita.data.local.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "request_items_cache",
    foreignKeys = @ForeignKey(
        entity = CollectionRequestCacheEntity.class,
        parentColumns = "id",
        childColumns = "requestId",
        onDelete = ForeignKey.CASCADE
    ),
    indices = {@Index(value = {"requestId"}), @Index(value = {"userId"})}
)
public class RequestItemCacheEntity {
    @PrimaryKey(autoGenerate = true) public long localId;
    public String remoteId;
    public String requestId;
    public String userId;
    public String wasteId;
    public String materialName;
    public double quantity;
    public String unit;
    public Double estimatedWeightKg;
    public Double verifiedWeightKg;
    public int pointsAwarded;
    public String notes;
    public String photoPath;
    public String createdAt;
}
