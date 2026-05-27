package com.example.project.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "vehicles")
data class VehicleEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val brand: String,
    val model: String,
    val plate: String,
    val capacity: Int,
    val photoBase64: String? = null,
    
    // Sync fields
    val isPendingSync: Boolean = false,
    val clientCreatedAt: Long = System.currentTimeMillis()
)
