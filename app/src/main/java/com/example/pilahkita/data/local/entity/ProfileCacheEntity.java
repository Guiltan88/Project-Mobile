package com.example.pilahkita.data.local.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "profiles_cache")
public class ProfileCacheEntity {
    @PrimaryKey @NonNull public String id = "";
    public String fullName;
    public String phone;
    public String avatarUrl;
    public String address;
    public String createdAt;
    public long cachedAt;
}
