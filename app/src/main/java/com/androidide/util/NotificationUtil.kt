package com.androidide.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.androidide.R

object NotificationUtil {

    const val CHANNEL_BUILDS = "builds"
    const val CHANNEL_GENERAL = "general"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_BUILDS,
                "Status Build",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = "Notifikasi build running/error/berhasil dari GitHub Actions" }
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_GENERAL,
                "Notifikasi Lain",
                NotificationManager.IMPORTANCE_LOW
            )
        )
    }

    fun canNotify(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= 33) {
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun notifyBuild(context: Context, projectId: String, title: String, text: String) {
        if (!canNotify(context)) return
        val notification = NotificationCompat.Builder(context, CHANNEL_BUILDS)
            .setSmallIcon(R.drawable.ic_build_status)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(projectId.hashCode(), notification)
    }
}
