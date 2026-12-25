package com.myanalert.android.data.repository

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.messaging.FirebaseMessaging
import com.myanalert.android.BuildConfig
import com.myanalert.android.data.local.UserPreferencesStore
import com.myanalert.android.data.remote.DeviceRegisterRequest
import com.myanalert.android.data.remote.DeviceUnregisterRequest
import com.myanalert.android.data.remote.MyanAlertApiService
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import java.time.Instant

class DeviceRepository(
    private val context: Context,
    private val auth: FirebaseAuth,
    private val messaging: FirebaseMessaging,
    private val apiService: MyanAlertApiService,
    private val preferencesStore: UserPreferencesStore,
) {
    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    suspend fun syncDeviceWithBackend(): Boolean {
        val user = auth.currentUser ?: return false
        if (!user.isEmailVerified) return false

        val deviceId = preferencesStore.getOrCreateDeviceId()
        val settings = preferencesStore.settingsFlow.first()
        val permGranted = hasNotificationPermission()
        val token = runCatching { messaging.token.await() }.getOrNull().orEmpty().trim()
        val nowIso = Instant.now().toString()

        val req = DeviceRegisterRequest(
            deviceId = deviceId,
            platform = "Android ${Build.VERSION.RELEASE} (${Build.MODEL})".take(64),
            browser = "MyanAlert-Android/${BuildConfig.VERSION_NAME}".take(64),
            appOrigin = "android://${BuildConfig.APPLICATION_ID}",
            permissionStatus = if (permGranted) "granted" else "denied",
            fcmToken = if (permGranted) token else "",
            fcmTokenStatus = when {
                !permGranted -> "permission_denied"
                token.length >= 20 -> "active"
                else -> "error"
            },
            isInstalledPwa = true,
            isTestDevice = false,
            region = settings.primaryRegion,
            township = settings.primaryTownship,
            village = settings.primaryVillage,
        )

        return runCatching {
            val resp = apiService.registerDevice(req)
            val status = if (resp.ok && resp.persistedInFirestore && token.length >= 20 && permGranted) {
                "active"
            } else if (!permGranted) {
                "permission_denied"
            } else {
                resp.error ?: "sync_pending"
            }
            preferencesStore.recordFcmSyncStatus(token, status, nowIso)
            resp.ok
        }.getOrElse { ex ->
            preferencesStore.recordFcmSyncStatus(token, "error: ${ex.javaClass.simpleName}", nowIso)
            false
        }
    }

    suspend fun unregisterCurrentDevice() {
        val deviceId = preferencesStore.settingsFlow.first().deviceId
        if (deviceId.isBlank()) return
        runCatching {
            apiService.unregisterDevice(DeviceUnregisterRequest(deviceId = deviceId))
        }
    }
}
