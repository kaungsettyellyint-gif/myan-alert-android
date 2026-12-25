package com.myanalert.android.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import com.myanalert.android.core.model.CitizenSafetyPassModel
import com.myanalert.android.core.model.EmergencyAlertItem
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "cached_alerts")
data class CachedAlertEntity(
    @PrimaryKey val id: String,
    val titleEn: String,
    val titleMm: String,
    val bodyEn: String,
    val bodyMm: String,
    val category: String,
    val severity: String,
    val status: String,
    val sourceType: String,
    val sourceLabel: String,
    val region: String,
    val township: String,
    val instructionsEn: String,
    val instructionsMm: String,
    val latitude: Double?,
    val longitude: Double?,
    val radiusKm: Double?,
    val createdAtIso: String,
    val expiresAtIso: String,
    val isTest: Boolean,
    val originCollection: String,
    val cachedAtMillis: Long,
) {
    fun toDomain(isRead: Boolean): EmergencyAlertItem = EmergencyAlertItem(
        id = id,
        titleEn = titleEn,
        titleMm = titleMm,
        bodyEn = bodyEn,
        bodyMm = bodyMm,
        category = category,
        severity = severity,
        status = status,
        sourceType = sourceType,
        sourceLabel = sourceLabel,
        region = region,
        township = township,
        instructionsEn = instructionsEn,
        instructionsMm = instructionsMm,
        latitude = latitude,
        longitude = longitude,
        radiusKm = radiusKm,
        createdAtIso = createdAtIso,
        expiresAtIso = expiresAtIso,
        isTest = isTest,
        isRead = isRead,
        originCollection = originCollection,
    )

    companion object {
        fun fromDomain(item: EmergencyAlertItem, nowMillis: Long = System.currentTimeMillis()): CachedAlertEntity =
            CachedAlertEntity(
                id = item.id,
                titleEn = item.titleEn,
                titleMm = item.titleMm,
                bodyEn = item.bodyEn,
                bodyMm = item.bodyMm,
                category = item.category,
                severity = item.severity,
                status = item.status,
                sourceType = item.sourceType,
                sourceLabel = item.sourceLabel,
                region = item.region,
                township = item.township,
                instructionsEn = item.instructionsEn,
                instructionsMm = item.instructionsMm,
                latitude = item.latitude,
                longitude = item.longitude,
                radiusKm = item.radiusKm,
                createdAtIso = item.createdAtIso,
                expiresAtIso = item.expiresAtIso,
                isTest = item.isTest,
                originCollection = item.originCollection,
                cachedAtMillis = nowMillis,
            )
    }
}

@Entity(tableName = "read_alert_ids")
data class ReadAlertEntity(
    @PrimaryKey val alertId: String,
    val readAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "cached_safety_pass")
data class CachedSafetyPassEntity(
    @PrimaryKey val uid: String,
    val displayName: String,
    val citizenIdNumber: String,
    val region: String,
    val township: String,
    val emergencyContactName: String,
    val emergencyContactPhone: String,
    val bloodType: String,
    val medicalInfo: String,
    val emergencyNotes: String,
    val consentAccepted: Boolean,
    val activePassToken: String,
    val qrActive: Boolean,
    val verificationStatus: String,
    val sharePublicEmergencyInfo: Boolean,
    val shareEmergencyContacts: Boolean,
    val shareMedicalInfo: Boolean,
    val updatedAtIso: String,
) {
    fun toDomain(): CitizenSafetyPassModel = CitizenSafetyPassModel(
        uid = uid,
        displayName = displayName,
        citizenIdNumber = citizenIdNumber,
        region = region,
        township = township,
        emergencyContactName = emergencyContactName,
        emergencyContactPhone = emergencyContactPhone,
        bloodType = bloodType,
        medicalInfo = medicalInfo,
        emergencyNotes = emergencyNotes,
        consentAccepted = consentAccepted,
        activePassToken = activePassToken,
        qrActive = qrActive,
        verificationStatus = verificationStatus,
        sharePublicEmergencyInfo = sharePublicEmergencyInfo,
        shareEmergencyContacts = shareEmergencyContacts,
        shareMedicalInfo = shareMedicalInfo,
        updatedAtIso = updatedAtIso,
    )

    companion object {
        fun fromDomain(m: CitizenSafetyPassModel): CachedSafetyPassEntity = CachedSafetyPassEntity(
            uid = m.uid,
            displayName = m.displayName,
            citizenIdNumber = m.citizenIdNumber,
            region = m.region,
            township = m.township,
            emergencyContactName = m.emergencyContactName,
            emergencyContactPhone = m.emergencyContactPhone,
            bloodType = m.bloodType,
            medicalInfo = m.medicalInfo,
            emergencyNotes = m.emergencyNotes,
            consentAccepted = m.consentAccepted,
            activePassToken = m.activePassToken,
            qrActive = m.qrActive,
            verificationStatus = m.verificationStatus,
            sharePublicEmergencyInfo = m.sharePublicEmergencyInfo,
            shareEmergencyContacts = m.shareEmergencyContacts,
            shareMedicalInfo = m.shareMedicalInfo,
            updatedAtIso = m.updatedAtIso,
        )
    }
}

@Dao
interface AlertDao {
    @Query("SELECT * FROM cached_alerts ORDER BY createdAtIso DESC")
    fun observeAlerts(): Flow<List<CachedAlertEntity>>

    @Query("SELECT alertId FROM read_alert_ids")
    fun observeReadIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<CachedAlertEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun markRead(entity: ReadAlertEntity)

    @Query("DELETE FROM cached_alerts WHERE id NOT IN (:activeIds) AND cachedAtMillis < :staleBeforeMillis")
    suspend fun pruneStale(activeIds: List<String>, staleBeforeMillis: Long)
}

@Dao
interface SafetyPassDao {
    @Query("SELECT * FROM cached_safety_pass WHERE uid = :uid LIMIT 1")
    fun observePass(uid: String): Flow<CachedSafetyPassEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CachedSafetyPassEntity)

    @Query("DELETE FROM cached_safety_pass WHERE uid = :uid")
    suspend fun deleteForUser(uid: String)
}

@Database(
    entities = [
        CachedAlertEntity::class,
        ReadAlertEntity::class,
        CachedSafetyPassEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class MyanAlertDatabase : RoomDatabase() {
    abstract fun alertDao(): AlertDao
    abstract fun safetyPassDao(): SafetyPassDao
}
