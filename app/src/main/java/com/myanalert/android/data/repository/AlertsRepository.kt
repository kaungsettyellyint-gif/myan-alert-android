package com.myanalert.android.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.myanalert.android.core.model.BackendHealthModel
import com.myanalert.android.core.model.EmergencyAlertItem
import com.myanalert.android.data.local.AlertDao
import com.myanalert.android.data.local.CachedAlertEntity
import com.myanalert.android.data.local.ReadAlertEntity
import com.myanalert.android.data.remote.MyanAlertApiService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.time.Instant

interface AlertsDataSource {
    fun observeAlerts(): Flow<List<EmergencyAlertItem>>
    suspend fun refreshFromCloud(): Result<Int>
    suspend fun markAlertRead(alertId: String)
    suspend fun fetchBackendHealth(): Result<BackendHealthModel>
}

class AlertsRepository(
    private val firestore: FirebaseFirestore,
    private val alertDao: AlertDao,
    private val apiService: MyanAlertApiService,
) : AlertsDataSource {

    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var listenersStarted = false

    fun startRealtimeSync() {
        if (listenersStarted) return
        listenersStarted = true
        listenCollection("alerts")
        listenCollection("publications")
        listenCollection("weather_alerts")
    }

    private fun listenCollection(collectionName: String) {
        runCatching {
            firestore.collection(collectionName)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .addSnapshotListener { snapshot, _ ->
                    if (snapshot == null) return@addSnapshotListener
                    val items = snapshot.documents.mapNotNull { doc ->
                        mapDocumentToAlert(doc, collectionName)
                    }
                    if (items.isNotEmpty()) {
                        repoScope.launch {
                            alertDao.upsertAll(items.map { CachedAlertEntity.fromDomain(it) })
                        }
                    }
                }
        }
    }

    override fun observeAlerts(): Flow<List<EmergencyAlertItem>> =
        combine(
            alertDao.observeAlerts(),
            alertDao.observeReadIds(),
        ) { cached, readIds ->
            val readSet = readIds.toSet()
            cached.map { it.toDomain(isRead = it.id in readSet) }
        }

    override suspend fun refreshFromCloud(): Result<Int> = runCatching {
        val collected = mutableListOf<EmergencyAlertItem>()
        for (col in listOf("alerts", "publications", "weather_alerts")) {
            val snap = runCatching {
                firestore.collection(col)
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .limit(40)
                    .get()
                    .await()
            }.getOrNull() ?: continue
            snap.documents.mapNotNullTo(collected) { mapDocumentToAlert(it, col) }
        }
        if (collected.isNotEmpty()) {
            alertDao.upsertAll(collected.map { CachedAlertEntity.fromDomain(it) })
        }
        collected.size
    }

    override suspend fun markAlertRead(alertId: String) {
        if (alertId.isBlank()) return
        alertDao.markRead(ReadAlertEntity(alertId = alertId))
    }

    override suspend fun fetchBackendHealth(): Result<BackendHealthModel> = runCatching {
        val health = apiService.getHealth()
        val pubStatus = runCatching { apiService.getAutoAlertPublicStatus() }.getOrNull()
        BackendHealthModel(
            ok = health.ok,
            projectId = health.projectId,
            databaseId = health.databaseId,
            fcmTransportReady = health.fcmTransportReady,
            fcmTransportStatus = health.fcmTransportStatus,
            clockYangon = pubStatus?.clockYangon.orEmpty(),
            activeWeatherAlertsCount = pubStatus?.activeWeatherAlertsCount ?: 0,
        )
    }

    private fun mapDocumentToAlert(doc: DocumentSnapshot, collection: String): EmergencyAlertItem? {
        val status = doc.getString("status").orEmpty().ifBlank { "active" }
        // Never expose unpublished admin drafts in citizen feed
        if (status.equals("draft", ignoreCase = true) || status.equals("archived", ignoreCase = true)) {
            return null
        }

        val titleEn = doc.getString("title")
            ?: doc.getString("titleEn")
            ?: doc.getString("headline")
            ?: ""
        val titleMm = doc.getString("titleMm")
            ?: doc.getString("titleMy")
            ?: titleEn
        val bodyEn = doc.getString("message")
            ?: doc.getString("description")
            ?: doc.getString("body")
            ?: doc.getString("bodyEn")
            ?: doc.getString("summary")
            ?: ""
        val bodyMm = doc.getString("messageMm")
            ?: doc.getString("descriptionMm")
            ?: doc.getString("bodyMm")
            ?: doc.getString("summaryMm")
            ?: bodyEn

        if (titleEn.isBlank() && titleMm.isBlank()) return null

        val severity = doc.get("severity")?.toString()
            ?: doc.getString("level")
            ?: "advisory"
        val category = doc.getString("category")
            ?: doc.getString("hazard")
            ?: doc.getString("contentType")
            ?: if (collection == "publications") "announcement" else "emergency"
        val region = doc.getString("region")
            ?: doc.getString("regionName")
            ?: (doc.get("regions") as? List<*>)?.firstOrNull()?.toString()
            ?: "Myanmar"
        val township = doc.getString("township")
            ?: (doc.get("townshipNames") as? List<*>)?.firstOrNull()?.toString()
            ?: ""

        val createdIso = extractIsoTimestamp(doc.get("createdAt"))
            ?: extractIsoTimestamp(doc.get("publishedAt"))
            ?: Instant.now().toString()
        val expiresIso = extractIsoTimestamp(doc.get("expiresAt")).orEmpty()

        return EmergencyAlertItem(
            id = doc.id,
            titleEn = titleEn,
            titleMm = titleMm,
            bodyEn = bodyEn,
            bodyMm = bodyMm,
            category = category,
            severity = severity,
            status = status,
            sourceType = doc.getString("sourceType").orEmpty().ifBlank { "official" },
            sourceLabel = doc.getString("sourceLabel")
                ?: doc.getString("source")
                ?: "Myan+ Alert",
            region = region,
            township = township,
            instructionsEn = doc.getString("instructions").orEmpty(),
            instructionsMm = doc.getString("instructionsMm").orEmpty(),
            latitude = doc.getDouble("lat") ?: doc.getDouble("latitude"),
            longitude = doc.getDouble("lng") ?: doc.getDouble("longitude"),
            radiusKm = doc.getDouble("radiusKm"),
            createdAtIso = createdIso,
            expiresAtIso = expiresIso,
            isTest = doc.getBoolean("isTest") == true,
            originCollection = collection,
        )
    }

    private fun extractIsoTimestamp(raw: Any?): String? = when (raw) {
        is Timestamp -> raw.toDate().toInstant().toString()
        is String -> raw.takeIf { it.isNotBlank() }
        else -> null
    }
}
