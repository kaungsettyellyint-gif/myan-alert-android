package com.myanalert.android

import com.myanalert.android.locale.AppLanguage
import com.myanalert.android.navigation.MyanAlertDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppFoundationTest {

    @Test
    fun defaultLanguageIsBurmese() {
        assertEquals(AppLanguage.MYANMAR, AppLanguage.DEFAULT)
        assertEquals("my", AppLanguage.DEFAULT.languageTag)
        assertEquals(AppLanguage.MYANMAR, AppLanguage.fromTag(null))
        assertEquals(AppLanguage.MYANMAR, AppLanguage.fromTag(""))
        assertEquals(AppLanguage.MYANMAR, AppLanguage.fromTag("my-MM"))
    }

    @Test
    fun languageTagParsingAndTogglingWorkCorrectly() {
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag("en"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag("en-US"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.MYANMAR.toggled())
        assertEquals(AppLanguage.MYANMAR, AppLanguage.ENGLISH.toggled())
    }

    @Test
    fun bottomNavigationDestinationsAreUniqueAndStartAtHome() {
        val destinations = MyanAlertDestination.entries
        assertEquals(5, destinations.size)
        assertEquals(MyanAlertDestination.HOME, destinations.first())
        val uniqueRoutes = destinations.map { it.route }.toSet()
        assertEquals(destinations.size, uniqueRoutes.size)
        assertTrue(uniqueRoutes.containsAll(listOf("home", "alerts", "map_navi", "safety_id", "profile")))
    }
}
