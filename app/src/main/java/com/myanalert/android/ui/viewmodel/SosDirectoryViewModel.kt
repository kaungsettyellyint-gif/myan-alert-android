package com.myanalert.android.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myanalert.android.core.model.EmergencyContactModel
import com.myanalert.android.core.model.RescueOrganizationModel
import com.myanalert.android.core.model.SafetyGuideModel
import com.myanalert.android.data.repository.DirectoryAndGuidesRepository
import com.myanalert.android.location.DeviceCoordinate
import com.myanalert.android.location.DeviceLocationProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SosDirectoryUiState(
    val contacts: List<EmergencyContactModel> = emptyList(),
    val rescueOrgs: List<RescueOrganizationModel> = emptyList(),
    val safetyGuides: List<SafetyGuideModel> = emptyList(),
    val sharedLocation: DeviceCoordinate? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)

class SosDirectoryViewModel(
    private val repository: DirectoryAndGuidesRepository,
    private val locationProvider: DeviceLocationProvider,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SosDirectoryUiState(
            contacts = repository.getOfflineContacts(),
            safetyGuides = repository.getOfflineGuides(),
        ),
    )
    val uiState: StateFlow<SosDirectoryUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val contacts = repository.fetchEmergencyContacts()
            val orgs = repository.fetchRescueOrganizations()
            val guides = repository.fetchSafetyGuides()
            _uiState.value = _uiState.value.copy(
                contacts = contacts,
                rescueOrgs = orgs,
                safetyGuides = guides,
                isLoading = false,
            )
        }
    }

    fun fetchLocationForSosShare(onReady: (String) -> Unit) {
        viewModelScope.launch {
            locationProvider.getCurrentLocation()
                .onSuccess { coord ->
                    _uiState.value = _uiState.value.copy(sharedLocation = coord, errorMessage = null)
                    val latStr = String.format(java.util.Locale.US, "%.6f", coord.lat)
                    val lngStr = String.format(java.util.Locale.US, "%.6f", coord.lng)
                    val shareText = "SOS Emergency Location (Myan+ Alert)\n" +
                        "Coordinates: $latStr, $lngStr (±${coord.accuracyMeters.toInt()}m)\n" +
                        "Map: https://maps.google.com/?q=$latStr,$lngStr"
                    onReady(shareText)
                }
                .onFailure { ex ->
                    _uiState.value = _uiState.value.copy(
                        errorMessage = ex.message ?: "Grant location permission to share GPS coordinates.",
                    )
                }
        }
    }
}
