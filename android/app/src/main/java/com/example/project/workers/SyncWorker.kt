package com.example.project.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.project.data.local.AppDatabase
import com.example.project.data.remote.RetrofitClient
import com.example.project.data.model.CreateRideRequest
import com.example.project.data.model.CreateRideRequestRequest
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.example.project.data.model.UserSession
import com.example.project.data.model.SyncRidesRequest
import com.example.project.data.model.AddVehicleRequest
import com.example.project.data.model.UserSettingsRequest

class SyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        // Inicializa a BD
        val db = AppDatabase.getDatabase(applicationContext)
        val rideDao = db.rideDao()
        val rideRequestDao = db.rideRequestDao()
        val vehicleDao     = db.vehicleDao()
        val settingsDao = db.settingsDao()

        // 1. Obter dados da DB local (Apenas os pendentes)
        val pendingRides = rideDao.getPendingSyncRides()
        val pendingRequests = rideRequestDao.getPendingSyncRideRequests()
        
        var hasFailures = false

        // 2. Enviar Rides para a API
        // SyncWorker.kt — substituir o bloco de pendingRides
        pendingRides.forEach { ride ->
            try {
                // Verifica se já existe no servidor antes de criar
                // (proteção contra double-submit)
                var depLat = ride.departureLat
                var depLng = ride.departureLng
                if (depLat == 0.0 && depLng == 0.0 && ride.departureAddress.isNotBlank()) {
                    geocodeAddress(applicationContext, ride.departureAddress)?.let {
                        depLat = it.first
                        depLng = it.second
                    }
                }

                var arrLat = ride.arrivalLat
                var arrLng = ride.arrivalLng
                if (arrLat == 0.0 && arrLng == 0.0 && ride.arrivalAddress.isNotBlank()) {
                    geocodeAddress(applicationContext, ride.arrivalAddress)?.let {
                        arrLat = it.first
                        arrLng = it.second
                    }
                }

                val req = CreateRideRequest(
                    driverUserId = ride.driverUserId,
                    departureLat = depLat,
                    departureLng = depLng,
                    departureAddress = ride.departureAddress,
                    arrivalLat = arrLat,
                    arrivalLng = arrLng,
                    arrivalAddress = ride.arrivalAddress,
                    departureTime = ride.departureTime,
                    estimatedArrivalTime = ride.estimatedArrivalTime,
                    cost = ride.cost,
                    capacity = ride.capacity,
                    cancellationDeadlineHours = ride.cancellationDeadlineHours,
                    recurrence = ride.recurrence,
                    vehiclePlate = ride.vehiclePlate,
                    vehiclePhotosBase64 = emptyList(),
                    departurePhotoBase64 = ride.departurePhotoBase64,
                    arrivalPhotoBase64 = ride.arrivalPhotoBase64,
                    notes = ride.notes,
                    isFavoriteDeparture = ride.isFavoriteDeparture,
                    clientCreatedAt = ride.clientCreatedAt
                )
                RetrofitClient.rideApi.createRide(req)
                // Só apaga DEPOIS de confirmar sucesso
                rideDao.deleteRideById(ride.id)
            } catch (e: Exception) {
                hasFailures = true
                // Não apaga — vai tentar outra vez
            }
        }
        

        // 2. Enviar Ride Requests para a API
        pendingRequests.forEach { req ->
            try {
                var depLat = req.departureLat
                var depLng = req.departureLng
                if (depLat == 0.0 && depLng == 0.0 && req.departureAddress.isNotBlank()) {
                    geocodeAddress(applicationContext, req.departureAddress)?.let {
                        depLat = it.first
                        depLng = it.second
                    }
                }

                var arrLat = req.arrivalLat
                var arrLng = req.arrivalLng
                if (arrLat == 0.0 && arrLng == 0.0 && req.arrivalAddress.isNotBlank()) {
                    geocodeAddress(applicationContext, req.arrivalAddress)?.let {
                        arrLat = it.first
                        arrLng = it.second
                    }
                }

                val apiReq = CreateRideRequestRequest(
                    passengerId = req.passengerId,
                    departureLat = depLat,
                    departureLng = depLng,
                    departureAddress = req.departureAddress,
                    departureRadiusKm = req.departureRadiusKm,
                    arrivalLat = arrLat,
                    arrivalLng = arrLng,
                    arrivalAddress = req.arrivalAddress,
                    arrivalRadiusKm = req.arrivalRadiusKm,
                    departureDate = req.departureDate,
                    departureTime = req.departureTime,
                    toleranceBeforeMin = req.toleranceBeforeMin,
                    toleranceAfterMin = req.toleranceAfterMin,
                    recurrence = req.recurrence,
                    maxCost = req.maxCost,
                    weatherCondition = req.weatherCondition,
                    notes = req.notes,
                    clientCreatedAt = req.clientCreatedAt
                )
                RetrofitClient.rideRequestApi.createRequest(apiReq)
                rideRequestDao.deleteRideRequestById(req.id)
            } catch (e: Exception) {
                hasFailures = true
            }
        }

        val pendingVehicles = vehicleDao.getPendingSyncVehicles()
        pendingVehicles.forEach { vehicle ->
            try {
                RetrofitClient.userApi.addVehicle(
                    vehicle.userId,
                    AddVehicleRequest(
                        brand       = vehicle.brand,
                        model       = vehicle.model,
                        plate       = vehicle.plate,
                        capacity    = vehicle.capacity,
                        photoBase64 = vehicle.photoBase64
                    )
                )
                vehicleDao.deleteVehicleById(vehicle.id)
            } catch (e: Exception) {
                hasFailures = true
            }
        }


        val pendingSettings = settingsDao.getPendingSyncSettings()
        pendingSettings.forEach { settings ->
            try {
                RetrofitClient.settingsApi.updateSettings(
                    settings.userId,
                    UserSettingsRequest(
                        searchRadiusKm = settings.searchRadiusKm,
                        currency       = settings.currency
                    )
                )
                settingsDao.insertSettings(settings.copy(isPendingSync = false))
            } catch (e: Exception) {
                hasFailures = true
            }
        }

        if (!hasFailures && (pendingRides.isNotEmpty() || pendingRequests.isNotEmpty())) {
            showNotification("Sincronização Concluída", "Os teus pedidos offline foram sincronizados com sucesso!")
        } else if (hasFailures) {
            showNotification("Sincronização Pendente", "Alguns pedidos offline falharam. Vamos tentar novamente mais tarde.")
        }

        // 3. Sincronizar Versões das Viagens (Puxar alterações)
        //val userId = UserSession.userId
        val syncPrefs = applicationContext.getSharedPreferences("user_prefs", Context.MODE_PRIVATE)
        val userId = syncPrefs.getString("user_id", null)
        if (userId != null) {
            try {
                val prefs = applicationContext.getSharedPreferences("sync_prefs", Context.MODE_PRIVATE)
                val gson = Gson()
                val versionsJson = prefs.getString("client_versions", "{}")
                val isFirstSync = versionsJson == "{}" || versionsJson == null
                val type = object : TypeToken<Map<String, Int>>() {}.type
                val clientVersions: MutableMap<String, Int> = gson.fromJson(versionsJson, type) ?: mutableMapOf()

                // Pede as viagens atualizadas
                val updatedRides = RetrofitClient.rideApi.syncRides(userId, SyncRidesRequest(clientVersions))
                
                if (updatedRides.isNotEmpty()) {
                    var notificationMsg = ""
                    updatedRides.forEach { ride ->
                        // Atualiza o mapa local com a nova versão
                        clientVersions[ride.id] = ride.version
                        
                        // Atualiza na Base de Dados Local
                        if (ride.status == "CANCELLED") {
                            rideDao.deleteRideById(ride.id)
                            notificationMsg += "A viagem para ${ride.arrivalAddress} foi cancelada.\n"
                        } else {
                            val newEntity = com.example.project.data.entity.RideEntity(
                                id = ride.id,
                                driverUserId = ride.driverUserId,
                                departureLat = ride.departureLat,
                                departureLng = ride.departureLng,
                                departureAddress = ride.departureAddress,
                                arrivalLat = ride.arrivalLat,
                                arrivalLng = ride.arrivalLng,
                                arrivalAddress = ride.arrivalAddress,
                                departureTime = ride.departureTime,
                                estimatedArrivalTime = ride.estimatedArrivalTime,
                                cost = ride.cost,
                                capacity = ride.capacity,
                                cancellationDeadlineHours = ride.cancellationDeadlineHours,
                                recurrence = ride.recurrence,
                                vehiclePlate = ride.vehiclePlate,
                                vehiclePhotosJson = gson.toJson(ride.vehiclePhotosBase64),
                                departurePhotoBase64 = ride.departurePhotoBase64,
                                arrivalPhotoBase64 = ride.arrivalPhotoBase64,
                                notes = ride.notes,
                                isFavoriteDeparture = ride.isFavoriteDeparture,
                                isPendingSync = false
                            )
                            rideDao.insertRide(newEntity)
                            notificationMsg += "Alterações na viagem para ${ride.arrivalAddress}.\n"
                        }
                    }
                    
                    // Guarda o mapa atualizado
                    prefs.edit().putString("client_versions", gson.toJson(clientVersions)).apply()
                    
                    // Dispara a notificação de atualizações apenas se NÃO for o primeiro sync
                    if (!isFirstSync) {
                        showNotification("Atualização de Viagens", notificationMsg.trimEnd())
                    }
                }
            } catch (e: Exception) {
                // Falha na sincronização passiva, tenta da próxima vez
            }
        }

        return if (hasFailures) Result.retry() else Result.success()
    }

    private fun showNotification(title: String, message: String) {
        val channelId = "sync_channel"
        val notificationManager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val channel = android.app.NotificationChannel(
                channelId,
                "Sincronização Offline",
                android.app.NotificationManager.IMPORTANCE_DEFAULT
            )
            notificationManager.createNotificationChannel(channel)
        }

        val notification = androidx.core.app.NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(android.R.drawable.ic_popup_sync)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(androidx.core.app.NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(1001, notification)
    }

    companion object {
        fun enqueueWork(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val syncRequest = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueue(syncRequest)
        }
    }

    private fun geocodeAddress(context: Context, address: String): Pair<Double, Double>? {
        if (address.isBlank()) return null
        return try {
            @Suppress("DEPRECATION")
            val geocoder = android.location.Geocoder(context, java.util.Locale.getDefault())
            val results = geocoder.getFromLocationName(address, 1)
            if (!results.isNullOrEmpty()) {
                val loc = results[0]
                Pair(loc.latitude, loc.longitude)
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }
}