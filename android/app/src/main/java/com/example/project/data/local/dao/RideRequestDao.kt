package com.example.project.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.project.data.entity.RideRequestEntity

@Dao
interface RideRequestDao {
    @Query("SELECT * FROM ride_requests")
    suspend fun getAllRideRequests(): List<RideRequestEntity>

    @Query("SELECT * FROM ride_requests WHERE passengerId = :userId")
    suspend fun getRideRequestsByPassenger(userId: String): List<RideRequestEntity>

    @Query("SELECT * FROM ride_requests WHERE isPendingSync = :isPending")
    suspend fun getPendingSyncRideRequests(isPending: Boolean = true): List<RideRequestEntity>

    @Query("SELECT * FROM ride_requests WHERE isPendingSync = :isPending")
    fun getPendingRequestsFlow(isPending: Boolean = true): kotlinx.coroutines.flow.Flow<List<RideRequestEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRideRequest(request: RideRequestEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRideRequests(requests: List<RideRequestEntity>): List<Long>

    @Update
    suspend fun updateRideRequest(request: RideRequestEntity): Int

    @Query("DELETE FROM ride_requests WHERE id = :id")
    suspend fun deleteRideRequestById(id: String): Int
}
