package com.attendease.utils

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateUtils {
    private val isoDateFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val displayDateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.getDefault())
    private val monthFormatter = DateTimeFormatter.ofPattern("yyyy-MM", Locale.US)
    private val displayMonthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())

    fun todayIso(): String = LocalDate.now().format(isoDateFormatter)

    fun currentMonthIso(): String = YearMonth.now().format(monthFormatter)

    fun toIsoDate(year: Int, monthOneBased: Int, dayOfMonth: Int): String {
        return LocalDate.of(year, monthOneBased, dayOfMonth).format(isoDateFormatter)
    }

    fun formatDisplayDate(isoDate: String): String {
        return try {
            LocalDate.parse(isoDate, isoDateFormatter).format(displayDateFormatter)
        } catch (_: Exception) {
            isoDate
        }
    }

    fun formatDisplayMonth(yearMonth: YearMonth): String {
        return yearMonth.format(displayMonthFormatter)
    }
}
