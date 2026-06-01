package com.example.project.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.project.data.entity.ReservationEntity

@Dao
interface ReservationDao {
    @Query("SELECT * FROM reservations WHERE passengerId = :passengerId")
    suspend fun getReservationsByPassenger(passengerId: String): List<ReservationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReservations(reservations: List<ReservationEntity>): List<Long>

    @Query("DELETE FROM reservations WHERE passengerId = :passengerId")
    suspend fun deleteReservationsByPassenger(passengerId: String): Int
}
