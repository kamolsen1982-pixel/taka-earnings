package com.example.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object Formatters {
    private val dateKeyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val displayDateTimeFormat = SimpleDateFormat("dd MMM, hh:mm a", Locale.US)
    private val displayDateFormat = SimpleDateFormat("dd MMM yyyy", Locale.US)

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

    fun buildReferralLink(code: String): String {
        return "https://takaearnings.app/ref/${code.trim().uppercase(Locale.US)}"
    }

    fun isSameDay(timestampMs: Long, nowMs: Long = System.currentTimeMillis()): Boolean {
        return todayDateKey(timestampMs) == todayDateKey(nowMs)
    }
}
