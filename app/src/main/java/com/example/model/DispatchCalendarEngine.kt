package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Keep
@IgnoreExtraProperties
data class DispatchReminder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val artisanId: String = "",
    val artisanName: String = "",
    val assignmentId: String = "",
    val orderId: String = "",
    val orderCode: String = "",
    val toyName: String = "",
    val pendingQty: Long = 0L,
    val dispatchDateMillis: Long = 0L,
    val activeFromMillis: Long = 0L,
    val activeUntilMillis: Long = 0L,
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class ArtisanScheduleConfig(
    val activeStartMinute: Int = DEFAULT_ACTIVE_START_MINUTE,
    val activeEndMinute: Int = DEFAULT_ACTIVE_END_MINUTE,
    val defaultLeadTimeDays: Int = DEFAULT_LEAD_TIME_DAYS
) {
    val dailySlots: List<Int>
        get() = DispatchCalendarEngine.computeDailyPopupSlots(activeStartMinute, activeEndMinute)

    companion object {
        const val DEFAULT_ACTIVE_START_MINUTE = 9 * 60      // 9:00 AM
        const val DEFAULT_ACTIVE_END_MINUTE = 21 * 60       // 9:00 PM
        const val DEFAULT_LEAD_TIME_DAYS = 7
        const val REMINDER_LEAD_DAYS = 3
    }
}

enum class CalendarDispatchUrgency {
    COMPLETED,
    UPCOMING,
    REMINDER_WINDOW,
    DUE_TODAY,
    OVERDUE
}

data class CalendarDispatchItem(
    val assignmentId: String,
    val orderId: String,
    val orderCode: String,
    val toyName: String,
    val artisanOrderDateMillis: Long,
    val dispatchDateMillis: Long,
    val qtyAssigned: Long,
    val completedQty: Long,
    val pendingQty: Long,
    val activeFromMillis: Long,
    val activeUntilMillis: Long,
    val isReminderActiveToday: Boolean,
    val urgency: CalendarDispatchUrgency
)

data class ActiveDispatchReminderItem(
    val reminderId: String,
    val assignmentId: String,
    val orderId: String,
    val orderCode: String,
    val toyName: String,
    val pendingQty: Long,
    val dispatchDateMillis: Long,
    val activeFromMillis: Long,
    val activeUntilMillis: Long,
    val daysRemaining: Int
)

data class ReminderPopupPrompt(
    val artisanId: String,
    val artisanName: String,
    val dateKey: String,
    val slotIndex: Int,
    val scheduledMinute: Int,
    val allSlotMinutes: List<Int>,
    val reminders: List<ActiveDispatchReminderItem>
)

data class CalendarGridCell(
    val dayMillis: Long,
    val dayOfMonth: Int,
    val inDisplayedMonth: Boolean,
    val isToday: Boolean
)

object DispatchCalendarEngine {
    const val REMINDER_LEAD_DAYS = 3

    fun addDaysStartOfDay(baseMillis: Long, days: Int): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = startOfDayMillis(baseMillis)
            add(Calendar.DAY_OF_YEAR, days)
        }
        return startOfDayMillis(cal.timeInMillis)
    }

    fun daysBetweenCalendarDays(fromMillis: Long, toMillis: Long): Int {
        val fromCal = Calendar.getInstance().apply { timeInMillis = startOfDayMillis(fromMillis) }
        val toCal = Calendar.getInstance().apply { timeInMillis = startOfDayMillis(toMillis) }
        val fromUtcNoon = Calendar.getInstance().apply {
            clear()
            set(fromCal.get(Calendar.YEAR), fromCal.get(Calendar.MONTH), fromCal.get(Calendar.DAY_OF_MONTH), 12, 0, 0)
        }.timeInMillis
        val toUtcNoon = Calendar.getInstance().apply {
            clear()
            set(toCal.get(Calendar.YEAR), toCal.get(Calendar.MONTH), toCal.get(Calendar.DAY_OF_MONTH), 12, 0, 0)
        }.timeInMillis
        return kotlin.math.round((toUtcNoon - fromUtcNoon).toDouble() / 86_400_000.0).toInt()
    }

    fun resolveDispatchDateMillis(
        assignmentDesiredDispatchMillis: Long,
        orderDesiredDispatchMillis: Long,
        artisanOrderDateMillis: Long,
        defaultLeadTimeDays: Int = ArtisanScheduleConfig.DEFAULT_LEAD_TIME_DAYS
    ): Long {
        val safeLead = defaultLeadTimeDays.coerceIn(1, 90)
        return when {
            assignmentDesiredDispatchMillis > 0L -> startOfDayMillis(assignmentDesiredDispatchMillis)
            orderDesiredDispatchMillis > 0L -> startOfDayMillis(orderDesiredDispatchMillis)
            artisanOrderDateMillis > 0L -> addDaysStartOfDay(artisanOrderDateMillis, safeLead)
            else -> addDaysStartOfDay(System.currentTimeMillis(), safeLead)
        }
    }

    fun computeReminderWindow(dispatchDateMillis: Long): Pair<Long, Long> {
        val dispatchDay = startOfDayMillis(dispatchDateMillis)
        val activeFrom = addDaysStartOfDay(dispatchDay, -REMINDER_LEAD_DAYS)
        val activeUntil = endOfDayMillis(dispatchDay)
        return activeFrom to activeUntil
    }

    fun isReminderActiveOnDate(
        dispatchDateMillis: Long,
        pendingQty: Long,
        todayMillis: Long
    ): Boolean {
        if (pendingQty <= 0L || dispatchDateMillis <= 0L) return false
        val todayStart = startOfDayMillis(todayMillis)
        val dispatchDay = startOfDayMillis(dispatchDateMillis)
        val activeFrom = addDaysStartOfDay(dispatchDay, -REMINDER_LEAD_DAYS)
        return todayStart in activeFrom..dispatchDay
    }

    fun buildCalendarItems(
        assignments: List<ArtisanAssignment>,
        reminders: List<DispatchReminder>,
        ordersById: Map<String, ToyOrder>,
        defaultLeadTimeDays: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): List<CalendarDispatchItem> {
        val todayStart = startOfDayMillis(nowMillis)
        val reminderByAssignment = reminders.associateBy { it.assignmentId.ifBlank { it.id } }

        val fromAssignments = assignments.map { asg ->
            val rem = reminderByAssignment[asg.id]
            val order = ordersById[asg.orderId]
            val dispatchDay = when {
                rem != null && rem.dispatchDateMillis > 0L -> startOfDayMillis(rem.dispatchDateMillis)
                else -> resolveDispatchDateMillis(
                    assignmentDesiredDispatchMillis = asg.desiredDispatchDateMillis,
                    orderDesiredDispatchMillis = order?.desiredDispatchDateMillis ?: 0L,
                    artisanOrderDateMillis = asg.artisanOrderDateMillis,
                    defaultLeadTimeDays = defaultLeadTimeDays
                )
            }
            val (activeFrom, activeUntil) = if (rem != null && rem.activeFromMillis > 0L && rem.activeUntilMillis > 0L) {
                rem.activeFromMillis to rem.activeUntilMillis
            } else {
                computeReminderWindow(dispatchDay)
            }
            val pending = asg.pendingBalanceQty
            val activeToday = isReminderActiveOnDate(dispatchDay, pending, todayStart)
            val daysUntil = daysBetweenCalendarDays(todayStart, dispatchDay)
            val urgency = when {
                pending <= 0L -> CalendarDispatchUrgency.COMPLETED
                daysUntil < 0 -> CalendarDispatchUrgency.OVERDUE
                daysUntil == 0 -> CalendarDispatchUrgency.DUE_TODAY
                activeToday -> CalendarDispatchUrgency.REMINDER_WINDOW
                else -> CalendarDispatchUrgency.UPCOMING
            }
            CalendarDispatchItem(
                assignmentId = asg.id,
                orderId = asg.orderId,
                orderCode = asg.orderCode,
                toyName = asg.toyName,
                artisanOrderDateMillis = asg.artisanOrderDateMillis,
                dispatchDateMillis = dispatchDay,
                qtyAssigned = asg.qtyAssigned,
                completedQty = asg.completedQty,
                pendingQty = pending,
                activeFromMillis = activeFrom,
                activeUntilMillis = activeUntil,
                isReminderActiveToday = activeToday,
                urgency = urgency
            )
        }

        val knownIds = fromAssignments.map { it.assignmentId }.toSet()
        val orphanReminders = reminders
            .filter { rem ->
                val aid = rem.assignmentId.ifBlank { rem.id }
                aid !in knownIds && rem.pendingQty > 0L && rem.dispatchDateMillis > 0L
            }
            .map { rem ->
                val dispatchDay = startOfDayMillis(rem.dispatchDateMillis)
                val (activeFrom, activeUntil) = if (rem.activeFromMillis > 0L && rem.activeUntilMillis > 0L) {
                    rem.activeFromMillis to rem.activeUntilMillis
                } else {
                    computeReminderWindow(dispatchDay)
                }
                val activeToday = isReminderActiveOnDate(dispatchDay, rem.pendingQty, todayStart)
                val daysUntil = daysBetweenCalendarDays(todayStart, dispatchDay)
                val urgency = when {
                    daysUntil < 0 -> CalendarDispatchUrgency.OVERDUE
                    daysUntil == 0 -> CalendarDispatchUrgency.DUE_TODAY
                    activeToday -> CalendarDispatchUrgency.REMINDER_WINDOW
                    else -> CalendarDispatchUrgency.UPCOMING
                }
                CalendarDispatchItem(
                    assignmentId = rem.assignmentId.ifBlank { rem.id },
                    orderId = rem.orderId,
                    orderCode = rem.orderCode,
                    toyName = rem.toyName,
                    artisanOrderDateMillis = dispatchDay,
                    dispatchDateMillis = dispatchDay,
                    qtyAssigned = rem.pendingQty,
                    completedQty = 0L,
                    pendingQty = rem.pendingQty,
                    activeFromMillis = activeFrom,
                    activeUntilMillis = activeUntil,
                    isReminderActiveToday = activeToday,
                    urgency = urgency
                )
            }

        return (fromAssignments + orphanReminders).sortedBy { it.dispatchDateMillis }
    }

    fun buildActiveReminders(
        assignments: List<ArtisanAssignment>,
        reminders: List<DispatchReminder>,
        ordersById: Map<String, ToyOrder>,
        defaultLeadTimeDays: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): List<ActiveDispatchReminderItem> {
        val todayStart = startOfDayMillis(nowMillis)
        val reminderByAssignment = reminders.associateBy { it.assignmentId.ifBlank { it.id } }

        val items = mutableListOf<ActiveDispatchReminderItem>()
        val seenIds = mutableSetOf<String>()

        assignments.forEach { asg ->
            val rem = reminderByAssignment[asg.id]
            val pending = asg.pendingBalanceQty
            if (pending <= 0L) return@forEach
            val order = ordersById[asg.orderId]
            val dispatchDay = when {
                rem != null && rem.dispatchDateMillis > 0L -> startOfDayMillis(rem.dispatchDateMillis)
                else -> resolveDispatchDateMillis(
                    assignmentDesiredDispatchMillis = asg.desiredDispatchDateMillis,
                    orderDesiredDispatchMillis = order?.desiredDispatchDateMillis ?: 0L,
                    artisanOrderDateMillis = asg.artisanOrderDateMillis,
                    defaultLeadTimeDays = defaultLeadTimeDays
                )
            }
            if (isReminderActiveOnDate(dispatchDay, pending, todayStart)) {
                val (activeFrom, activeUntil) = computeReminderWindow(dispatchDay)
                seenIds.add(asg.id)
                items.add(
                    ActiveDispatchReminderItem(
                        reminderId = rem?.id?.ifBlank { asg.id } ?: asg.id,
                        assignmentId = asg.id,
                        orderId = asg.orderId,
                        orderCode = asg.orderCode,
                        toyName = asg.toyName,
                        pendingQty = pending,
                        dispatchDateMillis = dispatchDay,
                        activeFromMillis = activeFrom,
                        activeUntilMillis = activeUntil,
                        daysRemaining = daysBetweenCalendarDays(todayStart, dispatchDay)
                    )
                )
            }
        }

        reminders.forEach { rem ->
            val aid = rem.assignmentId.ifBlank { rem.id }
            if (aid in seenIds || rem.pendingQty <= 0L) return@forEach
            if (rem.status == "COMPLETED" || rem.status == "CANCELLED") return@forEach
            val dispatchDay = startOfDayMillis(rem.dispatchDateMillis)
            if (isReminderActiveOnDate(dispatchDay, rem.pendingQty, todayStart)) {
                val (activeFrom, activeUntil) = computeReminderWindow(dispatchDay)
                items.add(
                    ActiveDispatchReminderItem(
                        reminderId = rem.id.ifBlank { aid },
                        assignmentId = aid,
                        orderId = rem.orderId,
                        orderCode = rem.orderCode,
                        toyName = rem.toyName,
                        pendingQty = rem.pendingQty,
                        dispatchDateMillis = dispatchDay,
                        activeFromMillis = activeFrom,
                        activeUntilMillis = activeUntil,
                        daysRemaining = daysBetweenCalendarDays(todayStart, dispatchDay)
                    )
                )
            }
        }

        return items.sortedWith(compareBy<ActiveDispatchReminderItem> { it.dispatchDateMillis }.thenBy { it.orderCode })
    }

    /**
     * Divides the Artisan's active hours [activeStartMinute, activeEndMinute] into
     * 3 proportionally spaced popup slots per day:
     *   - Slot 0: start of active hours (0%, e.g. 9:00 AM = 540)
     *   - Slot 1: midpoint of active hours (50%, e.g. 3:00 PM = 900)
     *   - Slot 2: end of active hours (100%, e.g. 9:00 PM = 1260)
     */
    fun computeDailyPopupSlots(
        activeStartMinute: Int = ArtisanScheduleConfig.DEFAULT_ACTIVE_START_MINUTE,
        activeEndMinute: Int = ArtisanScheduleConfig.DEFAULT_ACTIVE_END_MINUTE
    ): List<Int> {
        val safeStart = activeStartMinute.coerceIn(0, 22 * 60)
        val safeEnd = activeEndMinute.coerceIn(safeStart + 60, 23 * 60 + 59)
        val span = safeEnd - safeStart
        return listOf(
            safeStart,
            safeStart + (span / 2),
            safeEnd
        )
    }

    /**
     * Determines which daily popup slot (0..2) should trigger right now.
     * Rules:
     *  - Requires non-empty active reminders.
     *  - Enforces a strict maximum of 3 popups per calendar day (slots 0, 1, 2).
     *  - Outside before active hours (nowMinute < slots[0]): returns null (defers until Slot 0).
     *  - During or after active hours: selects the latest reached slot `i` (`nowMinute >= slots[i]`).
     *    If `i` has not been shown today (`i !in shownSlotsToday`), triggers slot `i` once
     *    (serving as immediate login catch-up if logged in between scheduled moments or right after
     *    active hours end without spamming earlier missed slots).
     */
    fun determinePopupSlotToShow(
        nowMinute: Int,
        slots: List<Int>,
        shownSlotsToday: Set<Int>,
        hasActiveReminders: Boolean
    ): Int? {
        if (!hasActiveReminders || slots.size < 3) return null
        if (shownSlotsToday.size >= 3) return null
        if (nowMinute < slots[0]) return null
        val reachedSlot = slots.indexOfLast { nowMinute >= it }
        if (reachedSlot < 0) return null
        return if (reachedSlot !in shownSlotsToday) reachedSlot else null
    }

    fun nextScheduledSlotMinute(nowMinute: Int, slots: List<Int>): Int? =
        slots.firstOrNull { it > nowMinute }

    fun currentLocalMinuteOfDay(millis: Long = System.currentTimeMillis()): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    fun formatLocalDateKey(millis: Long = System.currentTimeMillis()): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))

    fun formatMinuteOfDay(minuteOfDay: Int): String {
        val clamped = minuteOfDay.coerceIn(0, 23 * 60 + 59)
        val hour24 = clamped / 60
        val minute = clamped % 60
        val amPm = if (hour24 < 12) "AM" else "PM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.US, "%d:%02d %s", hour12, minute, amPm)
    }

    fun buildCalendarMonthGrid(
        year: Int,
        monthZeroBased: Int,
        todayMillis: Long = System.currentTimeMillis()
    ): List<CalendarGridCell> {
        val todayStart = startOfDayMillis(todayMillis)
        val firstOfMonth = Calendar.getInstance().apply {
            clear()
            set(year, monthZeroBased, 1, 0, 0, 0)
        }
        // Sunday = 1 .. Saturday = 7
        val leadingEmptyDays = firstOfMonth.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
        val daysInMonth = firstOfMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
        val totalCells = if (leadingEmptyDays + daysInMonth > 35) 42 else 35

        val cursor = Calendar.getInstance().apply {
            timeInMillis = firstOfMonth.timeInMillis
            add(Calendar.DAY_OF_YEAR, -leadingEmptyDays)
        }

        return (0 until totalCells).map {
            val cellDayMillis = startOfDayMillis(cursor.timeInMillis)
            val cellMonth = cursor.get(Calendar.MONTH)
            val cellDayOfMonth = cursor.get(Calendar.DAY_OF_MONTH)
            cursor.add(Calendar.DAY_OF_YEAR, 1)
            CalendarGridCell(
                dayMillis = cellDayMillis,
                dayOfMonth = cellDayOfMonth,
                inDisplayedMonth = cellMonth == monthZeroBased,
                isToday = cellDayMillis == todayStart
            )
        }
    }
}
