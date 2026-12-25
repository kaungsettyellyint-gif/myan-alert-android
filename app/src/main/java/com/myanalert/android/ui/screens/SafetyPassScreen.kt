package com.myanalert.android.ui.screens

import android.annotation.SuppressLint
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.myanalert.android.core.designsystem.component.EmergencySeverityBadge
import com.myanalert.android.core.designsystem.component.EmergencySeverityLevel
import com.myanalert.android.core.designsystem.component.MyanmarSectionCard
import com.myanalert.android.core.model.CitizenPassTokenHelper
import com.myanalert.android.core.model.CitizenSafetyPassModel
import com.myanalert.android.data.firebase.AuthUserSnapshot
import com.myanalert.android.ui.viewmodel.SafetyPassUiState
import com.myanalert.android.util.QrCodeGenerator
import java.util.concurrent.Executors

@Composable
fun SafetyPassScreen(
    uiState: SafetyPassUiState,
    authUser: AuthUserSnapshot?,
    isBurmese: Boolean,
    hasCameraPermission: Boolean,
    onRequestCameraPermission: () -> Unit,
    onSignInClick: () -> Unit,
    onSavePass: (CitizenSafetyPassModel) -> Unit,
    onRotateToken: () -> Unit,
    onRevokeToken: () -> Unit,
    onLookupQr: (String) -> Unit,
    onDismissLookup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showScanner by remember { mutableStateOf(false) }
    var manualTokenInput by remember { mutableStateOf("") }

    var displayName by remember { mutableStateOf("") }
    var region by remember { mutableStateOf("Yangon Region") }
    var township by remember { mutableStateOf("Kyauktada") }
    var emergencyContactName by remember { mutableStateOf("") }
    var emergencyContactPhone by remember { mutableStateOf("") }
    var bloodType by remember { mutableStateOf("") }
    var medicalInfo by remember { mutableStateOf("") }
    var emergencyNotes by remember { mutableStateOf("") }
    var consentAccepted by remember { mutableStateOf(false) }
    var sharePublicInfo by remember { mutableStateOf(true) }
    var shareContacts by remember { mutableStateOf(true) }
    var shareMedical by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.pass, authUser) {
        val p = uiState.pass
        if (p != null) {
            displayName = p.displayName
            region = p.region
            township = p.township
            emergencyContactName = p.emergencyContactName
            emergencyContactPhone = p.emergencyContactPhone
            bloodType = p.bloodType
            medicalInfo = p.medicalInfo
            emergencyNotes = p.emergencyNotes
            consentAccepted = p.consentAccepted
            sharePublicInfo = p.sharePublicEmergencyInfo
            shareContacts = p.shareEmergencyContacts
            shareMedical = p.shareMedicalInfo
        } else if (authUser != null && displayName.isBlank()) {
            displayName = authUser.displayName
        }
    }

    val qrBitmap = remember(uiState.pass?.activePassToken, uiState.pass?.qrActive) {
        val token = uiState.pass?.activePassToken.orEmpty()
        if (uiState.pass?.qrActive == true && CitizenPassTokenHelper.isValidToken(token)) {
            QrCodeGenerator.generateQrBitmap(CitizenPassTokenHelper.buildQrPayload(token), 560)
        } else {
            null
        }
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
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isBurmese) "ပြည်သူ့ ဘေးကင်းရေး ID ကတ်" else "Citizen Safety ID Pass",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    OutlinedButton(
                        onClick = {
                            if (hasCameraPermission) showScanner = true else onRequestCameraPermission()
                        },
                    ) {
                        Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(if (isBurmese) " QR စကန်" else " Scan QR")
                    }
                }
            }

            // Mandatory Honest Non-Government Verification Disclosure
            item {
                MyanmarSectionCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Outlined.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = if (isBurmese) "ကိုယ်တိုင်ဖြည့်သွင်းသော အရေးပေါ်ကတ် (အစိုးရမှတ်ပုံတင် မဟုတ်ပါ)" else "Self-Declared Emergency Card (Not Government ID)",
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                    Text(
                        text = if (isBurmese) {
                            "ဤကတ်သည် အရေးပေါ်ကယ်ဆယ်ရေးအတွက်သာ ဖြစ်ပါသည်။ QR ကုဒ်ထဲတွင် ကိုယ်ရေးအချက်အလက် မပါဝင်ဘဲ ပြန်လည်ရုပ်သိမ်းနိုင်သော လုံခြုံရေးတိုကင် URL သာ ပါဝင်ပါသည်။"
                        } else {
                            "This digital pass is for emergency coordination only and is NOT an official government identity document. The QR code encodes ONLY a revocable token URL—zero raw personal or medical PII is stored inside the QR."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (authUser == null) {
                item {
                    MyanmarSectionCard(highlightedBorder = true) {
                        Icon(Icons.Outlined.Badge, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                        Text(
                            text = if (isBurmese) "သင့်ဘေးကင်းရေး ID ကတ် ဖန်တီးရန် အကောင့်ဝင်ပါ" else "Sign In to Create Your Safety ID Pass",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Button(onClick = onSignInClick, modifier = Modifier.fillMaxWidth()) {
                            Text(if (isBurmese) "Google ဖြင့် ဝင်ရောက်မည်" else "Sign In with Google")
                        }
                    }
                }
            } else {
                // Active Offline QR Card Preview
                if (uiState.pass != null) {
                    item {
                        MyanmarSectionCard(highlightedBorder = true) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = uiState.pass.displayName.ifBlank { authUser.displayName },
                                    style = MaterialTheme.typography.titleLarge,
                                )
                                EmergencySeverityBadge(
                                    level = if (uiState.pass.verificationStatus == "admin_verified") {
                                        EmergencySeverityLevel.SAFE
                                    } else {
                                        EmergencySeverityLevel.ADVISORY
                                    },
                                    label = if (uiState.pass.verificationStatus == "admin_verified") {
                                        if (isBurmese) "Admin အတည်ပြု" else "Admin Verified"
                                    } else {
                                        if (isBurmese) "ကိုယ်တိုင်ဖြည့်သွင်း" else "Self-Declared"
                                    },
                                )
                            }
                            Text(
                                text = "${uiState.pass.township}, ${uiState.pass.region}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (qrBitmap != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Image(
                                        bitmap = qrBitmap.asImageBitmap(),
                                        contentDescription = "Citizen Safety ID QR Code",
                                        modifier = Modifier
                                            .size(210.dp)
                                            .clip(RoundedCornerShape(14.dp)),
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = onRotateToken,
                                        enabled = !uiState.isSaving,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text(if (isBurmese) " QR အသစ်ပြောင်း" else " Rotate QR")
                                    }
                                    OutlinedButton(
                                        onClick = onRevokeToken,
                                        enabled = !uiState.isSaving,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(if (isBurmese) "QR ပိတ်မည်" else "Revoke QR")
                                    }
                                }
                            } else {
                                Text(
                                    text = if (isBurmese) "အများသုံး QR မျှဝေမှု ပိတ်ထားပါသည်" else "Public QR sharing is currently paused/revoked.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                // Editable Pass Form + User-Controlled Visibility Switches
                item {
                    MyanmarSectionCard {
                        Text(
                            text = if (isBurmese) "ကိုယ်ရေးနှင့် အရေးပေါ်အချက်အလက် ပြင်ဆင်ရန်" else "Edit Emergency Pass Details",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            label = { Text(if (isBurmese) "အမည်အပြည့်အစုံ *" else "Full Name *") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = region,
                                onValueChange = { region = it },
                                label = { Text(if (isBurmese) "တိုင်း/ပြည်နယ်" else "Region") },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                            )
                            OutlinedTextField(
                                value = township,
                                onValueChange = { township = it },
                                label = { Text(if (isBurmese) "မြို့နယ်" else "Township") },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                            )
                        }
                        OutlinedTextField(
                            value = emergencyContactName,
                            onValueChange = { emergencyContactName = it },
                            label = { Text(if (isBurmese) "အရေးပေါ်ဆက်သွယ်ရမည့်သူ အမည် *" else "Emergency Contact Name *") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                        )
                        OutlinedTextField(
                            value = emergencyContactPhone,
                            onValueChange = { emergencyContactPhone = it },
                            label = { Text(if (isBurmese) "အရေးပေါ်ဖုန်းနံပါတ် *" else "Emergency Contact Phone *") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                        )
                        OutlinedTextField(
                            value = bloodType,
                            onValueChange = { bloodType = it },
                            label = { Text(if (isBurmese) "သွေးအမျိုးအစား (ဥပမာ O+)" else "Blood Type (e.g., O+)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                        )
                        OutlinedTextField(
                            value = medicalInfo,
                            onValueChange = { medicalInfo = it },
                            label = { Text(if (isBurmese) "ဓာတ်မတည့်မှု / ရောဂါအခံ" else "Allergies / Medical Notes") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = emergencyNotes,
                            onValueChange = { emergencyNotes = it },
                            label = { Text(if (isBurmese) "အရေးပေါ် မှတ်ချက်" else "Emergency Instructions") },
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Text(
                            text = if (isBurmese) "QR စကန်ဖတ်သူ မြင်နိုင်မည့် အချက်အလက် ထိန်းချုပ်မှု" else "QR Privacy Visibility Controls",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        PrivacySwitchRow(
                            label = if (isBurmese) "အမည်နှင့် မြို့နယ် ပြသမည်" else "Share Name & Township via QR",
                            checked = sharePublicInfo,
                            onCheckedChange = { sharePublicInfo = it },
                        )
                        PrivacySwitchRow(
                            label = if (isBurmese) "အရေးပေါ်ဆက်သွယ်ရန် ဖုန်း ပြသမည်" else "Share Emergency Contact via QR",
                            checked = shareContacts,
                            onCheckedChange = { shareContacts = it },
                        )
                        PrivacySwitchRow(
                            label = if (isBurmese) "သွေးအမျိုးအစားနှင့် ကျန်းမာရေး ပြသမည်" else "Share Blood Type & Medical Info via QR",
                            checked = shareMedical,
                            onCheckedChange = { shareMedical = it },
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = consentAccepted, onCheckedChange = { consentAccepted = it })
                            Text(
                                text = if (isBurmese) {
                                    "အရေးပေါ်ကယ်ဆယ်ရေးအတွက် ရွေးချယ်ထားသော အချက်အလက်များကို သိမ်းဆည်းမျှဝေရန် သဘောတူပါသည်။"
                                } else {
                                    "I explicitly consent to storing and sharing my selected emergency fields via my revocable QR token."
                                },
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }

                        Button(
                            onClick = {
                                onSavePass(
                                    CitizenSafetyPassModel(
                                        uid = authUser.uid,
                                        displayName = displayName,
                                        region = region,
                                        township = township,
                                        emergencyContactName = emergencyContactName,
                                        emergencyContactPhone = emergencyContactPhone,
                                        bloodType = bloodType,
                                        medicalInfo = medicalInfo,
                                        emergencyNotes = emergencyNotes,
                                        consentAccepted = consentAccepted,
                                        activePassToken = uiState.pass?.activePassToken.orEmpty(),
                                        qrActive = sharePublicInfo,
                                        verificationStatus = uiState.pass?.verificationStatus ?: "self_declared",
                                        sharePublicEmergencyInfo = sharePublicInfo,
                                        shareEmergencyContacts = shareContacts,
                                        shareMedicalInfo = shareMedical,
                                    ),
                                )
                            },
                            enabled = !uiState.isSaving,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(if (isBurmese) "ဘေးကင်းရေး ID ကတ် သိမ်းဆည်းမည်" else "Save & Activate Safety ID Pass")
                        }

                        uiState.statusMessage?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                        uiState.errorMessage?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            // Manual Token Verification Lookup Fallback
            item {
                MyanmarSectionCard {
                    Text(
                        text = if (isBurmese) "QR တိုကင် ကိုယ်တိုင်စစ်ဆေးရန်" else "Verify Safety Pass Token Manually",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    OutlinedTextField(
                        value = manualTokenInput,
                        onValueChange = { manualTokenInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("https://myanalert-24.ai.studio/id-pass/...") },
                    )
                    OutlinedButton(
                        onClick = { if (manualTokenInput.isNotBlank()) onLookupQr(manualTokenInput) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (isBurmese) "တိုကင်စစ်ဆေးမည်" else "Verify Pass Token")
                    }
                }
            }
        }
    }

    // Native CameraX + ML Kit QR Scanner Dialog
    if (showScanner) {
        AlertDialog(
            onDismissRequest = { showScanner = false },
            title = { Text(if (isBurmese) "Safety ID QR စကန်ဖတ်ပါ" else "Scan Safety ID QR") },
            text = {
                CameraQrScannerBox(
                    onQrDetected = { raw ->
                        showScanner = false
                        onLookupQr(raw)
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = { showScanner = false }) {
                    Text(if (isBurmese) "ပိတ်မည်" else "Close")
                }
            },
        )
    }

    // Scanned Pass Verification Result Dialog
    uiState.scannedLookup?.let { result ->
        AlertDialog(
            onDismissRequest = onDismissLookup,
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    EmergencySeverityBadge(
                        level = if (result.revoked) EmergencySeverityLevel.CRITICAL else EmergencySeverityLevel.ADVISORY,
                        label = when {
                            result.revoked -> if (isBurmese) "ပယ်ဖျက်ပြီး QR" else "REVOKED PASS"
                            result.verificationStatus == "admin_verified" -> if (isBurmese) "Admin အတည်ပြု" else "Admin Verified"
                            else -> if (isBurmese) "ကိုယ်တိုင်ဖြည့်သွင်း (အစိုးရ ID မဟုတ်)" else "Self-Declared (Not Gov ID)"
                        },
                    )
                    Text(result.displayName.ifBlank { "Myan+ Alert Pass" })
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (result.revoked) {
                        Text(
                            if (isBurmese) "ဤ QR တိုကင်ကို ပိုင်ရှင်မှ ပယ်ဖျက်ထားပြီး ဖြစ်ပါသည်။" else "This pass token has been revoked by the owner.",
                            color = MaterialTheme.colorScheme.error,
                        )
                    } else {
                        Text("${result.township}, ${result.region}")
                        if (result.shareEmergencyContacts && result.emergencyContactPhone.isNotBlank()) {
                            Text(
                                "${if (isBurmese) "အရေးပေါ်ဆက်သွယ်ရန်" else "Emergency Contact"}: ${result.emergencyContactName} (${result.emergencyContactPhone})",
                            )
                        }
                        if (result.shareMedicalInfo) {
                            if (result.bloodType.isNotBlank()) Text("Blood: ${result.bloodType}")
                            if (result.medicalInfo.isNotBlank()) Text("Medical: ${result.medicalInfo}")
                            if (result.emergencyNotes.isNotBlank()) Text("Notes: ${result.emergencyNotes}")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissLookup) {
                    Text(if (isBurmese) "ပိတ်မည်" else "Close")
                }
            },
        )
    }
}

@Composable
private fun PrivacySwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@SuppressLint("UnsafeOptInUsageError")
@Composable
private fun CameraQrScannerBox(
    onQrDetected: (String) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    var handled by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(260.dp)
            .clip(RoundedCornerShape(14.dp)),
    ) {
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx)
                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                cameraProviderFuture.addListener(
                    {
                        val provider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val scanner = BarcodeScanning.getClient()
                        val analysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                        analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                            val mediaImage = imageProxy.image
                            if (mediaImage != null && !handled) {
                                val input = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                                scanner.process(input)
                                    .addOnSuccessListener { barcodes ->
                                        val value = barcodes.firstOrNull()?.rawValue
                                        if (!value.isNullOrBlank() && !handled) {
                                            handled = true
                                            onQrDetected(value)
                                        }
                                    }
                                    .addOnCompleteListener { imageProxy.close() }
                            } else {
                                imageProxy.close()
                            }
                        }
                        runCatching {
                            provider.unbindAll()
                            provider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                analysis,
                            )
                        }
                    },
                    ContextCompat.getMainExecutor(ctx),
                )
                previewView
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}
