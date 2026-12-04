package com.example.model

import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone

data class MisriDate(
    val day: Int,
    val monthNumber: Int, // 1 to 12
    val monthName: String,
    val year: Int
) {
    val formatted: String get() = "$day $monthName $year AH"
}

data class MisriMiqaat(
    val islamicMonth: Int,
    val islamicDay: Int,
    val title: String,
    val description: String
)

object MisriCalendarEngine {
    private val MONTH_NAMES = listOf(
        "Muharram al-Haram",
        "Safar al-Muzaffar",
        "Rabi al-Awwal",
        "Rabi al-Akhir",
        "Jumada al-Awwal",
        "Jumada al-Ukhra",
        "Rajab al-Asab",
        "Shaban al-Moazzam",
        "Ramadan al-Moazzam",
        "Shawwal al-Mukarram",
        "Zilqadah al-Haram",
        "Zilhijja al-Haram"
    )

    // Anchor: 1 Muharram 1448 AH = June 15, 2026 UTC midnight (Fatimi Dawat / Bohra Misri Calendar)
    private const val ANCHOR_YEAR = 1448
    private const val ANCHOR_MONTH_ONE_BASED = 1
    private const val ANCHOR_DAY = 1
    private val anchorMillis: Long by lazy {
        GregorianCalendar(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(2026, Calendar.JUNE, 15, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val monthNames: List<String> = MONTH_NAMES

    private const val MILLIS_PER_DAY = 24L * 60L * 60L * 1000L

    // In the 30-year Fatimi (Misri) tabular cycle, leap years (Kabeesah) are:
    // 2, 5, 8, 10, 13, 16, 19, 21, 24, 27, 29
    private val FATIMI_LEAP_YEARS = setOf(2, 5, 8, 10, 13, 16, 19, 21, 24, 27, 29)

    fun isLeapYear(year: Int): Boolean {
        val remainder = year % 30
        return remainder in FATIMI_LEAP_YEARS
    }

    fun getDaysInYear(year: Int): Int = if (isLeapYear(year)) 355 else 354

    fun getDaysInMonth(year: Int, monthOneBased: Int): Int {
        return when (monthOneBased.coerceIn(1, 12)) {
            1, 3, 5, 7, 9, 11 -> 30
            2, 4, 6, 8, 10 -> 29
            12 -> if (isLeapYear(year)) 30 else 29
            else -> 29
        }
    }

    private fun getMonthDays(year: Int, monthOneBased: Int): Int = getDaysInMonth(year, monthOneBased)

    fun toMisriDate(utcMillis: Long = System.currentTimeMillis()): MisriDate {
        var diffDays = Math.floorDiv(utcMillis - anchorMillis, MILLIS_PER_DAY).toInt()
        var currentYear = ANCHOR_YEAR

        if (diffDays >= 0) {
            while (true) {
                val yearDays = getDaysInYear(currentYear)
                if (diffDays < yearDays) break
                diffDays -= yearDays
                currentYear++
            }
            var currentMonth = 1
            while (true) {
                val monthDays = getMonthDays(currentYear, currentMonth)
                if (diffDays < monthDays) break
                diffDays -= monthDays
                currentMonth++
            }
            val currentDay = diffDays + 1
            val monthName = MONTH_NAMES.getOrElse(currentMonth - 1) { "Unknown" }
            return MisriDate(currentDay, currentMonth, monthName, currentYear)
        } else {
            while (diffDays < 0) {
                currentYear--
                val yearDays = getDaysInYear(currentYear)
                diffDays += yearDays
            }
            var currentMonth = 1
            while (true) {
                val monthDays = getMonthDays(currentYear, currentMonth)
                if (diffDays < monthDays) break
                diffDays -= monthDays
                currentMonth++
            }
            val currentDay = diffDays + 1
            val monthName = MONTH_NAMES.getOrElse(currentMonth - 1) { "Unknown" }
            return MisriDate(currentDay, currentMonth, monthName, currentYear)
        }
    }

    fun misriDateToDiffDays(day: Int, monthNumber: Int, year: Int): Long {
        val safeMonth = monthNumber.coerceIn(1, 12)
        val maxDays = getMonthDays(year, safeMonth)
        val safeDay = day.coerceIn(1, maxDays)

        var days = 0L
        if (year >= ANCHOR_YEAR) {
            for (y in ANCHOR_YEAR until year) {
                days += getDaysInYear(y)
            }
            for (m in 1 until safeMonth) {
                days += getMonthDays(year, m)
            }
            days += (safeDay - ANCHOR_DAY)
        } else {
            for (y in year until ANCHOR_YEAR) {
                days -= getDaysInYear(y)
            }
            for (m in 1 until safeMonth) {
                days += getMonthDays(year, m)
            }
            days += (safeDay - ANCHOR_DAY)
        }
        return days
    }

    fun misriDateToMillis(day: Int, monthNumber: Int, year: Int): Long {
        val diffDays = misriDateToDiffDays(day, monthNumber, year)
        // Midday UTC (12h) to avoid timezone border offset shifts
        return anchorMillis + diffDays * MILLIS_PER_DAY + (12L * 60L * 60L * 1000L)
    }

    fun formatMisriDate(millis: Long?): String {
        if (millis == null) return "-"
        return toMisriDate(millis).formatted
    }

    val predefinedMiqaats: List<MisriMiqaat> = listOf(
        MisriMiqaat(1, 1, "Raas al-Sanah", "Islamic New Year"),
        MisriMiqaat(1, 10, "Yaum-e-Ashura", "Shahadat of Imam Husain (AS)"),
        MisriMiqaat(2, 20, "Chehlum (Arbaeen)", "Chehlum of Imam Husain (AS)"),
        MisriMiqaat(2, 28, "Wafat of Rasulullah (SAW)", "Wafat of Prophet Muhammad (SAW) & Shahadat of Imam Hasan (AS)"),
        MisriMiqaat(3, 12, "Milad al-Nabi", "Birth of Prophet Muhammad (SAW)"),
        MisriMiqaat(3, 17, "Milad of Imam Ja'far al-Sadiq (AS)", "Milad Mubarak of Imam Ja'far al-Sadiq (AS)"),
        MisriMiqaat(4, 22, "Urs of Syedna Hatim (RA)", "Urs Mubarak of Syedna Hatim bin Ibrahim (RA)"),
        MisriMiqaat(5, 20, "Milad of Syedna Taher Saifuddin (RA)", "Milad Mubarak of 51st Dai al-Mutlaq, Syedna Taher Saifuddin (RA)"),
        MisriMiqaat(6, 20, "Milad of Syeda Fatema (AS)", "Milad Mubarak of Syeda Fatema al-Zahra (AS)"),
        MisriMiqaat(6, 23, "Urs of Syedna Ismail Badruddin (RA)", "Urs Mubarak of 34th Dai al-Mutlaq, Syedna Ismail Badruddin (RA)"),
        MisriMiqaat(6, 27, "Urs of Syedna Qutub Khan Shaheed (RA)", "Urs Mubarak of Syedna Qutbuddin Shaheed (RA)"),
        MisriMiqaat(7, 1, "Milad of Imam al-Baqir (AS)", "Milad Mubarak of Imam Muhammad al-Baqir (AS)"),
        MisriMiqaat(7, 13, "Milad of Amir al-Mumineen (AS)", "Milad Mubarak of Imam Ali ibn Abi Talib (AS)"),
        MisriMiqaat(7, 27, "Shab-e-Meraj", "Lailat al-Meraj Mubarak"),
        MisriMiqaat(8, 3, "Milad of Imam Husain (AS)", "Milad Mubarak of Imam Husain (AS)"),
        MisriMiqaat(8, 4, "Milad of Hazrat Abbas (AS)", "Milad Mubarak of Hazrat Abbas al-Alamdar (AS)"),
        MisriMiqaat(8, 15, "Shab-e-Barat", "Milad of Imam Muhammad al-Mahdi (AS)"),
        MisriMiqaat(9, 1, "Pehli Raat Ramadan", "Commencement of Ramadan al-Moazzam"),
        MisriMiqaat(9, 17, "Urs of Maulatana Hurrat al-Malika (RA)", "Urs Mubarak of Syeda Arwa bint Ahmad (RA)"),
        MisriMiqaat(9, 19, "Laylat al-Qadr (19th)", "First Qadr Night"),
        MisriMiqaat(9, 21, "Shahadat of Amir al-Mumineen (AS)", "Shahadat of Imam Ali ibn Abi Talib (AS) & Second Qadr Night"),
        MisriMiqaat(9, 23, "Laylat al-Qadr (23rd)", "Third Qadr Night"),
        MisriMiqaat(10, 1, "Eid al-Fitr", "Eid al-Fitr Mubarak"),
        MisriMiqaat(10, 19, "Urs of Syedna Mohammed Burhanuddin (RA)", "Urs Mubarak of 52nd Dai al-Mutlaq, Syedna Mohammed Burhanuddin (RA)"),
        MisriMiqaat(11, 11, "Milad of Imam Ali al-Ridha (AS)", "Milad Mubarak of Imam Ali al-Ridha (AS)"),
        MisriMiqaat(12, 18, "Eid al-Ghadir", "Eid al-Ghadir Khumm"),
        MisriMiqaat(12, 20, "Eid al-Mubahala", "Eid al-Mubahala Mubarak")
    )

    fun getMiqaatsForDate(misriDate: MisriDate): List<MisriMiqaat> {
        return predefinedMiqaats.filter { it.islamicMonth == misriDate.monthNumber && it.islamicDay == misriDate.day }
    }
}
