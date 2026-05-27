package com.example.project.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val userId: String,
    val searchRadiusKm: Int,
    val currency: String,
    
    // Sync fields
    val isPendingSync: Boolean = false,
    val clientUpdatedAt: Long = System.currentTimeMillis()
)
