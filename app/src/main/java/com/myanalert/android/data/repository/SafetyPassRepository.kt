package com.myanalert.android.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.myanalert.android.core.model.CitizenPassTokenHelper
import com.myanalert.android.core.model.CitizenSafetyPassModel
import com.myanalert.android.core.model.PublicPassLookupResult
import com.myanalert.android.data.local.CachedSafetyPassEntity
import com.myanalert.android.data.local.SafetyPassDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.time.Instant

interface SafetyPassDataSource {
    fun observeLocalPass(uid: String): Flow<CitizenSafetyPassModel?>
    suspend fun syncFromCloud(uid: String): Result<CitizenSafetyPassModel?>
    suspend fun savePass(pass: CitizenSafetyPassModel): Result<CitizenSafetyPassModel>
    suspend fun rotatePassToken(current: CitizenSafetyPassModel): Result<CitizenSafetyPassModel>
    suspend fun revokeActiveToken(current: CitizenSafetyPassModel): Result<CitizenSafetyPassModel>
    suspend fun lookupPublicToken(rawScanOrToken: String): Result<PublicPassLookupResult>
}

/**
 * Citizen Safety ID Pass Repository.
 * - Strict privacy & honesty: verificationStatus defaults to `self_declared` and NEVER claims
 *   government verification.
 * - QR encodes ONLY the revocable URL token in `citizen_pass_tokens/{passToken}` with fields
 *   explicitly gated by user consent toggles (`shareEmergencyContacts`, `shareMedicalInfo`).
 */
class SafetyPassRepository(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val safetyPassDao: SafetyPassDao,
) : SafetyPassDataSource {

    override fun observeLocalPass(uid: String): Flow<CitizenSafetyPassModel?> =
        safetyPassDao.observePass(uid).map { it?.toDomain() }

    override suspend fun syncFromCloud(uid: String): Result<CitizenSafetyPassModel?> = runCatching {
        val doc = firestore.collection("citizen_passes").document(uid).get().await()
        if (!doc.exists()) return@runCatching null
        val privacy = doc.get("privacy") as? Map<*, *>
        val model = CitizenSafetyPassModel(
            uid = uid,
            displayName = doc.getString("displayName").orEmpty(),
            citizenIdNumber = doc.getString("citizenIdNumber").orEmpty(),
            region = doc.getString("region").orEmpty().ifBlank { "Yangon Region" },
            township = doc.getString("township").orEmpty().ifBlank { "Kyauktada" },
            emergencyContactName = doc.getString("emergencyContactName").orEmpty(),
            emergencyContactPhone = doc.getString("emergencyContactPhone").orEmpty(),
            bloodType = doc.getString("bloodType").orEmpty(),
            medicalInfo = doc.getString("medicalInfo").orEmpty(),
            emergencyNotes = doc.getString("emergencyNotes").orEmpty(),
            consentAccepted = doc.getBoolean("consentAccepted") == true,
            activePassToken = doc.getString("activePassToken").orEmpty(),
            qrActive = doc.getBoolean("qrActive") == true,
            verificationStatus = doc.getString("verificationStatus").orEmpty().ifBlank { "self_declared" },
            sharePublicEmergencyInfo = (privacy?.get("sharePublicEmergencyInfo") as? Boolean) ?: true,
            shareEmergencyContacts = (privacy?.get("shareEmergencyContacts") as? Boolean) ?: true,
            shareMedicalInfo = (privacy?.get("shareMedicalInfo") as? Boolean) ?: false,
            updatedAtIso = Instant.now().toString(),
        )
        safetyPassDao.upsert(CachedSafetyPassEntity.fromDomain(model))
        model
    }

    override suspend fun savePass(pass: CitizenSafetyPassModel): Result<CitizenSafetyPassModel> = runCatching {
        val user = auth.currentUser ?: error("Sign in required to save your Citizen Safety ID Pass.")
        require(user.uid == pass.uid) { "User UID mismatch." }
        require(pass.displayName.trim().length >= 2) { "Full name is required." }
        require(pass.emergencyContactName.trim().length >= 2) { "Emergency contact name is required." }
        require(pass.emergencyContactPhone.trim().length >= 3) { "Emergency contact phone is required." }
        require(pass.consentAccepted) { "Explicit user consent is required before activating Safety ID Pass." }

        val token = if (CitizenPassTokenHelper.isValidToken(pass.activePassToken)) {
            pass.activePassToken
        } else {
            CitizenPassTokenHelper.generateSecureToken()
        }
        val nowIso = Instant.now().toString()
        val updated = pass.copy(
            activePassToken = token,
            qrActive = pass.sharePublicEmergencyInfo,
            verificationStatus = pass.verificationStatus.ifBlank { "self_declared" },
            updatedAtIso = nowIso,
        )

        // Always cache locally first so pass works offline
        safetyPassDao.upsert(CachedSafetyPassEntity.fromDomain(updated))

        // Persist to Firestore Enterprise DB matching `firestore.rules` `citizen_passes` & `citizen_pass_tokens`
        val privacyMap = mapOf(
            "sharePublicEmergencyInfo" to updated.sharePublicEmergencyInfo,
            "shareEmergencyContacts" to updated.shareEmergencyContacts,
            "shareMedicalInfo" to updated.shareMedicalInfo,
        )
        val passRef = firestore.collection("citizen_passes").document(user.uid)
        val existingPass = runCatching { passRef.get().await() }.getOrNull()
        val passPayload = hashMapOf<String, Any>(
            "uid" to user.uid,
            "displayName" to updated.displayName.trim().take(120),
            "citizenIdNumber" to updated.citizenIdNumber.trim().take(64),
            "region" to updated.region.trim().take(120),
            "township" to updated.township.trim().take(120),
            "emergencyContactName" to updated.emergencyContactName.trim().take(120),
            "emergencyContactPhone" to updated.emergencyContactPhone.trim().take(40),
            "bloodType" to updated.bloodType.trim().take(16),
            "medicalInfo" to updated.medicalInfo.trim().take(400),
            "emergencyNotes" to updated.emergencyNotes.trim().take(400),
            "consentAccepted" to true,
            "consentAcceptedAt" to FieldValue.serverTimestamp(),
            "activePassToken" to token,
            "qrActive" to updated.qrActive,
            "tokenIssuedAt" to FieldValue.serverTimestamp(),
            "verificationStatus" to "self_declared",
            "privacy" to privacyMap,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (existingPass == null || !existingPass.exists()) {
            passPayload["createdAt"] = FieldValue.serverTimestamp()
        }
        passRef.set(passPayload, SetOptions.merge()).await()

        syncPublicTokenDoc(user.uid, updated, token, revoked = !updated.qrActive)
        updated
    }

    override suspend fun rotatePassToken(current: CitizenSafetyPassModel): Result<CitizenSafetyPassModel> = runCatching {
        val user = auth.currentUser ?: error("Sign in required.")
        if (CitizenPassTokenHelper.isValidToken(current.activePassToken)) {
            runCatching { syncPublicTokenDoc(user.uid, current, current.activePassToken, revoked = true) }
        }
        val newToken = CitizenPassTokenHelper.generateSecureToken()
        savePass(current.copy(activePassToken = newToken, qrActive = true)).getOrThrow()
    }

    override suspend fun revokeActiveToken(current: CitizenSafetyPassModel): Result<CitizenSafetyPassModel> = runCatching {
        val user = auth.currentUser ?: error("Sign in required.")
        if (CitizenPassTokenHelper.isValidToken(current.activePassToken)) {
            syncPublicTokenDoc(user.uid, current, current.activePassToken, revoked = true)
        }
        val revokedModel = current.copy(qrActive = false, updatedAtIso = Instant.now().toString())
        safetyPassDao.upsert(CachedSafetyPassEntity.fromDomain(revokedModel))
        firestore.collection("citizen_passes").document(user.uid)
            .set(mapOf("qrActive" to false, "updatedAt" to FieldValue.serverTimestamp()), SetOptions.merge())
            .await()
        revokedModel
    }

    override suspend fun lookupPublicToken(rawScanOrToken: String): Result<PublicPassLookupResult> = runCatching {
        val token = CitizenPassTokenHelper.extractTokenFromScan(rawScanOrToken)
            ?: error("Unrecognized QR code. Only official Myan+ Alert Safety ID Pass tokens are supported.")
        val doc = firestore.collection("citizen_pass_tokens").document(token).get().await()
        if (!doc.exists()) {
            error("Safety ID Pass token not found or expired.")
        }
        val privacy = doc.get("privacy") as? Map<*, *>
        val shareContacts = (privacy?.get("shareEmergencyContacts") as? Boolean) ?: false
        val shareMedical = (privacy?.get("shareMedicalInfo") as? Boolean) ?: false
        PublicPassLookupResult(
            passToken = token,
            revoked = doc.getBoolean("revoked") == true,
            verificationStatus = doc.getString("verificationStatus").orEmpty().ifBlank { "self_declared" },
            displayName = doc.getString("displayName").orEmpty(),
            region = doc.getString("region").orEmpty(),
            township = doc.getString("township").orEmpty(),
            emergencyContactName = if (shareContacts) doc.getString("emergencyContactName").orEmpty() else "",
            emergencyContactPhone = if (shareContacts) doc.getString("emergencyContactPhone").orEmpty() else "",
            bloodType = if (shareMedical) doc.getString("bloodType").orEmpty() else "",
            medicalInfo = if (shareMedical) doc.getString("medicalInfo").orEmpty() else "",
            emergencyNotes = if (shareMedical) doc.getString("emergencyNotes").orEmpty() else "",
            shareEmergencyContacts = shareContacts,
            shareMedicalInfo = shareMedical,
        )
    }

    private suspend fun syncPublicTokenDoc(
        uid: String,
        pass: CitizenSafetyPassModel,
        token: String,
        revoked: Boolean,
    ) {
        val tokenRef = firestore.collection("citizen_pass_tokens").document(token)
        val existing = runCatching { tokenRef.get().await() }.getOrNull()
        val privacyMap = mapOf(
            "sharePublicEmergencyInfo" to pass.sharePublicEmergencyInfo,
            "shareEmergencyContacts" to pass.shareEmergencyContacts,
            "shareMedicalInfo" to pass.shareMedicalInfo,
        )
        val payload = hashMapOf<String, Any>(
            "passToken" to token,
            "ownerUid" to uid,
            "revoked" to revoked,
            "verificationStatus" to pass.verificationStatus.ifBlank { "self_declared" },
            "displayName" to if (!revoked && pass.sharePublicEmergencyInfo) pass.displayName.trim().take(120) else "",
            "region" to if (!revoked && pass.sharePublicEmergencyInfo) pass.region.trim().take(120) else "",
            "township" to if (!revoked && pass.sharePublicEmergencyInfo) pass.township.trim().take(120) else "",
            "emergencyContactName" to if (!revoked && pass.shareEmergencyContacts) pass.emergencyContactName.trim().take(120) else "",
            "emergencyContactPhone" to if (!revoked && pass.shareEmergencyContacts) pass.emergencyContactPhone.trim().take(40) else "",
            "bloodType" to if (!revoked && pass.shareMedicalInfo) pass.bloodType.trim().take(16) else "",
            "medicalInfo" to if (!revoked && pass.shareMedicalInfo) pass.medicalInfo.trim().take(400) else "",
            "emergencyNotes" to if (!revoked && pass.shareMedicalInfo) pass.emergencyNotes.trim().take(400) else "",
            "privacy" to privacyMap,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (existing == null || !existing.exists()) {
            payload["createdAt"] = FieldValue.serverTimestamp()
        }
        tokenRef.set(payload, SetOptions.merge()).await()
    }
}
