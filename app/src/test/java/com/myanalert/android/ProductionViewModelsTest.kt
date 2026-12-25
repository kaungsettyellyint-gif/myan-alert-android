package com.myanalert.android

import com.myanalert.android.core.model.BackendHealthModel
import com.myanalert.android.core.model.CitizenPassTokenHelper
import com.myanalert.android.core.model.CitizenSafetyPassModel
import com.myanalert.android.core.model.EmergencyAlertItem
import com.myanalert.android.core.model.PublicPassLookupResult
import com.myanalert.android.data.repository.AlertsDataSource
import com.myanalert.android.data.repository.SafetyPassDataSource
import com.myanalert.android.ui.viewmodel.AlertFilterTab
import com.myanalert.android.ui.viewmodel.AlertsViewModel
import com.myanalert.android.ui.viewmodel.SafetyPassViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProductionViewModelsTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun productionBuildConfigPointsToVerifiedBackendAndNamedEnterpriseDb() {
        assertEquals("com.myanalert.android", BuildConfig.APPLICATION_ID)
        assertEquals("project-eb57bb0d-ef8b-4606-bbf", BuildConfig.FIREBASE_PROJECT_ID)
        assertEquals("ai-studio-04e56b20-2a0b-4c6f-acf6-838d65df7de5", BuildConfig.FIRESTORE_DATABASE_ID)
        assertNotEquals("(default)", BuildConfig.FIRESTORE_DATABASE_ID)
        assertTrue(BuildConfig.API_BASE_URL.startsWith("https://myanalert-24-987507647488.asia-east1.run.app"))
    }

    @Test
    fun alertsViewModelFiltersSearchesAndMarksAlertsRead() = runTest(testDispatcher) {
        val fakeRepo = FakeAlertsDataSource(
            listOf(
                EmergencyAlertItem(
                    id = "eq_1",
                    titleEn = "Earthquake M5.8 Sagaing",
                    titleMm = "စစ်ကိုင်း ငလျင်",
                    bodyEn = "Drop, cover, hold on.",
                    bodyMm = "ဘေးကင်းရာသို့ ရွှေ့ပါ။",
                    severity = "critical",
                    region = "Sagaing Region",
                    isRead = false,
                ),
                EmergencyAlertItem(
                    id = "pub_1",
                    titleEn = "Daily Safety Notice",
                    titleMm = "နေ့စဉ် ဘေးကင်းရေး",
                    bodyEn = "Stay hydrated.",
                    bodyMm = "ရေများများသောက်ပါ။",
                    severity = "informational",
                    category = "announcement",
                    originCollection = "publications",
                    isRead = true,
                ),
            ),
        )
        val vm = AlertsViewModel(fakeRepo)
        val collectJob = launch { vm.uiState.collect() }
        advanceUntilIdle()

        assertEquals(2, vm.uiState.value.alerts.size)

        vm.setFilter(AlertFilterTab.CRITICAL_WARNING)
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.alerts.size)
        assertEquals("eq_1", vm.uiState.value.alerts.first().id)

        vm.setFilter(AlertFilterTab.ALL)
        vm.setSearchQuery("စစ်ကိုင်း")
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.alerts.size)

        vm.selectAlert("eq_1")
        advanceUntilIdle()
        assertTrue(fakeRepo.markedReadIds.contains("eq_1"))

        collectJob.cancel()
    }

    @Test
    fun safetyPassViewModelSavesRotatesRevokesAndVerifiesQr() = runTest(testDispatcher) {
        val fakeRepo = FakeSafetyPassDataSource()
        val vm = SafetyPassViewModel(fakeRepo)
        vm.bindUser("uid_test_1")
        advanceUntilIdle()

        vm.savePass(
            CitizenSafetyPassModel(
                uid = "uid_test_1",
                displayName = "Aung Aung",
                region = "Yangon Region",
                township = "Kyauktada",
                emergencyContactName = "Daw Mya",
                emergencyContactPhone = "0912345678",
                consentAccepted = true,
                sharePublicEmergencyInfo = true,
                shareEmergencyContacts = true,
                shareMedicalInfo = false,
            ),
        )
        advanceUntilIdle()

        val saved = vm.uiState.value.pass
        assertNotNull(saved)
        assertTrue(CitizenPassTokenHelper.isValidToken(saved!!.activePassToken))
        assertTrue(saved.qrActive)
        assertEquals("self_declared", saved.verificationStatus)

        val oldToken = saved.activePassToken
        vm.rotateToken()
        advanceUntilIdle()
        val rotated = vm.uiState.value.pass!!
        assertNotEquals(oldToken, rotated.activePassToken)

        vm.lookupScannedQr(CitizenPassTokenHelper.buildQrPayload(rotated.activePassToken))
        advanceUntilIdle()
        assertEquals("Aung Aung", vm.uiState.value.scannedLookup?.displayName)
        assertFalse(vm.uiState.value.scannedLookup?.revoked ?: true)

        vm.revokeToken()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.pass!!.qrActive)
    }

    private class FakeAlertsDataSource(initial: List<EmergencyAlertItem>) : AlertsDataSource {
        private val flow = MutableStateFlow(initial)
        val markedReadIds = mutableSetOf<String>()

        override fun observeAlerts(): Flow<List<EmergencyAlertItem>> = flow
        override suspend fun refreshFromCloud(): Result<Int> = Result.success(flow.value.size)
        override suspend fun markAlertRead(alertId: String) {
            markedReadIds.add(alertId)
            flow.value = flow.value.map { if (it.id == alertId) it.copy(isRead = true) else it }
        }
        override suspend fun fetchBackendHealth(): Result<BackendHealthModel> =
            Result.success(BackendHealthModel(ok = true, fcmTransportReady = true))
    }

    private class FakeSafetyPassDataSource : SafetyPassDataSource {
        private val store = MutableStateFlow<Map<String, CitizenSafetyPassModel>>(emptyMap())
        private val tokens = mutableMapOf<String, PublicPassLookupResult>()

        override fun observeLocalPass(uid: String): Flow<CitizenSafetyPassModel?> = store.map { it[uid] }
        override suspend fun syncFromCloud(uid: String): Result<CitizenSafetyPassModel?> = Result.success(store.value[uid])

        override suspend fun savePass(pass: CitizenSafetyPassModel): Result<CitizenSafetyPassModel> {
            val token = pass.activePassToken.takeIf { CitizenPassTokenHelper.isValidToken(it) }
                ?: CitizenPassTokenHelper.generateSecureToken()
            val saved = pass.copy(activePassToken = token, qrActive = pass.sharePublicEmergencyInfo)
            store.value = store.value + (pass.uid to saved)
            tokens[token] = PublicPassLookupResult(
                passToken = token,
                revoked = !saved.qrActive,
                verificationStatus = saved.verificationStatus,
                displayName = saved.displayName,
                region = saved.region,
                township = saved.township,
            )
            return Result.success(saved)
        }

        override suspend fun rotatePassToken(current: CitizenSafetyPassModel): Result<CitizenSafetyPassModel> {
            tokens[current.activePassToken] = tokens[current.activePassToken]?.copy(revoked = true)
                ?: PublicPassLookupResult(current.activePassToken, revoked = true)
            return savePass(current.copy(activePassToken = CitizenPassTokenHelper.generateSecureToken(), qrActive = true))
        }

        override suspend fun revokeActiveToken(current: CitizenSafetyPassModel): Result<CitizenSafetyPassModel> {
            val revoked = current.copy(qrActive = false)
            store.value = store.value + (current.uid to revoked)
            tokens[current.activePassToken] = PublicPassLookupResult(current.activePassToken, revoked = true)
            return Result.success(revoked)
        }

        override suspend fun lookupPublicToken(rawScanOrToken: String): Result<PublicPassLookupResult> {
            val tok = CitizenPassTokenHelper.extractTokenFromScan(rawScanOrToken)
                ?: return Result.failure(IllegalArgumentException("Invalid QR"))
            return tokens[tok]?.let { Result.success(it) } ?: Result.failure(NoSuchElementException("Not found"))
        }
    }
}
