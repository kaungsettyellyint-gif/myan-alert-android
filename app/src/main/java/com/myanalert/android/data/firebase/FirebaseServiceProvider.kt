package com.myanalert.android.data.firebase

import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings
import com.google.firebase.messaging.FirebaseMessaging
import com.myanalert.android.BuildConfig

/**
 * Central provider guaranteeing that Cloud Firestore ALWAYS connects to the verified
 * production Enterprise named database (`ai-studio-04e56b20-2a0b-4c6f-acf6-838d65df7de5`)
 * and NEVER falls back to `(default)`.
 */
object FirebaseServiceProvider {
    @Volatile
    private var enterpriseFirestore: FirebaseFirestore? = null

    fun auth(): FirebaseAuth = FirebaseAuth.getInstance()

    fun messaging(): FirebaseMessaging = FirebaseMessaging.getInstance()

    fun firestore(): FirebaseFirestore {
        enterpriseFirestore?.let { return it }
        return synchronized(this) {
            enterpriseFirestore ?: FirebaseFirestore.getInstance(
                FirebaseApp.getInstance(),
                BuildConfig.FIRESTORE_DATABASE_ID,
            ).apply {
                firestoreSettings = firestoreSettings {
                    setLocalCacheSettings(
                        persistentCacheSettings {
                            setSizeBytes(100L * 1024L * 1024L)
                        },
                    )
                }
            }.also { enterpriseFirestore = it }
        }
    }
}
