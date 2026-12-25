package com.myanalert.android.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ContentResolver
import android.content.Context
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import com.myanalert.android.R
import com.myanalert.android.core.model.NotificationChannels

object NotificationChannelManager {

    fun ensureChannelsCreated(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val alarmAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val notifAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val critical = NotificationChannel(
            NotificationChannels.CRITICAL_EMERGENCY,
            "Critical Emergency Alerts / အရေးပေါ် အနီရောင်",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Life-threatening emergencies (earthquakes, cyclones, severe floods)."
            enableLights(true)
            lightColor = 0xFFB91C1C.toInt()
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 500, 150, 500, 150, 700, 200, 500)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setBypassDnd(true)
            setSound(rawSoundUri(context, R.raw.alarm_siren), alarmAttrs)
        }

        val warning = NotificationChannel(
            NotificationChannels.WARNING_ALERTS,
            "Warning Alerts / အဆင့်မြင့် သတိပေးချက်",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "High and medium weather or safety warnings."
            enableLights(true)
            lightColor = 0xFFD97706.toInt()
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 300, 120, 300, 120, 300)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setSound(rawSoundUri(context, R.raw.pulse_chime), notifAttrs)
        }

        val general = NotificationChannel(
            NotificationChannels.GENERAL_ANNOUNCEMENTS,
            "General Announcements / တရားဝင် ကြေညာချက်များ",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Official notices, daily safety reminders, and All Clear updates."
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 180, 90, 180)
            setSound(rawSoundUri(context, R.raw.soft_chime), notifAttrs)
        }

        val test = NotificationChannel(
            NotificationChannels.TEST_NOTIFICATIONS,
            "Test Notifications / စမ်းသပ် အသိပေးချက်",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Non-emergency system tests from the Admin Control Center."
            enableLights(true)
            lightColor = 0xFF0369A1.toInt()
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 120, 80, 120)
            setSound(rawSoundUri(context, R.raw.test_tone), notifAttrs)
        }

        manager.createNotificationChannels(listOf(critical, warning, general, test))
    }

    private fun rawSoundUri(context: Context, resId: Int): Uri =
        Uri.parse("${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/$resId")
}
