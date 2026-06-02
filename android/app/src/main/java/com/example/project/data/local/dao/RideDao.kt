package com.example.project.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.project.data.entity.RideEntity

@Dao
interface RideDao {
    @Query("SELECT * FROM rides")
    suspend fun getAllRides(): List<RideEntity>

    @Query("SELECT * FROM rides WHERE driverUserId = :userId")
    suspend fun getRidesByDriver(userId: String): List<RideEntity>

    @Query("SELECT * FROM rides WHERE isPendingSync = :isPending")
    suspend fun getPendingSyncRides(isPending: Boolean = true): List<RideEntity>

    @Query("SELECT * FROM rides WHERE isPendingSync = :isPending")
    fun getPendingSyncRidesFlow(isPending: Boolean = true): kotlinx.coroutines.flow.Flow<List<RideEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRide(ride: RideEntity): Long

    @Update
    suspend fun updateRide(ride: RideEntity): Int

    @Query("DELETE FROM rides WHERE id = :id")
    suspend fun deleteRideById(id: String): Int
}
