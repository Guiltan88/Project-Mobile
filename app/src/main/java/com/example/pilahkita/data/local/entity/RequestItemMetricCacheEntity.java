package com.example.pilahkita.data.local.entity;

import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "request_item_metrics_cache", indices = {@Index(value = {"userId"})})
public class RequestItemMetricCacheEntity {
    @PrimaryKey(autoGenerate = true) public long localId;
    public String userId;
    public Double estimatedWeightKg;
    public Double verifiedWeightKg;
    public String materialName;
    public String category;
    public String recordedAt;
    public long cachedAt;
}
