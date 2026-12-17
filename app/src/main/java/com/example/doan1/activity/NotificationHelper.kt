package com.example.doan1.activity

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object NotificationHelper {
    private const val CHANNEL_ID = "food_notify_high"
    private const val PREF = "NotifHistory"
    private const val MAX_ITEMS = 30

    // Key riêng cho từng user
    private fun keyFor(userId: Int): String = "LIST_$userId"

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Thông báo đặt hàng",
                NotificationManager.IMPORTANCE_HIGH
            ).apply { description = "Thông tin đơn hàng và giỏ hàng" }
            context.getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    fun hasPermission(context: Context): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    fun notify(context: Context, userId: Int, title: String, message: String) {
        saveHistory(context, userId, message)

        if (!hasPermission(context)) return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("USER_ID", userId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context)
            .notify((System.currentTimeMillis() % 100000).toInt(), notification)
    }

    private fun saveHistory(context: Context, userId: Int, message: String) {
        val time = SimpleDateFormat("HH:mm dd/MM", Locale.getDefault()).format(Date())
        val list = getHistory(context, userId).toMutableList()
        list.add(0, "$time  -  $message")
        val trimmed = list.take(MAX_ITEMS)
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit {
            putString(keyFor(userId), trimmed.joinToString("\n"))
        }
    }

    fun getHistory(context: Context, userId: Int): List<String> {
        val raw = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .getString(keyFor(userId), "").orEmpty()
        return if (raw.isBlank()) emptyList() else raw.split("\n")
    }

    fun clearHistory(context: Context, userId: Int) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit {
            remove(keyFor(userId))
        }
    }
}
