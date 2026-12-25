package com.myanalert.android.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.myanalert.android.core.model.EmergencyShelterModel
import com.myanalert.android.core.model.MyanmarLocationModel
import com.myanalert.android.core.model.NaviConfigModel
import com.myanalert.android.core.model.NaviPlaceModel
import com.myanalert.android.core.model.NaviRouteModel
import com.myanalert.android.core.model.NaviStepModel
import com.myanalert.android.core.model.RescueOrganizationModel
import com.myanalert.android.data.local.MyanmarAssetsLoader
import com.myanalert.android.data.remote.LatLngPayload
import com.myanalert.android.data.remote.MyanAlertApiService
import com.myanalert.android.data.remote.NaviRouteRequest
import kotlinx.coroutines.tasks.await

interface NaviDataSource {
    fun getOfflineLocations(): List<MyanmarLocationModel>
    suspend fun fetchNaviConfig(): NaviConfigModel
    suspend fun searchPlaces(query: String): Result<List<NaviPlaceModel>>
    suspend fun computeRoute(
        originLat: Double,
        originLng: Double,
        destLat: Double,
        destLng: Double,
        mode: String,
    ): Result<NaviRouteModel>
    suspend fun fetchShelters(): List<EmergencyShelterModel>
    suspend fun fetchRescueOrganizations(): List<RescueOrganizationModel>
}

class NaviRepository(
    private val apiService: MyanAlertApiService,
    private val firestore: FirebaseFirestore,
    private val assetsLoader: MyanmarAssetsLoader,
) : NaviDataSource {

    override fun getOfflineLocations(): List<MyanmarLocationModel> = assetsLoader.loadLocations()

    override suspend fun fetchNaviConfig(): NaviConfigModel {
        return runCatching {
            val dto = apiService.getNaviConfig()
            NaviConfigModel(
                mapStyleUrl = dto.mapStyleUrl,
                fallbackMapStyleUrl = dto.fallbackMapStyleUrl,
                mapAttribution = dto.mapAttribution,
                defaultTransportMode = dto.defaultTransportMode,
                myanmarCenterLat = dto.myanmarCenter.getOrNull(1) ?: 16.8409,
                myanmarCenterLng = dto.myanmarCenter.getOrNull(0) ?: 96.1561,
            )
        }.getOrDefault(NaviConfigModel())
    }

    override suspend fun searchPlaces(query: String): Result<List<NaviPlaceModel>> {
        val q = query.trim()
        if (q.length < 2) return Result.success(emptyList())
        return runCatching {
            val resp = apiService.geocode(q)
            val remote = resp.results.map { r ->
                NaviPlaceModel(
                    id = r.id.ifBlank { "${r.lat}_${r.lng}" },
                    name = r.name,
                    nameMm = r.nameMm,
                    displayName = r.displayName.ifBlank { r.name },
                    lat = r.lat,
                    lng = r.lng,
                    region = r.region,
                    township = r.township,
                    category = r.category,
                    source = r.source,
                )
            }
            if (remote.isNotEmpty()) return@runCatching remote
            // Honest offline fallback against verified Myanmar location dataset
            searchOfflineLocations(q)
        }.recoverCatching {
            searchOfflineLocations(q)
        }
    }

    private fun searchOfflineLocations(query: String): List<NaviPlaceModel> {
        val needle = query.lowercase()
        return assetsLoader.loadLocations().filter { loc ->
            loc.townshipName.lowercase().contains(needle) ||
                loc.regionName.lowercase().contains(needle) ||
                loc.townshipNameMm.contains(query) ||
                loc.regionNameMm.contains(query)
        }.map { loc ->
            NaviPlaceModel(
                id = loc.id,
                name = loc.townshipName,
                nameMm = loc.townshipNameMm,
                displayName = "${loc.townshipName}, ${loc.regionName}",
                lat = loc.lat,
                lng = loc.lng,
                region = loc.regionName,
                township = loc.townshipName,
                category = "administrative",
                source = "offline_myanmar_locations",
            )
        }
    }

    override suspend fun computeRoute(
        originLat: Double,
        originLng: Double,
        destLat: Double,
        destLng: Double,
        mode: String,
    ): Result<NaviRouteModel> {
        return runCatching {
            val safeMode = mode.lowercase().takeIf { it in setOf("car", "motorcycle", "bicycle", "walking") } ?: "car"
            val resp = apiService.computeRoute(
                NaviRouteRequest(
                    origin = LatLngPayload(originLat, originLng),
                    destination = LatLngPayload(destLat, destLng),
                    mode = safeMode,
                ),
            )
            if (!resp.ok || resp.routes.isEmpty()) {
                error(resp.error ?: "No route returned by Valhalla routing service.")
            }
            val primary = resp.routes.first()
            NaviRouteModel(
                id = primary.id,
                label = primary.label,
                transportMode = primary.transportMode,
                distanceMeters = primary.distanceMeters,
                durationSeconds = primary.durationSeconds,
                coordinates = primary.geometry.coordinates,
                steps = primary.steps.map { s ->
                    NaviStepModel(
                        index = s.index,
                        instructionEn = s.instructionEn,
                        instructionMm = s.instructionMm,
                        streetNames = s.streetNames,
                        distanceMeters = s.distanceMeters,
                        durationSeconds = s.durationSeconds,
                        lat = s.lat,
                        lng = s.lng,
                    )
                },
                warnings = primary.warnings,
                avoidedHazardCount = primary.avoidedHazardCount,
                safetyDisclaimer = primary.safetyDisclaimer,
                providerName = primary.providerName,
            )
        }
    }

    override suspend fun fetchShelters(): List<EmergencyShelterModel> {
        val remote = runCatching {
            firestore.collection("shelters").limit(60).get().await().documents.mapNotNull { d ->
                val lat = d.getDouble("lat") ?: return@mapNotNull null
                val lng = d.getDouble("lng") ?: return@mapNotNull null
                EmergencyShelterModel(
                    id = d.id,
                    name = d.getString("name").orEmpty(),
                    nameMm = d.getString("nameMm").orEmpty(),
                    type = d.getString("type").orEmpty().ifBlank { "shelter" },
                    region = d.getString("region").orEmpty(),
                    township = d.getString("township").orEmpty(),
                    address = d.getString("address").orEmpty(),
                    addressMm = d.getString("addressMm").orEmpty(),
                    lat = lat,
                    lng = lng,
                    capacity = d.getLong("capacity")?.toInt() ?: 0,
                    status = d.getString("status").orEmpty().ifBlank { "standby" },
                    verified = d.getBoolean("verified") == true,
                )
            }
        }.getOrDefault(emptyList())
        return if (remote.isNotEmpty()) remote else assetsLoader.loadEmergencyShelters()
    }

    override suspend fun fetchRescueOrganizations(): List<RescueOrganizationModel> {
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
}
