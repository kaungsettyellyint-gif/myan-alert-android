package com.myanalert.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.myanalert.android.core.designsystem.component.EmergencySeverityBadge
import com.myanalert.android.core.designsystem.component.EmergencySeverityLevel
import com.myanalert.android.core.designsystem.component.GoldModuleBadge
import com.myanalert.android.core.designsystem.component.MyanmarSectionCard
import com.myanalert.android.core.designsystem.theme.MyanAlertTheme
import com.myanalert.android.core.model.AlertSeverityLevel
import com.myanalert.android.core.model.BackendHealthModel
import com.myanalert.android.core.model.EmergencyAlertItem
import com.myanalert.android.data.firebase.AuthUserSnapshot
import com.myanalert.android.data.local.LocalUserSettings

@Composable
fun HomeScreen(
    isBurmese: Boolean,
    isOnline: Boolean,
    authUser: AuthUserSnapshot?,
    settings: LocalUserSettings,
    backendHealth: BackendHealthModel?,
    alerts: List<EmergencyAlertItem>,
    unreadCount: Int,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onRefresh: () -> Unit,
    onOpenAlert: (String) -> Unit,
    onOpenAlertsTab: () -> Unit,
    onOpenMapTab: () -> Unit,
    onOpenSafetyPassTab: () -> Unit,
    onOpenSosDirectory: () -> Unit,
    onOpenSafetyGuides: () -> Unit,
    onSignInClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val emergencyColors = MyanAlertTheme.emergencyColors
    val topAlert = alerts.firstOrNull {
        it.severityLevel == AlertSeverityLevel.CRITICAL || it.severityLevel == AlertSeverityLevel.WARNING
    } ?: alerts.firstOrNull()

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (!isOnline) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = emergencyColors.warningContainer,
                        border = BorderStroke(1.dp, emergencyColors.warning.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CloudOff,
                                contentDescription = null,
                                tint = emergencyColors.warning,
                            )
                            Text(
                                text = if (isBurmese) {
                                    "အင်တာနက် ပြတ်တောက်နေပါသည် — သိမ်းဆည်းထားသော သတိပေးချက်များ၊ အရေးပေါ်ဖုန်းနံပါတ်များနှင့် လမ်းညွှန်များကို ဆက်လက်အသုံးပြုနိုင်ပါသည်။"
                                } else {
                                    "Offline mode — Cached alerts, Myanmar emergency hotlines, safety guides, and your Safety ID Pass remain available."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = emergencyColors.onWarningContainer,
                            )
                        }
                    }
                }
            }

            // Hero Citizen Safety Hub Card
            item {
                MyanmarSectionCard(highlightedBorder = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GoldModuleBadge(
                            icon = Icons.Outlined.Shield,
                            label = if (isBurmese) {
                                "${settings.primaryTownship} · ${settings.primaryRegion}"
                            } else {
                                "${settings.primaryTownship}, ${settings.primaryRegion}"
                            },
                        )
                        IconButton(onClick = onRefresh) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = if (isBurmese) "ပြန်လည်စစ်ဆေးမည်" else "Refresh",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    Text(
                        text = if (isBurmese) {
                            "မြန်မာနိုင်ငံ ပြည်သူ့ဘေးကင်းရေး ဗဟိုဌာန"
                        } else {
                            "Myanmar Citizen Safety Hub"
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        EmergencySeverityBadge(
                            level = if (backendHealth?.ok == true) EmergencySeverityLevel.SAFE else EmergencySeverityLevel.ADVISORY,
                            label = when {
                                backendHealth?.fcmTransportReady == true ->
                                    if (isBurmese) "FCM စနစ် အဆင်သင့်ဖြစ်သည်" else "FCM Live & Ready"
                                backendHealth?.ok == true ->
                                    if (isBurmese) "စနစ်ချိတ်ဆက်ပြီး" else "Backend Connected"
                                isOnline ->
                                    if (isBurmese) "ချိတ်ဆက်နေသည်..." else "Connecting..."
                                else ->
                                    if (isBurmese) "အော့ဖ်လိုင်း" else "Offline Cache"
                            },
                        )
                        if (unreadCount > 0) {
                            EmergencySeverityBadge(
                                level = EmergencySeverityLevel.WARNING,
                                label = if (isBurmese) "မဖတ်ရသေး $unreadCount ခု" else "$unreadCount Unread",
                            )
                        }
                    }

                    if (!backendHealth?.clockYangon.isNullOrBlank()) {
                        Text(
                            text = if (isBurmese) {
                                "မြန်မာစံတော်ချိန်: ${backendHealth?.clockYangon}"
                            } else {
                                "Myanmar Time: ${backendHealth?.clockYangon}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Notification Permission or Sign-In Action Card
            if (!hasNotificationPermission || authUser == null) {
                item {
                    MyanmarSectionCard {
                        Text(
                            text = if (isBurmese) {
                                "အရေးပေါ် အသိပေးချက်များ လက်ခံရန် ပြင်ဆင်ပါ"
                            } else {
                                "Enable Real-Time Emergency Push Alerts"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (isBurmese) {
                                "အက်ပ်ပိတ်ထားချိန်တွင်ပင် ငလျင်၊ မုန်တိုင်းနှင့် ရေကြီးမှု သတိပေးချက်များ လက်ခံနိုင်ရန် အကောင့်ဝင်ပြီး အသိပေးခွင့်ပြုချက် ဖွင့်ထားပါ။"
                            } else {
                                "Sign in with Google and enable Android notifications to receive critical earthquake, cyclone, and flood alerts even when the app is closed."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (!hasNotificationPermission) {
                                Button(
                                    onClick = onRequestNotificationPermission,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(if (isBurmese) "ခွင့်ပြုချက်ဖွင့်မည်" else "Allow Alerts")
                                }
                            }
                            if (authUser == null) {
                                OutlinedButton(
                                    onClick = onSignInClick,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(if (isBurmese) "Google ဝင်မည်" else "Sign In")
                                }
                            }
                        }
                    }
                }
            }

            // Latest Alert Spotlight
            item {
                MyanmarSectionCard(
                    highlightedBorder = topAlert?.severityLevel == AlertSeverityLevel.CRITICAL,
                    modifier = Modifier.clickable {
                        if (topAlert != null) onOpenAlert(topAlert.id) else onOpenAlertsTab()
                    },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (isBurmese) "နောက်ဆုံး သတိပေးချက်" else "Latest Emergency Alert",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (isBurmese) "အားလုံးကြည့်မည်" else "View All",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { onOpenAlertsTab() },
                        )
                    }

                    if (topAlert != null) {
                        EmergencySeverityBadge(
                            level = mapSeverityToBadge(topAlert.severityLevel),
                            label = severityLabel(topAlert.severityLevel, isBurmese),
                        )
                        Text(
                            text = topAlert.localizedTitle(isBurmese),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = topAlert.localizedBody(isBurmese),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${topAlert.region}${if (topAlert.township.isNotBlank()) " · ${topAlert.township}" else ""} · ${topAlert.sourceLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        EmergencySeverityBadge(
                            level = EmergencySeverityLevel.SAFE,
                            label = if (isBurmese) "လက်ရှိ အရေးပေါ်သတိပေးချက် မရှိသေးပါ" else "No Active Emergency Alerts",
                        )
                        Text(
                            text = if (isBurmese) {
                                "တရားဝင် အတည်ပြုထားသော သတိပေးချက်အသစ်များ ထုတ်ပြန်သည့်အခါ ဤနေရာတွင် ချက်ချင်းပြသပါမည်။"
                            } else {
                                "Verified emergency alerts and official announcements from Myan+ Alert will appear here immediately."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Emergency SOS Prominent Card
            item {
                Button(
                    onClick = onOpenSosDirectory,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = emergencyColors.critical,
                        contentColor = androidx.compose.ui.graphics.Color.White,
                    ),
                    contentPadding = PaddingValues(vertical = 16.dp, horizontal = 18.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Call,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = if (isBurmese) {
                            "  အရေးပေါ် SOS နှင့် ဖုန်းနံပါတ်များ (199 · 191 · 192)"
                        } else {
                            "  Emergency SOS & Hotlines (199 · 191 · 192)"
                        },
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
            }

            // Quick Actions Grid (2x2)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    QuickActionTile(
                        icon = Icons.Outlined.Map,
                        title = if (isBurmese) "မြေပုံနှင့် လမ်းညွှန်" else "Map & Navi",
                        subtitle = if (isBurmese) "ဘေးကင်းလမ်းကြောင်း" else "Safe routing",
                        onClick = onOpenMapTab,
                        modifier = Modifier.weight(1f),
                    )
                    QuickActionTile(
                        icon = Icons.Outlined.Badge,
                        title = if (isBurmese) "ဘေးကင်းရေး ID ကတ်" else "Safety ID Pass",
                        subtitle = if (isBurmese) "QR ကုဒ်နှင့် ကျန်းမာရေး" else "Offline QR card",
                        onClick = onOpenSafetyPassTab,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    QuickActionTile(
                        icon = Icons.Outlined.MenuBook,
                        title = if (isBurmese) "ဘေးကင်းရေး လမ်းညွှန်" else "Safety Guides",
                        subtitle = if (isBurmese) "အော့ဖ်လိုင်း ၁၀ မျိုး" else "10 offline guides",
                        onClick = onOpenSafetyGuides,
                        modifier = Modifier.weight(1f),
                    )
                    QuickActionTile(
                        icon = Icons.Outlined.NotificationsActive,
                        title = if (isBurmese) "သတိပေးချက် မှတ်တမ်း" else "Alert History",
                        subtitle = if (isBurmese) "စုစုပေါင်း ${alerts.size} ခု" else "${alerts.size} cached",
                        onClick = onOpenAlertsTab,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Transparency Disclosure Card
            item {
                MyanmarSectionCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = if (isBurmese) "အချက်အလက် ပွင့်လင်းမြင်သာမှု" else "Information Transparency",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        text = if (isBurmese) {
                            "Myan+ Alert သည် ပြည်သူ့ဘေးကင်းရေး သတင်းအချက်အလက်စနစ် ဖြစ်ပြီး အတည်ပြုပြီးသော သတင်းများနှင့် ခန့်မှန်းချက်များကို ရှင်းလင်းစွာ ခွဲခြားဖော်ပြပါသည်။"
                        } else {
                            "Myan+ Alert clearly distinguishes verified emergency alerts, meteorological forecasts, and community reports. Always follow local civil defense instructions during disasters."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MyanmarSectionCard(modifier = modifier.clickable(onClick = onClick)) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(26.dp),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

fun mapSeverityToBadge(level: AlertSeverityLevel): EmergencySeverityLevel = when (level) {
    AlertSeverityLevel.CRITICAL -> EmergencySeverityLevel.CRITICAL
    AlertSeverityLevel.WARNING -> EmergencySeverityLevel.WARNING
    AlertSeverityLevel.ADVISORY, AlertSeverityLevel.INFORMATIONAL -> EmergencySeverityLevel.ADVISORY
    AlertSeverityLevel.ALL_CLEAR -> EmergencySeverityLevel.SAFE
}

fun severityLabel(level: AlertSeverityLevel, isBurmese: Boolean): String = when (level) {
    AlertSeverityLevel.CRITICAL -> if (isBurmese) "အရေးပေါ် အနီရောင်" else "Critical Emergency"
    AlertSeverityLevel.WARNING -> if (isBurmese) "အဆင့်မြင့် သတိပေးချက်" else "Warning Alert"
    AlertSeverityLevel.ADVISORY -> if (isBurmese) "သတိပြုရန်" else "Advisory / Watch"
    AlertSeverityLevel.INFORMATIONAL -> if (isBurmese) "အသိပေးချက်" else "Informational"
    AlertSeverityLevel.ALL_CLEAR -> if (isBurmese) "ဘေးကင်းလုံခြုံ" else "All Clear"
}
