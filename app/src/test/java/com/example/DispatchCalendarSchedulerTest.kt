package com.example

import com.example.model.ArtisanAssignment
import com.example.model.CalendarDispatchUrgency
import com.example.model.DispatchCalendarEngine
import com.example.model.DispatchReminder
import com.example.model.ToyOrder
import com.example.model.startOfDayMillis
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class DispatchCalendarSchedulerTest {

    private fun dayMillis(year: Int, monthZeroBased: Int, day: Int): Long {
        return Calendar.getInstance().apply {
            clear()
            set(year, monthZeroBased, day, 10, 0, 0)
        }.timeInMillis.let { startOfDayMillis(it) }
    }

    @Test
    fun `resolveDispatchDateMillis prefers assignment then order then orderDate plus lead time`() {
        val orderDate = dayMillis(2026, Calendar.NOVEMBER, 1)
        val orderDispatch = dayMillis(2026, Calendar.NOVEMBER, 12)
        val assignDispatch = dayMillis(2026, Calendar.NOVEMBER, 15)

        assertEquals(
            assignDispatch,
            DispatchCalendarEngine.resolveDispatchDateMillis(assignDispatch, orderDispatch, orderDate, 7)
        )
        assertEquals(
            orderDispatch,
            DispatchCalendarEngine.resolveDispatchDateMillis(0L, orderDispatch, orderDate, 7)
        )
        assertEquals(
            dayMillis(2026, Calendar.NOVEMBER, 8),
            DispatchCalendarEngine.resolveDispatchDateMillis(0L, 0L, orderDate, 7)
        )
        assertEquals(
            dayMillis(2026, Calendar.NOVEMBER, 11),
            DispatchCalendarEngine.resolveDispatchDateMillis(0L, 0L, orderDate, 10)
        )
    }

    @Test
    fun `reminder is active strictly from T-3 days up to and including dispatch date while pending`() {
        val dispatchDay = dayMillis(2026, Calendar.NOVEMBER, 20)
        val tMinus4 = dayMillis(2026, Calendar.NOVEMBER, 16)
        val tMinus3 = dayMillis(2026, Calendar.NOVEMBER, 17)
        val tMinus1 = dayMillis(2026, Calendar.NOVEMBER, 19)
        val tZero = dayMillis(2026, Calendar.NOVEMBER, 20)
        val tPlus1 = dayMillis(2026, Calendar.NOVEMBER, 21)

        assertFalse(DispatchCalendarEngine.isReminderActiveOnDate(dispatchDay, pendingQty = 5L, todayMillis = tMinus4))
        assertTrue(DispatchCalendarEngine.isReminderActiveOnDate(dispatchDay, pendingQty = 5L, todayMillis = tMinus3))
        assertTrue(DispatchCalendarEngine.isReminderActiveOnDate(dispatchDay, pendingQty = 5L, todayMillis = tMinus1))
        assertTrue(DispatchCalendarEngine.isReminderActiveOnDate(dispatchDay, pendingQty = 5L, todayMillis = tZero))
        assertFalse(DispatchCalendarEngine.isReminderActiveOnDate(dispatchDay, pendingQty = 5L, todayMillis = tPlus1))

        // Completed dispatch (pendingQty == 0) is never active
        assertFalse(DispatchCalendarEngine.isReminderActiveOnDate(dispatchDay, pendingQty = 0L, todayMillis = tZero))
    }

    @Test
    fun `buildActiveReminders and buildCalendarItems reflect completed, upcoming, reminder window, and due today`() {
        val today = dayMillis(2026, Calendar.NOVEMBER, 18)
        val placedDate = dayMillis(2026, Calendar.NOVEMBER, 10)
        val dueIn2Days = dayMillis(2026, Calendar.NOVEMBER, 20)
        val dueLater = dayMillis(2026, Calendar.NOVEMBER, 26)
        val completedDueToday = today

        val assignments = listOf(
            ArtisanAssignment(
                id = "asg_active",
                artisanOrderDateMillis = placedDate,
                orderId = "ord_1",
                orderCode = "ORD-1",
                toyName = "Bunny",
                artisanId = "art_1",
                qtyAssigned = 10,
                completedQty = 4,
                desiredDispatchDateMillis = dueIn2Days
            ),
            ArtisanAssignment(
                id = "asg_upcoming",
                artisanOrderDateMillis = placedDate,
                orderId = "ord_2",
                orderCode = "ORD-2",
                toyName = "Bear",
                artisanId = "art_1",
                qtyAssigned = 8,
                completedQty = 0,
                desiredDispatchDateMillis = dueLater
            ),
            ArtisanAssignment(
                id = "asg_done",
                artisanOrderDateMillis = placedDate,
                orderId = "ord_3",
                orderCode = "ORD-3",
                toyName = "Fox",
                artisanId = "art_1",
                qtyAssigned = 5,
                completedQty = 5,
                desiredDispatchDateMillis = completedDueToday
            )
        )

        val reminders = listOf(
            DispatchReminder(
                id = "asg_active",
                assignmentId = "asg_active",
                orderId = "ord_1",
                orderCode = "ORD-1",
                toyName = "Bunny",
                pendingQty = 6,
                dispatchDateMillis = dueIn2Days,
                status = "ACTIVE"
            )
        )

        val active = DispatchCalendarEngine.buildActiveReminders(
            assignments = assignments,
            reminders = reminders,
            ordersById = emptyMap<String, ToyOrder>(),
            defaultLeadTimeDays = 7,
            nowMillis = today
        )
        assertEquals(1, active.size)
        assertEquals("asg_active", active.first().assignmentId)
        assertEquals(2, active.first().daysRemaining)

        val calendar = DispatchCalendarEngine.buildCalendarItems(
            assignments = assignments,
            reminders = reminders,
            ordersById = emptyMap(),
            defaultLeadTimeDays = 7,
            nowMillis = today
        )
        assertEquals(3, calendar.size)
        assertEquals(CalendarDispatchUrgency.REMINDER_WINDOW, calendar.first { it.assignmentId == "asg_active" }.urgency)
        assertEquals(CalendarDispatchUrgency.UPCOMING, calendar.first { it.assignmentId == "asg_upcoming" }.urgency)
        assertEquals(CalendarDispatchUrgency.COMPLETED, calendar.first { it.assignmentId == "asg_done" }.urgency)
    }

    @Test
    fun `computeDailyPopupSlots divides active hours proportionally into 3 daily slots`() {
        // 9:00 AM (540) to 9:00 PM (1260) -> 9:00 AM (540), 3:00 PM (900), 9:00 PM (1260)
        val defaultSlots = DispatchCalendarEngine.computeDailyPopupSlots(9 * 60, 21 * 60)
        assertEquals(listOf(9 * 60, 15 * 60, 21 * 60), defaultSlots)
        assertEquals("9:00 AM", DispatchCalendarEngine.formatMinuteOfDay(defaultSlots[0]))
        assertEquals("3:00 PM", DispatchCalendarEngine.formatMinuteOfDay(defaultSlots[1]))
        assertEquals("9:00 PM", DispatchCalendarEngine.formatMinuteOfDay(defaultSlots[2]))

        // 8:00 AM (480) to 6:00 PM (1080) -> 8:00 AM (480), 1:00 PM (780), 6:00 PM (1080)
        val customSlots = DispatchCalendarEngine.computeDailyPopupSlots(8 * 60, 18 * 60)
        assertEquals(listOf(8 * 60, 13 * 60, 18 * 60), customSlots)
    }

    @Test
    fun `determinePopupSlotToShow enforces 3-per-day cap and handles outside active hours cleanly`() {
        val slots = DispatchCalendarEngine.computeDailyPopupSlots(9 * 60, 21 * 60)

        // Before active hours (7:30 AM) -> suppressed
        assertNull(
            DispatchCalendarEngine.determinePopupSlotToShow(
                nowMinute = 7 * 60 + 30,
                slots = slots,
                shownSlotsToday = emptySet(),
                hasActiveReminders = true
            )
        )

        // Inside slot 0 window (10:15 AM) -> slot 0
        assertEquals(
            0,
            DispatchCalendarEngine.determinePopupSlotToShow(
                nowMinute = 10 * 60 + 15,
                slots = slots,
                shownSlotsToday = emptySet(),
                hasActiveReminders = true
            )
        )
        // Re-login at 11:00 AM after slot 0 shown -> suppressed
        assertNull(
            DispatchCalendarEngine.determinePopupSlotToShow(
                nowMinute = 11 * 60,
                slots = slots,
                shownSlotsToday = setOf(0),
                hasActiveReminders = true
            )
        )

        // Login at 4:00 PM (even if morning was missed) -> slot 1 once
        assertEquals(
            1,
            DispatchCalendarEngine.determinePopupSlotToShow(
                nowMinute = 16 * 60,
                slots = slots,
                shownSlotsToday = emptySet(),
                hasActiveReminders = true
            )
        )

        // After 9:00 PM end-of-day (e.g. 9:30 PM) -> slot 2 once if not yet shown
        assertEquals(
            2,
            DispatchCalendarEngine.determinePopupSlotToShow(
                nowMinute = 21 * 60 + 30,
                slots = slots,
                shownSlotsToday = setOf(0, 1),
                hasActiveReminders = true
            )
        )

        // Already shown all 3 slots -> never shows a 4th popup
        assertNull(
            DispatchCalendarEngine.determinePopupSlotToShow(
                nowMinute = 22 * 60,
                slots = slots,
                shownSlotsToday = setOf(0, 1, 2),
                hasActiveReminders = true
            )
        )

        // No active reminders -> never shows popup
        assertNull(
            DispatchCalendarEngine.determinePopupSlotToShow(
                nowMinute = 15 * 60,
                slots = slots,
                shownSlotsToday = emptySet(),
                hasActiveReminders = false
            )
        )
    }

    @Test
    fun `buildCalendarMonthGrid builds full 7-column weeks covering all month days`() {
        val novDay = dayMillis(2026, Calendar.NOVEMBER, 27)
        val grid = DispatchCalendarEngine.buildCalendarMonthGrid(2026, Calendar.NOVEMBER, novDay)
        assertEquals(0, grid.size % 7)
        assertTrue(grid.size in 35..42)
        assertEquals(30, grid.count { it.inDisplayedMonth })
        assertEquals(1, grid.count { it.isToday })
        assertEquals(novDay, grid.first { it.isToday }.dayMillis)
    }
}
