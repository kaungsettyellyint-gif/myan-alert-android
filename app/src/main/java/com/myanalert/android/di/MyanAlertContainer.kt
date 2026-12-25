package com.myanalert.android.di

import android.content.Context
import androidx.room.Room
import com.myanalert.android.BuildConfig
import com.myanalert.android.data.firebase.AuthManager
import com.myanalert.android.data.firebase.FirebaseServiceProvider
import com.myanalert.android.data.local.MyanmarAssetsLoader
import com.myanalert.android.data.local.MyanAlertDatabase
import com.myanalert.android.data.local.NetworkMonitor
import com.myanalert.android.data.local.UserPreferencesStore
import com.myanalert.android.data.remote.FirebaseAuthInterceptor
import com.myanalert.android.data.remote.MyanAlertApiService
import com.myanalert.android.data.repository.AlertsRepository
import com.myanalert.android.data.repository.DeviceRepository
import com.myanalert.android.data.repository.DirectoryAndGuidesRepository
import com.myanalert.android.data.repository.NaviRepository
import com.myanalert.android.data.repository.SafetyPassRepository
import com.myanalert.android.location.DeviceLocationProvider
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

class MyanAlertContainer(context: Context) {
    private val appContext = context.applicationContext

    val json: Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
    }

    val networkMonitor = NetworkMonitor(appContext)
    val preferencesStore = UserPreferencesStore(appContext)
    val assetsLoader = MyanmarAssetsLoader(appContext, json)
    val locationProvider = DeviceLocationProvider(appContext)

    val database: MyanAlertDatabase = Room.databaseBuilder(
        appContext,
        MyanAlertDatabase::class.java,
        "myanalert_offline.db",
    ).fallbackToDestructiveMigration().build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(FirebaseAuthInterceptor { FirebaseServiceProvider.auth() })
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    val apiService: MyanAlertApiService = Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(MyanAlertApiService::class.java)

    val authManager = AuthManager(
        auth = FirebaseServiceProvider.auth(),
        firestore = FirebaseServiceProvider.firestore(),
    )

    val alertsRepository = AlertsRepository(
        firestore = FirebaseServiceProvider.firestore(),
        alertDao = database.alertDao(),
        apiService = apiService,
    )

    val deviceRepository = DeviceRepository(
        context = appContext,
        auth = FirebaseServiceProvider.auth(),
        messaging = FirebaseServiceProvider.messaging(),
        apiService = apiService,
        preferencesStore = preferencesStore,
    )

    val naviRepository = NaviRepository(
        apiService = apiService,
        firestore = FirebaseServiceProvider.firestore(),
        assetsLoader = assetsLoader,
    )

    val safetyPassRepository = SafetyPassRepository(
        auth = FirebaseServiceProvider.auth(),
        firestore = FirebaseServiceProvider.firestore(),
        safetyPassDao = database.safetyPassDao(),
    )

    val directoryAndGuidesRepository = DirectoryAndGuidesRepository(
        firestore = FirebaseServiceProvider.firestore(),
        apiService = apiService,
        assetsLoader = assetsLoader,
    )
}
