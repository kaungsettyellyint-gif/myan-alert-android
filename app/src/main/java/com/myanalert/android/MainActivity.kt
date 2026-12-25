package com.myanalert.android

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.myanalert.android.core.designsystem.theme.MyanAlertTheme
import com.myanalert.android.core.designsystem.theme.MyanAlertThemeMode
import com.myanalert.android.core.model.DeepLinkParser
import com.myanalert.android.locale.AppPreferences
import com.myanalert.android.ui.MyanAlertAppShell
import com.myanalert.android.ui.viewmodel.AlertsViewModel
import com.myanalert.android.ui.viewmodel.MainAppViewModel
import com.myanalert.android.ui.viewmodel.MapNaviViewModel
import com.myanalert.android.ui.viewmodel.SafetyPassViewModel
import com.myanalert.android.ui.viewmodel.SosDirectoryViewModel
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : AppCompatActivity() {

    private lateinit var appPreferences: AppPreferences
    private val pendingDeepLinkFlow = MutableStateFlow<DeepLinkParser.Target?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        appPreferences = AppPreferences(this)
        appPreferences.ensureDefaultLocaleApplied()
        parseIntentDeepLink(intent)

        val container = (application as MyanAlertApplication).container
        val mainVm = ViewModelProvider(
            this,
            simpleFactory {
                MainAppViewModel(
                    authManager = container.authManager,
                    alertsRepository = container.alertsRepository,
                    deviceRepository = container.deviceRepository,
                    preferencesStore = container.preferencesStore,
                    networkMonitor = container.networkMonitor,
                )
            },
        )[MainAppViewModel::class.java]

        val alertsVm = ViewModelProvider(
            this,
            simpleFactory { AlertsViewModel(container.alertsRepository) },
        )[AlertsViewModel::class.java]

        val mapNaviVm = ViewModelProvider(
            this,
            simpleFactory { MapNaviViewModel(container.naviRepository, container.locationProvider) },
        )[MapNaviViewModel::class.java]

        val safetyPassVm = ViewModelProvider(
            this,
            simpleFactory { SafetyPassViewModel(container.safetyPassRepository) },
        )[SafetyPassViewModel::class.java]

        val sosVm = ViewModelProvider(
            this,
            simpleFactory { SosDirectoryViewModel(container.directoryAndGuidesRepository, container.locationProvider) },
        )[SosDirectoryViewModel::class.java]

        enableEdgeToEdge()

        setContent {
            var currentLanguage by rememberSaveable { mutableStateOf(appPreferences.getLanguage()) }
            var currentThemeMode by rememberSaveable { mutableStateOf(appPreferences.getThemeMode()) }

            val isOnline by mainVm.isOnline.collectAsStateWithLifecycle()
            val authUser by mainVm.authUser.collectAsStateWithLifecycle()
            val settings by mainVm.localSettings.collectAsStateWithLifecycle()
            val unreadCount by mainVm.unreadAlertCount.collectAsStateWithLifecycle()
            val mainUiState by mainVm.uiState.collectAsStateWithLifecycle()
            val alertsUiState by alertsVm.uiState.collectAsStateWithLifecycle()
            val mapNaviUiState by mapNaviVm.uiState.collectAsStateWithLifecycle()
            val safetyPassUiState by safetyPassVm.uiState.collectAsStateWithLifecycle()
            val sosUiState by sosVm.uiState.collectAsStateWithLifecycle()
            val pendingDeepLink by pendingDeepLinkFlow.collectAsStateWithLifecycle()

            var hasNotifPerm by androidx.compose.runtime.remember { mutableStateOf(checkNotificationPermission()) }
            var hasLocPerm by androidx.compose.runtime.remember { mutableStateOf(container.locationProvider.hasLocationPermission()) }
            var hasCamPerm by androidx.compose.runtime.remember { mutableStateOf(checkCameraPermission()) }

            val notifLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission(),
            ) { granted ->
                hasNotifPerm = granted || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                if (hasNotifPerm) mainVm.syncFcmDeviceNow()
            }

            val locLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions(),
            ) { perms ->
                hasLocPerm = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                    perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
                if (hasLocPerm) mapNaviVm.locateUserAndSetAsStart()
            }

            val camLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission(),
            ) { granted ->
                hasCamPerm = granted
            }

            LaunchedEffect(authUser?.uid) {
                safetyPassVm.bindUser(authUser?.uid)
            }

            val isDark = when (currentThemeMode) {
                MyanAlertThemeMode.LIGHT -> false
                MyanAlertThemeMode.DARK -> true
                MyanAlertThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            DisposableEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                )
                onDispose {}
            }

            MyanAlertTheme(themeMode = currentThemeMode) {
                MyanAlertAppShell(
                    currentLanguage = currentLanguage,
                    onSelectLanguage = { next ->
                        if (next != currentLanguage) {
                            currentLanguage = next
                            appPreferences.setLanguage(next)
                        }
                    },
                    currentThemeMode = currentThemeMode,
                    onSelectThemeMode = { next ->
                        currentThemeMode = next
                        appPreferences.setThemeMode(next)
                    },
                    isOnline = isOnline,
                    authUser = authUser,
                    settings = settings,
                    unreadCount = unreadCount,
                    mainUiState = mainUiState,
                    alertsUiState = alertsUiState,
                    mapNaviUiState = mapNaviUiState,
                    safetyPassUiState = safetyPassUiState,
                    sosDirectoryUiState = sosUiState,
                    pendingDeepLink = pendingDeepLink,
                    onConsumeDeepLink = { pendingDeepLinkFlow.value = null },
                    hasNotificationPermission = hasNotifPerm,
                    hasLocationPermission = hasLocPerm,
                    hasCameraPermission = hasCamPerm,
                    onRequestNotificationPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            hasNotifPerm = true
                            mainVm.syncFcmDeviceNow()
                        }
                    },
                    onRequestLocationPermission = {
                        locLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                            ),
                        )
                    },
                    onRequestCameraPermission = { camLauncher.launch(Manifest.permission.CAMERA) },
                    onGoogleSignIn = { mainVm.signInWithGoogle(this) },
                    onEmailSignIn = { email, pwd -> mainVm.signInWithEmail(email, pwd, this) },
                    onSignOut = { mainVm.signOut(this) },
                    onDeleteAccount = { mainVm.requestAccountDeletion(this) },
                    onSaveLocation = { r, t, v ->
                        mainVm.saveLocationPreferences(r, t, v, currentLanguage.languageTag, isDark)
                    },
                    onUpdateNotificationSettings = mainVm::updateNotificationSettings,
                    onSyncFcmNow = mainVm::syncFcmDeviceNow,
                    onRefreshAll = {
                        mainVm.refreshHealthAndAlerts()
                        alertsVm.refresh()
                        mapNaviVm.loadInitialData()
                        sosVm.refresh()
                    },
                    onDismissForegroundBanner = mainVm::dismissForegroundBanner,
                    onAlertFilter = alertsVm::setFilter,
                    onAlertSearch = alertsVm::setSearchQuery,
                    onAlertSelect = alertsVm::selectAlert,
                    onLocateUser = mapNaviVm::locateUserAndSetAsStart,
                    onNaviSearchQuery = mapNaviVm::onSearchQueryChange,
                    onNaviExecuteSearch = mapNaviVm::searchPlaces,
                    onNaviSelectStart = mapNaviVm::setStartPlace,
                    onNaviSelectDest = mapNaviVm::setDestinationPlace,
                    onNaviSelectMode = mapNaviVm::setTransportMode,
                    onNaviCalculateRoute = mapNaviVm::calculateRoute,
                    onNaviClearRoute = mapNaviVm::clearRoute,
                    onSavePass = safetyPassVm::savePass,
                    onRotatePassToken = safetyPassVm::rotateToken,
                    onRevokePassToken = safetyPassVm::revokeToken,
                    onLookupPassQr = safetyPassVm::lookupScannedQr,
                    onDismissPassLookup = safetyPassVm::clearScannedLookup,
                    onShareSosLocation = sosVm::fetchLocationForSosShare,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseIntentDeepLink(intent)
    }

    private fun parseIntentDeepLink(intent: Intent?) {
        if (intent == null) return
        val alertId = intent.getStringExtra("alertId")
        val pubId = intent.getStringExtra("publicationId")
        val url = intent.getStringExtra("url") ?: intent.dataString
        val isTest = intent.getStringExtra("isTest") == "true"
        if (alertId.isNullOrBlank() && pubId.isNullOrBlank() && url.isNullOrBlank()) return
        val parsed = DeepLinkParser.parse(alertId = alertId, publicationId = pubId, url = url, isTest = isTest)
        if (parsed != DeepLinkParser.Target.Home) {
            pendingDeepLinkFlow.value = parsed
        }
    }

    private fun checkNotificationPermission(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

    private fun checkCameraPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED

    private fun <T : ViewModel> simpleFactory(creator: () -> T): ViewModelProvider.Factory =
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <VM : ViewModel> create(modelClass: Class<VM>): VM = creator() as VM
        }
}
