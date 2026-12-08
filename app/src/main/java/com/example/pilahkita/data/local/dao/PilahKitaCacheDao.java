package com.example.pilahkita.data.local.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Transaction;
import androidx.room.Upsert;
import com.example.pilahkita.data.local.entity.CollectionPointCacheEntity;
import com.example.pilahkita.data.local.entity.CollectionRequestCacheEntity;
import com.example.pilahkita.data.local.entity.EcoPointsTransactionCacheEntity;
import com.example.pilahkita.data.local.entity.ProfileCacheEntity;
import com.example.pilahkita.data.local.entity.RequestItemCacheEntity;
import com.example.pilahkita.data.local.entity.RequestItemMetricCacheEntity;
import com.example.pilahkita.data.local.entity.WasteGuideCacheEntity;
import com.example.pilahkita.data.local.relation.CollectionRequestWithItems;
import java.util.List;

@Dao
public interface PilahKitaCacheDao {
    @Upsert void upsertWasteGuides(List<WasteGuideCacheEntity> rows);
    @Query("DELETE FROM waste_catalog_cache") void clearWasteGuides();
    @Query("SELECT * FROM waste_catalog_cache WHERE isActive = 1 ORDER BY name COLLATE NOCASE ASC")
    List<WasteGuideCacheEntity> getWasteGuides();

    @Upsert void upsertCollectionPoints(List<CollectionPointCacheEntity> rows);
    @Query("DELETE FROM collection_points_cache") void clearCollectionPoints();
    @Query("SELECT * FROM collection_points_cache WHERE isActive = 1 ORDER BY name COLLATE NOCASE ASC")
    List<CollectionPointCacheEntity> getCollectionPoints();

    @Upsert void upsertProfile(ProfileCacheEntity profile);
    @Query("SELECT * FROM profiles_cache WHERE id = :userId LIMIT 1")
    ProfileCacheEntity getProfile(String userId);

    @Upsert void upsertRequests(List<CollectionRequestCacheEntity> rows);
    @Upsert void upsertRequest(CollectionRequestCacheEntity row);
    @Query("SELECT * FROM collection_requests_cache WHERE userId = :userId ORDER BY createdAt DESC")
    List<CollectionRequestCacheEntity> getRequests(String userId);
    @Query("DELETE FROM collection_requests_cache WHERE userId = :userId")
    void clearRequestsForUser(String userId);

    @Insert(onConflict = OnConflictStrategy.ABORT)
    long insertRequestItem(RequestItemCacheEntity item);
    @Insert(onConflict = OnConflictStrategy.ABORT)
    void insertRequestItems(List<RequestItemCacheEntity> items);
    @Query("DELETE FROM request_items_cache WHERE userId = :userId")
    void clearRequestItemsForUser(String userId);
    @Query("SELECT * FROM request_items_cache WHERE requestId = :requestId ORDER BY localId ASC")
    List<RequestItemCacheEntity> getRequestItems(String requestId);
    @Transaction
    @Query("SELECT * FROM collection_requests_cache WHERE id = :requestId LIMIT 1")
    CollectionRequestWithItems getRequestWithItems(String requestId);

    @Upsert void upsertEcoPointsTransactions(List<EcoPointsTransactionCacheEntity> rows);
    @Query("SELECT * FROM eco_points_transactions_cache WHERE userId = :userId ORDER BY createdAt DESC")
    List<EcoPointsTransactionCacheEntity> getEcoPointsTransactions(String userId);
    @Query("DELETE FROM eco_points_transactions_cache WHERE userId = :userId")
    void clearEcoPointsTransactions(String userId);

    @Insert(onConflict = OnConflictStrategy.ABORT)
    void insertRequestItemMetrics(List<RequestItemMetricCacheEntity> rows);
    @Query("SELECT * FROM request_item_metrics_cache WHERE userId = :userId ORDER BY localId ASC")
    List<RequestItemMetricCacheEntity> getRequestItemMetrics(String userId);
    @Query("DELETE FROM request_item_metrics_cache WHERE userId = :userId")
    void clearRequestItemMetrics(String userId);
}
