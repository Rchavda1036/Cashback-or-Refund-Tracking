package com.roniapps.paybacktracker.ui.components

import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

object Formatters {
    private val shortDateFormatter = DateTimeFormatter.ofPattern("dd MMM", Locale.getDefault())
    private val fullDateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.getDefault())

    fun formatAmount(amount: Double, currencySymbol: String): String {
        val formatter = if (currencySymbol == "₹") {
            NumberFormat.getNumberInstance(Locale.Builder().setLanguage("en").setRegion("IN").build())
        } else {
            NumberFormat.getNumberInstance(Locale.getDefault())
        }
        val hasFraction = abs(amount - amount.toLong()) >= 0.005
        formatter.minimumFractionDigits = if (hasFraction) 2 else 0
        formatter.maximumFractionDigits = 2
        val prefix = if (amount < 0) "-" else ""
        val spacer = if (currencySymbol.length > 1) " " else ""
        return "$prefix$currencySymbol$spacer${formatter.format(abs(amount))}"
    }

    fun formatShortDate(epochMs: Long?, zoneId: ZoneId = ZoneId.systemDefault()): String {
        if (epochMs == null) return "—"
        return Instant.ofEpochMilli(epochMs).atZone(zoneId).toLocalDate().format(shortDateFormatter)
    }

    fun formatFullDate(epochMs: Long?, zoneId: ZoneId = ZoneId.systemDefault()): String {
        if (epochMs == null) return "—"
        return Instant.ofEpochMilli(epochMs).atZone(zoneId).toLocalDate().format(fullDateFormatter)
    }

    fun todayStartEpochMs(zoneId: ZoneId = ZoneId.systemDefault()): Long {
        return LocalDate.now(zoneId).atStartOfDay(zoneId).toInstant().toEpochMilli()
    }

    fun parsePositiveAmount(input: String): Double? {
        val cleaned = input.trim().replace(",", "").replace(" ", "")
        if (cleaned.isEmpty()) return null
        return cleaned.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }
    }

    fun formatEditableAmount(value: Double?): String {
        if (value == null) return ""
        return if (abs(value - value.toLong()) < 0.005) {
            value.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", value)
        }
    }
}
