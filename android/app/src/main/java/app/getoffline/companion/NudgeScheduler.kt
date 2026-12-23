package app.getoffline.companion

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build

object NudgeScheduler {
    const val PREFS = "getoffline_nudge_settings"
    const val CHANNEL_ID = "gentle_nudges"
    const val ACTION_NUDGE = "app.getoffline.companion.ACTION_NUDGE"
    private const val ALARM_REQUEST = 4101
    private const val NOTIFICATION_ID = 4102

    fun saveSettings(context: Context, enabled: Boolean, first: Int, repeat: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("enabled", enabled)
            .putInt("first", first.coerceIn(5, 240))
            .putInt("repeat", repeat.coerceIn(5, 240))
            .apply()
        if (!enabled) cancel(context)
    }

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("enabled", false)

    fun disable(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("enabled", false).apply()
        cancel(context)
    }

    fun scheduleFirst(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!prefs.getBoolean("enabled", false) || !hasNotificationPermission(context)) return
        schedule(context, prefs.getInt("first", 30))
    }

    fun scheduleRepeat(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!prefs.getBoolean("enabled", false) || !hasNotificationPermission(context)) return
        schedule(context, prefs.getInt("repeat", 30))
    }

    private fun schedule(context: Context, minutes: Int) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val trigger = System.currentTimeMillis() + minutes.coerceIn(5, 240) * 60_000L
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, alarmIntent(context))
    }

    fun cancel(context: Context) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarm.cancel(alarmIntent(context))
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.cancel(NOTIFICATION_ID)
    }

    private fun alarmIntent(context: Context): PendingIntent {
        val intent = Intent(context, NudgeReceiver::class.java).setAction(ACTION_NUDGE)
        return PendingIntent.getBroadcast(
            context, ALARM_REQUEST, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun hasNotificationPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun showNudge(context: Context) {
        if (!isEnabled(context) || !hasNotificationPermission(context)) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL_ID, "Gentle nudges", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Quiet reminders to take a short screen break"
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }

        val messages = listOf(
            "Please… please… my eyes are getting tired. Give them a little rest.",
            "Take a small break, please. The world outside can wait for you.",
            "A little pause? Stretch, look into the distance, and blink.",
            "Your eyes have been working hard. Let's rest them for a moment.",
            "Step away for a few minutes. Your future self will thank you.",
            "Hey… time for a breather. Look away from the screen for a bit."
        )
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val previous = prefs.getInt("last_message", -1)
        val choices = messages.indices.filter { it != previous }
        val selected = choices.random()
        prefs.edit().putInt("last_message", selected).apply()

        val openIntent = Intent(context, MainActivity::class.java)
        val contentIntent = PendingIntent.getActivity(
            context, NOTIFICATION_ID, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_nudge_eyes)
            .setContentTitle("A gentle nudge")
            .setContentText(messages[selected])
            .setStyle(Notification.BigTextStyle().bigText(messages[selected]))
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setSilent(true)
            .setCategory(Notification.CATEGORY_REMINDER)
            .build()
        manager.notify(NOTIFICATION_ID, notification)
        scheduleRepeat(context)
    }
}

class NudgeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == NudgeScheduler.ACTION_NUDGE) NudgeScheduler.showNudge(context)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) NudgeScheduler.scheduleFirst(context)
    }
}
