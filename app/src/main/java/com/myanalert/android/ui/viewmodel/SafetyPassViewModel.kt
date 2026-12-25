package com.myanalert.android.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myanalert.android.core.model.CitizenSafetyPassModel
import com.myanalert.android.core.model.PublicPassLookupResult
import com.myanalert.android.data.repository.SafetyPassDataSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

data class SafetyPassUiState(
    val pass: CitizenSafetyPassModel? = null,
    val scannedLookup: PublicPassLookupResult? = null,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isScanning: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
)

class SafetyPassViewModel(
    private val repository: SafetyPassDataSource,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SafetyPassUiState())
    val uiState: StateFlow<SafetyPassUiState> = _uiState.asStateFlow()

    private var observeJob: Job? = null
    private var observedUid: String? = null

    fun bindUser(uid: String?) {
        if (uid == observedUid) return
        observedUid = uid
        observeJob?.cancel()
        if (uid.isNullOrBlank()) {
            _uiState.value = _uiState.value.copy(pass = null)
            return
        }
        observeJob = viewModelScope.launch {
            repository.observeLocalPass(uid).collectLatest { local ->
                _uiState.value = _uiState.value.copy(pass = local)
            }
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            repository.syncFromCloud(uid)
            _uiState.value = _uiState.value.copy(isLoading = false)
        }
    }

    fun savePass(model: CitizenSafetyPassModel) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true, errorMessage = null, statusMessage = null)
            repository.savePass(model)
                .onSuccess { saved ->
                    _uiState.value = _uiState.value.copy(
                        pass = saved,
                        isSaving = false,
                        statusMessage = "Safety ID Pass saved securely & cached offline.",
                    )
                }
                .onFailure { ex ->
                    _uiState.value = _uiState.value.copy(
                        isSaving = false,
                        errorMessage = ex.message ?: "Failed to save Safety ID Pass.",
                    )
                }
        }
    }

    fun rotateToken() {
        val current = _uiState.value.pass ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true, errorMessage = null)
            repository.rotatePassToken(current)
                .onSuccess { rotated ->
                    _uiState.value = _uiState.value.copy(
                        pass = rotated,
                        isSaving = false,
                        statusMessage = "QR token rotated. Previous QR code is now revoked.",
                    )
                }
                .onFailure { ex ->
                    _uiState.value = _uiState.value.copy(isSaving = false, errorMessage = ex.message)
                }
        }
    }

    fun revokeToken() {
        val current = _uiState.value.pass ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true, errorMessage = null)
            repository.revokeActiveToken(current)
                .onSuccess { revoked ->
                    _uiState.value = _uiState.value.copy(
                        pass = revoked,
                        isSaving = false,
                        statusMessage = "Public QR sharing disabled and revoked.",
                    )
                }
                .onFailure { ex ->
                    _uiState.value = _uiState.value.copy(isSaving = false, errorMessage = ex.message)
                }
        }
    }

    fun lookupScannedQr(rawScan: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isScanning = true, errorMessage = null, scannedLookup = null)
            repository.lookupPublicToken(rawScan)
                .onSuccess { result ->
                    _uiState.value = _uiState.value.copy(isScanning = false, scannedLookup = result)
                }
                .onFailure { ex ->
                    _uiState.value = _uiState.value.copy(
                        isScanning = false,
                        errorMessage = ex.message ?: "Invalid or unrecognized QR code.",
                    )
                }
        }
    }

    fun clearScannedLookup() {
        _uiState.value = _uiState.value.copy(scannedLookup = null, errorMessage = null)
    }
}
