package com.example.pilahkita.data.local.database;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;
import com.example.pilahkita.data.local.dao.PilahKitaCacheDao;
import com.example.pilahkita.data.local.dao.SavedWasteGuideDao;
import com.example.pilahkita.data.local.entity.CollectionPointCacheEntity;
import com.example.pilahkita.data.local.entity.CollectionRequestCacheEntity;
import com.example.pilahkita.data.local.entity.EcoPointsTransactionCacheEntity;
import com.example.pilahkita.data.local.entity.ProfileCacheEntity;
import com.example.pilahkita.data.local.entity.RequestItemCacheEntity;
import com.example.pilahkita.data.local.entity.RequestItemMetricCacheEntity;
import com.example.pilahkita.data.local.entity.SavedWasteGuideEntity;
import com.example.pilahkita.data.local.entity.WasteGuideCacheEntity;

@Database(
    entities = {
        SavedWasteGuideEntity.class,
        WasteGuideCacheEntity.class,
        CollectionPointCacheEntity.class,
        CollectionRequestCacheEntity.class,
        RequestItemCacheEntity.class,
        ProfileCacheEntity.class,
        EcoPointsTransactionCacheEntity.class,
        RequestItemMetricCacheEntity.class
    },
    version = 4,
    exportSchema = false
)
public abstract class PilahKitaDatabase extends RoomDatabase {
    private static volatile PilahKitaDatabase INSTANCE;

    public abstract SavedWasteGuideDao savedWasteGuideDao();
    public abstract PilahKitaCacheDao cacheDao();

    public static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `waste_catalog_cache` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `category` TEXT NOT NULL, `description` TEXT, `sortingInstructions` TEXT, `recyclingInfo` TEXT, `imageUrl` TEXT, `isActive` INTEGER NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))");

            db.execSQL("CREATE TABLE IF NOT EXISTS `collection_points_cache` (`id` TEXT NOT NULL, `externalId` TEXT, `name` TEXT NOT NULL, `address` TEXT, `city` TEXT, `latitude` REAL, `longitude` REAL, `phone` TEXT, `openingHours` TEXT, `acceptedMaterialsJson` TEXT, `isActive` INTEGER NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))");

            db.execSQL("CREATE TABLE IF NOT EXISTS `collection_requests_cache` (`id` TEXT NOT NULL, `userId` TEXT NOT NULL, `collectionPointId` TEXT, `serviceType` TEXT, `scheduledAt` TEXT, `address` TEXT, `latitude` REAL, `longitude` REAL, `notes` TEXT, `status` TEXT, `createdAt` TEXT, `updatedAt` TEXT, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_collection_requests_cache_userId` ON `collection_requests_cache` (`userId`)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_collection_requests_cache_collectionPointId` ON `collection_requests_cache` (`collectionPointId`)");

            db.execSQL("CREATE TABLE IF NOT EXISTS `request_items_cache` (`localId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `remoteId` TEXT, `requestId` TEXT, `userId` TEXT, `wasteId` TEXT, `materialName` TEXT, `quantity` REAL NOT NULL, `unit` TEXT, `estimatedWeightKg` REAL, `verifiedWeightKg` REAL, `pointsAwarded` INTEGER NOT NULL, `notes` TEXT, `createdAt` TEXT, FOREIGN KEY(`requestId`) REFERENCES `collection_requests_cache`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_request_items_cache_requestId` ON `request_items_cache` (`requestId`)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_request_items_cache_userId` ON `request_items_cache` (`userId`)");

            db.execSQL("CREATE TABLE IF NOT EXISTS `profiles_cache` (`id` TEXT NOT NULL, `fullName` TEXT, `phone` TEXT, `avatarUrl` TEXT, `address` TEXT, `createdAt` TEXT, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))");

            db.execSQL("CREATE TABLE IF NOT EXISTS `eco_points_transactions_cache` (`id` TEXT NOT NULL, `userId` TEXT NOT NULL, `pointsDelta` INTEGER NOT NULL, `description` TEXT, `transactionType` TEXT, `createdAt` TEXT, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_eco_points_transactions_cache_userId` ON `eco_points_transactions_cache` (`userId`)");

            db.execSQL("CREATE TABLE IF NOT EXISTS `request_item_metrics_cache` (`localId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `userId` TEXT, `estimatedWeightKg` REAL, `verifiedWeightKg` REAL, `cachedAt` INTEGER NOT NULL)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_request_item_metrics_cache_userId` ON `request_item_metrics_cache` (`userId`)");
        }
    };


    public static final Migration MIGRATION_2_3 = new Migration(2, 3) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE `request_items_cache` ADD COLUMN `photoPath` TEXT");
        }
    };


    public static final Migration MIGRATION_3_4 = new Migration(3, 4) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE `request_item_metrics_cache` ADD COLUMN `materialName` TEXT");
            db.execSQL("ALTER TABLE `request_item_metrics_cache` ADD COLUMN `category` TEXT");
            db.execSQL("ALTER TABLE `request_item_metrics_cache` ADD COLUMN `recordedAt` TEXT");
        }
    };

    public static PilahKitaDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (PilahKitaDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                            context.getApplicationContext(),
                            PilahKitaDatabase.class,
                            "pilahkita_local.db"
                    )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build();
                }
            }
        }
        return INSTANCE;
    }
}
