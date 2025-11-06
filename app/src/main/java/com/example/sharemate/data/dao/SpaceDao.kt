package com.example.sharemate.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.sharemate.data.entity.SpaceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SpaceDao {
    @Query("SELECT * FROM spaces ORDER BY createdAt DESC")
    fun getAllSpaces(): Flow<List<SpaceEntity>>

    @Query("SELECT * FROM spaces WHERE id = :spaceId")
    suspend fun getSpaceById(spaceId: Long): SpaceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSpace(space: SpaceEntity): Long

    @Delete
    suspend fun deleteSpace(space: SpaceEntity)

    @Update
    suspend fun updateSpace(space: SpaceEntity)

    @Query("SELECT currencyCode FROM spaces WHERE id = :spaceId")
    suspend fun getSpaceCurrencyById(spaceId: Long): String?

    @Query("SELECT currencySymbol FROM spaces WHERE id = :spaceId")
    suspend fun getSpaceCurrencySymbolById(spaceId: Long): String?
    @Query("DELETE FROM spaces WHERE id = :spaceId")
    suspend fun deleteSpaceById(spaceId: Long)

    @Query("SELECT COUNT(*) FROM spaces")
    suspend fun getSpaceCount(): Int

    @Query("SELECT name FROM spaces WHERE id = :spaceId")
    suspend fun getSpaceNameById(spaceId: Long): String?

    @Query("UPDATE spaces SET name = :newName, numberOfPeople = :numberOfPeople WHERE id = :spaceId")
    suspend fun updateSpace(spaceId: Long, newName: String, numberOfPeople: Int)
}

