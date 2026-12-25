package com.myanalert.android.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreDomainTest {

    @Test
    fun notificationChannelsResolveExactBackendIds() {
        assertEquals(NotificationChannels.CRITICAL_EMERGENCY, NotificationChannels.resolve(severity = "critical"))
        assertEquals(NotificationChannels.CRITICAL_EMERGENCY, NotificationChannels.resolve(severity = "1"))
        assertEquals(NotificationChannels.WARNING_ALERTS, NotificationChannels.resolve(severity = "warning"))
        assertEquals(NotificationChannels.WARNING_ALERTS, NotificationChannels.resolve(severity = "2"))
        assertEquals(NotificationChannels.GENERAL_ANNOUNCEMENTS, NotificationChannels.resolve(severity = "informational"))
        assertEquals(
            NotificationChannels.TEST_NOTIFICATIONS,
            NotificationChannels.resolve(severity = "critical", isTest = true),
        )
        assertEquals(
            NotificationChannels.TEST_NOTIFICATIONS,
            NotificationChannels.resolve(dispatchType = "test_alert"),
        )
    }

    @Test
    fun citizenPassQrContainsOnlyRevocableTokenUrlAndZeroPii() {
        val t1 = CitizenPassTokenHelper.generateSecureToken()
        val t2 = CitizenPassTokenHelper.generateSecureToken()
        assertEquals(43, t1.length)
        assertNotEquals(t1, t2)
        assertTrue(CitizenPassTokenHelper.isValidToken(t1))

        val qr = CitizenPassTokenHelper.buildQrPayload(t1)
        assertTrue(qr.startsWith("https://myanalert-24.ai.studio/id-pass/"))
        assertEquals(t1, CitizenPassTokenHelper.extractTokenFromScan(qr))
        assertEquals(t1, CitizenPassTokenHelper.extractTokenFromScan(t1))
        assertNull(CitizenPassTokenHelper.extractTokenFromScan("https://evil.example.com/phish"))
        assertNull(CitizenPassTokenHelper.extractTokenFromScan("short"))
    }

    @Test
    fun deepLinkParserHandlesAlertsAnnouncementsAndSafetyPass() {
        val alertTarget = DeepLinkParser.parse(url = "https://myanalert-24.ai.studio/?alertId=test_123&dispatchType=test_alert")
        assertTrue(alertTarget is DeepLinkParser.Target.Alert)
        assertEquals("test_123", (alertTarget as DeepLinkParser.Target.Alert).alertId)
        assertTrue(alertTarget.isTest)

        val pubTarget = DeepLinkParser.parse(url = "https://myanalert-24.ai.studio/announcements/pub_456")
        assertEquals(DeepLinkParser.Target.Announcement("pub_456"), pubTarget)

        val token = CitizenPassTokenHelper.generateSecureToken()
        val passTarget = DeepLinkParser.parse(url = "https://myanalert-24.ai.studio/id-pass/$token")
        assertEquals(DeepLinkParser.Target.SafetyPass(token), passTarget)
    }

    @Test
    fun geoMathAndSanitizersWorkAccurately() {
        // Yangon (16.8409, 96.1735) to Mandalay (21.9588, 96.0891) ~ 569 km
        val km = GeoMath.haversineKm(16.8409, 96.1735, 21.9588, 96.0891)
        assertTrue("Expected ~569 km, got $km", km in 540.0..600.0)
        assertTrue(GeoMath.formatDistance(2500.0, true).contains("ကီလိုမီတာ"))
        assertEquals("2.5 km", GeoMath.formatDistance(2500.0, false))

        assertTrue(InputSanitizer.isValidDeviceId("and_1234567890abcdef"))
        assertFalse(InputSanitizer.isValidDeviceId("bad id!"))
        assertEquals("199", InputSanitizer.sanitizeDialablePhone("199 (Fire)"))
        assertEquals("abcdef...7890", InputSanitizer.maskToken("abcdef_secret_token_7890"))
    }

    @Test
    fun alertLocalizationPrefersBurmeseWhenSelected() {
        val alert = EmergencyAlertItem(
            id = "a1",
            titleEn = "Earthquake Warning",
            titleMm = "ငလျင်သတိပေးချက်",
            bodyEn = "Move to open ground.",
            bodyMm = "ကွင်းပြင်သို့ ရွှေ့ပြောင်းပါ။",
            severity = "critical",
        )
        assertEquals(AlertSeverityLevel.CRITICAL, alert.severityLevel)
        assertEquals("ငလျင်သတိပေးချက်", alert.localizedTitle(isBurmese = true))
        assertEquals("Earthquake Warning", alert.localizedTitle(isBurmese = false))
    }
}
