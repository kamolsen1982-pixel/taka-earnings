package com.example.util

import java.net.URI
import java.net.URLDecoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object Formatters {
    private val dateKeyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val displayDateTimeFormat = SimpleDateFormat("dd MMM, hh:mm a", Locale.US)
    private val displayDateFormat = SimpleDateFormat("dd MMM yyyy", Locale.US)
    private val referralCodeRegex = Regex("^[A-Z0-9]{4,20}$")

    const val REFERRAL_HOST = "takaearnings.app"
    const val GITHUB_PAGES_HOST = "kamolsen1982-pixel.github.io"
    const val GITHUB_PAGES_REPO_PREFIX = "/taka-earnings"
    const val REFERRAL_SCHEME = "takaearnings"

    fun formatTaka(paisa: Long, showPlus: Boolean = false): String {
        val sign = when {
            paisa < 0 -> "-"
            showPlus && paisa > 0 -> "+"
            else -> ""
        }
        val absPaisa = abs(paisa)
        val whole = absPaisa / 100
        val rem = absPaisa % 100
        return if (rem == 0L) {
            "${sign}৳$whole"
        } else {
            val dec = rem.toString().padStart(2, '0')
            "${sign}৳$whole.$dec"
        }
    }

    fun parseTakaToPaisa(input: String): Long? {
        val cleaned = input.trim().replace("৳", "").replace(",", "")
        if (cleaned.isEmpty()) return null
        val parsed = cleaned.toDoubleOrNull() ?: return null
        if (parsed.isNaN() || parsed.isInfinite() || parsed < 0) return null
        return Math.round(parsed * 100.0)
    }

    fun normalizeMobile(raw: String): String {
        return raw.trim().replace(Regex("[\\s\\-()]"), "")
    }

    fun isValidMobile(raw: String): Boolean {
        val norm = normalizeMobile(raw)
        val digitsOnly = norm.removePrefix("+")
        return digitsOnly.length in 10..15 && digitsOnly.all { it.isDigit() }
    }

    fun todayDateKey(nowMs: Long = System.currentTimeMillis()): String = synchronized(dateKeyFormat) {
        dateKeyFormat.format(Date(nowMs))
    }

    fun formatDateTime(ms: Long): String = synchronized(displayDateTimeFormat) {
        displayDateTimeFormat.format(Date(ms))
    }

    fun formatDate(ms: Long): String = synchronized(displayDateFormat) {
        displayDateFormat.format(Date(ms))
    }

    /**
     * Preserves the exact original task URL (only trims leading/trailing whitespace) so
     * referral codes, casing, fragments, and query parameters remain completely intact.
     */
    fun normalizeTaskUrl(raw: String): String = raw.trim()

    /**
     * Strictly allows only http:// or https:// URLs with a valid host to block unsafe schemes
     * such as javascript:, file:, content:, data:, or intent:.
     */
    fun isSafeWebUrl(raw: String): Boolean {
        val trimmed = normalizeTaskUrl(raw)
        if (trimmed.isEmpty()) return false
        if (trimmed.any { it.isWhitespace() }) return false
        return try {
            val uri = URI(trimmed)
            val scheme = uri.scheme?.lowercase(Locale.US) ?: return false
            if (scheme != "http" && scheme != "https") return false
            !uri.host.isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }

    fun sanitizeReferralCode(raw: String?): String? {
        val cleaned = raw?.trim()?.uppercase(Locale.US) ?: return null
        return cleaned.takeIf { referralCodeRegex.matches(it) }
    }

    /**
     * Extracts and sanitizes a referral code from verified App Links or custom scheme deep links:
     * - https://takaearnings.app/ref/<CODE>
     * - https://takaearnings.app/referral?code=<CODE> (or ?ref=<CODE>)
     * - takaearnings://ref/<CODE>
     * - takaearnings://open?ref=<CODE> (or ?code=<CODE>)
     */
    fun extractReferralCodeFromUrl(rawUrl: String?): String? {
        val trimmed = rawUrl?.trim() ?: return null
        if (trimmed.isEmpty()) return null
        val uri = try {
            URI(trimmed)
        } catch (_: Exception) {
            return null
        }

        val scheme = uri.scheme?.lowercase(Locale.US) ?: return null
        val host = uri.host?.lowercase(Locale.US).orEmpty()
        val pathSegments = uri.rawPath.orEmpty()
            .split('/')
            .filter { it.isNotBlank() }

        val isWebReferral = (scheme == "https" || scheme == "http") &&
            (host == REFERRAL_HOST || host == "www.$REFERRAL_HOST" || host == GITHUB_PAGES_HOST)
        val isCustomReferral = scheme == REFERRAL_SCHEME && (host == "ref" || host == "open" || host == "register")
        if (!isWebReferral && !isCustomReferral) return null

        // For GitHub Pages host, ensure the link belongs to this app's repo path
        if (host == GITHUB_PAGES_HOST) {
            val rawPath = uri.rawPath.orEmpty().lowercase(Locale.US)
            if (rawPath != GITHUB_PAGES_REPO_PREFIX && !rawPath.startsWith("$GITHUB_PAGES_REPO_PREFIX/")) {
                return null
            }
        }

        // Check query parameters first (?ref=CODE or ?code=CODE)
        val rawQuery = uri.rawQuery.orEmpty()
        if (rawQuery.isNotBlank()) {
            val params = rawQuery.split('&')
            for (pair in params) {
                val eq = pair.indexOf('=')
                if (eq <= 0) continue
                val key = decodeQueryComponent(pair.substring(0, eq)).lowercase(Locale.US)
                if (key == "ref" || key == "code" || key == "referral") {
                    val value = decodeQueryComponent(pair.substring(eq + 1))
                    sanitizeReferralCode(value)?.let { return it }
                }
            }
        }

        // Check path segment formats
        if (isCustomReferral && host == "ref" && pathSegments.isNotEmpty()) {
            return sanitizeReferralCode(decodeQueryComponent(pathSegments.first()))
        }
        if (isWebReferral && pathSegments.size >= 2) {
            for (i in 0 until pathSegments.lastIndex) {
                val prefix = pathSegments[i].lowercase(Locale.US)
                if (prefix == "ref" || prefix == "referral") {
                    sanitizeReferralCode(decodeQueryComponent(pathSegments[i + 1]))?.let { return it }
                }
            }
        }

        return null
    }

    private fun decodeQueryComponent(value: String): String = try {
        URLDecoder.decode(value, "UTF-8")
    } catch (_: Exception) {
        value
    }

    fun buildReferralLink(code: String): String {
        val clean = code.trim().uppercase(Locale.US)
        return "https://$GITHUB_PAGES_HOST$GITHUB_PAGES_REPO_PREFIX/referral/?code=$clean"
    }

    fun buildCustomSchemeReferralLink(code: String): String {
        return "$REFERRAL_SCHEME://ref/${code.trim().uppercase(Locale.US)}"
    }

    fun isSameDay(timestampMs: Long, nowMs: Long = System.currentTimeMillis()): Boolean {
        return todayDateKey(timestampMs) == todayDateKey(nowMs)
    }
}
