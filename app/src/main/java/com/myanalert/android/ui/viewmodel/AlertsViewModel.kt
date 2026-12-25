package com.myanalert.android.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myanalert.android.core.model.AlertSeverityLevel
import com.myanalert.android.core.model.EmergencyAlertItem
import com.myanalert.android.data.repository.AlertsDataSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AlertFilterTab {
    ALL,
    CRITICAL_WARNING,
    ANNOUNCEMENTS,
    UNREAD,
}

data class AlertsUiState(
    val alerts: List<EmergencyAlertItem> = emptyList(),
    val selectedFilter: AlertFilterTab = AlertFilterTab.ALL,
    val searchQuery: String = "",
    val selectedAlertId: String? = null,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
) {
    val selectedAlert: EmergencyAlertItem?
        get() = alerts.firstOrNull { it.id == selectedAlertId }
}

class AlertsViewModel(
    private val repository: AlertsDataSource,
) : ViewModel() {

    private val filterFlow = MutableStateFlow(AlertFilterTab.ALL)
    private val queryFlow = MutableStateFlow("")
    private val selectedIdFlow = MutableStateFlow<String?>(null)
    private val refreshingFlow = MutableStateFlow(false)
    private val errorFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<AlertsUiState> = combine(
        repository.observeAlerts(),
        filterFlow,
        queryFlow,
        selectedIdFlow,
        combine(refreshingFlow, errorFlow) { r, e -> r to e },
    ) { allAlerts, filter, query, selectedId, (refreshing, err) ->
        val needle = query.trim().lowercase()
        val filtered = allAlerts.filter { item ->
            val matchesTab = when (filter) {
                AlertFilterTab.ALL -> true
                AlertFilterTab.CRITICAL_WARNING -> item.severityLevel == AlertSeverityLevel.CRITICAL ||
                    item.severityLevel == AlertSeverityLevel.WARNING
                AlertFilterTab.ANNOUNCEMENTS -> item.originCollection == "publications" ||
                    item.category.equals("announcement", ignoreCase = true)
                AlertFilterTab.UNREAD -> !item.isRead
            }
            val matchesSearch = needle.isEmpty() ||
                item.titleEn.lowercase().contains(needle) ||
                item.titleMm.lowercase().contains(needle) ||
                item.bodyEn.lowercase().contains(needle) ||
                item.bodyMm.lowercase().contains(needle) ||
                item.region.lowercase().contains(needle) ||
                item.township.lowercase().contains(needle)
            matchesTab && matchesSearch
        }
        AlertsUiState(
            alerts = filtered,
            selectedFilter = filter,
            searchQuery = query,
            selectedAlertId = selectedId,
            isRefreshing = refreshing,
            errorMessage = err,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AlertsUiState(),
    )

    fun setFilter(tab: AlertFilterTab) {
        filterFlow.value = tab
    }

    fun setSearchQuery(query: String) {
        queryFlow.value = query
    }

    fun selectAlert(alertId: String?) {
        selectedIdFlow.value = alertId
        if (!alertId.isNullOrBlank()) {
            viewModelScope.launch { repository.markAlertRead(alertId) }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            refreshingFlow.value = true
            errorFlow.value = null
            repository.refreshFromCloud()
                .onFailure { ex -> errorFlow.value = ex.message ?: "Unable to refresh alerts." }
            refreshingFlow.value = false
        }
    }
}
