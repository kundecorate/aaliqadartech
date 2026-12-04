package com.example

import com.example.model.MisriCalendarEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone

class MisriCalendarEngineTest {

    @Test
    fun `toMisriDate converts anchor date correctly to 1 Muharram 1448 AH`() {
        val anchorUtc = GregorianCalendar(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(2026, Calendar.JUNE, 15, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val misri = MisriCalendarEngine.toMisriDate(anchorUtc)
        assertEquals(1, misri.day)
        assertEquals(1, misri.monthNumber)
        assertEquals("Muharram al-Haram", misri.monthName)
        assertEquals(1448, misri.year)
        assertEquals("1 Muharram al-Haram 1448 AH", misri.formatted)
    }

    @Test
    fun `toMisriDate correctly calculates Dawoodi Bohra date 24 Jumada al-Ukhra for Dec 3 2026`() {
        val dec3Utc = GregorianCalendar(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(2026, Calendar.DECEMBER, 3, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val misri = MisriCalendarEngine.toMisriDate(dec3Utc)
        assertEquals(24, misri.day)
        assertEquals(6, misri.monthNumber)
        assertEquals("Jumada al-Ukhra", misri.monthName)
        assertEquals(1448, misri.year)
    }

    @Test
    fun `predefinedMiqaats resolves correct events for specific dates`() {
        val ashura = MisriCalendarEngine.toMisriDate(
            GregorianCalendar(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(2026, Calendar.JUNE, 24, 12, 0, 0) // 10 Muharram 1448 AH in Dawoodi Bohra calendar
            }.timeInMillis
        )
        val miqaats = MisriCalendarEngine.getMiqaatsForDate(ashura)
        assertTrue(miqaats.any { it.title.contains("Ashura") })
    }

    @Test
    fun `misriDateToMillis round-trips accurately with toMisriDate`() {
        val testCases = listOf(
            Triple(1, 1, 1448),
            Triple(22, 6, 1448),
            Triple(29, 12, 1447),
            Triple(15, 9, 1420),
            Triple(10, 1, 1380),
            Triple(1, 1, 1450)
        )

        for ((day, month, year) in testCases) {
            val millis = MisriCalendarEngine.misriDateToMillis(day, month, year)
            val converted = MisriCalendarEngine.toMisriDate(millis)
            assertEquals("Day mismatch for ($day, $month, $year)", day, converted.day)
            assertEquals("Month mismatch for ($day, $month, $year)", month, converted.monthNumber)
            assertEquals("Year mismatch for ($day, $month, $year)", year, converted.year)
        }
    }

    @Test
    fun `toMisriDate matches Dawoodi Bohra calendar dates for 1446 through 1449 AH`() {
        fun utc(year: Int, month: Int, day: Int): Long = GregorianCalendar(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, month, day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        // 1 Muharram 1446 AH = July 7, 2024
        val m1446 = MisriCalendarEngine.toMisriDate(utc(2024, Calendar.JULY, 7))
        assertEquals(1, m1446.day)
        assertEquals(1, m1446.monthNumber)
        assertEquals(1446, m1446.year)

        // 1 Muharram 1447 AH = June 26, 2025
        val m1447 = MisriCalendarEngine.toMisriDate(utc(2025, Calendar.JUNE, 26))
        assertEquals(1, m1447.day)
        assertEquals(1, m1447.monthNumber)
        assertEquals(1447, m1447.year)

        // Dec 4, 2026 = 25 Jumada al-Ukhra 1448 AH
        val dec4 = MisriCalendarEngine.toMisriDate(utc(2026, Calendar.DECEMBER, 4))
        assertEquals(25, dec4.day)
        assertEquals(6, dec4.monthNumber)
        assertEquals(1448, dec4.year)

        // 1 Muharram 1449 AH = June 5, 2027
        val m1449 = MisriCalendarEngine.toMisriDate(utc(2027, Calendar.JUNE, 5))
        assertEquals(1, m1449.day)
        assertEquals(1, m1449.monthNumber)
        assertEquals(1449, m1449.year)
    }

    @Test
    fun `predefinedMiqaats covers all 12 Dawoodi Bohra months with key mybohra dates`() {
        for (month in 1..12) {
            val monthMiqaats = MisriCalendarEngine.getMiqaatsForMonth(month)
            assertTrue("Month $month should have populated Miqaats", monthMiqaats.isNotEmpty())
        }

        // Verify key Miqaats populated from mybohra.com/miqaat
        val dec3 = MisriCalendarEngine.getMiqaatsForDate(
            com.example.model.MisriDate(23, 6, "Jumada al-Ukhra", 1448)
        )
        assertTrue(dec3.any { it.title.contains("Ismail Badruddin", ignoreCase = true) })

        val ursBurhanuddin = MisriCalendarEngine.getMiqaatsForDate(
            com.example.model.MisriDate(16, 3, "Rabi al-Awwal", 1448)
        )
        assertTrue(ursBurhanuddin.any { it.title.contains("Burhanuddin", ignoreCase = true) })

        val miladMufaddalSaifuddin = MisriCalendarEngine.getMiqaatsForDate(
            com.example.model.MisriDate(23, 9, "Ramadan al-Moazzam", 1448)
        )
        assertTrue(miladMufaddalSaifuddin.any { it.title.contains("Mufaddal Saifuddin", ignoreCase = true) })

        val upcoming = MisriCalendarEngine.getUpcomingMiqaats(limit = 5)
        assertEquals(5, upcoming.size)
        assertTrue(upcoming.zipWithNext().all { (a, b) -> a.utcMillis <= b.utcMillis })
    }
}

