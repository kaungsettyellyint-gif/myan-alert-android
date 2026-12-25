package com.myanalert.android.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.myanalert.android.core.model.EmergencyContactModel
import com.myanalert.android.core.model.RescueOrganizationModel
import com.myanalert.android.core.model.SafetyGuideModel
import com.myanalert.android.data.local.MyanmarAssetsLoader
import com.myanalert.android.data.remote.MyanAlertApiService
import kotlinx.coroutines.tasks.await

class DirectoryAndGuidesRepository(
    private val firestore: FirebaseFirestore,
    private val apiService: MyanAlertApiService,
    private val assetsLoader: MyanmarAssetsLoader,
) {
    fun getOfflineContacts(): List<EmergencyContactModel> = assetsLoader.loadEmergencyContacts()

    fun getOfflineGuides(): List<SafetyGuideModel> = assetsLoader.loadSafetyGuides()

    suspend fun fetchEmergencyContacts(): List<EmergencyContactModel> {
        val offline = assetsLoader.loadEmergencyContacts()
        val remote = runCatching {
            firestore.collection("emergency_contacts").limit(80).get().await().documents.mapNotNull { d ->
                val phone = d.getString("phone").orEmpty()
                if (phone.isBlank()) return@mapNotNull null
                EmergencyContactModel(
                    id = d.id,
                    name = d.getString("name").orEmpty(),
                    nameMm = d.getString("nameMm").orEmpty(),
                    category = d.getString("category").orEmpty().ifBlank { "emergency" },
                    phone = phone,
                    region = d.getString("region").orEmpty().ifBlank { "National" },
                    township = d.getString("township").orEmpty(),
                    address = d.getString("address").orEmpty(),
                    addressMm = d.getString("addressMm").orEmpty(),
                    verificationStatus = d.getString("verificationStatus").orEmpty().ifBlank { "community_unverified" },
                    notes = d.getString("notes").orEmpty(),
                )
            }
        }.getOrDefault(emptyList())
        return if (remote.isNotEmpty()) remote else offline
    }

    suspend fun fetchRescueOrganizations(): List<RescueOrganizationModel> {
        return runCatching {
            apiService.getPublicOrganizations().organizations.map { o ->
                RescueOrganizationModel(
                    id = o.id,
                    name = o.name,
                    nameMm = o.nameMm,
                    category = o.organizationType,
                    region = o.region,
                    township = o.township,
                    phone = o.emergencyPhone.ifBlank { o.contactPhone },
                    availabilityStatus = o.availabilityStatus,
                    verificationLevel = o.verificationLevel,
                    latitude = o.latitude,
                    longitude = o.longitude,
                    publicServiceAreas = o.publicServiceAreas,
                )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun fetchSafetyGuides(): List<SafetyGuideModel> {
        val offline = assetsLoader.loadSafetyGuides()
        val remote = runCatching {
            firestore.collection("safety_guides").limit(30).get().await().documents.mapNotNull { d ->
                val title = d.getString("title").orEmpty()
                if (title.isBlank()) return@mapNotNull null
                SafetyGuideModel(
                    id = d.id,
                    hazard = d.getString("hazard").orEmpty(),
                    title = title,
                    titleMm = d.getString("titleMm").orEmpty(),
                    before = stringList(d.get("before")),
                    beforeMm = stringList(d.get("beforeMm")),
                    during = stringList(d.get("during")),
                    duringMm = stringList(d.get("duringMm")),
                    after = stringList(d.get("after")),
                    afterMm = stringList(d.get("afterMm")),
                    supplies = stringList(d.get("supplies")),
                    suppliesMm = stringList(d.get("suppliesMm")),
                    evacuationGuidance = d.getString("evacuationGuidance").orEmpty(),
                    evacuationGuidanceMm = d.getString("evacuationGuidanceMm").orEmpty(),
                    sourceType = d.getString("sourceType").orEmpty().ifBlank { "general_preparedness" },
                )
            }
        }.getOrDefault(emptyList())
        return if (remote.isNotEmpty()) remote else offline
    }

    private fun stringList(raw: Any?): List<String> =
        (raw as? List<*>)?.mapNotNull { it?.toString()?.takeIf(String::isNotBlank) }.orEmpty()
}
