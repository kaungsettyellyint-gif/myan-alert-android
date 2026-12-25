package com.myanalert.android.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.myanalert.android.MainActivity
import com.myanalert.android.MyanAlertApplication
import com.myanalert.android.R
import com.myanalert.android.core.model.EmergencyAlertItem
import com.myanalert.android.core.model.NotificationChannels
import com.myanalert.android.data.local.CachedAlertEntity
import com.myanalert.android.locale.AppLanguage
import com.myanalert.android.locale.AppPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.concurrent.TimeUnit

object IncomingPushBus {
    private val _events = MutableSharedFlow<EmergencyAlertItem>(extraBufferCapacity = 8)
    val events: SharedFlow<EmergencyAlertItem> = _events.asSharedFlow()

    fun emit(item: EmergencyAlertItem) {
        _events.tryEmit(item)
    }
}

class MyanAlertMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        DeviceSyncWorker.enqueue(applicationContext)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        NotificationChannelManager.ensureChannelsCreated(applicationContext)

        val data = message.data
        val isBurmese = AppPreferences(applicationContext).getLanguage() == AppLanguage.MYANMAR
        val isTest = data["isTest"] == "true" || data["testAlert"] == "true" || data["dispatchType"] == "test_alert"

        val titleEn = message.notification?.title ?: data["title"].orEmpty().ifBlank {
            if (isTest) "TEST ALERT — Myan+ Alert" else "Myan+ Alert Emergency"
        }
        val titleMm = data["titleMm"].orEmpty().ifBlank { titleEn }
        val bodyEn = message.notification?.body ?: data["body"].orEmpty().ifBlank {
            "Open Myan+ Alert for full emergency instructions."
        }
        val bodyMm = data["bodyMm"].orEmpty().ifBlank { bodyEn }

        val displayTitle = if (isBurmese) titleMm else titleEn
        val displayBody = if (isBurmese) bodyMm else bodyEn

        val alertId = data["alertId"].orEmpty().ifBlank {
            data["publicationId"].orEmpty().ifBlank {
                data["dispatchId"].orEmpty().ifBlank { "fcm_${System.currentTimeMillis()}" }
            }
        }
        val channelId = NotificationChannels.resolve(
            channelIdHint = data["channelId"],
            severity = data["severity"],
            isTest = isTest,
            dispatchType = data["dispatchType"],
        )

        val item = EmergencyAlertItem(
            id = alertId,
            titleEn = titleEn,
            titleMm = titleMm,
            bodyEn = bodyEn,
            bodyMm = bodyMm,
            category = data["category"].orEmpty().ifBlank { if (isTest) "test" else "emergency" },
            severity = data["severity"].orEmpty().ifBlank { "advisory" },
            status = "active",
            sourceLabel = if (isTest) "Admin Test" else "Myan+ Alert FCM",
            region = data["location"].orEmpty().ifBlank { "Myanmar" },
            createdAtIso = data["timestamp"].orEmpty().ifBlank { Instant.now().toString() },
            isTest = isTest,
            originCollection = if (data["publicationId"].isNullOrBlank()) "alerts" else "publications",
        )

        // Persist received push to Room DB for offline viewing even if app was backgrounded/closed.
        serviceScope.launch {
            runCatching {
                val app = applicationContext as? MyanAlertApplication
                app?.container?.database?.alertDao()?.upsertAll(listOf(CachedAlertEntity.fromDomain(item)))
            }
        }
        IncomingPushBus.emit(item)

        showSystemNotification(
            channelId = channelId,
            notificationId = alertId.hashCode(),
            title = displayTitle,
            body = displayBody,
            alertId = alertId,
            publicationId = data["publicationId"].orEmpty(),
            url = data["url"].orEmpty(),
            isTest = isTest,
        )
    }

    private fun showSystemNotification(
        channelId: String,
        notificationId: Int,
        title: String,
        body: String,
        alertId: String,
        publicationId: String,
        url: String,
        isTest: Boolean,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val tapIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("alertId", alertId)
            putExtra("publicationId", publicationId)
            putExtra("url", url)
            putExtra("isTest", isTest.toString())
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            notificationId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val priority = when (channelId) {
            NotificationChannels.CRITICAL_EMERGENCY -> NotificationCompat.PRIORITY_MAX
            NotificationChannels.WARNING_ALERTS, NotificationChannels.TEST_NOTIFICATIONS -> NotificationCompat.PRIORITY_HIGH
            else -> NotificationCompat.PRIORITY_DEFAULT
        }

        val builder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(priority)
            .setCategory(
                if (channelId == NotificationChannels.CRITICAL_EMERGENCY) {
                    NotificationCompat.CATEGORY_ALARM
                } else {
                    NotificationCompat.CATEGORY_MESSAGE
                },
            )
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        NotificationManagerCompat.from(this).notify(notificationId, builder.build())
    }
}

class DeviceSyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? MyanAlertApplication ?: return Result.success()
        val ok = app.container.deviceRepository.syncDeviceWithBackend()
        return if (ok) Result.success() else Result.retry()
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "myanalert_fcm_device_sync"

        fun enqueue(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val req = OneTimeWorkRequestBuilder<DeviceSyncWorker>()
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                UNIQUE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                req,
            )
        }
    }
}
