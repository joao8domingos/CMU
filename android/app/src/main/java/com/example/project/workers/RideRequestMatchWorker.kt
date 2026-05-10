package com.example.project.workers

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.project.R
import com.example.project.data.remote.RetrofitClient

class RideRequestMatchWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    companion object {
        const val CHANNEL_ID     = "ride_request_matches"
        const val PREFS_NOTIFIED = "ride_request_notified_prefs"
    }

    override suspend fun doWork(): Result {
        val prefs = applicationContext.getSharedPreferences("user_prefs", Context.MODE_PRIVATE)
        val userId = prefs.getString("user_id", null) ?: return Result.success()

        return try {
            val matchingRideIds = RetrofitClient.rideRequestApi.getMatches(userId)
            if (matchingRideIds.isEmpty()) return Result.success()

            val notifiedPrefs = applicationContext
                .getSharedPreferences(PREFS_NOTIFIED, Context.MODE_PRIVATE)

            val batchKey = matchingRideIds.sorted().joinToString(",")
            val alreadyNotified = notifiedPrefs.getString("last_batch", "") == batchKey
            if (!alreadyNotified) {
                val count = matchingRideIds.size
                val message = if (count == 1)
                    applicationContext.getString(R.string.ride_request_match_message_singular)
                else
                    applicationContext.getString(R.string.ride_request_match_message_plural, count)
                sendNotification(message)
                notifiedPrefs.edit().putString("last_batch", batchKey).apply()
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    private fun sendNotification(message: String) {
        val manager = applicationContext
            .getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val channel = NotificationChannel(
            CHANNEL_ID,
            applicationContext.getString(R.string.ride_request_notification_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        )
        manager.createNotificationChannel(channel)

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(applicationContext.getString(R.string.ride_request_notification_title))
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        manager.notify(CHANNEL_ID.hashCode(), notification)
    }
}