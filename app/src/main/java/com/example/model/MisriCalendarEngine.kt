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

enum class MiqaatCategory(val label: String) {
    EID("Eid"),
    MILAD("Milad Mubarak"),
    URS_MUBARAK("Urs Mubarak"),
    ASHARA_SHAHADAT("Ashara / Shahadat"),
    WASHEQ_IBAADAT("Washeq / Ibaadat"),
    DAREES_PEHLI_RAAT("Pehli Raat / Darees")
}

data class MisriMiqaat(
    val islamicMonth: Int,
    val islamicDay: Int,
    val title: String,
    val description: String,
    val category: MiqaatCategory = MiqaatCategory.URS_MUBARAK,
    val location: String = ""
)

data class UpcomingMisriMiqaat(
    val miqaat: MisriMiqaat,
    val misriDate: MisriDate,
    val utcMillis: Long
)

object MisriCalendarEngine {
    private val MONTH_NAMES = listOf(
        "Muharram al-Haram",
        "Safar al-Muzaffar",
        "Rabi al-Awwal",
        "Rabi al-Akhir",
        "Jumada al-Ula",
        "Jumada al-Ukhra",
        "Rajab al-Asab",
        "Shaban al-Moazzam",
        "Ramadan al-Moazzam",
        "Shawwal al-Mukarram",
        "Zilqadah al-Haram",
        "Zilhijja al-Haram"
    )

    // Anchor: 1 Muharram 1448 AH = June 15, 2026 UTC midnight (Dawoodi Bohra Misri Calendar)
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

    // In the 30-year Dawoodi Bohra (Misri) tabular cycle, leap years (Kabeesah) are:
    // 2, 5, 8, 10, 13, 16, 19, 21, 24, 27, 29
    private val MISRI_LEAP_YEARS = setOf(2, 5, 8, 10, 13, 16, 19, 21, 24, 27, 29)

    fun isLeapYear(year: Int): Boolean {
        val remainder = year % 30
        return remainder in MISRI_LEAP_YEARS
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

    /**
     * Comprehensive Dawoodi Bohra (Misri) calendar Miqaats catalog populated from mybohra.com/miqaat
     * covering Months 1..12 (Moharram al-Haraam through Zilhaj al-Haraam).
     */
    val predefinedMiqaats: List<MisriMiqaat> = listOf(
        // --- 1. Moharram al-Haraam ---
        MisriMiqaat(1, 1, "Raas al-Sanah & Ashara Mubaraka Begins", "Pehli Taarikh Mubarak • Islamic New Year & First Day of Ashara", MiqaatCategory.DAREES_PEHLI_RAAT),
        MisriMiqaat(1, 1, "Urs Mubarak – Maulai Abdullah Saheb (RA)", "Urs Mubarak of Maulai Abdullah Saheb", MiqaatCategory.URS_MUBARAK, "Khambhat, India"),
        MisriMiqaat(1, 2, "Ashara Mubaraka (Day 2)", "2nd Moharram al-Haraam Waaz Mubarak", MiqaatCategory.ASHARA_SHAHADAT),
        MisriMiqaat(1, 2, "Urs Mubarak – Maulai Raj bin Maulai Hasan Saheb", "Urs Mubarak commemorated in Ahmedabad", MiqaatCategory.URS_MUBARAK, "Ahmedabad, India"),
        MisriMiqaat(1, 3, "Ashara Mubaraka (Day 3)", "3rd Moharram al-Haraam Waaz Mubarak", MiqaatCategory.ASHARA_SHAHADAT),
        MisriMiqaat(1, 4, "Ashara Mubaraka (Day 4)", "4th Moharram al-Haraam Waaz Mubarak", MiqaatCategory.ASHARA_SHAHADAT),
        MisriMiqaat(1, 5, "Ashara Mubaraka (Day 5)", "5th Moharram al-Haraam Waaz Mubarak", MiqaatCategory.ASHARA_SHAHADAT),
        MisriMiqaat(1, 6, "Ashara Mubaraka (Day 6)", "6th Moharram al-Haraam Waaz Mubarak", MiqaatCategory.ASHARA_SHAHADAT),
        MisriMiqaat(1, 7, "Ashara Mubaraka (Day 7)", "7th Moharram al-Haraam Waaz Mubarak", MiqaatCategory.ASHARA_SHAHADAT),
        MisriMiqaat(1, 8, "Ashara Mubaraka (Day 8)", "8th Moharram al-Haraam Waaz Mubarak", MiqaatCategory.ASHARA_SHAHADAT),
        MisriMiqaat(1, 9, "Ashara Mubaraka (Tasua / Day 9)", "Shab-e-Ashura • 9th Moharram al-Haraam", MiqaatCategory.ASHARA_SHAHADAT),
        MisriMiqaat(1, 10, "Yaum-e-Ashura (Shahadat Imam Husain AS)", "10th Moharram • Shahadat of Imam Husain (AS) at Karbala", MiqaatCategory.ASHARA_SHAHADAT, "Karbala, Iraq"),
        MisriMiqaat(1, 11, "Suyum Imam Husain (AS)", "Suyum commemoration of Imam Husain (AS)", MiqaatCategory.ASHARA_SHAHADAT, "Karbala, Iraq"),
        MisriMiqaat(1, 16, "Urs Mubarak – Syedna Hatim Mohyuddin (RA)", "3rd Dai al-Mutlaq • 16mi Darees observed in every jamaat", MiqaatCategory.URS_MUBARAK, "Al-Hutaib al-Mubarak, Yemen"),
        MisriMiqaat(1, 17, "Shahadat – Imam Ali Zainulabedin (AS)", "Shahadat commemoration of 4th Imam, Imam Ali Zainulabedin (AS)", MiqaatCategory.ASHARA_SHAHADAT, "Medina, Saudi Arabia"),
        MisriMiqaat(1, 29, "Urs Mubarak – Maulai Hasan bin Maulai Adam (AQ)", "Urs Mubarak of Maulai Hasan bin Maulai Adam", MiqaatCategory.URS_MUBARAK, "Ahmedabad, India"),

        // --- 2. Safar al-Muzaffar ---
        MisriMiqaat(2, 1, "Pehli Taarikh Mubarak (Safar al-Muzaffar)", "Pehli Raat & Urs Mubarak of Syedna Ali bin Syedi Husain (RA)", MiqaatCategory.DAREES_PEHLI_RAAT, "Lahab, Yemen"),
        MisriMiqaat(2, 3, "Urs Mubarak – Syedna Ali Shamsuddin bin Syedna Abdullah (RA)", "Urs Mubarak of Syedna Ali Shamsuddin bin Abdullah (RA)", MiqaatCategory.URS_MUBARAK, "Yemen"),
        MisriMiqaat(2, 4, "Urs Mubarak – Syedna Abduttaiyeb Zakiyuddin (RA)", "Urs Mubarak of Syedna Abduttaiyeb Zakiyuddin (RA)", MiqaatCategory.URS_MUBARAK, "Ahmedabad, India"),
        MisriMiqaat(2, 6, "Urs Mubarak – Syedi Abdeali Imaduddin bin Shaikh Jeevabhai (AQ)", "Urs Mubarak of Syedi Abdeali Imaduddin (AQ)", MiqaatCategory.URS_MUBARAK),
        MisriMiqaat(2, 16, "16mi Darees (Safar al-Muzaffar)", "Monthly 16mi Darees observed in every jamaat", MiqaatCategory.DAREES_PEHLI_RAAT),
        MisriMiqaat(2, 20, "Chehlum Imam Husain (AS)", "Chehlum / Arbaeen commemoration of Imam Husain (AS)", MiqaatCategory.ASHARA_SHAHADAT, "Karbala, Iraq"),
        MisriMiqaat(2, 22, "Urs Mubarak – Syedna Husain bin Syedna Ali (RA)", "Urs Mubarak of Syedna Husain bin Ali (RA)", MiqaatCategory.URS_MUBARAK, "Lahab, Yemen"),
        MisriMiqaat(2, 27, "Urs Mubarak – Syedna Mohammed Ezzuddin (RA)", "Urs Mubarak of Syedna Mohammed Ezzuddin (RA)", MiqaatCategory.URS_MUBARAK),
        MisriMiqaat(2, 28, "Shahadat Imam Hasan (AS) & Wafat Rasulullah (SAW)", "Wafat of Prophet Muhammad (SAW) & Shahadat of Imam Hasan (AS)", MiqaatCategory.ASHARA_SHAHADAT, "Medina, Saudi Arabia"),
        MisriMiqaat(2, 29, "Urs Mubarak – Syedi Hasan Zakiyuddin (AQ)", "Urs Mubarak of Syedi Hasan Zakiyuddin", MiqaatCategory.URS_MUBARAK, "Surat, India"),

        // --- 3. Rabi al-Awwal ---
        MisriMiqaat(3, 1, "Pehli Taarikh Mubarak (Rabi al-Awwal)", "Pehli Raat Mubarak & Urs of Syedi Shaikh Adam Safiyuddin (AQ)", MiqaatCategory.DAREES_PEHLI_RAAT, "Jamnagar, India"),
        MisriMiqaat(3, 1, "Urs Mubarak – Syedi Jamaluddin bin Shaikh Adam (AQ)", "Urs Mubarak in Ahmedabad", MiqaatCategory.URS_MUBARAK, "Ahmedabad, India"),
        MisriMiqaat(3, 2, "Urs Mubarak – Syedna Abduttaiyeb Zakiyuddin bin Dawood (RA)", "Urs Mubarak of Syedna Abduttaiyeb Zakiyuddin (RA)", MiqaatCategory.URS_MUBARAK, "Ahmedabad, India"),
        MisriMiqaat(3, 4, "Urs Mubarak – Syedi Habibullah bin Mulla Adamji (AQ)", "Urs Mubarak of Syedi Habibullah bin Mulla Adamji Saheb", MiqaatCategory.URS_MUBARAK),
        MisriMiqaat(3, 7, "Urs Mubarak – Syedi Abdeali Mohiyuddin (AQ)", "Urs Mubarak of Syedi Abdeali Mohiyuddin bin Syedna Husamuddin (AQ)", MiqaatCategory.URS_MUBARAK),
        MisriMiqaat(3, 10, "Urs Mubarak – Syedna Abdullah Badruddin (RA)", "50th Dai al-Mutlaq • Urs Mubarak in Jamnagar", MiqaatCategory.URS_MUBARAK, "Jamnagar, India"),
        MisriMiqaat(3, 12, "Milad al-Nabi (SAW)", "Birth anniversary of Prophet Muhammad (SAW)", MiqaatCategory.MILAD, "Mecca / Global"),
        MisriMiqaat(3, 16, "Urs Mubarak – Syedna Mohammed Burhanuddin (RA)", "52nd Dai al-Mutlaq • 16mi Darees observed in every jamaat", MiqaatCategory.URS_MUBARAK, "Mumbai, India"),
        MisriMiqaat(3, 17, "Milad of Imam Ja'far al-Sadiq (AS)", "Milad Mubarak of Imam Ja'far al-Sadiq (AS)", MiqaatCategory.MILAD),
        MisriMiqaat(3, 22, "Urs Mubarak – Syedna Ali bin Hanzala (RA)", "6th Dai al-Mutlaq • Urs Mubarak in Yemen", MiqaatCategory.URS_MUBARAK, "Hamadan, Yemen"),
        MisriMiqaat(3, 28, "Urs Mubarak – Mohammed bin Hasan Saheb", "Urs Mubarak in Dhinoj", MiqaatCategory.URS_MUBARAK, "Dhinoj, India"),

        // --- 4. Rabi al-Akhir (Rabi ul-Aakhar) ---
        MisriMiqaat(4, 1, "Pehli Taarikh Mubarak (Rabi al-Akhir)", "Pehli Raat of Rabi ul-Aakhar", MiqaatCategory.DAREES_PEHLI_RAAT),
        MisriMiqaat(4, 4, "Milad Imam uz-Zaman (AS)", "Milad Mubarak of 21st Imam, Imam Tayyib Abul Qasim (AS)", MiqaatCategory.MILAD),
        MisriMiqaat(4, 5, "Urs Mubarak – Miyasaheb Motabhai & Miyasaheb Taiyebji", "Urs of Miyasaheb Motabhai bin Mulla Noorbhai & Miyasaheb Taiyebji", MiqaatCategory.URS_MUBARAK),
        MisriMiqaat(4, 8, "Urs Mubarak – Maulai Raj bin Mulla Adam Saheb (AQ)", "Urs Mubarak of Maulai Raj bin Mulla Adam Saheb (AQ)", MiqaatCategory.URS_MUBARAK),
        MisriMiqaat(4, 10, "Urs Mubarak – Syedi Abdulrasool Shaheed (AQ)", "Urs Mubarak of Syedi Abdulrasool Shaheed (AQ)", MiqaatCategory.URS_MUBARAK),
        MisriMiqaat(4, 16, "16mi Darees (Rabi al-Akhir)", "Monthly 16mi Darees observed in every jamaat", MiqaatCategory.DAREES_PEHLI_RAAT),
        MisriMiqaat(4, 20, "Milad Mubarak – Syedna Mohammed Burhanuddin (RA)", "Milad Mubarak of 52nd Dai al-Mutlaq, Syedna Mohammed Burhanuddin (RA)", MiqaatCategory.MILAD, "Surat / Mumbai"),
        MisriMiqaat(4, 22, "Urs Mubarak – Syedna Hatim bin Ibrahim (RA)", "Commemorated Urs observance", MiqaatCategory.URS_MUBARAK, "Yemen"),

        // --- 5. Jumada al-Ula (Jamadal Ula) ---
        MisriMiqaat(5, 1, "Pehli Taarikh Mubarak (Jumada al-Ula)", "Pehli Raat & Urs Mubarak of Syedna Ahmed al-Mukarram (RA)", MiqaatCategory.DAREES_PEHLI_RAAT),
        MisriMiqaat(5, 3, "Urs Mubarak – Syedi Qazi Khan bin Ali (AQ)", "Urs Mubarak of Syedi Qazi Khan bin Ali (AQ)", MiqaatCategory.URS_MUBARAK),
        MisriMiqaat(5, 8, "Urs Mubarak – Syedi Mulla Wahid Bhaisaheb (AQ)", "Urs of Syedi Mulla Wahid Bhaisaheb bin Mulla Ibrahimji (AQ)", MiqaatCategory.URS_MUBARAK, "Surat, India"),
        MisriMiqaat(5, 11, "Urs Mubarak – Maulai Nooruddin Saheb (AQ)", "Urs Mubarak of Maulai Nooruddin Saheb (AQ)", MiqaatCategory.URS_MUBARAK, "Dongaon, India"),
        MisriMiqaat(5, 16, "16mi Darees (Jumada al-Ula)", "Monthly 16mi Darees observed in every jamaat", MiqaatCategory.DAREES_PEHLI_RAAT),
        MisriMiqaat(5, 23, "Urs Mubarak – Mulla Jaferji Jiwaji", "Urs Mubarak in Amreli", MiqaatCategory.URS_MUBARAK, "Amreli, India"),
        MisriMiqaat(5, 29, "Urs Mubarak – Syedi Jiwanji bin Shaikh Dawoodbhai (AQ)", "Urs Mubarak of Syedi Jiwanji (AQ)", MiqaatCategory.URS_MUBARAK, "Burhanpur, India"),

        // --- 6. Jumada al-Ukhra (Jamadal Ukhra) ---
        MisriMiqaat(6, 1, "Pehli Taarikh Mubarak (Jumada al-Ukhra)", "Pehli Raat of Jumada al-Ukhra", MiqaatCategory.DAREES_PEHLI_RAAT),
        MisriMiqaat(6, 8, "Urs Mubarak – Syedi Luqmanji bin Mulla Habibullah (AQ)", "Urs Mubarak of Syedi Luqmanji (AQ)", MiqaatCategory.URS_MUBARAK),
        MisriMiqaat(6, 12, "Urs Mubarak – Mulla Tayyeb Bawa bin Mulla Ibrahimji", "Urs Mubarak of Mulla Tayyeb Bawa", MiqaatCategory.URS_MUBARAK),
        MisriMiqaat(6, 15, "Urs Mubarak – Mawlai Alibhai Shahid", "Urs Mubarak of Mawlai Alibhai Shahid", MiqaatCategory.URS_MUBARAK),
        MisriMiqaat(6, 16, "16mi Darees (Jumada al-Ukhra)", "Monthly 16mi Darees observed in every jamaat", MiqaatCategory.DAREES_PEHLI_RAAT),
        MisriMiqaat(6, 20, "Milad of Syeda Fatema al-Zahra (AS)", "Milad Mubarak of Maulatena Fatema tuz-Zahra (AS)", MiqaatCategory.MILAD),
        MisriMiqaat(6, 23, "Urs Mubarak – Syedna Ismail Badruddin bin Maulai Raj (RA)", "34th Dai al-Mutlaq • Urs Mubarak in Jamnagar", MiqaatCategory.URS_MUBARAK, "Jamnagar, India"),
        MisriMiqaat(6, 27, "Urs Mubarak – Syedna Qutub Khan Qutbuddin Shaheed (RA)", "32nd Dai al-Mutlaq • Also Urs of Syedna Lamak bin Malik (RA)", MiqaatCategory.URS_MUBARAK, "Ahmedabad, India"),
        MisriMiqaat(6, 28, "Urs Mubarak – Syedna Ahmed bin Mubarak (RA)", "Also Urs of Syedna Yahya bin Syedna Lamak (RA)", MiqaatCategory.URS_MUBARAK, "Hamdaan / Lahab, Yemen"),
        MisriMiqaat(6, 29, "Urs Mubarak – Syedna Mohammed Badruddin (RA)", "Also Urs of Syedna Qazi Noman bin Mohammed (RA)", MiqaatCategory.URS_MUBARAK, "Surat / Cairo"),

        // --- 7. Rajab al-Asab ---
        MisriMiqaat(7, 1, "Pehli Taarikh Mubarak (Rajab al-Asab) & Pehli Tarikh Rozu", "Shehre Rajab al-Asab • Pehli Raat & Milad of Imam al-Baqir (AS)", MiqaatCategory.DAREES_PEHLI_RAAT),
        MisriMiqaat(7, 2, "Urs Mubarak – Maulai Raj bin Maulai Dawood Shaheed (AQ)", "Also Urs of Bhaiji Bhai bin Qazibhai", MiqaatCategory.URS_MUBARAK),
        MisriMiqaat(7, 4, "Urs Mubarak – Syedna Noor Mohammed Nooruddin (RA)", "Urs Mubarak of Syedna Noor Mohammed Nooruddin (RA)", MiqaatCategory.URS_MUBARAK, "Mandvi, India"),
        MisriMiqaat(7, 7, "Urs Mubarak – Syedna Shaikh Adam Safiyuddin (RA)", "Urs Mubarak of Syedna Shaikh Adam Safiyuddin (RA)", MiqaatCategory.URS_MUBARAK, "Ahmedabad, India"),
        MisriMiqaat(7, 13, "Milad Amir al-Mumineen, Imam Ali (AS)", "13th Rajab • Birth anniversary of Imam Ali ibn Abi Talib (AS)", MiqaatCategory.MILAD, "Mecca / Global"),
        MisriMiqaat(7, 14, "Ayyam ul-Beez (Day 1) & Urs Syedna Abdulmuttalib Najmuddin (RA)", "First fast of Ayyam ul-Beez & Urs Mubarak", MiqaatCategory.WASHEQ_IBAADAT),
        MisriMiqaat(7, 15, "Ayyam ul-Beez (Day 2)", "Second fast of Ayyam ul-Beez", MiqaatCategory.WASHEQ_IBAADAT),
        MisriMiqaat(7, 16, "Ayyam ul-Beez (Day 3) & 16mi Darees", "Third fast of Ayyam ul-Beez & monthly 16mi Darees", MiqaatCategory.DAREES_PEHLI_RAAT),
        MisriMiqaat(7, 19, "Urs Mubarak – Syedna Taher Saifuddin (RA)", "51st Dai al-Mutlaq • Urs Mubarak in Mumbai", MiqaatCategory.URS_MUBARAK, "Mumbai, India"),
        MisriMiqaat(7, 26, "Shab-e-Meraj (Lailat al-Meraj Washeq Night)", "Night of 27th Rajab • 24 Rakats Washeq prayers", MiqaatCategory.WASHEQ_IBAADAT),
        MisriMiqaat(7, 27, "Yawm al-Maba'th (Yaumul Mab'as Shareef)", "Moti us-Sawalat Rozu & Lailat al-Meraj Mubarak", MiqaatCategory.WASHEQ_IBAADAT),
        MisriMiqaat(7, 29, "Urs Mubarak – Syedi Luqmaanji bin Syedi Dawoodbhai", "Urs Mubarak in Udaipur", MiqaatCategory.URS_MUBARAK, "Udaipur, India"),

        // --- 8. Shaban al-Moazzam (Shabaan al-Karim) ---
        MisriMiqaat(8, 1, "Pehli Taarikh Mubarak (Shaban al-Karim)", "Pehli Raat & Urs of Syedna Hebatullah al-Moayyad Fiddeen (RA)", MiqaatCategory.DAREES_PEHLI_RAAT, "Ujjain, India"),
        MisriMiqaat(8, 3, "Milad of Imam Husain (AS)", "Milad Mubarak of Imam Husain (AS)", MiqaatCategory.MILAD),
        MisriMiqaat(8, 4, "Milad of Hazrat Abbas (AS)", "Milad Mubarak of Hazrat Abbas al-Alamdar (AS)", MiqaatCategory.MILAD),
        MisriMiqaat(8, 14, "Shab-e-Baraat (Washeq / Night of 15th Shaban)", "Lailat un-Nisf Washeq night prayers", MiqaatCategory.WASHEQ_IBAADAT),
        MisriMiqaat(8, 15, "Shab-e-Barat / Nisf Shaban", "Day of 15th Shaban al-Karim • Milad of Imam al-Mahdi (AS)", MiqaatCategory.WASHEQ_IBAADAT),
        MisriMiqaat(8, 16, "Urs Mubarak – Syedna Ibrahim bin Husain (RA) & 16mi Darees", "Urs Mubarak in Yemen & monthly 16mi Darees", MiqaatCategory.URS_MUBARAK, "Yemen"),
        MisriMiqaat(8, 19, "Urs Mubarak – Syedi Saleh Bhaisaheb Saifuddin (AQ)", "Urs Mubarak in Mumbai", MiqaatCategory.URS_MUBARAK, "Mumbai, India"),
        MisriMiqaat(8, 22, "Urs Mubarak – Maulatena Hurratul Maleka (RA)", "Also Urs of Syedi Shaikhfir bin Dawood Shahid", MiqaatCategory.URS_MUBARAK, "Yemen / Mayotte"),
        MisriMiqaat(8, 25, "Urs Mubarak – Syedi Shams Khan bin Syedi Yusufji", "Urs Mubarak in Surat", MiqaatCategory.URS_MUBARAK, "Surat, India"),
        MisriMiqaat(8, 29, "Ramadaan Pehli Raat & Urs Syedna Ali bin Maula Mohammed bin Waleed (RA)", "Evening preceding 1st Ramadaan & Urs Mubarak", MiqaatCategory.DAREES_PEHLI_RAAT),

        // --- 9. Ramadan al-Moazzam (Shehrullah) ---
        MisriMiqaat(9, 1, "Pehli Taarikh Mubarak (Ramadaan al-Moazzam)", "Commencement of Shehrullah al-Moazzam (Fasting Begins)", MiqaatCategory.WASHEQ_IBAADAT),
        MisriMiqaat(9, 9, "Urs Mubarak – Syedna Abdullah Fakhruddin bin Ali (RA)", "Urs Mubarak of Syedna Abdullah Fakhruddin (RA)", MiqaatCategory.URS_MUBARAK, "Yemen"),
        MisriMiqaat(9, 16, "16mi Darees (Ramadaan al-Moazzam)", "Monthly 16mi Darees observed in every jamaat", MiqaatCategory.DAREES_PEHLI_RAAT),
        MisriMiqaat(9, 17, "Day of Badr & Historical Commemorations", "Victory of Badr commemoration", MiqaatCategory.WASHEQ_IBAADAT),
        MisriMiqaat(9, 19, "Shahadat Amir al-Mumineen (AS) & Laylat al-Qadr", "19th Ramadaan • Shahadat of Imam Ali (AS) & Urs Syedna Mohammed Ezzuddin (RA)", MiqaatCategory.ASHARA_SHAHADAT, "Kufa / Surat"),
        MisriMiqaat(9, 21, "Shahadat Amir al-Mumineen (AS) – 21st Ramadaan", "Second Qadr Night & Shahadat of Imam Ali ibn Abi Talib (AS)", MiqaatCategory.ASHARA_SHAHADAT),
        MisriMiqaat(9, 22, "Lailat al-Qadr (Night of Power)", "Ihya & Washeq prayers on Lailat al-Qadr", MiqaatCategory.WASHEQ_IBAADAT),
        MisriMiqaat(9, 23, "Milad Mubarak – Syedna Aali Qadar Mufaddal Saifuddin (TUS)", "53rd Dai al-Mutlaq • Milad Mubarak & 23rd Qadr Night", MiqaatCategory.MILAD, "Mumbai, India"),
        MisriMiqaat(9, 30, "Lailat ul-Eid-ul-Fitr", "Eid Raat preceding 1st Shawwal", MiqaatCategory.EID),

        // --- 10. Shawwal al-Mukarram ---
        MisriMiqaat(10, 1, "Yawm al-Eid-ul-Fitr & Pehli Taarikh Mubarak", "Eid al-Fitr Mubarak & Pehli Raat", MiqaatCategory.EID),
        MisriMiqaat(10, 3, "Urs Mubarak – Shehzadi Sakina Bhensaheba", "Urs Mubarak in Mumbai", MiqaatCategory.URS_MUBARAK, "Mumbai, India"),
        MisriMiqaat(10, 4, "Urs Mubarak – Syedi Taiyebji Shaheed & Syedi Yusufji Shaheed (AQ)", "Dual Urs Mubarak in Ahmedabad", MiqaatCategory.URS_MUBARAK, "Ahmedabad, India"),
        MisriMiqaat(10, 5, "Urs Mubarak – Syedi Abdul Qadir Hakimuddin (AQ)", "Urs Mubarak in Burhanpur", MiqaatCategory.URS_MUBARAK, "Burhanpur, India"),
        MisriMiqaat(10, 6, "Urs Mubarak – Syedna Hasan Badruddin (RA)", "Syedna Hasan Badruddin bin Syedna Abdullah Fakhruddin (RA)", MiqaatCategory.URS_MUBARAK, "Zamarmar, Yemen"),
        MisriMiqaat(10, 7, "Urs Mubarak – Syedna Mohammed bin Taher (RA)", "Urs Mubarak in Yemen", MiqaatCategory.URS_MUBARAK, "Yemen"),
        MisriMiqaat(10, 8, "Urs Mubarak – Syedna Abbas bin Syedna Mohammed bin Hatim (RA)", "Urs Mubarak at Hisne Afeda", MiqaatCategory.URS_MUBARAK, "Hisne Afeda, Yemen"),
        MisriMiqaat(10, 9, "Urs Mubarak – Syedna Qasim Khan Zainuddin (RA)", "Urs Mubarak in Ahmedabad", MiqaatCategory.URS_MUBARAK, "Ahmedabad, India"),
        MisriMiqaat(10, 10, "Urs Mubarak – Syedna Husain Husamuddin & Syedna Ibrahim (RA)", "Also Urs of Syedna Hebatullah Al-Moayyad Shirazi (RA)", MiqaatCategory.URS_MUBARAK, "Yemen / Cairo"),
        MisriMiqaat(10, 13, "Urs Mubarak – Syedi Aminji bin Jalal", "Urs Mubarak in Ahmedabad", MiqaatCategory.URS_MUBARAK, "Ahmedabad, India"),
        MisriMiqaat(10, 16, "16mi Darees (Shawwal al-Mukarram)", "Monthly 16mi Darees observed in every jamaat", MiqaatCategory.DAREES_PEHLI_RAAT),
        MisriMiqaat(10, 24, "Urs Mubarak – Shaikh Qutub Bhai bin Sulaimanji", "Urs Mubarak in Pune", MiqaatCategory.URS_MUBARAK, "Pune, India"),
        MisriMiqaat(10, 27, "Urs Mubarak – Miyasaheb Abdeali Waliullah & Syedi Hakimuddin", "Urs Mubarak commemorated in Jaora & Burhanpur", MiqaatCategory.URS_MUBARAK, "Jaora / Burhanpur"),
        MisriMiqaat(10, 29, "Urs Mubarak – Mulla Salehbhai ibne Najamkhan", "Urs Mubarak in Ahmedabad", MiqaatCategory.URS_MUBARAK, "Ahmedabad, India"),

        // --- 11. Zilqadah al-Haram ---
        MisriMiqaat(11, 1, "Pehli Taarikh Mubarak (Zilqadah al-Haram)", "Pehli Raat of Zilqadah al-Haraam", MiqaatCategory.DAREES_PEHLI_RAAT),
        MisriMiqaat(11, 9, "Urs Mubarak – Syedna Feer Khan Shujauddin (RA)", "Urs Mubarak in Ahmedabad", MiqaatCategory.URS_MUBARAK, "Ahmedabad, India"),
        MisriMiqaat(11, 11, "Milad Imam Ali al-Ridha (AS) & Urs Syedna Ali Sulaihi (RA)", "Also Urs of Syedi Hasan bin Nooh Bharuchi", MiqaatCategory.MILAD, "Yemen"),
        MisriMiqaat(11, 12, "Urs Mubarak – Syedna Abdeali Saifuddin & Syedna Zakiyuddin (RA)", "Urs Mubarak in Surat & Jamnagar", MiqaatCategory.URS_MUBARAK, "Surat / Jamnagar"),
        MisriMiqaat(11, 13, "Urs Mubarak – Syedna Ali bin Syedna Husain (RA)", "Urs Mubarak in Sanaa", MiqaatCategory.URS_MUBARAK, "Sanaa, Yemen"),
        MisriMiqaat(11, 15, "Urs Mubarak – Syedna Tayyeb Zainuddin & Rani Baisaheba (AQ)", "Urs Mubarak in Surat & Mundra", MiqaatCategory.URS_MUBARAK, "Surat / Mundra"),
        MisriMiqaat(11, 16, "16mi Darees (Zilqadah al-Haram)", "Monthly 16mi Darees observed in every jamaat", MiqaatCategory.DAREES_PEHLI_RAAT),
        MisriMiqaat(11, 19, "Urs Syedna Idris Imaduddin (RA) & Salgirah Mukasir Saheb DM", "Urs in Shebaam & Salgirah of Syedi Qaidjoher bs Ezzuddin DM", MiqaatCategory.URS_MUBARAK, "Shebaam, Yemen"),
        MisriMiqaat(11, 21, "Urs Mubarak – Syedna Ali Shamsuddin (RA)", "Urs Mubarak at Masaar", MiqaatCategory.URS_MUBARAK, "Masaar, Yemen"),
        MisriMiqaat(11, 22, "Urs Mubarak – Syedi Shaikh Sadiq Ali Saheb (AQ)", "Urs Mubarak in Surat", MiqaatCategory.URS_MUBARAK, "Surat, India"),
        MisriMiqaat(11, 25, "Urs Mubarak – Syedna Ali Shamsuddin bin Hatim (RA)", "Urs Mubarak in Sanaa", MiqaatCategory.URS_MUBARAK, "Sanaa, Yemen"),
        MisriMiqaat(11, 27, "Milad Mubarak – Syedna Taher Saifuddin (RA)", "Also Urs of Syedi Yusuf Khan bin Syedi Shamas Khan", MiqaatCategory.MILAD, "Mumbai / Shajapur"),

        // --- 12. Zilhijja al-Haram (Zilhaj al-Haraam) ---
        MisriMiqaat(12, 1, "Pehli Taarikh Mubarak & Urs Syedna Mohammed bin Hatim (RA)", "Pehli Raat of Zilhaj & Urs Mubarak in Yemen", MiqaatCategory.DAREES_PEHLI_RAAT, "Yemen"),
        MisriMiqaat(12, 6, "Urs Mubarak – Syedi Khoj bin Malak (AQ)", "Urs Mubarak in Kapadvanj", MiqaatCategory.URS_MUBARAK, "Kapadvanj, India"),
        MisriMiqaat(12, 9, "Yawm ul-Arafa, Lailat al-Eid-al-Adha & Salgirah Mazoon Saheb DM", "Miqaat, Takbira, Washeq & Salgirah of Syedi Aliasger bs Kalimuddin DM", MiqaatCategory.WASHEQ_IBAADAT),
        MisriMiqaat(12, 10, "Yawm al-Eid-al-Adha", "Eid al-Adha Mubarak (Takbira at Fajr & Zohar)", MiqaatCategory.EID),
        MisriMiqaat(12, 12, "Ayyam al-Tashriq (Takbira)", "12th Zilhaj Takbira", MiqaatCategory.WASHEQ_IBAADAT),
        MisriMiqaat(12, 13, "Urs Mubarak – Mawlai Feroz bin Ismail & Takbira", "Urs Mubarak in Ahmedabad & final day of Takbira", MiqaatCategory.URS_MUBARAK, "Ahmedabad, India"),
        MisriMiqaat(12, 16, "Urs Mubarak – Syedi Ishaq Bhaishaeb Jamaluddin (AQ) & 16mi Darees", "Also Urs of Syedna Yusuf Najmuddin bin Sulaiman (RA)", MiqaatCategory.URS_MUBARAK, "Mumbai / Yemen"),
        MisriMiqaat(12, 17, "Lailat ul-Eid-e-Ghadir-e-Khum", "Eid Raat preceding Eid al-Ghadir", MiqaatCategory.EID),
        MisriMiqaat(12, 18, "Yawm al-Eid-e-Ghadir-e-Khum", "Eid al-Ghadir Khumm Mubarak", MiqaatCategory.EID),
        MisriMiqaat(12, 20, "Eid al-Mubahala", "Eid al-Mubahala Mubarak", MiqaatCategory.EID),
        MisriMiqaat(12, 29, "Urs Mubarak – Ganje Shohoda", "Urs Ganje Shohoda in Ahmedabad", MiqaatCategory.URS_MUBARAK, "Ahmedabad, India")
    )

    fun getMiqaatsForDate(misriDate: MisriDate): List<MisriMiqaat> {
        return predefinedMiqaats.filter {
            it.islamicMonth == misriDate.monthNumber && it.islamicDay == misriDate.day
        }
    }

    fun getMiqaatsForMonth(monthNumber: Int): List<MisriMiqaat> {
        val safeMonth = monthNumber.coerceIn(1, 12)
        return predefinedMiqaats
            .filter { it.islamicMonth == safeMonth }
            .sortedBy { it.islamicDay }
    }

    fun getUpcomingMiqaats(
        fromMillis: Long = System.currentTimeMillis(),
        limit: Int = 12
    ): List<UpcomingMisriMiqaat> {
        if (limit <= 0) return emptyList()
        val startDate = toMisriDate(fromMillis)
        val results = mutableListOf<UpcomingMisriMiqaat>()
        var yearOffset = 0
        while (results.size < limit && yearOffset <= 2) {
            val year = startDate.year + yearOffset
            val ordered = predefinedMiqaats.sortedWith(
                compareBy<MisriMiqaat> { it.islamicMonth }.thenBy { it.islamicDay }
            )
            for (miqaat in ordered) {
                val maxDay = getDaysInMonth(year, miqaat.islamicMonth)
                val day = miqaat.islamicDay.coerceAtMost(maxDay)
                val isBeforeStart = yearOffset == 0 && (
                    miqaat.islamicMonth < startDate.monthNumber ||
                        (miqaat.islamicMonth == startDate.monthNumber && day < startDate.day)
                    )
                if (isBeforeStart) continue

                val millis = misriDateToMillis(day, miqaat.islamicMonth, year)
                val dateObj = MisriDate(
                    day = day,
                    monthNumber = miqaat.islamicMonth,
                    monthName = MONTH_NAMES.getOrElse(miqaat.islamicMonth - 1) { "" },
                    year = year
                )
                results += UpcomingMisriMiqaat(miqaat = miqaat, misriDate = dateObj, utcMillis = millis)
                if (results.size >= limit) break
            }
            yearOffset++
        }
        return results
    }
}
