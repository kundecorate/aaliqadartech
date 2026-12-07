package com.example

import com.example.model.Artisan
import com.example.model.BirthdayWishEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone

class BirthdayWishEngineTest {

    private fun utcDateMillis(year: Int, monthZeroBased: Int, day: Int): Long {
        return GregorianCalendar(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, monthZeroBased, day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun tzDateMillis(tzId: String, year: Int, monthZeroBased: Int, day: Int, hour: Int = 10): Long {
        return GregorianCalendar(TimeZone.getTimeZone(tzId)).apply {
            clear()
            set(year, monthZeroBased, day, hour, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun `pre-1970 negative dobMillis formats, validates, and matches birthday across timezones`() {
        val dob1965 = utcDateMillis(1965, Calendar.MAY, 15)
        assertTrue("Expected negative epoch millis for 1965", dob1965 < 0L)
        assertEquals("15 May 1965", BirthdayWishEngine.formatDobDate(dob1965))
        assertNull(BirthdayWishEngine.validateDobMillis(dob1965))

        // Check in negative-offset timezone (America/New_York) AND positive-offset (Asia/Kolkata)
        val nyMay15 = tzDateMillis("America/New_York", 2026, Calendar.MAY, 15, hour = 0)
        val istMay15 = tzDateMillis("Asia/Kolkata", 2026, Calendar.MAY, 15, hour = 23)
        val istMay16 = tzDateMillis("Asia/Kolkata", 2026, Calendar.MAY, 16, hour = 0)

        assertTrue(BirthdayWishEngine.isBirthdayToday(dob1965, nyMay15, TimeZone.getTimeZone("America/New_York")))
        assertTrue(BirthdayWishEngine.isBirthdayToday(dob1965, istMay15, TimeZone.getTimeZone("Asia/Kolkata")))
        assertFalse(BirthdayWishEngine.isBirthdayToday(dob1965, istMay16, TimeZone.getTimeZone("Asia/Kolkata")))
    }

    @Test
    fun `leap day birthday matches Feb 29 in leap year and Feb 28 in non-leap year`() {
        val dobLeap = utcDateMillis(1996, Calendar.FEBRUARY, 29)
        val utc = TimeZone.getTimeZone("UTC")

        // 2024 is leap year -> matches Feb 29, not Feb 28
        assertFalse(BirthdayWishEngine.isBirthdayToday(dobLeap, utcDateMillis(2024, Calendar.FEBRUARY, 28), utc))
        assertTrue(BirthdayWishEngine.isBirthdayToday(dobLeap, utcDateMillis(2024, Calendar.FEBRUARY, 29), utc))

        // 2025 is non-leap year -> falls back to Feb 28
        assertTrue(BirthdayWishEngine.isBirthdayToday(dobLeap, utcDateMillis(2025, Calendar.FEBRUARY, 28), utc))
    }

    @Test
    fun `validateDobMillis rejects dates before 1900 and dates in the future`() {
        val now = tzDateMillis("UTC", 2026, Calendar.DECEMBER, 2, hour = 12)
        val tz = TimeZone.getTimeZone("UTC")

        assertNull(BirthdayWishEngine.validateDobMillis(null, now, tz))
        assertNull(BirthdayWishEngine.validateDobMillis(BirthdayWishEngine.MIN_DOB_MILLIS, now, tz))
        assertNull(BirthdayWishEngine.validateDobMillis(utcDateMillis(2026, Calendar.DECEMBER, 2), now, tz))

        assertNotNull(BirthdayWishEngine.validateDobMillis(utcDateMillis(1899, Calendar.DECEMBER, 31), now, tz))
        assertNotNull(BirthdayWishEngine.validateDobMillis(utcDateMillis(2026, Calendar.DECEMBER, 3), now, tz))
    }

    @Test
    fun `birthday slogans include admin name and Happy Threads signature without listing active artisan names`() {
        val dobToday = utcDateMillis(1992, Calendar.DECEMBER, 2)
        val today = utcDateMillis(2026, Calendar.DECEMBER, 2)
        val tz = TimeZone.getTimeZone("UTC")

        val artisans = listOf(
            Artisan(id = "a1", artisanName = "Amina", active = true, dobMillis = dobToday),
            Artisan(id = "a2", artisanName = "Fatima", active = true, dobMillis = utcDateMillis(1990, Calendar.MARCH, 10)),
            Artisan(id = "a3", artisanName = "Zoya", active = true, dobMillis = null)
        )

        val celebrants = BirthdayWishEngine.birthdayArtisansToday(artisans, today, tz)
        assertEquals(listOf("a1"), celebrants.map { it.id })

        val slogans = BirthdayWishEngine.buildBirthdaySlogans("Amina", "Mustafa Admin")
        assertEquals(4, slogans.size)
        slogans.forEach { slogan ->
            assertTrue("Missing celebrant name in ${slogan.id}", slogan.message.contains("Amina"))
            assertTrue("Missing admin name in ${slogan.id}", slogan.message.contains("Mustafa Admin"))
            assertTrue(
                "Missing Happy Threads team signature in ${slogan.id}",
                slogan.message.contains("all the Artisan Members of the \"Happy Threads\"")
            )
            assertFalse("Other active artisan Fatima should not appear in slogan", slogan.message.contains("Fatima"))
            assertFalse("Other active artisan Zoya should not appear in slogan", slogan.message.contains("Zoya"))
            assertTrue("Should say Happy Birthday", slogan.message.contains("Happy Birthday"))
        }
    }

    @Test
    fun `resolveAdminDisplayName prioritizes logged-in admin, directory admin, then artisan recordedBy admin`() {
        val adminProfile = com.example.model.UserProfile(
            userId = "u_admin",
            displayName = "Aliasgar Admin",
            role = com.example.model.UserRole.ADMIN.name
        )
        val managerProfile = com.example.model.UserProfile(
            userId = "u_mgr",
            displayName = "Manager Sam",
            role = com.example.model.UserRole.ORDER_MANAGER.name
        )
        val artisanRecordedByAdmin = Artisan(
            id = "a1",
            userId = "u_admin",
            recordedByName = "Recorded Admin",
            recordedByRole = com.example.model.UserRole.ADMIN.name
        )

        assertEquals(
            "Aliasgar Admin",
            BirthdayWishEngine.resolveAdminDisplayName(adminProfile, emptyMap(), artisanRecordedByAdmin)
        )
        assertEquals(
            "Aliasgar Admin",
            BirthdayWishEngine.resolveAdminDisplayName(managerProfile, mapOf("u_admin" to adminProfile), artisanRecordedByAdmin)
        )
        assertEquals(
            "Recorded Admin",
            BirthdayWishEngine.resolveAdminDisplayName(managerProfile, emptyMap(), artisanRecordedByAdmin)
        )
        assertEquals(
            "Admin",
            BirthdayWishEngine.resolveAdminDisplayName(null, emptyMap(), null)
        )
    }

    @Test
    fun `resolveStartupCelebrants handles loading team state, team birthdays, and child artisan birthdays`() {
        val dobToday = utcDateMillis(1994, Calendar.DECEMBER, 2)
        val dobOtherDay = utcDateMillis(1994, Calendar.MAY, 10)
        val today = utcDateMillis(2026, Calendar.DECEMBER, 2)
        val tz = TimeZone.getTimeZone("UTC")

        val birthdayArtisan = Artisan(id = "a_bday", artisanName = "Batul", active = true, dobMillis = dobToday)
        val otherArtisan = Artisan(id = "a_other", artisanName = "Sakina", active = true, dobMillis = dobOtherDay)

        // Team mode while artisans list is still loading (null) -> empty
        assertTrue(
            BirthdayWishEngine.resolveStartupCelebrants(
                isChildMode = false,
                childArtisan = birthdayArtisan,
                teamArtisans = null,
                todayMillis = today,
                todayTimeZone = tz
            ).isEmpty()
        )

        // Team mode loaded -> returns today's celebrants
        assertEquals(
            listOf("a_bday"),
            BirthdayWishEngine.resolveStartupCelebrants(
                isChildMode = false,
                childArtisan = null,
                teamArtisans = listOf(otherArtisan, birthdayArtisan),
                todayMillis = today,
                todayTimeZone = tz
            ).map { it.id }
        )

        // Child mode with matching birthday -> returns that child artisan only
        assertEquals(
            listOf("a_bday"),
            BirthdayWishEngine.resolveStartupCelebrants(
                isChildMode = true,
                childArtisan = birthdayArtisan,
                teamArtisans = listOf(birthdayArtisan, otherArtisan),
                todayMillis = today,
                todayTimeZone = tz
            ).map { it.id }
        )

        // Child mode with non-birthday artisan -> empty even if team list has someone's birthday
        assertTrue(
            BirthdayWishEngine.resolveStartupCelebrants(
                isChildMode = true,
                childArtisan = otherArtisan,
                teamArtisans = listOf(birthdayArtisan, otherArtisan),
                todayMillis = today,
                todayTimeZone = tz
            ).isEmpty()
        )
    }

    @Test
    fun `filterUnseenCelebrants waits for seen state, suppresses already seen today, allows new celebrants and next day`() {
        val batul = Artisan(id = "a_batul", artisanName = "Batul", active = true)
        val sakina = Artisan(id = "a_sakina", artisanName = "Sakina", active = true)
        val celebrants = listOf(batul, sakina)

        // Null seenRecord (DataStore still loading) -> empty list to avoid flash
        assertTrue(
            BirthdayWishEngine.filterUnseenCelebrants(
                celebrants = celebrants,
                seenRecord = null,
                todayDateKey = "2026-12-02"
            ).isEmpty()
        )

        // Never seen yet -> all celebrants
        assertEquals(
            listOf("a_batul", "a_sakina"),
            BirthdayWishEngine.filterUnseenCelebrants(
                celebrants = celebrants,
                seenRecord = "" to emptySet(),
                todayDateKey = "2026-12-02"
            ).map { it.id }
        )

        // Batul already marked seen today, Sakina added today -> only Sakina remains unseen
        assertEquals(
            listOf("a_sakina"),
            BirthdayWishEngine.filterUnseenCelebrants(
                celebrants = celebrants,
                seenRecord = "2026-12-02" to setOf("a_batul"),
                todayDateKey = "2026-12-02"
            ).map { it.id }
        )

        // Both marked seen today -> empty for the rest of today
        assertTrue(
            BirthdayWishEngine.filterUnseenCelebrants(
                celebrants = celebrants,
                seenRecord = "2026-12-02" to setOf("a_batul", "a_sakina"),
                todayDateKey = "2026-12-02"
            ).isEmpty()
        )

        // Stored date was yesterday -> resets for today
        assertEquals(
            listOf("a_batul", "a_sakina"),
            BirthdayWishEngine.filterUnseenCelebrants(
                celebrants = celebrants,
                seenRecord = "2026-12-01" to setOf("a_batul", "a_sakina"),
                todayDateKey = "2026-12-02"
            ).map { it.id }
        )
    }

    @Test
    fun `otherBirthdayArtisansToday excludes self by artisan ID or email while keeping fellow celebrants`() {
        val dobToday = utcDateMillis(1993, Calendar.DECEMBER, 2)
        val today = utcDateMillis(2026, Calendar.DECEMBER, 2)
        val tz = TimeZone.getTimeZone("UTC")

        val batul = Artisan(
            id = "a_batul",
            artisanName = "Batul",
            artisanEmail = "Batul@example.com",
            active = true,
            dobMillis = dobToday
        )
        val sakina = Artisan(
            id = "a_sakina",
            artisanName = "Sakina",
            artisanEmail = "sakina@example.com",
            active = true,
            dobMillis = dobToday
        )
        val nonBirthday = Artisan(
            id = "a_other",
            artisanName = "Zoya",
            active = true,
            dobMillis = utcDateMillis(1990, Calendar.MARCH, 1)
        )

        val artisans = listOf(batul, sakina, nonBirthday)

        // Exclude Batul by artisan ID (Artisan Portal self-exclusion)
        assertEquals(
            listOf("a_sakina"),
            BirthdayWishEngine.otherBirthdayArtisansToday(
                artisans = artisans,
                excludeArtisanId = "a_batul",
                todayMillis = today,
                todayTimeZone = tz
            ).map { it.id }
        )

        // Exclude Batul by email case-insensitively (Team Dashboard self-exclusion)
        assertEquals(
            listOf("a_sakina"),
            BirthdayWishEngine.otherBirthdayArtisansToday(
                artisans = artisans,
                excludeEmail = "batul@example.com",
                todayMillis = today,
                todayTimeZone = tz
            ).map { it.id }
        )
    }

    @Test
    fun `buildSalgirahWish builds exact static Salgirah Mubarak message with trimmed celebrant name`() {
        val wish = BirthdayWishEngine.buildSalgirahWish(" Batul Mustafa Bharmal ")
        assertEquals("Batul Mustafa Bharmal", wish.celebrantName)
        assertEquals("Salgirah Mubarak! ", wish.prefix)
        assertEquals(
            " Khuda Ta'ala Syedna Aali Qadar Mufaddal Saifuddin Aaqa (TUS) na saya ma tamne hamesha sehat, afiyat, ane lambi umar ata kare.\nAne HAPPY THREADS nu kaam karvani yaari ane taufiq aape.\n Aamin.",
            wish.suffix
        )
        assertEquals(
            "Salgirah Mubarak! Batul Mustafa Bharmal Khuda Ta'ala Syedna Aali Qadar Mufaddal Saifuddin Aaqa (TUS) na saya ma tamne hamesha sehat, afiyat, ane lambi umar ata kare.\nAne HAPPY THREADS nu kaam karvani yaari ane taufiq aape.\n Aamin.",
            wish.fullText
        )
    }

    @Test
    fun `isWarasToday matches Misri Waras Date across years and leap Zilhijja 30 fallback`() {
        val tz = TimeZone.getTimeZone("UTC")
        // 1448 AH is not leap (1448 % 30 = 8 -> wait: 8 IS in MISRI_LEAP_YEARS)
        // Check 1445 AH (1445 % 30 = 5 -> leap) vs 1446 AH (1446 % 30 = 6 -> non-leap)
        val warasDateNormal = com.example.model.MisriCalendarEngine.misriDateToMillis(15, 3, 1440)
        val todaySameMisri = com.example.model.MisriCalendarEngine.misriDateToMillis(15, 3, 1448)
        val todayDiffMisri = com.example.model.MisriCalendarEngine.misriDateToMillis(16, 3, 1448)

        assertTrue(BirthdayWishEngine.isWarasToday(warasDateNormal, todaySameMisri, tz))
        assertFalse(BirthdayWishEngine.isWarasToday(warasDateNormal, todayDiffMisri, tz))
        assertFalse(BirthdayWishEngine.isWarasToday(null, todaySameMisri, tz))

        // Leap Zilhijja 30 in 1445 AH -> matches Zilhijja 29 in non-leap 1446 AH
        val warasZilhijja30 = com.example.model.MisriCalendarEngine.misriDateToMillis(30, 12, 1445)
        val todayNonLeap29 = com.example.model.MisriCalendarEngine.misriDateToMillis(29, 12, 1446)
        assertTrue(BirthdayWishEngine.isWarasToday(warasZilhijja30, todayNonLeap29, tz))
    }

    @Test
    fun `warasArtisansToday and resolveStartupWarasCelebrants use Waras Date and exclude self`() {
        val tz = TimeZone.getTimeZone("UTC")
        val today = com.example.model.MisriCalendarEngine.misriDateToMillis(10, 5, 1448)
        val matchingWaras = com.example.model.MisriCalendarEngine.misriDateToMillis(10, 5, 1435)
        val otherWaras = com.example.model.MisriCalendarEngine.misriDateToMillis(11, 5, 1435)

        val batul = Artisan(
            id = "a_batul",
            artisanName = "Batul",
            artisanEmail = "batul@example.com",
            active = true,
            dobMillis = utcDateMillis(1990, Calendar.JANUARY, 1),
            warasMillis = matchingWaras
        )
        val sakina = Artisan(
            id = "a_sakina",
            artisanName = "Sakina",
            artisanEmail = "sakina@example.com",
            active = true,
            dobMillis = utcDateMillis(1992, Calendar.FEBRUARY, 2),
            warasMillis = matchingWaras
        )
        val zoya = Artisan(
            id = "a_zoya",
            artisanName = "Zoya",
            active = true,
            dobMillis = utcDateMillis(1995, Calendar.MARCH, 3),
            warasMillis = otherWaras
        )

        val all = listOf(zoya, sakina, batul)
        assertEquals(listOf("a_batul", "a_sakina"), BirthdayWishEngine.warasArtisansToday(all, today, tz).map { it.id })
        assertEquals(
            listOf("a_sakina"),
            BirthdayWishEngine.otherWarasArtisansToday(all, excludeArtisanId = "a_batul", todayMillis = today, todayTimeZone = tz).map { it.id }
        )
        assertEquals(
            listOf("a_batul"),
            BirthdayWishEngine.resolveStartupWarasCelebrants(isChildMode = true, childArtisan = batul, teamArtisans = all, todayMillis = today, todayTimeZone = tz).map { it.id }
        )
        assertTrue(
            BirthdayWishEngine.resolveStartupWarasCelebrants(isChildMode = true, childArtisan = zoya, teamArtisans = all, todayMillis = today, todayTimeZone = tz).isEmpty()
        )
    }

    @Test
    fun `buildWarasWish and buildWarasSlogans use Waras Mubarak instead of Birthday while preserving Happy Threads`() {
        val wish = BirthdayWishEngine.buildWarasWish(" Amina ")
        assertEquals("Waras Mubarak! ", wish.prefix)
        assertTrue(wish.fullText.startsWith("Waras Mubarak! Amina "))
        assertFalse(wish.fullText.contains("Birthday"))
        assertTrue(wish.fullText.contains("HAPPY THREADS"))

        val slogans = BirthdayWishEngine.buildWarasSlogans("Amina", "Mustafa Admin")
        assertEquals(4, slogans.size)
        slogans.forEach { slogan ->
            assertTrue("Missing Waras Mubarak in ${slogan.id}", slogan.message.contains("Waras Mubarak"))
            assertFalse("Should not contain Birthday in ${slogan.id}", slogan.message.contains("Birthday"))
            assertFalse("Should not contain Happy Birthday in ${slogan.id}", slogan.message.contains("Happy Birthday"))
            assertTrue("Should preserve Happy Threads signature in ${slogan.id}", slogan.message.contains("all the Artisan Members of the \"Happy Threads\""))
        }

        val combined = BirthdayWishEngine.buildCombinedWarasMessage(listOf("Amina", "Batul"), "Mustafa Admin")
        assertTrue(combined.startsWith("Waras Mubarak, Amina & Batul!"))
        assertFalse(combined.contains("Birthday"))
        assertTrue(combined.contains("all the Artisan Members of the \"Happy Threads\""))
    }
}
