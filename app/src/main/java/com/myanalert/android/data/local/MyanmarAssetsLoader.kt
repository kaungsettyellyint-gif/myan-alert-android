package com.myanalert.android.data.local

import android.content.Context
import com.myanalert.android.core.model.EmergencyContactModel
import com.myanalert.android.core.model.EmergencyShelterModel
import com.myanalert.android.core.model.MyanmarLocationModel
import com.myanalert.android.core.model.SafetyGuideModel
import kotlinx.serialization.json.Json

class MyanmarAssetsLoader(
    private val context: Context,
    private val json: Json,
) {
    private var cachedLocations: List<MyanmarLocationModel>? = null
    private var cachedContacts: List<EmergencyContactModel>? = null
    private var cachedShelters: List<EmergencyShelterModel>? = null
    private var cachedGuides: List<SafetyGuideModel>? = null

    fun loadLocations(): List<MyanmarLocationModel> {
        cachedLocations?.let { return it }
        return runCatching {
            val raw = context.assets.open("myanmar_locations.json").bufferedReader().use { it.readText() }
            json.decodeFromString<List<MyanmarLocationModel>>(raw)
        }.getOrDefault(emptyList()).also { cachedLocations = it }
    }

    fun loadEmergencyContacts(): List<EmergencyContactModel> {
        cachedContacts?.let { return it }
        return runCatching {
            val raw = context.assets.open("emergency_contacts.json").bufferedReader().use { it.readText() }
            json.decodeFromString<List<EmergencyContactModel>>(raw)
        }.getOrDefault(emptyList()).also { cachedContacts = it }
    }

    fun loadEmergencyShelters(): List<EmergencyShelterModel> {
        cachedShelters?.let { return it }
        return runCatching {
            val raw = context.assets.open("emergency_shelters.json").bufferedReader().use { it.readText() }
            json.decodeFromString<List<EmergencyShelterModel>>(raw)
        }.getOrDefault(emptyList()).also { cachedShelters = it }
    }

    fun loadSafetyGuides(): List<SafetyGuideModel> {
        cachedGuides?.let { return it }
        return runCatching {
            val raw = context.assets.open("safety_guides.json").bufferedReader().use { it.readText() }
            json.decodeFromString<List<SafetyGuideModel>>(raw)
        }.getOrDefault(emptyList()).also { cachedGuides = it }
    }
}
