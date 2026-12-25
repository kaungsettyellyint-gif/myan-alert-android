package com.myanalert.android.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.myanalert.android.BuildConfig
import com.myanalert.android.core.designsystem.component.EmergencySeverityBadge
import com.myanalert.android.core.designsystem.component.EmergencySeverityLevel
import com.myanalert.android.core.designsystem.component.MyanmarSectionCard
import com.myanalert.android.core.designsystem.theme.MyanAlertThemeMode
import com.myanalert.android.core.model.MyanmarLocationModel
import com.myanalert.android.data.firebase.AuthUserSnapshot
import com.myanalert.android.data.local.LocalUserSettings
import com.myanalert.android.locale.AppLanguage
import com.myanalert.android.ui.viewmodel.MainAppUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    uiState: MainAppUiState,
    authUser: AuthUserSnapshot?,
    settings: LocalUserSettings,
    myanmarLocations: List<MyanmarLocationModel>,
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    currentThemeMode: MyanAlertThemeMode,
    onSelectThemeMode: (MyanAlertThemeMode) -> Unit,
    hasNotificationPermission: Boolean,
    hasLocationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onEmailSignIn: (String, String) -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    onSaveLocation: (String, String, String) -> Unit,
    onUpdateNotificationSettings: (Boolean, String, Boolean, Boolean) -> Unit,
    onSyncFcmNow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isBurmese = currentLanguage == AppLanguage.MYANMAR

    var showEmailForm by remember { mutableStateOf(false) }
    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    var regionInput by remember { mutableStateOf(settings.primaryRegion) }
    var townshipInput by remember { mutableStateOf(settings.primaryTownship) }
    var villageInput by remember { mutableStateOf(settings.primaryVillage) }

    LaunchedEffect(settings.primaryRegion, settings.primaryTownship, settings.primaryVillage) {
        regionInput = settings.primaryRegion
        townshipInput = settings.primaryTownship
        villageInput = settings.primaryVillage
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 1. Firebase Auth Account Card
            item {
                MyanmarSectionCard(highlightedBorder = true) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Outlined.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = if (isBurmese) "အကောင့်နှင့် လုံခြုံရေး" else "Account & Authentication",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }

                    if (authUser != null) {
                        Text(
                            text = authUser.displayName.ifBlank { authUser.email },
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = authUser.email,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        EmergencySeverityBadge(
                            level = if (authUser.isEmailVerified) EmergencySeverityLevel.SAFE else EmergencySeverityLevel.WARNING,
                            label = if (authUser.isEmailVerified) {
                                if (isBurmese) "အတည်ပြုပြီး Firebase အကောင့်" else "Verified Firebase Account"
                            } else {
                                if (isBurmese) "အီးမေးလ် အတည်ပြုရန်လို" else "Email Unverified"
                            },
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = onSignOut,
                                enabled = !uiState.authBusy,
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text(if (isBurmese) " ထွက်မည်" else " Sign Out")
                            }
                            OutlinedButton(
                                onClick = { showDeleteConfirm = true },
                                enabled = !uiState.authBusy,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text(if (isBurmese) " အကောင့်ဖျက်" else " Delete")
                            }
                        }
                    } else {
                        Text(
                            text = if (isBurmese) {
                                "သင့် Myan+ Alert ဝဘ်အကောင့်၊ တည်နေရာဆက်တင်နှင့် အရေးပေါ် Push အသိပေးချက်များကို ချိတ်ဆက်ရန် Google ဖြင့် ဝင်ရောက်ပါ။"
                            } else {
                                "Sign in with Google to sync your existing Myan+ Alert account, saved townships, Safety ID Pass, and live FCM push notifications."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = onGoogleSignIn,
                            enabled = !uiState.authBusy,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(if (isBurmese) "Google ဖြင့် ဝင်ရောက်မည်" else "Sign In with Google")
                        }
                        TextButton(onClick = { showEmailForm = !showEmailForm }) {
                            Text(
                                if (isBurmese) "အီးမေးလ်ဖြင့် ဝင်ရောက်ရန် (ပံ့ပိုးထားပါက)" else "Or sign in with Email (if enabled)",
                            )
                        }
                        if (showEmailForm) {
                            OutlinedTextField(
                                value = emailInput,
                                onValueChange = { emailInput = it },
                                label = { Text("Email") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                            )
                            OutlinedTextField(
                                value = passwordInput,
                                onValueChange = { passwordInput = it },
                                label = { Text("Password") },
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                            )
                            OutlinedButton(
                                onClick = { onEmailSignIn(emailInput, passwordInput) },
                                enabled = !uiState.authBusy,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(if (isBurmese) "အီးမေးလ်ဖြင့် ဝင်မည်" else "Sign In with Email")
                            }
                        }
                    }

                    uiState.statusMessage?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                    uiState.errorMessage?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            // 2. Primary Alert Region & Township
            item {
                MyanmarSectionCard {
                    Text(
                        text = if (isBurmese) "သတိပေးချက် လက်ခံမည့် တည်နေရာ" else "Primary Emergency Alert Region",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        myanmarLocations.distinctBy { it.regionName }.take(15).forEach { loc ->
                            FilterChip(
                                selected = regionInput.equals(loc.regionName, ignoreCase = true),
                                onClick = {
                                    regionInput = loc.regionName
                                    townshipInput = loc.townshipName
                                },
                                label = {
                                    Text(if (isBurmese && loc.regionNameMm.isNotBlank()) loc.regionNameMm else loc.regionName)
                                },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = townshipInput,
                        onValueChange = { townshipInput = it },
                        label = { Text(if (isBurmese) "မြို့နယ်" else "Township") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = villageInput,
                        onValueChange = { villageInput = it },
                        label = { Text(if (isBurmese) "ရပ်ကွက်/ကျေးရွာ (မဖြစ်မနေမဟုတ်)" else "Ward / Village (Optional)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    Button(
                        onClick = { onSaveLocation(regionInput, townshipInput, villageInput) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (isBurmese) "တည်နေရာ သိမ်းဆည်းမည်" else "Save Alert Location")
                    }
                }
            }

            // 3. Notifications, Channels & FCM Status
            item {
                MyanmarSectionCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = if (isBurmese) "အသိပေးချက်နှင့် FCM ချိတ်ဆက်မှု" else "Notifications & FCM Status",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    Text(
                        text = buildString {
                            append("Device ID: ${settings.deviceId.ifBlank { "(pending)" }}\n")
                            append("FCM Token: ${settings.lastFcmTokenMasked.ifBlank { "(not registered)" }}\n")
                            append("Sync Status: ${settings.lastFcmSyncStatus}\n")
                            append("Channels: CRITICAL_EMERGENCY · WARNING_ALERTS · GENERAL_ANNOUNCEMENTS · TEST_NOTIFICATIONS")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(if (isBurmese) "အရေးပေါ် တုန်ခါမှု" else "Emergency Vibration")
                        Switch(
                            checked = settings.vibrationEnabled,
                            onCheckedChange = {
                                onUpdateNotificationSettings(
                                    settings.notificationEnabled,
                                    settings.alarmSound,
                                    it,
                                    settings.repeatAlarm,
                                )
                            },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onSyncFcmNow,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(if (isBurmese) " FCM စစ်မည်" else " Sync FCM")
                        }
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                }
                                context.startActivity(intent)
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(if (isBurmese) "ချန်နယ် ဆက်တင်" else "Channel Settings")
                        }
                    }
                    if (!hasNotificationPermission) {
                        Button(onClick = onRequestNotificationPermission, modifier = Modifier.fillMaxWidth()) {
                            Text(if (isBurmese) "Android အသိပေးခွင့်ပြုချက် ဖွင့်မည်" else "Grant Notification Permission")
                        }
                    }
                    if (!hasLocationPermission) {
                        OutlinedButton(onClick = onRequestLocationPermission, modifier = Modifier.fillMaxWidth()) {
                            Text(if (isBurmese) "GPS တည်နေရာ ခွင့်ပြုချက် ဖွင့်မည်" else "Grant Location Permission")
                        }
                    }
                }
            }

            // 4. Language & Theme
            item {
                MyanmarSectionCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Outlined.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = if (isBurmese) "ဘာသာစကားနှင့် အသွင်အပြင်" else "Language & Appearance",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = currentLanguage == AppLanguage.MYANMAR,
                            onClick = { onSelectLanguage(AppLanguage.MYANMAR) },
                            label = { Text("မြန်မာ (Default)") },
                        )
                        FilterChip(
                            selected = currentLanguage == AppLanguage.ENGLISH,
                            onClick = { onSelectLanguage(AppLanguage.ENGLISH) },
                            label = { Text("English") },
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = currentThemeMode == MyanAlertThemeMode.LIGHT,
                            onClick = { onSelectThemeMode(MyanAlertThemeMode.LIGHT) },
                            leadingIcon = { Icon(Icons.Outlined.LightMode, null, Modifier.size(16.dp)) },
                            label = { Text(if (isBurmese) "ဆင်စွယ်ရောင်" else "Warm Ivory") },
                        )
                        FilterChip(
                            selected = currentThemeMode == MyanAlertThemeMode.DARK,
                            onClick = { onSelectThemeMode(MyanAlertThemeMode.DARK) },
                            leadingIcon = { Icon(Icons.Outlined.DarkMode, null, Modifier.size(16.dp)) },
                            label = { Text(if (isBurmese) "ညအမှောင်" else "Obsidian") },
                        )
                        FilterChip(
                            selected = currentThemeMode == MyanAlertThemeMode.SYSTEM,
                            onClick = { onSelectThemeMode(MyanAlertThemeMode.SYSTEM) },
                            leadingIcon = { Icon(Icons.Outlined.SettingsBrightness, null, Modifier.size(16.dp)) },
                            label = { Text(if (isBurmese) "စနစ်အတိုင်း" else "System") },
                        )
                    }
                }
            }

            // 5. Privacy Policy & Build Security Info
            item {
                MyanmarSectionCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Outlined.PrivacyTip, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = if (isBurmese) "ကိုယ်ရေးလုံခြုံမှုနှင့် စနစ်အချက်အလက်" else "Privacy Policy & App Disclosure",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    Text(
                        text = if (isBurmese) {
                            "Myan+ Alert သည် GPS တည်နေရာကို နောက်ကွယ်တွင် အလိုအလျောက် မစုဆောင်းပါ။ ဘေးကင်းရေး ID ကတ် အချက်အလက်များကို သင့်ခွင့်ပြုချက်ဖြင့်သာ သိမ်းဆည်းပြီး အချိန်မရွေး ရုပ်သိမ်း/ဖျက်သိမ်းနိုင်ပါသည်။\nVersion ${BuildConfig.VERSION_NAME} (${BuildConfig.APPLICATION_ID})"
                        } else {
                            "Myan+ Alert does not collect background GPS location. Safety ID Pass records are stored only with explicit consent and can be revoked or deleted anytime. All traffic uses HTTPS TLS.\nVersion ${BuildConfig.VERSION_NAME} (${BuildConfig.APPLICATION_ID})"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(if (isBurmese) "အကောင့်ဖျက်သိမ်းရန် အတည်ပြုပါ" else "Confirm Account Deletion") },
            text = {
                Text(
                    if (isBurmese) {
                        "သင့် Firebase Authentication အကောင့်ကို ဖျက်သိမ်းရန် သေချာပါသလား? ဤလုပ်ဆောင်ချက်ကို ပြန်ပြင်၍ မရပါ။"
                    } else {
                        "Are you sure you want to permanently delete your Firebase Authentication account? This action cannot be undone."
                    },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccount()
                    },
                ) {
                    Text(if (isBurmese) "အတည်ပြုဖျက်မည်" else "Delete Account", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(if (isBurmese) "ပယ်ဖျက်မည်" else "Cancel")
                }
            },
        )
    }
}
