package com.example.project.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.project.data.entity.SettingsEntity

@Dao
interface SettingsDao {
    @Query("SELECT * FROM settings WHERE userId = :userId")
    suspend fun getSettingsByUser(userId: String): SettingsEntity?

    @Query("SELECT * FROM settings WHERE isPendingSync = 1")
    suspend fun getPendingSyncSettings(): List<SettingsEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSettings(settings: SettingsEntity): Long

    @Update
    suspend fun updateSettings(settings: SettingsEntity): Int
}
