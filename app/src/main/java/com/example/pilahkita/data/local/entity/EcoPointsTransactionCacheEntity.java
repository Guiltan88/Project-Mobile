package com.example.pilahkita.data.local.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "eco_points_transactions_cache", indices = {@Index(value = {"userId"})})
public class EcoPointsTransactionCacheEntity {
    @PrimaryKey @NonNull public String id = "";
    @NonNull public String userId = "";
    public int pointsDelta;
    public String description;
    public String transactionType;
    public String createdAt;
    public long cachedAt;
}
