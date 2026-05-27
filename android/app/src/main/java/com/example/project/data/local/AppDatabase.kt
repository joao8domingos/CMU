package com.example.project.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.project.data.entity.RideEntity
import com.example.project.data.entity.RideRequestEntity
import com.example.project.data.entity.ReservationEntity
import com.example.project.data.entity.SettingsEntity
import com.example.project.data.entity.VehicleEntity
import com.example.project.data.local.dao.ReservationDao
import com.example.project.data.local.dao.RideDao
import com.example.project.data.local.dao.RideRequestDao
import com.example.project.data.local.dao.SettingsDao
import com.example.project.data.local.dao.VehicleDao

@Database(
    entities = [
        RideEntity::class,
        RideRequestEntity::class,
        VehicleEntity::class,
        SettingsEntity::class,
        ReservationEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun rideDao(): RideDao
    abstract fun rideRequestDao(): RideRequestDao
    abstract fun vehicleDao(): VehicleDao
    abstract fun settingsDao(): SettingsDao
    abstract fun reservationDao(): ReservationDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "carpooling_db"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
