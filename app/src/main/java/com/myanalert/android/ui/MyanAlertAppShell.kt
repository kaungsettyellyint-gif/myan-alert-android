package com.myanalert.android.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.myanalert.android.R
import com.myanalert.android.core.designsystem.theme.MyanAlertTheme
import com.myanalert.android.core.designsystem.theme.MyanAlertThemeMode
import com.myanalert.android.core.model.CitizenSafetyPassModel
import com.myanalert.android.core.model.DeepLinkParser
import com.myanalert.android.core.model.NaviPlaceModel
import com.myanalert.android.data.firebase.AuthUserSnapshot
import com.myanalert.android.data.local.LocalUserSettings
import com.myanalert.android.locale.AppLanguage
import com.myanalert.android.navigation.MyanAlertDestination
import com.myanalert.android.ui.screens.AlertsScreen
import com.myanalert.android.ui.screens.HomeScreen
import com.myanalert.android.ui.screens.MapNaviScreen
import com.myanalert.android.ui.screens.ProfileScreen
import com.myanalert.android.ui.screens.SafetyGuidesScreen
import com.myanalert.android.ui.screens.SafetyPassScreen
import com.myanalert.android.ui.screens.SosDirectoryScreen
import com.myanalert.android.ui.viewmodel.AlertFilterTab
import com.myanalert.android.ui.viewmodel.AlertsUiState
import com.myanalert.android.ui.viewmodel.MainAppUiState
import com.myanalert.android.ui.viewmodel.MapNaviUiState
import com.myanalert.android.ui.viewmodel.SafetyPassUiState
import com.myanalert.android.ui.viewmodel.SosDirectoryUiState

private const val ROUTE_SOS_DIRECTORY = "sos_directory"
private const val ROUTE_SAFETY_GUIDES = "safety_guides"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyanAlertAppShell(
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    currentThemeMode: MyanAlertThemeMode,
    onSelectThemeMode: (MyanAlertThemeMode) -> Unit,
    isOnline: Boolean,
    authUser: AuthUserSnapshot?,
    settings: LocalUserSettings,
    unreadCount: Int,
    mainUiState: MainAppUiState,
    alertsUiState: AlertsUiState,
    mapNaviUiState: MapNaviUiState,
    safetyPassUiState: SafetyPassUiState,
    sosDirectoryUiState: SosDirectoryUiState,
    pendingDeepLink: DeepLinkParser.Target?,
    onConsumeDeepLink: () -> Unit,
    hasNotificationPermission: Boolean,
    hasLocationPermission: Boolean,
    hasCameraPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onRequestCameraPermission: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onEmailSignIn: (String, String) -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    onSaveLocation: (String, String, String) -> Unit,
    onUpdateNotificationSettings: (Boolean, String, Boolean, Boolean) -> Unit,
    onSyncFcmNow: () -> Unit,
    onRefreshAll: () -> Unit,
    onDismissForegroundBanner: () -> Unit,
    onAlertFilter: (AlertFilterTab) -> Unit,
    onAlertSearch: (String) -> Unit,
    onAlertSelect: (String?) -> Unit,
    onLocateUser: () -> Unit,
    onNaviSearchQuery: (String) -> Unit,
    onNaviExecuteSearch: () -> Unit,
    onNaviSelectStart: (NaviPlaceModel) -> Unit,
    onNaviSelectDest: (NaviPlaceModel) -> Unit,
    onNaviSelectMode: (String) -> Unit,
    onNaviCalculateRoute: () -> Unit,
    onNaviClearRoute: () -> Unit,
    onSavePass: (CitizenSafetyPassModel) -> Unit,
    onRotatePassToken: () -> Unit,
    onRevokePassToken: () -> Unit,
    onLookupPassQr: (String) -> Unit,
    onDismissPassLookup: () -> Unit,
    onShareSosLocation: ((String) -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val isBurmese = currentLanguage == AppLanguage.MYANMAR

    fun navigateTopLevel(dest: MyanAlertDestination) {
        navController.navigate(dest.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    // Handle FCM notification tap or HTTPS App Link deep-links
    LaunchedEffect(pendingDeepLink) {
        when (val target = pendingDeepLink) {
            is DeepLinkParser.Target.Alert -> {
                navigateTopLevel(MyanAlertDestination.ALERTS)
                onAlertSelect(target.alertId)
                onConsumeDeepLink()
            }
            is DeepLinkParser.Target.Announcement -> {
                navigateTopLevel(MyanAlertDestination.ALERTS)
                onAlertSelect(target.publicationId)
                onConsumeDeepLink()
            }
            is DeepLinkParser.Target.SafetyPass -> {
                navigateTopLevel(MyanAlertDestination.SAFETY_ID)
                onLookupPassQr(target.passToken)
                onConsumeDeepLink()
            }
            DeepLinkParser.Target.Home -> onConsumeDeepLink()
            null -> Unit
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Shield,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .padding(7.dp)
                                        .size(20.dp),
                                )
                            }
                            Column {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = stringResource(R.string.app_subtitle),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    },
                    actions = {
                        Surface(
                            onClick = { onSelectLanguage(currentLanguage.toggled()) },
                            modifier = Modifier.padding(end = 12.dp),
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Language,
                                    contentDescription = stringResource(R.string.language_label),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = if (isBurmese) {
                                        stringResource(R.string.language_short_my)
                                    } else {
                                        stringResource(R.string.language_short_en)
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    },
                )

                // Live foreground incoming FCM push alert banner
                mainUiState.foregroundPushBanner?.let { incoming ->
                    val emergencyColors = MyanAlertTheme.emergencyColors
                    Surface(
                        color = emergencyColors.criticalContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onDismissForegroundBanner()
                                navigateTopLevel(MyanAlertDestination.ALERTS)
                                onAlertSelect(incoming.id)
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = incoming.localizedTitle(isBurmese),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = emergencyColors.onCriticalContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = incoming.localizedBody(isBurmese),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = emergencyColors.onCriticalContainer,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(onClick = onDismissForegroundBanner) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Dismiss",
                                    tint = emergencyColors.onCriticalContainer,
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        },
        bottomBar = {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    windowInsets = NavigationBarDefaults.windowInsets,
                    tonalElevation = 0.dp,
                ) {
                    MyanAlertDestination.entries.forEach { destination ->
                        val selected = currentDestination?.hierarchy?.any {
                            it.route == destination.route
                        } == true

                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateTopLevel(destination) },
                            icon = {
                                if (destination == MyanAlertDestination.ALERTS && unreadCount > 0) {
                                    BadgedBox(
                                        badge = { Badge { Text(unreadCount.coerceAtMost(99).toString()) } },
                                    ) {
                                        Icon(
                                            imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                            contentDescription = stringResource(destination.labelRes),
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                        contentDescription = stringResource(destination.labelRes),
                                    )
                                }
                            },
                            label = {
                                Text(
                                    text = stringResource(destination.labelRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = MyanAlertDestination.HOME.route,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            composable(MyanAlertDestination.HOME.route) {
                HomeScreen(
                    isBurmese = isBurmese,
                    isOnline = isOnline,
                    authUser = authUser,
                    settings = settings,
                    backendHealth = mainUiState.backendHealth,
                    alerts = alertsUiState.alerts,
                    unreadCount = unreadCount,
                    hasNotificationPermission = hasNotificationPermission,
                    onRequestNotificationPermission = onRequestNotificationPermission,
                    onRefresh = onRefreshAll,
                    onOpenAlert = { id ->
                        navigateTopLevel(MyanAlertDestination.ALERTS)
                        onAlertSelect(id)
                    },
                    onOpenAlertsTab = { navigateTopLevel(MyanAlertDestination.ALERTS) },
                    onOpenMapTab = { navigateTopLevel(MyanAlertDestination.MAP_NAVI) },
                    onOpenSafetyPassTab = { navigateTopLevel(MyanAlertDestination.SAFETY_ID) },
                    onOpenSosDirectory = { navController.navigate(ROUTE_SOS_DIRECTORY) },
                    onOpenSafetyGuides = { navController.navigate(ROUTE_SAFETY_GUIDES) },
                    onSignInClick = onGoogleSignIn,
                )
            }

            composable(MyanAlertDestination.ALERTS.route) {
                AlertsScreen(
                    uiState = alertsUiState,
                    isBurmese = isBurmese,
                    isOnline = isOnline,
                    onFilterSelected = onAlertFilter,
                    onSearchChange = onAlertSearch,
                    onRefresh = onRefreshAll,
                    onSelectAlert = onAlertSelect,
                    onOpenAlertOnMap = { alert ->
                        val lat = alert.latitude
                        val lng = alert.longitude
                        if (lat != null && lng != null) {
                            onNaviSelectDest(
                                NaviPlaceModel(
                                    id = alert.id,
                                    name = alert.titleEn,
                                    nameMm = alert.titleMm,
                                    displayName = "${alert.region} ${alert.township}".trim(),
                                    lat = lat,
                                    lng = lng,
                                    region = alert.region,
                                    township = alert.township,
                                ),
                            )
                            navigateTopLevel(MyanAlertDestination.MAP_NAVI)
                        }
                    },
                )
            }

            composable(MyanAlertDestination.MAP_NAVI.route) {
                MapNaviScreen(
                    uiState = mapNaviUiState,
                    isBurmese = isBurmese,
                    isOnline = isOnline,
                    hasLocationPermission = hasLocationPermission,
                    onRequestLocationPermission = onRequestLocationPermission,
                    onLocateUser = onLocateUser,
                    onSearchQueryChange = onNaviSearchQuery,
                    onExecuteSearch = onNaviExecuteSearch,
                    onSelectStart = onNaviSelectStart,
                    onSelectDestination = onNaviSelectDest,
                    onSelectTransportMode = onNaviSelectMode,
                    onCalculateRoute = onNaviCalculateRoute,
                    onClearRoute = onNaviClearRoute,
                )
            }

            composable(MyanAlertDestination.SAFETY_ID.route) {
                SafetyPassScreen(
                    uiState = safetyPassUiState,
                    authUser = authUser,
                    isBurmese = isBurmese,
                    hasCameraPermission = hasCameraPermission,
                    onRequestCameraPermission = onRequestCameraPermission,
                    onSignInClick = onGoogleSignIn,
                    onSavePass = onSavePass,
                    onRotateToken = onRotatePassToken,
                    onRevokeToken = onRevokePassToken,
                    onLookupQr = onLookupPassQr,
                    onDismissLookup = onDismissPassLookup,
                )
            }

            composable(MyanAlertDestination.PROFILE.route) {
                ProfileScreen(
                    uiState = mainUiState,
                    authUser = authUser,
                    settings = settings,
                    myanmarLocations = mapNaviUiState.myanmarLocations,
                    currentLanguage = currentLanguage,
                    onSelectLanguage = onSelectLanguage,
                    currentThemeMode = currentThemeMode,
                    onSelectThemeMode = onSelectThemeMode,
                    hasNotificationPermission = hasNotificationPermission,
                    hasLocationPermission = hasLocationPermission,
                    onRequestNotificationPermission = onRequestNotificationPermission,
                    onRequestLocationPermission = onRequestLocationPermission,
                    onGoogleSignIn = onGoogleSignIn,
                    onEmailSignIn = onEmailSignIn,
                    onSignOut = onSignOut,
                    onDeleteAccount = onDeleteAccount,
                    onSaveLocation = onSaveLocation,
                    onUpdateNotificationSettings = onUpdateNotificationSettings,
                    onSyncFcmNow = onSyncFcmNow,
                )
            }

            composable(ROUTE_SOS_DIRECTORY) {
                SosDirectoryScreen(
                    uiState = sosDirectoryUiState,
                    isBurmese = isBurmese,
                    hasLocationPermission = hasLocationPermission,
                    onRequestLocationPermission = onRequestLocationPermission,
                    onShareLocationWithConsent = onShareSosLocation,
                    onBack = { navController.popBackStack() },
                )
            }

            composable(ROUTE_SAFETY_GUIDES) {
                SafetyGuidesScreen(
                    uiState = sosDirectoryUiState,
                    isBurmese = isBurmese,
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}
