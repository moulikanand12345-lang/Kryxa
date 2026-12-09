package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class CalendarDayCell(
    val dateIso: String,
    val dayOfMonth: Int,
    val inCurrentMonth: Boolean,
    val isToday: Boolean
)

object DateHelper {
    private val isoFormat: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private val monthTitleFormat: SimpleDateFormat
        get() = SimpleDateFormat("MMMM yyyy", Locale.US)

    private val readableDayFormat: SimpleDateFormat
        get() = SimpleDateFormat("EEE, MMM d", Locale.US)

    private val shortWeekdayFormat: SimpleDateFormat
        get() = SimpleDateFormat("EEE", Locale.US)

    fun todayIso(): String = isoFormat.format(Calendar.getInstance().time)

    fun parseIsoToCalendar(dateIso: String): Calendar {
        val cal = Calendar.getInstance()
        val parsed = runCatching { isoFormat.parse(dateIso) }.getOrNull()
        if (parsed != null) {
            cal.time = parsed
        }
        return cal
    }

    fun formatReadableDay(dateIso: String): String {
        val cal = parseIsoToCalendar(dateIso)
        return readableDayFormat.format(cal.time)
    }

    fun formatMonthTitle(year: Int, monthZeroBased: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return monthTitleFormat.format(cal.time)
    }

    fun currentYearMonth(): Pair<Int, Int> {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
    }

    fun shiftMonth(year: Int, monthZeroBased: Int, delta: Int): Pair<Int, Int> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, delta)
        }
        return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
    }

    fun weekStripDays(centerDateIso: String): List<Pair<String, String>> {
        val today = todayIso()
        val center = parseIsoToCalendar(centerDateIso)
        val dayOfWeek = center.get(Calendar.DAY_OF_WEEK)
        val offsetFromSunday = dayOfWeek - Calendar.SUNDAY
        center.add(Calendar.DAY_OF_MONTH, -offsetFromSunday)

        return (0 until 7).map {
            val iso = isoFormat.format(center.time)
            val label = shortWeekdayFormat.format(center.time)
            val dayNum = center.get(Calendar.DAY_OF_MONTH).toString()
            center.add(Calendar.DAY_OF_MONTH, 1)
            val suffix = if (iso == today) "•" else ""
            iso to "$label\n$dayNum$suffix"
        }
    }

    fun buildMonthGrid(year: Int, monthZeroBased: Int): List<CalendarDayCell> {
        val today = todayIso()
        val firstDay = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val leadingEmpty = firstDay.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
        val cursor = (firstDay.clone() as Calendar).apply {
            add(Calendar.DAY_OF_MONTH, -leadingEmpty)
        }

        val daysInMonth = firstDay.getActualMaximum(Calendar.DAY_OF_MONTH)
        val totalCells = if (leadingEmpty + daysInMonth > 35) 42 else 35

        return (0 until totalCells).map {
            val cellIso = isoFormat.format(cursor.time)
            val cell = CalendarDayCell(
                dateIso = cellIso,
                dayOfMonth = cursor.get(Calendar.DAY_OF_MONTH),
                inCurrentMonth = cursor.get(Calendar.MONTH) == monthZeroBased &&
                    cursor.get(Calendar.YEAR) == year,
                isToday = cellIso == today
            )
            cursor.add(Calendar.DAY_OF_MONTH, 1)
            cell
        }
    }

    fun timeSlotMinutes(timeSlot: String): Int {
        val parts = timeSlot.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return h * 60 + m
    }

    fun isValidTimeSlot(timeSlot: String): Boolean {
        return Regex("^([01]?[0-9]|2[0-3]):[0-5][0-9]$").matches(timeSlot.trim())
    }

    fun addDaysIso(baseIso: String, deltaDays: Int): String {
        val cal = parseIsoToCalendar(baseIso)
        cal.add(Calendar.DAY_OF_MONTH, deltaDays)
        return isoFormat.format(cal.time)
    }

    fun daysBetweenIso(fromIso: String, toIso: String): Int {
        val c1 = parseIsoToCalendar(fromIso).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val c2 = parseIsoToCalendar(toIso).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diffMs = c2.timeInMillis - c1.timeInMillis
        return (diffMs / 86_400_000L).toInt()
    }
}
