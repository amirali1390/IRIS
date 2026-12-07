package com.iris.assistant.util

import java.util.Locale

/** Shared, locale-independent parser for Persian/Arabic-Indic clock digits. */
object PersianTimeParser {
    private val digitMap = mapOf(
        '۰' to '0', '۱' to '1', '۲' to '2', '۳' to '3', '۴' to '4',
        '۵' to '5', '۶' to '6', '۷' to '7', '۸' to '8', '۹' to '9',
        '٠' to '0', '١' to '1', '٢' to '2', '٣' to '3', '٤' to '4',
        '٥' to '5', '٦' to '6', '٧' to '7', '٨' to '8', '٩' to '9'
    )

    fun normalizeDigits(value: String): String = value.map { digitMap[it] ?: it }.joinToString("")

    /** Parses a full clock value such as 7:05 or ۰۷:۰۵. */
    fun parseClockTime(value: String): Pair<Int, Int>? {
        val normalized = normalizeDigits(value.trim())
        val match = Regex("""(\d{1,2}):(\d{2})""").matchEntire(normalized) ?: return null
        val hour = match.groupValues[1].toIntOrNull() ?: return null
        val minute = match.groupValues[2].toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return hour to minute
    }

    /** Extracts a time from a sentence; a bare hour is accepted only after the word 'ساعت'. */
    fun extractFromUtterance(value: String): String? {
        val normalized = normalizeDigits(value).replace('ي', 'ی').replace('ك', 'ک')
        val explicit = Regex("""(?<!\d)(\d{1,2}):(\d{2})(?!\d)""").find(normalized)
        if (explicit != null) {
            val parsed = parseClockTime(explicit.value) ?: return null
            return String.format(Locale.US, "%02d:%02d", parsed.first, parsed.second)
        }
        val hourOnly = Regex("""ساعت\s*(\d{1,2})(?!\d)""").find(normalized) ?: return null
        val hour = hourOnly.groupValues[1].toIntOrNull() ?: return null
        if (hour !in 0..23) return null
        return String.format(Locale.US, "%02d:00", hour)
    }
}
