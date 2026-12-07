package com.example.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone

data class BirthdaySlogan(
    val id: String,
    val title: String,
    val celebrantName: String,
    val adminName: String,
    val teamSignature: String,
    val prefix: String,
    val connector: String,
    val suffix: String
) {
    val message: String
        get() = "$prefix$adminName$connector$teamSignature$suffix"
}

data class SalgirahWishMessage(
    val celebrantName: String,
    val prefix: String = "Salgirah Mubarak! ",
    val suffix: String = " Khuda Ta'ala Syedna Aali Qadar Mufaddal Saifuddin Aaqa (TUS) na saya ma tamne hamesha sehat, afiyat, ane lambi umar ata kare.\nAne HAPPY THREADS nu kaam karvani yaari ane taufiq aape.\n Aamin."
) {
    val fullText: String
        get() = "$prefix$celebrantName$suffix"
}

data class WarasWishMessage(
    val celebrantName: String,
    val prefix: String = "Waras Mubarak! ",
    val suffix: String = " Khuda Ta'ala Syedna Aali Qadar Mufaddal Saifuddin Aaqa (TUS) na saya ma tamne hamesha sehat, afiyat, ane lambi umar ata kare.\nAne HAPPY THREADS nu kaam karvani yaari ane taufiq aape.\n Aamin."
) {
    val fullText: String
        get() = "$prefix$celebrantName$suffix"
}

object BirthdayWishEngine {

    /** 01 Jan 1900 00:00:00.000 UTC */
    const val MIN_DOB_MILLIS: Long = -2_208_988_800_000L

    const val HAPPY_THREADS_TEAM_SIGNATURE: String =
        "all the Artisan Members of the \"Happy Threads\""

    private val utcTimeZone: TimeZone = TimeZone.getTimeZone("UTC")

    fun todayUtcMidnightMillis(
        nowMillis: Long = System.currentTimeMillis(),
        localTimeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val localCal = GregorianCalendar(localTimeZone).apply {
            timeInMillis = nowMillis
        }
        return GregorianCalendar(utcTimeZone).apply {
            clear()
            set(
                localCal.get(Calendar.YEAR),
                localCal.get(Calendar.MONTH),
                localCal.get(Calendar.DAY_OF_MONTH),
                0,
                0,
                0
            )
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun normalizeToUtcMidnight(utcPickerMillis: Long): Long {
        val utcCal = GregorianCalendar(utcTimeZone).apply {
            timeInMillis = utcPickerMillis
        }
        return GregorianCalendar(utcTimeZone).apply {
            clear()
            set(
                utcCal.get(Calendar.YEAR),
                utcCal.get(Calendar.MONTH),
                utcCal.get(Calendar.DAY_OF_MONTH),
                0,
                0,
                0
            )
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun validateDobMillis(
        dobMillis: Long?,
        nowMillis: Long = System.currentTimeMillis(),
        localTimeZone: TimeZone = TimeZone.getDefault()
    ): String? {
        if (dobMillis == null) return null
        if (dobMillis < MIN_DOB_MILLIS) {
            return "Date of birth must be on or after 01 Jan 1900"
        }
        val maxAllowed = todayUtcMidnightMillis(nowMillis, localTimeZone)
        if (dobMillis > maxAllowed) {
            return "Date of birth cannot be in the future"
        }
        return null
    }

    fun formatDobDate(dobMillis: Long?): String {
        if (dobMillis == null) return "-"
        val fmt = SimpleDateFormat("dd MMM yyyy", Locale.US).apply {
            timeZone = utcTimeZone
        }
        return fmt.format(Date(dobMillis))
    }

    fun isBirthdayToday(
        dobMillis: Long?,
        todayMillis: Long = System.currentTimeMillis(),
        todayTimeZone: TimeZone = TimeZone.getDefault()
    ): Boolean {
        if (dobMillis == null) return false
        val dobCal = GregorianCalendar(utcTimeZone).apply {
            timeInMillis = dobMillis
        }
        val todayCal = GregorianCalendar(todayTimeZone).apply {
            timeInMillis = todayMillis
        }
        val dobMonth = dobCal.get(Calendar.MONTH)
        val dobDay = dobCal.get(Calendar.DAY_OF_MONTH)
        val todayYear = todayCal.get(Calendar.YEAR)
        val todayMonth = todayCal.get(Calendar.MONTH)
        val todayDay = todayCal.get(Calendar.DAY_OF_MONTH)

        if (dobMonth == Calendar.FEBRUARY && dobDay == 29 && !todayCal.isLeapYear(todayYear)) {
            return todayMonth == Calendar.FEBRUARY && todayDay == 28
        }
        return dobMonth == todayMonth && dobDay == todayDay
    }

    fun isWarasToday(
        warasMillis: Long?,
        todayMillis: Long = System.currentTimeMillis(),
        todayTimeZone: TimeZone = TimeZone.getDefault()
    ): Boolean {
        if (warasMillis == null) return false
        val warasMisri = MisriCalendarEngine.toMisriDate(warasMillis)
        val todayUtcMidnight = todayUtcMidnightMillis(todayMillis, todayTimeZone)
        val todayMisri = MisriCalendarEngine.toMisriDate(todayUtcMidnight)

        if (warasMisri.monthNumber == 12 && warasMisri.day == 30 && !MisriCalendarEngine.isLeapYear(todayMisri.year)) {
            return todayMisri.monthNumber == 12 && todayMisri.day == 29
        }
        return warasMisri.monthNumber == todayMisri.monthNumber && warasMisri.day == todayMisri.day
    }

    fun ageYearsOn(
        dobMillis: Long?,
        referenceMillis: Long = System.currentTimeMillis(),
        todayTimeZone: TimeZone = TimeZone.getDefault()
    ): Int? {
        if (dobMillis == null) return null
        val dobCal = GregorianCalendar(utcTimeZone).apply {
            timeInMillis = dobMillis
        }
        val refCal = GregorianCalendar(todayTimeZone).apply {
            timeInMillis = referenceMillis
        }
        var age = refCal.get(Calendar.YEAR) - dobCal.get(Calendar.YEAR)
        val refMonth = refCal.get(Calendar.MONTH)
        val dobMonth = dobCal.get(Calendar.MONTH)
        val refDay = refCal.get(Calendar.DAY_OF_MONTH)
        val dobDay = dobCal.get(Calendar.DAY_OF_MONTH)
        if (refMonth < dobMonth || (refMonth == dobMonth && refDay < dobDay)) {
            age -= 1
        }
        return age.takeIf { it >= 0 }
    }

    fun birthdayArtisansToday(
        artisans: List<Artisan>,
        todayMillis: Long = System.currentTimeMillis(),
        todayTimeZone: TimeZone = TimeZone.getDefault()
    ): List<Artisan> {
        return artisans
            .filter { isBirthdayToday(it.dobMillis, todayMillis, todayTimeZone) }
            .sortedWith(
                compareByDescending<Artisan> { it.active }
                    .thenBy { it.artisanName.lowercase(Locale.US) }
            )
    }

    fun warasArtisansToday(
        artisans: List<Artisan>,
        todayMillis: Long = System.currentTimeMillis(),
        todayTimeZone: TimeZone = TimeZone.getDefault()
    ): List<Artisan> {
        return artisans
            .filter { isWarasToday(it.effectiveWarasMillis, todayMillis, todayTimeZone) }
            .sortedWith(
                compareByDescending<Artisan> { it.active }
                    .thenBy { it.artisanName.lowercase(Locale.US) }
            )
    }

    fun otherBirthdayArtisansToday(
        artisans: List<Artisan>,
        excludeArtisanId: String? = null,
        excludeEmail: String? = null,
        todayMillis: Long = System.currentTimeMillis(),
        todayTimeZone: TimeZone = TimeZone.getDefault()
    ): List<Artisan> {
        val cleanExcludeId = excludeArtisanId?.trim()?.takeIf { it.isNotEmpty() }
        val cleanExcludeEmail = excludeEmail?.trim()?.lowercase(Locale.US)?.takeIf { it.isNotEmpty() }
        return birthdayArtisansToday(
            artisans = artisans,
            todayMillis = todayMillis,
            todayTimeZone = todayTimeZone
        ).filter { artisan ->
            val matchesId = cleanExcludeId != null && artisan.id == cleanExcludeId
            val matchesEmail = cleanExcludeEmail != null &&
                artisan.artisanEmail.trim().lowercase(Locale.US) == cleanExcludeEmail
            !matchesId && !matchesEmail
        }
    }

    fun otherWarasArtisansToday(
        artisans: List<Artisan>,
        excludeArtisanId: String? = null,
        excludeEmail: String? = null,
        todayMillis: Long = System.currentTimeMillis(),
        todayTimeZone: TimeZone = TimeZone.getDefault()
    ): List<Artisan> {
        val cleanExcludeId = excludeArtisanId?.trim()?.takeIf { it.isNotEmpty() }
        val cleanExcludeEmail = excludeEmail?.trim()?.lowercase(Locale.US)?.takeIf { it.isNotEmpty() }
        return warasArtisansToday(
            artisans = artisans,
            todayMillis = todayMillis,
            todayTimeZone = todayTimeZone
        ).filter { artisan ->
            val matchesId = cleanExcludeId != null && artisan.id == cleanExcludeId
            val matchesEmail = cleanExcludeEmail != null &&
                artisan.artisanEmail.trim().lowercase(Locale.US) == cleanExcludeEmail
            !matchesId && !matchesEmail
        }
    }

    fun resolveStartupCelebrants(
        isChildMode: Boolean,
        childArtisan: Artisan?,
        teamArtisans: List<Artisan>?,
        todayMillis: Long = System.currentTimeMillis(),
        todayTimeZone: TimeZone = TimeZone.getDefault()
    ): List<Artisan> {
        return if (isChildMode) {
            val artisan = childArtisan ?: return emptyList()
            if (isBirthdayToday(artisan.dobMillis, todayMillis, todayTimeZone)) {
                listOf(artisan)
            } else {
                emptyList()
            }
        } else {
            val artisans = teamArtisans ?: return emptyList()
            birthdayArtisansToday(
                artisans = artisans,
                todayMillis = todayMillis,
                todayTimeZone = todayTimeZone
            )
        }
    }

    fun resolveStartupWarasCelebrants(
        isChildMode: Boolean,
        childArtisan: Artisan?,
        teamArtisans: List<Artisan>?,
        todayMillis: Long = System.currentTimeMillis(),
        todayTimeZone: TimeZone = TimeZone.getDefault()
    ): List<Artisan> {
        return if (isChildMode) {
            val artisan = childArtisan ?: return emptyList()
            if (isWarasToday(artisan.effectiveWarasMillis, todayMillis, todayTimeZone)) {
                listOf(artisan)
            } else {
                emptyList()
            }
        } else {
            val artisans = teamArtisans ?: return emptyList()
            warasArtisansToday(
                artisans = artisans,
                todayMillis = todayMillis,
                todayTimeZone = todayTimeZone
            )
        }
    }

    fun filterUnseenCelebrants(
        celebrants: List<Artisan>,
        seenRecord: Pair<String, Set<String>>?,
        todayDateKey: String
    ): List<Artisan> {
        if (celebrants.isEmpty() || seenRecord == null) return emptyList()
        val (storedDateKey, seenIds) = seenRecord
        if (storedDateKey != todayDateKey) return celebrants
        return celebrants.filter { it.id !in seenIds }
    }

    fun resolveAdminDisplayName(
        userProfile: UserProfile? = null,
        usersById: Map<String, UserProfile> = emptyMap(),
        artisan: Artisan? = null
    ): String {
        val currentAdmin = userProfile
            ?.takeIf { it.roleEnum == UserRole.ADMIN && it.displayName.isNotBlank() }
            ?.displayName
            ?.trim()
        if (!currentAdmin.isNullOrBlank()) return currentAdmin

        val ownerAdmin = artisan?.userId
            ?.takeIf { it.isNotBlank() }
            ?.let { uid -> usersById[uid] }
            ?.takeIf { it.roleEnum == UserRole.ADMIN && it.displayName.isNotBlank() }
            ?.displayName
            ?.trim()
        if (!ownerAdmin.isNullOrBlank()) return ownerAdmin

        val recordedAdmin = artisan
            ?.takeIf { it.recordedByRole == UserRole.ADMIN.name && it.recordedByName.isNotBlank() }
            ?.recordedByName
            ?.trim()
        if (!recordedAdmin.isNullOrBlank()) return recordedAdmin

        val directoryAdmin = usersById.values
            .firstOrNull { it.roleEnum == UserRole.ADMIN && it.displayName.isNotBlank() }
            ?.displayName
            ?.trim()
        if (!directoryAdmin.isNullOrBlank()) return directoryAdmin

        return "Admin"
    }

    fun buildSalgirahWish(celebrantName: String): SalgirahWishMessage {
        val safeName = celebrantName.trim().ifBlank { "Dear Artisan" }
        return SalgirahWishMessage(celebrantName = safeName)
    }

    fun buildWarasWish(celebrantName: String): WarasWishMessage {
        val safeName = celebrantName.trim().ifBlank { "Dear Artisan" }
        return WarasWishMessage(celebrantName = safeName)
    }

    fun buildBirthdaySlogans(
        celebrantName: String,
        adminName: String
    ): List<BirthdaySlogan> {
        val safeCelebrant = celebrantName.trim().ifBlank { "Dear Artisan" }
        val safeAdmin = adminName.trim().ifBlank { "Admin" }
        val connector = " and by "
        return listOf(
            BirthdaySlogan(
                id = "golden_thread",
                title = "Golden Thread Blessing",
                celebrantName = safeCelebrant,
                adminName = safeAdmin,
                teamSignature = HAPPY_THREADS_TEAM_SIGNATURE,
                prefix = "Happy Birthday, $safeCelebrant! May every stitch of your year ahead bloom with joy, health, and warmth — wished with love by ",
                connector = connector,
                suffix = "."
            ),
            BirthdaySlogan(
                id = "crochet_harmony",
                title = "Handmade Harmony",
                celebrantName = safeCelebrant,
                adminName = safeAdmin,
                teamSignature = HAPPY_THREADS_TEAM_SIGNATURE,
                prefix = "Wishing a bright and Happy Birthday to $safeCelebrant! Sent with heartfelt affection by ",
                connector = connector,
                suffix = " — thank you for weaving beauty and heart into every loop!"
            ),
            BirthdaySlogan(
                id = "festive_cheer",
                title = "Yarn & Smiles",
                celebrantName = safeCelebrant,
                adminName = safeAdmin,
                teamSignature = HAPPY_THREADS_TEAM_SIGNATURE,
                prefix = "Happy Birthday, $safeCelebrant! Here's to colorful skeins, cheerful mornings, and endless creativity — warm birthday wishes by ",
                connector = connector,
                suffix = "!"
            ),
            BirthdaySlogan(
                id = "studio_family",
                title = "Studio Family Toast",
                celebrantName = safeCelebrant,
                adminName = safeAdmin,
                teamSignature = HAPPY_THREADS_TEAM_SIGNATURE,
                prefix = "Celebrating $safeCelebrant on your special day! Sending joyful Happy Birthday cheers and blessings by ",
                connector = connector,
                suffix = "."
            )
        )
    }

    fun buildWarasSlogans(
        celebrantName: String,
        adminName: String
    ): List<BirthdaySlogan> {
        val safeCelebrant = celebrantName.trim().ifBlank { "Dear Artisan" }
        val safeAdmin = adminName.trim().ifBlank { "Admin" }
        val connector = " and by "
        return listOf(
            BirthdaySlogan(
                id = "waras_golden_thread",
                title = "Golden Thread Blessing",
                celebrantName = safeCelebrant,
                adminName = safeAdmin,
                teamSignature = HAPPY_THREADS_TEAM_SIGNATURE,
                prefix = "Waras Mubarak, $safeCelebrant! May every stitch of your year ahead bloom with joy, health, and warmth — wished with love by ",
                connector = connector,
                suffix = "."
            ),
            BirthdaySlogan(
                id = "waras_crochet_harmony",
                title = "Handmade Harmony",
                celebrantName = safeCelebrant,
                adminName = safeAdmin,
                teamSignature = HAPPY_THREADS_TEAM_SIGNATURE,
                prefix = "Wishing a bright and Waras Mubarak to $safeCelebrant! Sent with heartfelt affection by ",
                connector = connector,
                suffix = " — thank you for weaving beauty and heart into every loop!"
            ),
            BirthdaySlogan(
                id = "waras_festive_cheer",
                title = "Yarn & Smiles",
                celebrantName = safeCelebrant,
                adminName = safeAdmin,
                teamSignature = HAPPY_THREADS_TEAM_SIGNATURE,
                prefix = "Waras Mubarak, $safeCelebrant! Here's to colorful skeins, cheerful mornings, and endless creativity — warm Waras wishes by ",
                connector = connector,
                suffix = "!"
            ),
            BirthdaySlogan(
                id = "waras_studio_family",
                title = "Studio Family Toast",
                celebrantName = safeCelebrant,
                adminName = safeAdmin,
                teamSignature = HAPPY_THREADS_TEAM_SIGNATURE,
                prefix = "Celebrating $safeCelebrant on your special Waras! Sending joyful Waras Mubarak cheers and blessings by ",
                connector = connector,
                suffix = "."
            )
        )
    }

    fun buildCombinedCelebrationMessage(
        celebrantNames: List<String>,
        adminName: String
    ): String {
        val celebrants = celebrantNames.mapNotNull { it.trim().takeIf(String::isNotBlank) }.distinct()
        if (celebrants.size <= 1) {
            return buildBirthdaySlogans(
                celebrantName = celebrants.firstOrNull().orEmpty(),
                adminName = adminName
            ).first().message
        }
        val celebrantsLine = when (celebrants.size) {
            2 -> "${celebrants[0]} & ${celebrants[1]}"
            else -> "${celebrants.dropLast(1).joinToString(", ")} & ${celebrants.last()}"
        }
        val safeAdmin = adminName.trim().ifBlank { "Admin" }
        return "Happy Birthday, $celebrantsLine! Twice the smiles and handmade magic in our workshop today — wished with warm blessings by $safeAdmin and by $HAPPY_THREADS_TEAM_SIGNATURE!"
    }

    fun buildCombinedWarasMessage(
        celebrantNames: List<String>,
        adminName: String
    ): String {
        val celebrants = celebrantNames.mapNotNull { it.trim().takeIf(String::isNotBlank) }.distinct()
        if (celebrants.size <= 1) {
            return buildWarasSlogans(
                celebrantName = celebrants.firstOrNull().orEmpty(),
                adminName = adminName
            ).first().message
        }
        val celebrantsLine = when (celebrants.size) {
            2 -> "${celebrants[0]} & ${celebrants[1]}"
            else -> "${celebrants.dropLast(1).joinToString(", ")} & ${celebrants.last()}"
        }
        val safeAdmin = adminName.trim().ifBlank { "Admin" }
        return "Waras Mubarak, $celebrantsLine! Twice the smiles and handmade magic in our workshop today — wished with warm blessings by $safeAdmin and by $HAPPY_THREADS_TEAM_SIGNATURE!"
    }
}
