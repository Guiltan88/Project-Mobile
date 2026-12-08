package com.example.pilahkita.data.local.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import com.example.pilahkita.data.local.entity.SavedWasteGuideEntity;
import java.util.List;

@Dao
public interface SavedWasteGuideDao {
    @Query("SELECT * FROM saved_waste_guides ORDER BY savedAt DESC")
    List<SavedWasteGuideEntity> getAll();

    @Query("SELECT id FROM saved_waste_guides")
    List<String> getAllIds();

    @Query("SELECT EXISTS(SELECT 1 FROM saved_waste_guides WHERE id = :guideId)")
    boolean isSaved(String guideId);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void save(SavedWasteGuideEntity guide);

    @Query("DELETE FROM saved_waste_guides WHERE id = :guideId")
    void deleteById(String guideId);
}
