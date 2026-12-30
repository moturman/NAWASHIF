package com.example.data.local

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object NotificationHelper {
    const val CHANNEL_ID = "nawashef_reminders_v2"
    const val EXTRA_NAVIGATE_ROUTE = "navigate_to_route"
    const val DEFAULT_REMINDER_INTERVAL_MINUTES = 5
    private const val WATER_JOB_ID = 4101
    private const val MEAL_JOB_ID = 4102
    private const val ALARM_REQUEST_CODE = 5101
    private const val PREFS_NAME = "nawashef_reminder_alarm_prefs"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_WATER = "water"
    private const val KEY_MEAL = "meal"
    private const val KEY_ARABIC = "arabic"
    private const val KEY_INTERVAL_MIN = "interval_min"
    private const val KEY_NEXT_KIND = "next_kind"
    private const val KEY_LAST_SENT_EPOCH_MS = "last_sent_epoch_ms"
    const val ACTION_PERIODIC_REMINDER = "com.aistudio.nawashef.PERIODIC_REMINDER"

    val supportedIntervalsMinutes: List<Int> = listOf(5, 15, 30, 60, 120)

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val soundUri = Uri.parse("android.resource://${context.packageName}/${R.raw.notif_chime}")
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val channel = NotificationChannel(
                CHANNEL_ID,
                "تذكيرات نواشف | Nawashef Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "تنبيهات شرب الماء وتسجيل الوجبات (قابلة للتعديل من إعدادات الهاتف)"
                setSound(soundUri, audioAttrs)
                enableVibration(true)
            }
            manager.createNotificationChannel(channel)
        }
    }

    /**
     * Opens Android's native system notification settings for Nawashef's reminder channel
     * (API 26+) so the user can adjust sound, vibration, badge, DND, or disable directly.
     */
    fun openSystemNotificationSettings(context: Context) {
        ensureChannel(context)
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                putExtra(Settings.EXTRA_CHANNEL_ID, CHANNEL_ID)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        runCatching { context.startActivity(intent) }.onFailure {
            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(fallback) }
        }
    }

    fun showReminderNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
        targetRoute: String = "home"
    ): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        ensureChannel(context)

        val soundUri = Uri.parse("android.resource://${context.packageName}/${R.raw.notif_chime}")
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_NAVIGATE_ROUTE, targetRoute)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(pendingIntent)
            .setSound(soundUri)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .build()
        NotificationManagerCompat.from(context).notify(notificationId, notification)
        return true
    }

    fun syncScheduledReminders(
        context: Context,
        notificationsEnabled: Boolean,
        waterRemindersEnabled: Boolean,
        mealRemindersEnabled: Boolean,
        isArabic: Boolean,
        intervalMinutes: Int = DEFAULT_REMINDER_INTERVAL_MINUTES
    ) {
        val safeInterval = intervalMinutes.coerceAtLeast(5)
        // Cancel legacy JobScheduler jobs since JobScheduler enforces a 15-minute minimum.
        (context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler)?.let { scheduler ->
            scheduler.cancel(WATER_JOB_ID)
            scheduler.cancel(MEAL_JOB_ID)
        }

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val prevInterval = prefs.getInt(KEY_INTERVAL_MIN, DEFAULT_REMINDER_INTERVAL_MINUTES)
        val editor = prefs.edit()
            .putBoolean(KEY_ENABLED, notificationsEnabled)
            .putBoolean(KEY_WATER, waterRemindersEnabled)
            .putBoolean(KEY_MEAL, mealRemindersEnabled)
            .putBoolean(KEY_ARABIC, isArabic)
            .putInt(KEY_INTERVAL_MIN, safeInterval)
        if (safeInterval < prevInterval) {
            editor.remove(KEY_LAST_SENT_EPOCH_MS)
        }
        editor.apply()

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildAlarmPendingIntent(context)

        if (!notificationsEnabled || (!waterRemindersEnabled && !mealRemindersEnabled)) {
            alarmManager.cancel(pendingIntent)
            return
        }

        scheduleNextAlarm(context, alarmManager, safeInterval)
    }

    internal fun scheduleNextAlarm(context: Context, alarmManager: AlarmManager? = null, intervalMinutes: Int? = null) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val enabled = prefs.getBoolean(KEY_ENABLED, false)
        val water = prefs.getBoolean(KEY_WATER, true)
        val meal = prefs.getBoolean(KEY_MEAL, true)
        if (!enabled || (!water && !meal)) return

        val safeMin = (intervalMinutes ?: prefs.getInt(KEY_INTERVAL_MIN, DEFAULT_REMINDER_INTERVAL_MINUTES)).coerceAtLeast(5)
        val triggerAt = System.currentTimeMillis() + safeMin * 60_000L
        val mgr = alarmManager ?: (context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return)
        val pi = buildAlarmPendingIntent(context)
        mgr.cancel(pi)

        mgr.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
    }

    internal fun dispatchAndRescheduleFromReceiver(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val enabled = prefs.getBoolean(KEY_ENABLED, false)
        val water = prefs.getBoolean(KEY_WATER, true)
        val meal = prefs.getBoolean(KEY_MEAL, true)
        val isArabic = prefs.getBoolean(KEY_ARABIC, true)
        if (!enabled || (!water && !meal)) return

        val safeInterval = prefs.getInt(KEY_INTERVAL_MIN, DEFAULT_REMINDER_INTERVAL_MINUTES).coerceAtLeast(5)
        val cooldownMs = (safeInterval * 60_000L * 0.65).toLong()
        val nowMs = System.currentTimeMillis()
        val lastSentMs = prefs.getLong(KEY_LAST_SENT_EPOCH_MS, 0L)
        if (lastSentMs > 0L && nowMs >= lastSentMs && (nowMs - lastSentMs) < cooldownMs) {
            scheduleNextAlarm(context, intervalMinutes = safeInterval)
            return
        }

        val lastKind = prefs.getString(KEY_NEXT_KIND, "WATER") ?: "WATER"
        val sendKind = when {
            water && meal -> lastKind
            water -> "WATER"
            else -> "MEAL"
        }
        val nextKind = if (sendKind == "WATER" && meal) "MEAL" else "WATER"
        prefs.edit()
            .putString(KEY_NEXT_KIND, nextKind)
            .putLong(KEY_LAST_SENT_EPOCH_MS, nowMs)
            .apply()

        if (sendKind == "MEAL") {
            showReminderNotification(
                context = context,
                notificationId = 2002,
                title = if (isArabic) "تذكير تسجيل وجبتك" else "Meal Logging Reminder",
                body = if (isArabic) {
                    "لا تنسَ تسجيل وجبتك أو مسحها لمتابعة سعراتك بدقة."
                } else {
                    "Log or scan your meal to stay aligned with your daily goal."
                },
                targetRoute = "home"
            )
        } else {
            showReminderNotification(
                context = context,
                notificationId = 2001,
                title = if (isArabic) "وقت شرب الماء" else "Time to Hydrate",
                body = if (isArabic) {
                    "اشرب كوب ماء الآن للحفاظ على نشاطك وترطيب جسمك."
                } else {
                    "Drink a glass of water to hit today's hydration target."
                },
                targetRoute = "home"
            )
        }

        // Re-schedule the next periodic reminder
        scheduleNextAlarm(context, intervalMinutes = safeInterval)
    }

    private fun buildAlarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, NawashefReminderReceiver::class.java).apply {
            action = ACTION_PERIODIC_REMINDER
        }
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class NawashefReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            Intent.ACTION_BOOT_COMPLETED -> NotificationHelper.scheduleNextAlarm(context.applicationContext)
            NotificationHelper.ACTION_PERIODIC_REMINDER -> NotificationHelper.dispatchAndRescheduleFromReceiver(context.applicationContext)
        }
    }
}

// Kept for backward compatibility with existing manifest service declarations / upgrades
class NawashefReminderJobService : JobService() {
    override fun onStartJob(params: JobParameters?): Boolean {
        NotificationHelper.dispatchAndRescheduleFromReceiver(applicationContext)
        jobFinished(params, false)
        return false
    }

    override fun onStopJob(params: JobParameters?): Boolean = false
}
