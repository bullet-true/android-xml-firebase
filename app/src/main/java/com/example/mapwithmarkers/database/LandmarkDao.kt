package com.example.mapwithmarkers.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow


@Dao
interface LandmarkDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllLandmarks(landmarks: List<LandmarkEntity>)

    @Query("SELECT * FROM landmarks")
    fun getAllLandmarks(): Flow<List<LandmarkEntity>>

    @Query("DELETE FROM landmarks")
    suspend fun deleteAllLandmarks()

    @Query("UPDATE landmarks SET description = :description WHERE xid = :xid")
    suspend fun updateDescription(xid: String, description: String?)

    @Query("SELECT xid FROM landmarks WHERE description IS NULL")
    suspend fun getLandmarksWithoutDescription(): List<String>
}