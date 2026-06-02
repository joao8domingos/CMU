package com.example.project.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.project.data.local.AppDatabase

class PendingOperationsViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)
    val pendingRides = db.rideDao().getPendingSyncRidesFlow()
    val pendingRequests = db.rideRequestDao().getPendingRequestsFlow()
}
