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
    fun `toMisriDate correctly calculates Fatimi date 24 Jumada al-Ukhra for Dec 3 2026`() {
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
                set(2026, Calendar.JUNE, 24, 12, 0, 0) // 10 Muharram 1448 AH in Fatimi calendar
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
}
