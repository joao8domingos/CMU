package com.example.project.workers

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.project.data.remote.RetrofitClient

class WeatherCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    companion object {
        const val CHANNEL_ID     = "weather_alerts"
        const val PREFS_NOTIFIED = "weather_notified_prefs"
        // Chave para comunicar ao ViewModel que a condição foi violada
        fun conditionViolatedKey(reservationId: String) = "condition_violated_$reservationId"
    }

    override suspend fun doWork(): Result {
        val prefs = applicationContext.getSharedPreferences("user_prefs", Context.MODE_PRIVATE)
        val userId = prefs.getString("user_id", null) ?: return Result.success()

        return try {
            val reservations = RetrofitClient.reservationApi.getPassengerReservations(userId)
            val weatherReservations = reservations.filter { it.weatherCondition != "NONE" }

            val notifiedPrefs = applicationContext
                .getSharedPreferences(PREFS_NOTIFIED, Context.MODE_PRIVATE)
            val rainCodes = setOf(51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82, 95, 96, 99)

            for (reservation in weatherReservations) {
                try {
                    val ride = RetrofitClient.rideApi.getRideById(reservation.rideId)
                    val response = RetrofitClient.weatherApi.getForecast(
                        latitude  = ride.departureLat,
                        longitude = ride.departureLng
                    )

                    val targetDate = convertToIsoDate(ride.departureTime.substringBefore(" ").trim())
                    val idx = response.daily.time.indexOf(targetDate).takeIf { it >= 0 } ?: 0

                    val precipProb   = response.daily.precipitation_probability_max.getOrElse(idx) { 0 } ?: 0
                    val weatherCode  = response.daily.weathercode.getOrElse(idx) { 0 } ?: 0
                    val isRaining    = precipProb > 50 || weatherCode in rainCodes

                    val violated = when (reservation.weatherCondition) {
                        "ONLY_IF_RAIN"    -> !isRaining
                        "ONLY_IF_NO_RAIN" -> isRaining
                        else              -> false
                    }

                    val notifiedKey = "notified_${reservation.id}"
                    val wasNotified = notifiedPrefs.getBoolean(notifiedKey, false)

                    if (violated && !wasNotified) {
                        val message = when (reservation.weatherCondition) {
                            "ONLY_IF_RAIN"    ->
                                "Não está prevista chuva para a tua viagem de ${ride.departureAddress}. Podes cancelar gratuitamente."
                            "ONLY_IF_NO_RAIN" ->
                                "Está prevista chuva para a tua viagem de ${ride.departureAddress}. Podes cancelar gratuitamente."
                            else -> ""
                        }
                        sendNotification(reservation.id, message)
                        notifiedPrefs.edit()
                            .putBoolean(notifiedKey, true)
                            .putBoolean(conditionViolatedKey(reservation.id), true) // NOVO
                            .apply()
                    } else if (!violated && wasNotified) {
                        // Condição deixou de estar violada — limpar tudo
                        notifiedPrefs.edit()
                            .remove(notifiedKey)
                            .remove(conditionViolatedKey(reservation.id)) // NOVO
                            .apply()
                    }
                } catch (_: Exception) {}
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    private fun sendNotification(reservationId: String, message: String) {
        val manager = applicationContext
            .getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val channel = NotificationChannel(
            CHANNEL_ID, "Alertas Meteorológicos", NotificationManager.IMPORTANCE_HIGH
        )
        manager.createNotificationChannel(channel)

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("⚠️ Previsão meteorológica alterada")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        manager.notify(reservationId.hashCode(), notification)
    }

    private fun convertToIsoDate(ddmmyyyy: String): String = try {
        val p = ddmmyyyy.split("/")
        "${p[2]}-${p[1]}-${p[0]}"
    } catch (_: Exception) { "" }
}