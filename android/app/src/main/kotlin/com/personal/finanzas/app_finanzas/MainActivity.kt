package com.personal.finanzas.app_finanzas

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.embedding.engine.dart.DartExecutor
import io.flutter.plugin.common.MethodChannel

object MainActivityHolder {
    var instance: MainActivity? = null
}

class MainActivity : FlutterActivity() {

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)

        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, CHANNEL).setMethodCallHandler { call, result ->
            when (call.method) {
                "scheduleWeekly" -> {
                    val enabled = call.argument<Boolean>("enabled") ?: false
                    val hour = call.argument<Int>("hour") ?: 18
                    scheduleWeeklyNotifications(enabled, hour)
                    result.success(null)
                }
                "requestPermission" -> {
                    result.success(requestNotificationPermission())
                }
                "cancelAll" -> {
                    cancelAllNotifications()
                    result.success(null)
                }
                "openAppSettings" -> {
                    openAppSettings()
                    result.success(null)
                }
                else -> result.notImplemented()
            }
        }

        MainActivityHolder.instance = this
    }

    companion object {
        const val CHANNEL = "moneva.finanzas.app/notifications"
        const val NOTIFICATION_ID = 1
        const val NOTIFICATION_CHANNEL_ID = "weekly_summary"
    }

    private fun scheduleWeeklyNotifications(enabled: Boolean, hour: Int) {
        if (!enabled) {
            cancelAllNotifications()
            return
        }

        val context = applicationContext
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, NotificationReceiver::class.java)
        intent.action = "com.personal.finanzas.app_finanzas.WEEKLY_NOTIFICATION"
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        // Calcular el próximo domingo a la hora indicada
        val calendar = java.util.Calendar.getInstance()
        calendar.timeInMillis = System.currentTimeMillis()
        calendar.set(java.util.Calendar.DAY_OF_WEEK, java.util.Calendar.SUNDAY)
        calendar.set(java.util.Calendar.HOUR_OF_DAY, hour)
        calendar.set(java.util.Calendar.MINUTE, 0)
        calendar.set(java.util.Calendar.SECOND, 0)
        calendar.set(java.util.Calendar.MILLISECOND, 0)

        // Si el domingo de esta semana ya pasó, usar el próximo domingo
        if (calendar.timeInMillis <= System.currentTimeMillis()) {
            calendar.add(java.util.Calendar.DAY_OF_MONTH, 7)
        }

        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            calendar.timeInMillis,
            pendingIntent
        )

        createNotificationChannel(context)
    }

    private fun cancelAllNotifications() {
        val context = applicationContext
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, NotificationReceiver::class.java)
        intent.action = "com.personal.finanzas.app_finanzas.WEEKLY_NOTIFICATION"
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManagerCompat
        notificationManager.cancel(NOTIFICATION_ID)
    }

    private fun requestNotificationPermission(): Boolean {
        // En Android 13+ el permiso se solicita al mostrar la primera notificación.
        // Aquí retornamos true asumiendo que se concederá; el usuario puede denegarlo en Ajustes.
        return true
    }

    private fun openAppSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
        intent.data = Uri.parse("package:${packageName}")
        startActivity(intent)
    }

    private fun createNotificationChannel(context: Context) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                "Resumen semanal",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notificación local del resumen semanal de Moneva."
                enableLights(true)
                lightColor = android.graphics.Color.BLUE
                enableVibration(true)
            }
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun showNotification(context: Context) {
        createNotificationChannel(context)
        val builder = NotificationCompat.Builder(context, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Tu resumen semanal de Moneva está listo.")
            .setContentText("Abre Reportes para ver tus gastos, ingresos y observaciones.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_EVENT)

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManagerCompat
        notificationManager.notify(NOTIFICATION_ID, builder.build())
    }

    /**
     * Reprograma la notificación para el domingo siguiente a la misma hora.
     * Se llama automáticamente tras mostrar la notificación.
     */
    fun scheduleNextWeek() {
        val context = applicationContext
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, NotificationReceiver::class.java)
        intent.action = "com.personal.finanzas.app_finanzas.WEEKLY_NOTIFICATION"
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val calendar = java.util.Calendar.getInstance()
        calendar.timeInMillis = System.currentTimeMillis()
        calendar.add(java.util.Calendar.DAY_OF_MONTH, 7)

        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            calendar.timeInMillis,
            pendingIntent
        )
    }
}

class NotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (intent?.action == "com.personal.finanzas.app_finanzas.WEEKLY_NOTIFICATION") {
            context?.let { ctx ->
                MainActivityHolder.instance?.showNotification(ctx)
                MainActivityHolder.instance?.scheduleNextWeek()
            }
        }
    }
}
