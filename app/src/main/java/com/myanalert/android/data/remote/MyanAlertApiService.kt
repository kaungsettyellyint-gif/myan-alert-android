package com.myanalert.android.data.remote

import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import okhttp3.Interceptor
import okhttp3.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

@Serializable
data class HealthApiResponse(
    val ok: Boolean = false,
    val service: String = "",
    val projectId: String = "",
    val databaseId: String = "",
    val fcmTransportReady: Boolean = false,
    val fcmTransportStatus: String = "",
    val fcmConfigured: Boolean = false,
)

@Serializable
data class AutoAlertPublicStatusResponse(
    val ok: Boolean = false,
    val timezone: String = "Asia/Yangon",
    val clockYangon: String = "",
    val activeWeatherAlertsCount: Int = 0,
    val autoAlertEnabled: Boolean = false,
)

@Serializable
data class DeviceRegisterRequest(
    val deviceId: String,
    val platform: String = "Android Native",
    val browser: String = "MyanAlert-Android",
    val appOrigin: String = "android://com.myanalert.android",
    val permissionStatus: String = "granted",
    val fcmToken: String = "",
    val fcmTokenStatus: String = "active",
    val isInstalledPwa: Boolean = true,
    val isTestDevice: Boolean = false,
    val region: String = "Yangon Region",
    val township: String = "Kyauktada",
    val village: String = "",
)

@Serializable
data class DeviceRegisterResponse(
    val ok: Boolean = false,
    val deviceId: String = "",
    val persistedInFirestore: Boolean = false,
    val error: String? = null,
)

@Serializable
data class DeviceUnregisterRequest(
    val deviceId: String,
)

@Serializable
data class NaviConfigApiResponse(
    val mapStyleUrl: String = "https://tiles.openfreemap.org/styles/liberty",
    val fallbackMapStyleUrl: String = "https://tiles.openfreemap.org/styles/positron",
    val mapAttribution: String = "© OpenStreetMap contributors",
    val defaultTransportMode: String = "car",
    val myanmarCenter: List<Double> = listOf(96.1561, 16.8409),
)

@Serializable
data class GeocodeApiResultItem(
    val id: String = "",
    val name: String = "",
    val nameMm: String = "",
    val displayName: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val region: String = "",
    val township: String = "",
    val category: String = "place",
    val source: String = "",
)

@Serializable
data class GeocodeApiResponse(
    val ok: Boolean = false,
    val results: List<GeocodeApiResultItem> = emptyList(),
)

@Serializable
data class LatLngPayload(
    val lat: Double,
    val lng: Double,
)

@Serializable
data class NaviRouteRequest(
    val origin: LatLngPayload,
    val destination: LatLngPayload,
    val mode: String = "car",
    val waypoints: List<LatLngPayload> = emptyList(),
)

@Serializable
data class NaviRouteGeometryDto(
    val type: String = "LineString",
    val coordinates: List<List<Double>> = emptyList(),
)

@Serializable
data class NaviRouteStepDto(
    val index: Int = 0,
    val instructionEn: String = "",
    val instructionMm: String = "",
    val streetNames: List<String> = emptyList(),
    val distanceMeters: Double = 0.0,
    val durationSeconds: Double = 0.0,
    val lat: Double = 0.0,
    val lng: Double = 0.0,
)

@Serializable
data class NaviRouteItemDto(
    val id: String = "",
    val label: String = "Primary Route",
    val transportMode: String = "car",
    val distanceMeters: Double = 0.0,
    val durationSeconds: Double = 0.0,
    val geometry: NaviRouteGeometryDto = NaviRouteGeometryDto(),
    val steps: List<NaviRouteStepDto> = emptyList(),
    val warnings: List<String> = emptyList(),
    val avoidedHazardCount: Int = 0,
    val safetyDisclaimer: String = "",
    val providerName: String = "Valhalla",
)

@Serializable
data class NaviRouteResponse(
    val ok: Boolean = false,
    val routes: List<NaviRouteItemDto> = emptyList(),
    val error: String? = null,
)

@Serializable
data class PublicOrgDto(
    val id: String = "",
    val name: String = "",
    val nameMm: String = "",
    val organizationType: String = "rescue",
    val region: String = "",
    val township: String = "",
    val emergencyPhone: String = "",
    val contactPhone: String = "",
    val availabilityStatus: String = "available",
    val verificationLevel: String = "verified",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val publicServiceAreas: List<String> = emptyList(),
)

@Serializable
data class PublicOrgsApiResponse(
    val organizations: List<PublicOrgDto> = emptyList(),
    val count: Int = 0,
)

interface MyanAlertApiService {
    @GET("api/health")
    suspend fun getHealth(): HealthApiResponse

    @GET("api/auto-alerts/public-status")
    suspend fun getAutoAlertPublicStatus(): AutoAlertPublicStatusResponse

    @POST("api/devices/register")
    suspend fun registerDevice(@Body body: DeviceRegisterRequest): DeviceRegisterResponse

    @POST("api/devices/refresh-token")
    suspend fun refreshDeviceToken(@Body body: DeviceRegisterRequest): DeviceRegisterResponse

    @POST("api/devices/unregister")
    suspend fun unregisterDevice(@Body body: DeviceUnregisterRequest): JsonElement

    @GET("api/navi/config")
    suspend fun getNaviConfig(): NaviConfigApiResponse

    @GET("api/navi/geocode")
    suspend fun geocode(@Query("q") query: String): GeocodeApiResponse

    @POST("api/navi/route")
    suspend fun computeRoute(@Body body: NaviRouteRequest): NaviRouteResponse

    @GET("api/org/public")
    suspend fun getPublicOrganizations(): PublicOrgsApiResponse
}

/**
 * Attaches the signed-in Firebase ID token as Bearer Authorization without ever logging it.
 */
class FirebaseAuthInterceptor(
    private val authProvider: () -> FirebaseAuth = { FirebaseAuth.getInstance() },
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val user = runCatching { authProvider().currentUser }.getOrNull()
        val idToken = if (user != null) {
            runCatching {
                runBlocking { user.getIdToken(false).await().token }
            }.getOrNull()
        } else {
            null
        }

        val req = if (!idToken.isNullOrBlank()) {
            original.newBuilder()
                .header("Authorization", "Bearer $idToken")
                .build()
        } else {
            original
        }
        return chain.proceed(req)
    }
}
