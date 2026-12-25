package com.myanalert.android.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myanalert.android.core.model.EmergencyShelterModel
import com.myanalert.android.core.model.MyanmarLocationModel
import com.myanalert.android.core.model.NaviConfigModel
import com.myanalert.android.core.model.NaviPlaceModel
import com.myanalert.android.core.model.NaviRouteModel
import com.myanalert.android.core.model.RescueOrganizationModel
import com.myanalert.android.data.repository.NaviDataSource
import com.myanalert.android.location.DeviceCoordinate
import com.myanalert.android.location.DeviceLocationProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class MapNaviUiState(
    val config: NaviConfigModel = NaviConfigModel(),
    val myanmarLocations: List<MyanmarLocationModel> = emptyList(),
    val shelters: List<EmergencyShelterModel> = emptyList(),
    val rescueOrgs: List<RescueOrganizationModel> = emptyList(),
    val userLocation: DeviceCoordinate? = null,
    val startPlace: NaviPlaceModel? = null,
    val destinationPlace: NaviPlaceModel? = null,
    val transportMode: String = "car",
    val searchQuery: String = "",
    val searchResults: List<NaviPlaceModel> = emptyList(),
    val activeRoute: NaviRouteModel? = null,
    val isSearching: Boolean = false,
    val isRouting: Boolean = false,
    val isLocating: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
)

class MapNaviViewModel(
    private val naviRepository: NaviDataSource,
    private val locationProvider: DeviceLocationProvider,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        MapNaviUiState(myanmarLocations = naviRepository.getOfflineLocations()),
    )
    val uiState: StateFlow<MapNaviUiState> = _uiState.asStateFlow()

    init {
        loadInitialData()
    }

    fun loadInitialData() {
        viewModelScope.launch {
            val cfg = naviRepository.fetchNaviConfig()
            val shelters = naviRepository.fetchShelters()
            val orgs = naviRepository.fetchRescueOrganizations()
            _uiState.value = _uiState.value.copy(
                config = cfg,
                shelters = shelters,
                rescueOrgs = orgs,
            )
        }
    }

    fun onSearchQueryChange(q: String) {
        _uiState.value = _uiState.value.copy(searchQuery = q, errorMessage = null)
    }

    fun searchPlaces() {
        val q = _uiState.value.searchQuery.trim()
        if (q.length < 2) {
            _uiState.value = _uiState.value.copy(searchResults = emptyList())
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSearching = true, errorMessage = null)
            naviRepository.searchPlaces(q)
                .onSuccess { results ->
                    _uiState.value = _uiState.value.copy(isSearching = false, searchResults = results)
                }
                .onFailure { ex ->
                    _uiState.value = _uiState.value.copy(
                        isSearching = false,
                        errorMessage = ex.message ?: "Place search failed.",
                    )
                }
        }
    }

    fun setStartPlace(place: NaviPlaceModel) {
        _uiState.value = _uiState.value.copy(
            startPlace = place,
            searchResults = emptyList(),
            statusMessage = "Start: ${place.name}",
        )
    }

    fun setDestinationPlace(place: NaviPlaceModel) {
        _uiState.value = _uiState.value.copy(
            destinationPlace = place,
            searchResults = emptyList(),
            statusMessage = "Destination: ${place.name}",
        )
    }

    fun setTransportMode(mode: String) {
        _uiState.value = _uiState.value.copy(transportMode = mode)
        if (_uiState.value.startPlace != null && _uiState.value.destinationPlace != null) {
            calculateRoute()
        }
    }

    fun locateUserAndSetAsStart() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLocating = true, errorMessage = null)
            locationProvider.getCurrentLocation()
                .onSuccess { coord ->
                    _uiState.value = _uiState.value.copy(
                        isLocating = false,
                        userLocation = coord,
                        startPlace = NaviPlaceModel(
                            id = "gps_current",
                            name = "My Current Location",
                            nameMm = "လက်ရှိတည်နေရာ",
                            displayName = "${String.format(java.util.Locale.US, "%.4f", coord.lat)}, ${String.format(java.util.Locale.US, "%.4f", coord.lng)}",
                            lat = coord.lat,
                            lng = coord.lng,
                            category = "gps",
                            source = "android_gps",
                        ),
                        statusMessage = "GPS acquired (±${coord.accuracyMeters.toInt()}m)",
                    )
                }
                .onFailure { ex ->
                    _uiState.value = _uiState.value.copy(
                        isLocating = false,
                        errorMessage = ex.message ?: "Unable to read GPS location.",
                    )
                }
        }
    }

    fun calculateRoute() {
        val state = _uiState.value
        val start = state.startPlace ?: state.userLocation?.let {
            NaviPlaceModel(id = "gps", name = "My Location", lat = it.lat, lng = it.lng)
        }
        val dest = state.destinationPlace
        if (start == null || dest == null) {
            _uiState.value = state.copy(errorMessage = "Select both a start location and a destination.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isRouting = true, errorMessage = null)
            naviRepository.computeRoute(
                originLat = start.lat,
                originLng = start.lng,
                destLat = dest.lat,
                destLng = dest.lng,
                mode = state.transportMode,
            )
                .onSuccess { route ->
                    _uiState.value = _uiState.value.copy(
                        isRouting = false,
                        activeRoute = route,
                        statusMessage = "Route calculated via ${route.providerName}",
                    )
                }
                .onFailure { ex ->
                    _uiState.value = _uiState.value.copy(
                        isRouting = false,
                        errorMessage = ex.message ?: "Route calculation unavailable while offline.",
                    )
                }
        }
    }

    fun clearRoute() {
        _uiState.value = _uiState.value.copy(activeRoute = null, statusMessage = null)
    }
}
