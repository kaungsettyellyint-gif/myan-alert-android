package com.myanalert.android.core.model

import kotlinx.serialization.Serializable

enum class AlertSeverityLevel(val numericLevel: Int) {
    CRITICAL(1),
    WARNING(2),
    ADVISORY(3),
    INFORMATIONAL(4),
    ALL_CLEAR(5),
    ;

    companion object {
        fun fromRaw(raw: Any?): AlertSeverityLevel {
            val s = raw?.toString()?.trim()?.lowercase().orEmpty()
            return when (s) {
                "1", "critical", "extreme", "red" -> CRITICAL
                "2", "high", "warning", "orange" -> WARNING
                "3", "medium", "watch", "advisory", "yellow" -> ADVISORY
                "5", "all_clear", "all-clear", "resolved", "safe" -> ALL_CLEAR
                else -> INFORMATIONAL
            }
        }
    }
}

@Serializable
data class EmergencyAlertItem(
    val id: String,
    val titleEn: String,
    val titleMm: String,
    val bodyEn: String,
    val bodyMm: String,
    val category: String = "general",
    val severity: String = "advisory",
    val status: String = "active",
    val sourceType: String = "official",
    val sourceLabel: String = "Myan+ Alert",
    val region: String = "Myanmar",
    val township: String = "",
    val instructionsEn: String = "",
    val instructionsMm: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val radiusKm: Double? = null,
    val createdAtIso: String = "",
    val expiresAtIso: String = "",
    val isTest: Boolean = false,
    val isRead: Boolean = false,
    val originCollection: String = "alerts",
) {
    val severityLevel: AlertSeverityLevel
        get() = if (status.equals("all_clear", ignoreCase = true) || status.equals("resolved", ignoreCase = true)) {
            AlertSeverityLevel.ALL_CLEAR
        } else {
            AlertSeverityLevel.fromRaw(severity)
        }

    fun localizedTitle(isBurmese: Boolean): String =
        if (isBurmese && titleMm.isNotBlank()) titleMm else titleEn.ifBlank { titleMm }

    fun localizedBody(isBurmese: Boolean): String =
        if (isBurmese && bodyMm.isNotBlank()) bodyMm else bodyEn.ifBlank { bodyMm }

    fun localizedInstructions(isBurmese: Boolean): String =
        if (isBurmese && instructionsMm.isNotBlank()) instructionsMm else instructionsEn.ifBlank { instructionsMm }
}

@Serializable
data class UserProfileModel(
    val uid: String,
    val email: String = "",
    val displayName: String = "",
    val preferredLanguage: String = "my",
    val theme: String = "light",
    val primaryRegion: String = "Yangon Region",
    val primaryTownship: String = "Kyauktada",
    val primaryVillage: String = "",
    val notificationEnabled: Boolean = true,
    val alarmSound: String = "siren",
    val vibrationEnabled: Boolean = true,
    val repeatAlarm: Boolean = false,
)

@Serializable
data class CitizenSafetyPassModel(
    val uid: String,
    val displayName: String = "",
    val citizenIdNumber: String = "",
    val region: String = "Yangon Region",
    val township: String = "Kyauktada",
    val emergencyContactName: String = "",
    val emergencyContactPhone: String = "",
    val bloodType: String = "",
    val medicalInfo: String = "",
    val emergencyNotes: String = "",
    val consentAccepted: Boolean = false,
    val activePassToken: String = "",
    val qrActive: Boolean = false,
    val verificationStatus: String = "self_declared",
    val sharePublicEmergencyInfo: Boolean = true,
    val shareEmergencyContacts: Boolean = true,
    val shareMedicalInfo: Boolean = false,
    val updatedAtIso: String = "",
)

@Serializable
data class PublicPassLookupResult(
    val passToken: String,
    val revoked: Boolean = false,
    val verificationStatus: String = "self_declared",
    val displayName: String = "",
    val region: String = "",
    val township: String = "",
    val emergencyContactName: String = "",
    val emergencyContactPhone: String = "",
    val bloodType: String = "",
    val medicalInfo: String = "",
    val emergencyNotes: String = "",
    val shareEmergencyContacts: Boolean = false,
    val shareMedicalInfo: Boolean = false,
)

@Serializable
data class MyanmarLocationModel(
    val id: String,
    val country: String = "Myanmar",
    val regionCode: String = "",
    val regionName: String,
    val regionNameMm: String = "",
    val districtName: String = "",
    val townshipName: String,
    val townshipNameMm: String = "",
    val lat: Double = 16.8409,
    val lng: Double = 96.1561,
)

@Serializable
data class EmergencyContactModel(
    val id: String,
    val name: String,
    val nameMm: String = "",
    val category: String = "emergency",
    val phone: String,
    val region: String = "National",
    val township: String = "",
    val address: String = "",
    val addressMm: String = "",
    val verificationStatus: String = "community_unverified",
    val notes: String = "",
)

@Serializable
data class EmergencyShelterModel(
    val id: String,
    val name: String,
    val nameMm: String = "",
    val type: String = "shelter",
    val region: String = "",
    val township: String = "",
    val address: String = "",
    val addressMm: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val capacity: Int = 0,
    val status: String = "standby",
    val verified: Boolean = false,
)

@Serializable
data class RescueOrganizationModel(
    val id: String,
    val name: String,
    val nameMm: String = "",
    val category: String = "rescue",
    val region: String = "",
    val township: String = "",
    val phone: String = "",
    val availabilityStatus: String = "available",
    val verificationLevel: String = "verified",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val publicServiceAreas: List<String> = emptyList(),
)

@Serializable
data class SafetyGuideModel(
    val id: String,
    val hazard: String,
    val title: String,
    val titleMm: String = "",
    val before: List<String> = emptyList(),
    val beforeMm: List<String> = emptyList(),
    val during: List<String> = emptyList(),
    val duringMm: List<String> = emptyList(),
    val after: List<String> = emptyList(),
    val afterMm: List<String> = emptyList(),
    val supplies: List<String> = emptyList(),
    val suppliesMm: List<String> = emptyList(),
    val evacuationGuidance: String = "",
    val evacuationGuidanceMm: String = "",
    val sourceType: String = "general_preparedness",
)

@Serializable
data class NaviConfigModel(
    val mapStyleUrl: String = "https://tiles.openfreemap.org/styles/liberty",
    val fallbackMapStyleUrl: String = "https://tiles.openfreemap.org/styles/positron",
    val mapAttribution: String = "© OpenStreetMap contributors",
    val defaultTransportMode: String = "car",
    val myanmarCenterLat: Double = 16.8409,
    val myanmarCenterLng: Double = 96.1561,
)

@Serializable
data class NaviPlaceModel(
    val id: String,
    val name: String,
    val nameMm: String = "",
    val displayName: String = "",
    val lat: Double,
    val lng: Double,
    val region: String = "",
    val township: String = "",
    val category: String = "place",
    val source: String = "",
)

@Serializable
data class NaviStepModel(
    val index: Int = 0,
    val instructionEn: String = "",
    val instructionMm: String = "",
    val streetNames: List<String> = emptyList(),
    val distanceMeters: Double = 0.0,
    val durationSeconds: Double = 0.0,
    val lat: Double = 0.0,
    val lng: Double = 0.0,
) {
    fun localizedInstruction(isBurmese: Boolean): String =
        if (isBurmese && instructionMm.isNotBlank()) instructionMm else instructionEn.ifBlank { instructionMm }
}

@Serializable
data class NaviRouteModel(
    val id: String,
    val label: String = "Primary Route",
    val transportMode: String = "car",
    val distanceMeters: Double = 0.0,
    val durationSeconds: Double = 0.0,
    val coordinates: List<List<Double>> = emptyList(), // [lng, lat]
    val steps: List<NaviStepModel> = emptyList(),
    val warnings: List<String> = emptyList(),
    val avoidedHazardCount: Int = 0,
    val safetyDisclaimer: String = "",
    val providerName: String = "Valhalla",
)

@Serializable
data class BackendHealthModel(
    val ok: Boolean = false,
    val projectId: String = "",
    val databaseId: String = "",
    val fcmTransportReady: Boolean = false,
    val fcmTransportStatus: String = "",
    val clockYangon: String = "",
    val activeWeatherAlertsCount: Int = 0,
)
