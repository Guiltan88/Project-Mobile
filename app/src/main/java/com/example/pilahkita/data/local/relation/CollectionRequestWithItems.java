package com.example.pilahkita.data.local.relation;

import androidx.room.Embedded;
import androidx.room.Relation;
import com.example.pilahkita.data.local.entity.CollectionRequestCacheEntity;
import com.example.pilahkita.data.local.entity.RequestItemCacheEntity;
import java.util.List;

public class CollectionRequestWithItems {
    @Embedded public CollectionRequestCacheEntity request;

    @Relation(
        parentColumn = "id",
        entityColumn = "requestId"
    )
    public List<RequestItemCacheEntity> items;
}
