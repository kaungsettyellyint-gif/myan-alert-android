package com.myanalert.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.myanalert.android.core.designsystem.component.EmergencySeverityBadge
import com.myanalert.android.core.designsystem.component.MyanmarSectionCard
import com.myanalert.android.core.model.AlertSeverityLevel
import com.myanalert.android.core.model.EmergencyAlertItem
import com.myanalert.android.ui.viewmodel.AlertFilterTab
import com.myanalert.android.ui.viewmodel.AlertsUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AlertsScreen(
    uiState: AlertsUiState,
    isBurmese: Boolean,
    isOnline: Boolean,
    onFilterSelected: (AlertFilterTab) -> Unit,
    onSearchChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onSelectAlert: (String?) -> Unit,
    onOpenAlertOnMap: (EmergencyAlertItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBurmese) "အရေးပေါ် သတိပေးချက် ဗဟိုဌာန" else "Emergency Alert Center",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = if (!isOnline) {
                                if (isBurmese) "အော့ဖ်လိုင်း — သိမ်းဆည်းထားသော သတိပေးချက်များ" else "Offline — Showing cached alerts"
                            } else {
                                if (isBurmese) "တိုက်ရိုက် Firestore Enterprise စနစ်" else "Live Firestore Enterprise Sync"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = if (isBurmese) "ပြန်ဖတ်မည်" else "Refresh",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            if (uiState.isRefreshing) {
                item {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }

            item {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotBlank()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Outlined.Close, contentDescription = null)
                            }
                        }
                    },
                    placeholder = {
                        Text(
                            if (isBurmese) "တိုင်းဒေသကြီး၊ မြို့နယ် သို့မဟုတ် ဘေးအန္တရာယ် ရှာဖွေပါ..." else "Search region, township, or hazard...",
                        )
                    },
                )
            }

            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AlertFilterTab.entries.forEach { tab ->
                        val label = when (tab) {
                            AlertFilterTab.ALL -> if (isBurmese) "အားလုံး" else "All"
                            AlertFilterTab.CRITICAL_WARNING -> if (isBurmese) "အရေးပေါ်" else "Critical & Warning"
                            AlertFilterTab.ANNOUNCEMENTS -> if (isBurmese) "ကြေညာချက်" else "Announcements"
                            AlertFilterTab.UNREAD -> if (isBurmese) "မဖတ်ရသေး" else "Unread"
                        }
                        FilterChip(
                            selected = uiState.selectedFilter == tab,
                            onClick = { onFilterSelected(tab) },
                            label = { Text(label) },
                        )
                    }
                }
            }

            if (uiState.errorMessage != null) {
                item {
                    MyanmarSectionCard {
                        Text(
                            text = uiState.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            if (uiState.alerts.isEmpty()) {
                item {
                    MyanmarSectionCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsNone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp),
                            )
                            Text(
                                text = if (isBurmese) "သတိပေးချက် မရှိသေးပါ" else "No matching alerts",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (isBurmese) {
                                    "အတည်ပြုပြီးသော အရေးပေါ်သတိပေးချက်များ ထုတ်ပြန်ပါက ဤနေရာတွင် ချက်ချင်းပြသပြီး အော့ဖ်လိုင်းသိမ်းဆည်းပေးပါမည်။"
                                } else {
                                    "Verified alerts and official publications will sync here automatically and remain cached offline."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(uiState.alerts, key = { it.id }) { alert ->
                    MyanmarSectionCard(
                        highlightedBorder = !alert.isRead || alert.severityLevel == AlertSeverityLevel.CRITICAL,
                        modifier = Modifier.clickable { onSelectAlert(alert.id) },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            EmergencySeverityBadge(
                                level = mapSeverityToBadge(alert.severityLevel),
                                label = if (alert.isTest) {
                                    if (isBurmese) "စမ်းသပ်ချက်" else "TEST ALERT"
                                } else {
                                    severityLabel(alert.severityLevel, isBurmese)
                                },
                            )
                            if (!alert.isRead) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                )
                            }
                        }

                        Text(
                            text = alert.localizedTitle(isBurmese),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = alert.localizedBody(isBurmese),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${alert.region}${if (alert.township.isNotBlank()) " · ${alert.township}" else ""} · ${alert.category.uppercase()} · ${alert.sourceLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    uiState.selectedAlert?.let { selected ->
        AlertDialog(
            onDismissRequest = { onSelectAlert(null) },
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EmergencySeverityBadge(
                        level = mapSeverityToBadge(selected.severityLevel),
                        label = severityLabel(selected.severityLevel, isBurmese),
                    )
                    Text(
                        text = selected.localizedTitle(isBurmese),
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = selected.localizedBody(isBurmese),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    val instructions = selected.localizedInstructions(isBurmese)
                    if (instructions.isNotBlank()) {
                        Text(
                            text = if (isBurmese) "ဘေးကင်းရေး ညွှန်ကြားချက်" else "Safety Instructions",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = instructions,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    Text(
                        text = buildString {
                            append(if (isBurmese) "ဒေသ: " else "Area: ")
                            append(selected.region)
                            if (selected.township.isNotBlank()) append(" · ${selected.township}")
                            append("\n")
                            append(if (isBurmese) "ရင်းမြစ်: " else "Source: ")
                            append(selected.sourceLabel)
                            if (selected.createdAtIso.isNotBlank()) {
                                append("\n")
                                append(if (isBurmese) "အချိန်: " else "Time: ")
                                append(selected.createdAtIso.take(19).replace('T', ' '))
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { onSelectAlert(null) }) {
                    Text(if (isBurmese) "ပိတ်မည်" else "Close")
                }
            },
            dismissButton = if (selected.latitude != null && selected.longitude != null) {
                {
                    TextButton(
                        onClick = {
                            onSelectAlert(null)
                            onOpenAlertOnMap(selected)
                        },
                    ) {
                        Icon(Icons.Outlined.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(if (isBurmese) " မြေပုံတွင်ကြည့်မည်" else " View on Map")
                    }
                }
            } else {
                null
            },
        )
    }
}
