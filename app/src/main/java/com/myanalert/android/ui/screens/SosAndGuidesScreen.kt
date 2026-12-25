package com.myanalert.android.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.myanalert.android.core.designsystem.component.EmergencySeverityBadge
import com.myanalert.android.core.designsystem.component.EmergencySeverityLevel
import com.myanalert.android.core.designsystem.component.MyanmarSectionCard
import com.myanalert.android.core.designsystem.theme.MyanAlertTheme
import com.myanalert.android.core.model.InputSanitizer
import com.myanalert.android.ui.viewmodel.SosDirectoryUiState

@Composable
fun SosDirectoryScreen(
    uiState: SosDirectoryUiState,
    isBurmese: Boolean,
    hasLocationPermission: Boolean,
    onRequestLocationPermission: () -> Unit,
    onShareLocationWithConsent: ((String) -> Unit) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val emergencyColors = MyanAlertTheme.emergencyColors
    var showLocationConsentDialog by remember { mutableStateOf(false) }

    fun openDialer(rawPhone: String) {
        val safe = InputSanitizer.sanitizeDialablePhone(rawPhone) ?: return
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$safe"))
        context.startActivity(intent)
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                    Text(
                        text = if (isBurmese) "အရေးပေါ် SOS နှင့် ကယ်ဆယ်ရေးလမ်းညွှန်" else "Emergency SOS & Rescue Directory",
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
            }

            // Explicit Consent GPS Location Share
            item {
                MyanmarSectionCard(highlightedBorder = true) {
                    Text(
                        text = if (isBurmese) "တည်နေရာ SOS မျှဝေခြင်း (ခွင့်ပြုချက်ဖြင့်)" else "Share Emergency GPS Location (Explicit Consent)",
                        style = MaterialTheme.typography.titleMedium,
                        color = emergencyColors.critical,
                    )
                    Text(
                        text = if (isBurmese) {
                            "သင့်တည်နေရာကို အလိုအလျောက် မမျှဝေပါ။ ခလုတ်နှိပ်ပြီး အတည်ပြုမှသာ SMS / Messenger ဖြင့် မိသားစု သို့မဟုတ် ကယ်ဆယ်ရေးသို့ မျှဝေပေးပါမည်။"
                        } else {
                            "Your GPS coordinates are never shared automatically. Tap below to explicitly confirm and share your current location via SMS or messaging apps."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = {
                            if (hasLocationPermission) {
                                showLocationConsentDialog = true
                            } else {
                                onRequestLocationPermission()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = emergencyColors.critical),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(if (isBurmese) "  လက်ရှိ GPS တည်နေရာ မျှဝေမည်" else "  Share My GPS Location")
                    }
                    uiState.errorMessage?.let { err ->
                        Text(text = err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            // Official Myanmar Emergency Hotlines
            item {
                Text(
                    text = if (isBurmese) "မြန်မာနိုင်ငံ တရားဝင် အရေးပေါ် ဖုန်းနံပါတ်များ" else "Myanmar Emergency Numbers (Country: MM)",
                    style = MaterialTheme.typography.titleMedium,
                )
            }

            items(uiState.contacts, key = { it.id }) { contact ->
                val isOfficial = contact.verificationStatus == "official_verified"
                val dialable = InputSanitizer.sanitizeDialablePhone(contact.phone)
                MyanmarSectionCard(highlightedBorder = isOfficial) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            EmergencySeverityBadge(
                                level = if (isOfficial) EmergencySeverityLevel.SAFE else EmergencySeverityLevel.ADVISORY,
                                label = if (isOfficial) {
                                    if (isBurmese) "မြန်မာ တရားဝင်နံပါတ်" else "Myanmar Official Short Code"
                                } else {
                                    if (isBurmese) "ဒေသခံ/စိစစ်ရန်" else "Community / Verify Locally"
                                },
                            )
                            Text(
                                text = if (isBurmese && contact.nameMm.isNotBlank()) contact.nameMm else contact.name,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "${contact.region} · ${contact.phone}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            if (contact.notes.isNotBlank()) {
                                Text(
                                    text = contact.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (dialable != null) {
                            OutlinedButton(onClick = { openDialer(dialable) }) {
                                Icon(Icons.Outlined.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text(if (isBurmese) " ခေါ်မည်" else " Call")
                            }
                        }
                    }
                }
            }

            // Verified Rescue Organizations from live backend `/api/org/public`
            item {
                Text(
                    text = if (isBurmese) "အတည်ပြုပြီး ကယ်ဆယ်ရေးအဖွဲ့အစည်းများ" else "Verified Rescue Organizations",
                    style = MaterialTheme.typography.titleMedium,
                )
            }

            if (uiState.rescueOrgs.isEmpty()) {
                item {
                    MyanmarSectionCard {
                        Text(
                            text = if (isBurmese) {
                                "လက်ရှိအချိန်တွင် တရားဝင်စိစစ်အတည်ပြုပြီးသော ကယ်ဆယ်ရေးအဖွဲ့အစည်း စာရင်းမရှိသေးပါ။ အရေးပေါ်အခြေအနေတွင် 199 (မီးသတ်)၊ 191 (ရဲ)၊ 192 (လူနာတင်ယာဉ်) သို့ ဆက်သွယ်ပါ။"
                            } else {
                                "No verified rescue organizations are currently published in the live directory. Use official Myanmar short codes 199 (Fire), 191 (Police), or 192 (Ambulance)."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                items(uiState.rescueOrgs, key = { it.id }) { org ->
                    val dialable = InputSanitizer.sanitizeDialablePhone(org.phone)
                    MyanmarSectionCard {
                        Text(
                            text = if (isBurmese && org.nameMm.isNotBlank()) org.nameMm else org.name,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "${org.region} · ${org.township} · ${org.availabilityStatus}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (dialable != null) {
                            OutlinedButton(onClick = { openDialer(dialable) }) {
                                Icon(Icons.Outlined.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text(" ${org.phone}")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLocationConsentDialog) {
        AlertDialog(
            onDismissRequest = { showLocationConsentDialog = false },
            title = {
                Text(if (isBurmese) "GPS တည်နေရာ မျှဝေရန် အတည်ပြုပါ" else "Confirm GPS Location Sharing")
            },
            text = {
                Text(
                    if (isBurmese) {
                        "သင့်လက်ရှိ GPS ကိုသြဒိနိတ်ကို သင်ရွေးချယ်သော အက်ပ် (SMS/Messenger) သို့ ပေးပို့ရန် ခွင့်ပြုပါသလား?"
                    } else {
                        "Allow Myan+ Alert to read your current GPS coordinates and open your share sheet so you can send them to trusted contacts?"
                    },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLocationConsentDialog = false
                        onShareLocationWithConsent { shareText ->
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share SOS Location"))
                        }
                    },
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(if (isBurmese) " အတည်ပြုမျှဝေမည်" else " Confirm & Share")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLocationConsentDialog = false }) {
                    Text(if (isBurmese) "ပယ်ဖျက်မည်" else "Cancel")
                }
            },
        )
    }
}

@Composable
fun SafetyGuidesScreen(
    uiState: SosDirectoryUiState,
    isBurmese: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expandedId by remember { mutableStateOf<String?>(uiState.safetyGuides.firstOrNull()?.id) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                    Text(
                        text = if (isBurmese) "အော့ဖ်လိုင်း ဘေးကင်းရေး လမ်းညွှန်များ" else "Offline Disaster Safety Guides",
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
            }

            items(uiState.safetyGuides, key = { it.id }) { guide ->
                val expanded = expandedId == guide.id
                MyanmarSectionCard(
                    highlightedBorder = expanded,
                    modifier = Modifier.clickable { expandedId = if (expanded) null else guide.id },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (isBurmese && guide.titleMm.isNotBlank()) guide.titleMm else guide.title,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = null,
                        )
                    }
                    if (expanded) {
                        val beforeList = if (isBurmese && guide.beforeMm.isNotEmpty()) guide.beforeMm else guide.before
                        val duringList = if (isBurmese && guide.duringMm.isNotEmpty()) guide.duringMm else guide.during
                        val afterList = if (isBurmese && guide.afterMm.isNotEmpty()) guide.afterMm else guide.after

                        if (beforeList.isNotEmpty()) {
                            Text(
                                text = if (isBurmese) "ကြိုတင်ပြင်ဆင်မှု" else "Before",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            beforeList.forEach { step ->
                                Text("• $step", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        if (duringList.isNotEmpty()) {
                            Text(
                                text = if (isBurmese) "ဖြစ်ပွားနေစဉ်" else "During",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                            duringList.forEach { step ->
                                Text("• $step", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        if (afterList.isNotEmpty()) {
                            Text(
                                text = if (isBurmese) "ဖြစ်ပွားပြီးနောက်" else "After",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            afterList.forEach { step ->
                                Text("• $step", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}
