package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppColorPalette
import com.example.model.ArtisanScheduleConfig
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "crochet_prefs")

class ThemePreferences(private val context: Context) {
    private val themeKey = stringPreferencesKey("theme_mode")
    private val paletteKey = stringPreferencesKey("color_palette")
    private val activeStartKey = intPreferencesKey("artisan_active_start_minute")
    private val activeEndKey = intPreferencesKey("artisan_active_end_minute")
    private val leadTimeDaysKey = intPreferencesKey("default_lead_time_days")
    private val showRecordedByKey = booleanPreferencesKey("show_recorded_by")

    private fun popupShownKey(artisanId: String) =
        stringPreferencesKey("artisan_popup_shown_${artisanId.ifBlank { "default" }}")

    private fun birthdayPopupSeenKey(scopeKey: String) =
        stringPreferencesKey("birthday_popup_seen_${scopeKey.ifBlank { "default" }}")

    private fun warasPopupSeenKey(scopeKey: String) =
        stringPreferencesKey("waras_popup_seen_${scopeKey.ifBlank { "default" }}")

    private fun htOfficeSeenKey(scopeKey: String) =
        stringSetPreferencesKey("ht_office_payments_seen_${scopeKey.ifBlank { "default" }}")

    val themeMode: Flow<ThemeMode> = context.applicationContext.dataStore.data.map { prefs ->
        val raw = prefs[themeKey]
        ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.SYSTEM
    }

    val colorPalette: Flow<AppColorPalette> = context.applicationContext.dataStore.data.map { prefs ->
        AppColorPalette.fromRaw(prefs[paletteKey])
    }

    val showRecordedBy: Flow<Boolean> = context.applicationContext.dataStore.data.map { prefs ->
        prefs[showRecordedByKey] ?: true
    }

    val artisanScheduleConfig: Flow<ArtisanScheduleConfig> = context.applicationContext.dataStore.data.map { prefs ->
        val start = (prefs[activeStartKey] ?: ArtisanScheduleConfig.DEFAULT_ACTIVE_START_MINUTE)
            .coerceIn(0, 22 * 60)
        val end = (prefs[activeEndKey] ?: ArtisanScheduleConfig.DEFAULT_ACTIVE_END_MINUTE)
            .coerceIn(start + 60, 23 * 60 + 59)
        val leadDays = (prefs[leadTimeDaysKey] ?: ArtisanScheduleConfig.DEFAULT_LEAD_TIME_DAYS)
            .coerceIn(1, 90)
        ArtisanScheduleConfig(
            activeStartMinute = start,
            activeEndMinute = end,
            defaultLeadTimeDays = leadDays
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.applicationContext.dataStore.edit { prefs ->
            prefs[themeKey] = mode.name
        }
    }

    suspend fun setColorPalette(palette: AppColorPalette) {
        context.applicationContext.dataStore.edit { prefs ->
            prefs[paletteKey] = palette.name
        }
    }

    suspend fun setArtisanActiveHours(startMinute: Int, endMinute: Int) {
        val safeStart = startMinute.coerceIn(0, 22 * 60)
        val safeEnd = endMinute.coerceIn(safeStart + 60, 23 * 60 + 59)
        context.applicationContext.dataStore.edit { prefs ->
            prefs[activeStartKey] = safeStart
            prefs[activeEndKey] = safeEnd
        }
    }

    suspend fun setDefaultLeadTimeDays(days: Int) {
        context.applicationContext.dataStore.edit { prefs ->
            prefs[leadTimeDaysKey] = days.coerceIn(1, 90)
        }
    }

    suspend fun setShowRecordedBy(visible: Boolean) {
        context.applicationContext.dataStore.edit { prefs ->
            prefs[showRecordedByKey] = visible
        }
    }

    suspend fun getShownPopupSlots(artisanId: String, dateKey: String): Set<Int> {
        val prefs = context.applicationContext.dataStore.data.first()
        return parseShownSlots(prefs[popupShownKey(artisanId)], dateKey)
    }

    fun observeShownPopupSlots(artisanId: String, dateKey: String): Flow<Set<Int>> =
        context.applicationContext.dataStore.data.map { prefs ->
            parseShownSlots(prefs[popupShownKey(artisanId)], dateKey)
        }

    suspend fun markPopupSlotShown(artisanId: String, dateKey: String, slotIndex: Int) {
        if (slotIndex !in 0..2) return
        val key = popupShownKey(artisanId)
        context.applicationContext.dataStore.edit { prefs ->
            val current = parseShownSlots(prefs[key], dateKey).toMutableSet()
            current.add(slotIndex)
            prefs[key] = "$dateKey:${current.sorted().joinToString(",")}"
        }
    }

    private fun parseShownSlots(raw: String?, dateKey: String): Set<Int> {
        if (raw.isNullOrBlank()) return emptySet()
        val parts = raw.split(":", limit = 2)
        if (parts.size != 2 || parts[0] != dateKey) return emptySet()
        return parts[1].split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 0..2 }
            .toSet()
    }

    fun observeSeenBirthdayRecord(scopeKey: String): Flow<Pair<String, Set<String>>> =
        context.applicationContext.dataStore.data.map { prefs ->
            parseSeenBirthdayRecord(prefs[birthdayPopupSeenKey(scopeKey)])
        }

    suspend fun markBirthdayCelebrantsSeen(
        scopeKey: String,
        dateKey: String,
        artisanIds: Collection<String>
    ) {
        val cleanIds = artisanIds.map { it.trim() }.filter { it.isNotBlank() }
        if (cleanIds.isEmpty() || dateKey.isBlank()) return
        val key = birthdayPopupSeenKey(scopeKey)
        context.applicationContext.dataStore.edit { prefs ->
            val (existingDate, existingIds) = parseSeenBirthdayRecord(prefs[key])
            val merged = if (existingDate == dateKey) {
                (existingIds + cleanIds).toSortedSet()
            } else {
                cleanIds.toSortedSet()
            }
            prefs[key] = "$dateKey:${merged.joinToString(",")}"
        }
    }

    fun observeSeenWarasRecord(scopeKey: String): Flow<Pair<String, Set<String>>> =
        context.applicationContext.dataStore.data.map { prefs ->
            parseSeenBirthdayRecord(prefs[warasPopupSeenKey(scopeKey)])
        }

    suspend fun markWarasCelebrantsSeen(
        scopeKey: String,
        dateKey: String,
        artisanIds: Collection<String>
    ) {
        val cleanIds = artisanIds.map { it.trim() }.filter { it.isNotBlank() }
        if (cleanIds.isEmpty() || dateKey.isBlank()) return
        val key = warasPopupSeenKey(scopeKey)
        context.applicationContext.dataStore.edit { prefs ->
            val (existingDate, existingIds) = parseSeenBirthdayRecord(prefs[key])
            val merged = if (existingDate == dateKey) {
                (existingIds + cleanIds).toSortedSet()
            } else {
                cleanIds.toSortedSet()
            }
            prefs[key] = "$dateKey:${merged.joinToString(",")}"
        }
    }

    private fun parseSeenBirthdayRecord(raw: String?): Pair<String, Set<String>> {
        if (raw.isNullOrBlank()) return "" to emptySet()
        val parts = raw.split(":", limit = 2)
        if (parts.size != 2) return "" to emptySet()
        val dateKey = parts[0].trim()
        val ids = parts[1].split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toSet()
        return dateKey to ids
    }

    fun observeSeenHtOfficePaymentKeys(scopeKey: String): Flow<Set<String>> =
        context.applicationContext.dataStore.data.map { prefs ->
            prefs[htOfficeSeenKey(scopeKey)] ?: emptySet()
        }

    suspend fun markHtOfficePaymentsSeen(
        scopeKey: String,
        paymentKeys: Collection<String>
    ) {
        val cleanKeys = paymentKeys.map { it.trim() }.filter { it.isNotBlank() }
        if (cleanKeys.isEmpty()) return
        val key = htOfficeSeenKey(scopeKey)
        context.applicationContext.dataStore.edit { prefs ->
            val current = prefs[key] ?: emptySet()
            prefs[key] = current + cleanKeys
        }
    }
}
