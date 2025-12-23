package com.example.mapwithmarkers

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.google.firebase.crashlytics.FirebaseCrashlytics

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        // В Debug-сборке не будет собирать и отправлять данные о сбоях
        //FirebaseCrashlytics.getInstance().isCrashlyticsCollectionEnabled = !BuildConfig.DEBUG

        // Отправляем во всех сборках
        FirebaseCrashlytics.getInstance().isCrashlyticsCollectionEnabled = true

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            createNotificationChannel()
    }


    private fun createNotificationChannel() {
        val name = "Clear db notification channel"
        val descriptionText = "Clear all db"
        val importance = NotificationManager.IMPORTANCE_HIGH

        val channel = NotificationChannel(NOTIFICATION_CHANNEL_ID, name, importance)
            .apply {
                description = descriptionText
            }

        val notificationManager =
            getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(channel)
    }

    companion object {
        const val NOTIFICATION_CHANNEL_ID = "clear_db_channel"
    }
}