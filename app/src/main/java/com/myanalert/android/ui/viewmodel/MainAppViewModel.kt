package com.myanalert.android.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myanalert.android.core.model.BackendHealthModel
import com.myanalert.android.core.model.EmergencyAlertItem
import com.myanalert.android.core.model.UserProfileModel
import com.myanalert.android.data.firebase.AuthManager
import com.myanalert.android.data.firebase.AuthUserSnapshot
import com.myanalert.android.data.local.LocalUserSettings
import com.myanalert.android.data.local.NetworkMonitor
import com.myanalert.android.data.local.UserPreferencesStore
import com.myanalert.android.data.repository.AlertsRepository
import com.myanalert.android.data.repository.DeviceRepository
import com.myanalert.android.notifications.DeviceSyncWorker
import com.myanalert.android.notifications.IncomingPushBus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MainAppUiState(
    val authBusy: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val backendHealth: BackendHealthModel? = null,
    val foregroundPushBanner: EmergencyAlertItem? = null,
)

class MainAppViewModel(
    private val authManager: AuthManager,
    private val alertsRepository: AlertsRepository,
    private val deviceRepository: DeviceRepository,
    private val preferencesStore: UserPreferencesStore,
    networkMonitor: NetworkMonitor,
) : ViewModel() {

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline

    val authUser: StateFlow<AuthUserSnapshot?> = authManager.authStateFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = authManager.currentUser(),
    )

    val localSettings: StateFlow<LocalUserSettings> = preferencesStore.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LocalUserSettings(),
    )

    val unreadAlertCount: StateFlow<Int> = alertsRepository.observeAlerts()
        .map { list -> list.count { !it.isRead } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _uiState = MutableStateFlow(MainAppUiState())
    val uiState: StateFlow<MainAppUiState> = _uiState.asStateFlow()

    init {
        alertsRepository.startRealtimeSync()
        refreshHealthAndAlerts()

        viewModelScope.launch {
            IncomingPushBus.events.collectLatest { incoming ->
                _uiState.value = _uiState.value.copy(foregroundPushBanner = incoming)
            }
        }
        viewModelScope.launch {
            authUser.collectLatest { user ->
                if (user != null) {
                    deviceRepository.syncDeviceWithBackend()
                }
            }
        }
    }

    fun dismissForegroundBanner() {
        _uiState.value = _uiState.value.copy(foregroundPushBanner = null)
    }

    fun clearFeedback() {
        _uiState.value = _uiState.value.copy(statusMessage = null, errorMessage = null)
    }

    fun refreshHealthAndAlerts() {
        viewModelScope.launch {
            alertsRepository.fetchBackendHealth().onSuccess { health ->
                _uiState.value = _uiState.value.copy(backendHealth = health)
            }
            alertsRepository.refreshFromCloud()
        }
    }

    fun signInWithGoogle(activityContext: Context) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(authBusy = true, errorMessage = null, statusMessage = null)
            authManager.signInWithGoogle(activityContext)
                .onSuccess { user ->
                    val settings = localSettings.value
                    authManager.syncUserProfile(
                        UserProfileModel(
                            uid = user.uid,
                            email = user.email,
                            displayName = user.displayName,
                            primaryRegion = settings.primaryRegion,
                            primaryTownship = settings.primaryTownship,
                            primaryVillage = settings.primaryVillage,
                            notificationEnabled = settings.notificationEnabled,
                            alarmSound = settings.alarmSound,
                            vibrationEnabled = settings.vibrationEnabled,
                            repeatAlarm = settings.repeatAlarm,
                        ),
                    )
                    deviceRepository.syncDeviceWithBackend()
                    DeviceSyncWorker.enqueue(activityContext)
                    _uiState.value = _uiState.value.copy(
                        authBusy = false,
                        statusMessage = "Signed in as ${user.email}",
                    )
                }
                .onFailure { ex ->
                    _uiState.value = _uiState.value.copy(
                        authBusy = false,
                        errorMessage = ex.message ?: "Google Sign-In failed.",
                    )
                }
        }
    }

    fun signInWithEmail(email: String, password: String, context: Context) {
        if (email.isBlank() || password.length < 6) {
            _uiState.value = _uiState.value.copy(errorMessage = "Enter a valid email and password (6+ chars).")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(authBusy = true, errorMessage = null)
            authManager.signInWithEmail(email, password)
                .onSuccess { user ->
                    deviceRepository.syncDeviceWithBackend()
                    DeviceSyncWorker.enqueue(context)
                    _uiState.value = _uiState.value.copy(
                        authBusy = false,
                        statusMessage = "Signed in as ${user.email}",
                    )
                }
                .onFailure { ex ->
                    _uiState.value = _uiState.value.copy(
                        authBusy = false,
                        errorMessage = ex.message ?: "Email sign-in failed.",
                    )
                }
        }
    }

    fun signOut(context: Context) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(authBusy = true)
            deviceRepository.unregisterCurrentDevice()
            authManager.signOut(context)
            _uiState.value = _uiState.value.copy(
                authBusy = false,
                statusMessage = "Signed out safely.",
            )
        }
    }

    fun requestAccountDeletion(context: Context) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(authBusy = true, errorMessage = null)
            deviceRepository.unregisterCurrentDevice()
            authManager.requestAccountDeletion()
                .onSuccess {
                    authManager.signOut(context)
                    _uiState.value = _uiState.value.copy(
                        authBusy = false,
                        statusMessage = "Account deleted from Firebase Authentication.",
                    )
                }
                .onFailure { ex ->
                    _uiState.value = _uiState.value.copy(
                        authBusy = false,
                        errorMessage = ex.message ?: "Re-authenticate recently before deleting your account.",
                    )
                }
        }
    }

    fun saveLocationPreferences(region: String, township: String, village: String, languageTag: String, isDark: Boolean) {
        viewModelScope.launch {
            preferencesStore.updateLocation(region, township, village)
            val user = authUser.value
            val s = localSettings.value
            if (user != null) {
                authManager.syncUserProfile(
                    UserProfileModel(
                        uid = user.uid,
                        email = user.email,
                        displayName = user.displayName,
                        preferredLanguage = languageTag,
                        theme = if (isDark) "dark" else "light",
                        primaryRegion = region,
                        primaryTownship = township,
                        primaryVillage = village,
                        notificationEnabled = s.notificationEnabled,
                        alarmSound = s.alarmSound,
                        vibrationEnabled = s.vibrationEnabled,
                        repeatAlarm = s.repeatAlarm,
                    ),
                )
                deviceRepository.syncDeviceWithBackend()
            }
            _uiState.value = _uiState.value.copy(statusMessage = "Location saved: $township, $region")
        }
    }

    fun updateNotificationSettings(
        enabled: Boolean,
        alarmSound: String,
        vibration: Boolean,
        repeatAlarm: Boolean,
    ) {
        viewModelScope.launch {
            preferencesStore.updateNotificationPrefs(enabled, alarmSound, vibration, repeatAlarm)
            deviceRepository.syncDeviceWithBackend()
        }
    }

    fun setShakeSosEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setShakeSosEnabled(enabled)
        }
    }

    fun syncFcmDeviceNow() {
        viewModelScope.launch {
            val ok = deviceRepository.syncDeviceWithBackend()
            _uiState.value = _uiState.value.copy(
                statusMessage = if (ok) "Device FCM token synced with backend." else null,
                errorMessage = if (!ok) "Sign in & allow notifications to sync FCM device token." else null,
            )
        }
    }
}
