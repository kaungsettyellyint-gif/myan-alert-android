package com.myanalert.android.core.model

import java.security.SecureRandom
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Exact Android NotificationChannel IDs sent by the live Cloud Run backend (`server.ts`).
 */
object NotificationChannels {
    const val CRITICAL_EMERGENCY = "CRITICAL_EMERGENCY"
    const val WARNING_ALERTS = "WARNING_ALERTS"
    const val GENERAL_ANNOUNCEMENTS = "GENERAL_ANNOUNCEMENTS"
    const val TEST_NOTIFICATIONS = "TEST_NOTIFICATIONS"

    val ALL: List<String> = listOf(
        CRITICAL_EMERGENCY,
        WARNING_ALERTS,
        GENERAL_ANNOUNCEMENTS,
        TEST_NOTIFICATIONS,
    )

    fun resolve(
        channelIdHint: String? = null,
        severity: String? = null,
        isTest: Boolean = false,
        dispatchType: String? = null,
    ): String {
        if (isTest || dispatchType.equals("test_alert", ignoreCase = true) || channelIdHint == TEST_NOTIFICATIONS) {
            return TEST_NOTIFICATIONS
        }
        val hint = channelIdHint?.trim()?.uppercase().orEmpty()
        if (hint in ALL) return hint

        return when (severity?.trim()?.lowercase().orEmpty()) {
            "1", "critical", "extreme" -> CRITICAL_EMERGENCY
            "2", "3", "high", "medium", "warning", "watch" -> WARNING_ALERTS
            else -> GENERAL_ANNOUNCEMENTS
        }
    }
}

/**
 * Matches production `src/utils/citizenPass.ts`:
 * - Cryptographically random 43-char URL-safe token (258 bits entropy via SecureRandom).
 * - QR payload encodes ONLY the revocable URL token (ZERO raw PII, NRC, phone, or medical text).
 */
object CitizenPassTokenHelper {
    private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789_-"
    private val TOKEN_REGEX = Regex("^[a-zA-Z0-9_-]{24,128}$")
    private const val PASS_BASE_URL = "https://myanalert-24.ai.studio/id-pass/"

    fun generateSecureToken(length: Int = 43, random: SecureRandom = SecureRandom()): String {
        val safeLen = length.coerceIn(32, 64)
        val bytes = ByteArray(safeLen)
        random.nextBytes(bytes)
        val sb = StringBuilder(safeLen)
        for (b in bytes) {
            sb.append(ALPHABET[b.toInt() and 63])
        }
        return sb.toString()
    }

    fun isValidToken(token: String?): Boolean {
        val clean = token?.trim().orEmpty()
        return TOKEN_REGEX.matches(clean)
    }

    fun buildQrPayload(passToken: String): String {
        val clean = passToken.trim()
        require(isValidToken(clean)) { "Invalid pass token format" }
        return "$PASS_BASE_URL$clean"
    }

    /**
     * Extracts a valid pass token from either a full Myan+ Alert URL or a raw token string.
     * Rejects arbitrary URLs or malformed inputs to prevent spoofing.
     */
    fun extractTokenFromScan(rawScan: String?): String? {
        val trimmed = rawScan?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        if (isValidToken(trimmed)) return trimmed

        val marker = "/id-pass/"
        val idx = trimmed.indexOf(marker)
        if (idx >= 0) {
            val candidate = trimmed.substring(idx + marker.length)
                .substringBefore('?')
                .substringBefore('#')
                .trimEnd('/')
            if (isValidToken(candidate)) return candidate
        }
        return null
    }
}

object DeepLinkParser {
    sealed class Target {
        data class Alert(val alertId: String, val isTest: Boolean = false) : Target()
        data class Announcement(val publicationId: String) : Target()
        data class SafetyPass(val passToken: String) : Target()
        data object Home : Target()
    }

    fun parse(
        alertId: String? = null,
        publicationId: String? = null,
        url: String? = null,
        isTest: Boolean = false,
    ): Target {
        val cleanPub = publicationId?.trim().orEmpty()
        if (cleanPub.isNotEmpty()) return Target.Announcement(cleanPub)

        val cleanAlert = alertId?.trim().orEmpty()
        if (cleanAlert.isNotEmpty()) return Target.Alert(cleanAlert, isTest)

        val rawUrl = url?.trim().orEmpty()
        if (rawUrl.isNotEmpty()) {
            CitizenPassTokenHelper.extractTokenFromScan(rawUrl)?.let {
                if (rawUrl.contains("/id-pass/")) return Target.SafetyPass(it)
            }
            if (rawUrl.contains("/announcements/")) {
                val id = rawUrl.substringAfter("/announcements/").substringBefore('?').trim('/')
                if (id.isNotEmpty()) return Target.Announcement(id)
            }
            if (rawUrl.contains("/alert/")) {
                val id = rawUrl.substringAfter("/alert/").substringBefore('?').trim('/')
                if (id.isNotEmpty()) return Target.Alert(id, isTest)
            }
            if (rawUrl.contains("alertId=")) {
                val id = rawUrl.substringAfter("alertId=").substringBefore('&').trim()
                if (id.isNotEmpty()) return Target.Alert(id, isTest || rawUrl.contains("test_alert"))
            }
        }
        return Target.Home
    }
}

object GeoMath {
    private const val EARTH_RADIUS_KM = 6371.0

    fun haversineKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
        return EARTH_RADIUS_KM * 2 * atan2(sqrt(a), sqrt(1 - a))
    }

    fun formatDistance(meters: Double, isBurmese: Boolean): String {
        return if (meters >= 1000.0) {
            val km = String.format(java.util.Locale.US, "%.1f", meters / 1000.0)
            if (isBurmese) "$km ကီလိုမီတာ" else "$km km"
        } else {
            val m = meters.toInt()
            if (isBurmese) "$m မီတာ" else "$m m"
        }
    }

    fun formatDuration(seconds: Double, isBurmese: Boolean): String {
        val totalMin = (seconds / 60.0).toInt().coerceAtLeast(1)
        val hours = totalMin / 60
        val mins = totalMin % 60
        return when {
            hours > 0 && isBurmese -> "$hours နာရီ $mins မိနစ်"
            hours > 0 -> "${hours}h ${mins}m"
            isBurmese -> "$totalMin မိနစ်"
            else -> "$totalMin min"
        }
    }
}

object InputSanitizer {
    private val DEVICE_ID_REGEX = Regex("^[a-zA-Z0-9_-]{4,128}$")
    private val PHONE_SAFE_REGEX = Regex("[^0-9+*#]")

    fun isValidDeviceId(deviceId: String): Boolean = DEVICE_ID_REGEX.matches(deviceId.trim())

    fun sanitizeDialablePhone(raw: String): String? {
        val cleaned = raw.replace(PHONE_SAFE_REGEX, "")
        return if (cleaned.length in 3..20) cleaned else null
    }

    fun maskToken(token: String?): String {
        val t = token?.trim().orEmpty()
        if (t.length <= 12) return if (t.isEmpty()) "(none)" else "***"
        return "${t.take(6)}...${t.takeLast(4)}"
    }
}
