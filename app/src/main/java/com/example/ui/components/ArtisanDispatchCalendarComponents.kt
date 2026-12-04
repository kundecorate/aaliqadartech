package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ActiveDispatchReminderItem
import com.example.model.ArtisanScheduleConfig
import com.example.model.CalendarDispatchItem
import com.example.model.CalendarDispatchUrgency
import com.example.model.DispatchCalendarEngine
import com.example.model.ReminderPopupPrompt
import com.example.model.formatDate
import com.example.model.startOfDayMillis
import com.example.ui.theme.CoralWarm
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReadOnlyDispatchCalendarCard(
    calendarItems: List<CalendarDispatchItem>,
    nowMillis: Long = System.currentTimeMillis(),
    modifier: Modifier = Modifier
) {
    val todayStart = remember(nowMillis) { startOfDayMillis(nowMillis) }
    val initialCal = remember(todayStart) {
        Calendar.getInstance().apply { timeInMillis = todayStart }
    }
    var displayYear by remember { mutableIntStateOf(initialCal.get(Calendar.YEAR)) }
    var displayMonth by remember { mutableIntStateOf(initialCal.get(Calendar.MONTH)) }
    var selectedDayMillis by remember { mutableLongStateOf(todayStart) }

    val gridCells = remember(displayYear, displayMonth, todayStart) {
        DispatchCalendarEngine.buildCalendarMonthGrid(displayYear, displayMonth, todayStart)
    }
    val itemsByDay = remember(calendarItems) {
        calendarItems.groupBy { startOfDayMillis(it.dispatchDateMillis) }
    }
    val selectedDayItems = remember(itemsByDay, selectedDayMillis) {
        itemsByDay[selectedDayMillis].orEmpty()
    }
    val monthTitle = remember(displayYear, displayMonth) {
        val cal = Calendar.getInstance().apply {
            clear()
            set(displayYear, displayMonth, 1)
        }
        SimpleDateFormat("MMMM yyyy", Locale.US).format(Date(cal.timeInMillis))
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.4.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("artisan_dispatch_calendar_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = "Dispatch Calendar",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Column {
                            Text(
                                text = "Dispatch Calendar",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Derived automatically from placed orders",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                        modifier = Modifier.testTag("calendar_read_only_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Read-only calendar",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Read-Only",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Month Navigation Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (displayMonth == Calendar.JANUARY) {
                                displayMonth = Calendar.DECEMBER
                                displayYear--
                            } else {
                                displayMonth--
                            }
                        },
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("calendar_prev_month_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Previous month"
                        )
                    }

                    Text(
                        text = monthTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("calendar_month_title")
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = {
                                val cal = Calendar.getInstance().apply { timeInMillis = todayStart }
                                displayYear = cal.get(Calendar.YEAR)
                                displayMonth = cal.get(Calendar.MONTH)
                                selectedDayMillis = todayStart
                            },
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("calendar_today_button")
                        ) {
                            Text("Today")
                        }
                        IconButton(
                            onClick = {
                                if (displayMonth == Calendar.DECEMBER) {
                                    displayMonth = Calendar.JANUARY
                                    displayYear++
                                } else {
                                    displayMonth++
                                }
                            },
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("calendar_next_month_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Next month"
                            )
                        }
                    }
                }

                // Weekday Labels
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { dayLabel ->
                        Text(
                            text = dayLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Calendar Weeks
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    gridCells.chunked(7).forEach { week ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            week.forEach { cell ->
                                val dayItems = itemsByDay[cell.dayMillis].orEmpty()
                                val isSelected = cell.dayMillis == selectedDayMillis
                                val markerColor = pickDayMarkerColor(dayItems)
                                val bgColor = when {
                                    isSelected -> MaterialTheme.colorScheme.primaryContainer
                                    cell.isToday -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                                    dayItems.isNotEmpty() && cell.inDisplayedMonth -> markerColor.copy(alpha = 0.12f)
                                    else -> Color.Transparent
                                }
                                val borderColor = when {
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    cell.isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                    else -> Color.Transparent
                                }
                                val dayTextColor = when {
                                    !cell.inDisplayedMonth -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                    isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                                    else -> MaterialTheme.colorScheme.onSurface
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(bgColor)
                                        .then(
                                            if (borderColor != Color.Transparent) {
                                                Modifier.border(1.5.dp, borderColor, RoundedCornerShape(10.dp))
                                            } else Modifier
                                        )
                                        .clickable {
                                            selectedDayMillis = cell.dayMillis
                                        }
                                        .padding(vertical = 4.dp)
                                        .testTag("calendar_day_${cell.dayMillis}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = cell.dayOfMonth.toString(),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (cell.isToday || isSelected || dayItems.isNotEmpty()) FontWeight.Bold else FontWeight.Normal,
                                            color = dayTextColor
                                        )
                                        if (dayItems.isNotEmpty()) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .clip(CircleShape)
                                                        .background(markerColor)
                                                )
                                                if (dayItems.size > 1) {
                                                    Text(
                                                        text = "${dayItems.size}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontFamily = JetBrainsMonoFontFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        color = markerColor
                                                    )
                                                }
                                            }
                                        } else {
                                            Spacer(modifier = Modifier.height(6.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Legend
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CalendarLegendDot("Due / Overdue", CoralWarm)
                    CalendarLegendDot("Reminder (3d)", WarningAmber)
                    CalendarLegendDot("Scheduled", MaterialTheme.colorScheme.primary)
                    CalendarLegendDot("Dispatched", SuccessGreen)
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                // Selected Day Read-Only Inspector
                Text(
                    text = "Dispatches on ${formatDate(selectedDayMillis)} (${selectedDayItems.size})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("calendar_selected_date_header")
                )

                if (selectedDayItems.isEmpty()) {
                    Text(
                        text = "No dispatches scheduled for this date.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        selectedDayItems.forEach { item ->
                            val accent = urgencyColor(item.urgency)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = accent.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.3f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("calendar_detail_${item.assignmentId}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${item.orderCode} • ${item.toyName}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = accent.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = urgencyLabel(item.urgency),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = accent,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Placed: ${formatDate(item.artisanOrderDateMillis)} • Qty: ${item.qtyAssigned} (Done: ${item.completedQty}, Pending: ${item.pendingQty})",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (item.pendingQty > 0L) {
                                        Text(
                                            text = "Reminder window: ${formatDate(item.activeFromMillis)} – ${formatDate(item.dispatchDateMillis)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ActiveDispatchRemindersCard(
    activeReminders: List<ActiveDispatchReminderItem>,
    scheduleConfig: ArtisanScheduleConfig,
    shownSlotsToday: Set<Int>,
    nowMillis: Long = System.currentTimeMillis(),
    modifier: Modifier = Modifier
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val slots = remember(scheduleConfig) { scheduleConfig.dailySlots }
    val nowMinute = remember(nowMillis) { DispatchCalendarEngine.currentLocalMinuteOfDay(nowMillis) }
    val nextSlot = remember(nowMinute, slots) {
        DispatchCalendarEngine.nextScheduledSlotMinute(nowMinute, slots)
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.4.dp,
            color = if (activeReminders.isNotEmpty()) WarningAmber.copy(alpha = 0.65f)
            else MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("artisan_active_reminders_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Surface(
                color = if (activeReminders.isNotEmpty()) {
                    WarningAmber.copy(alpha = 0.16f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                },
                shape = if (expanded) {
                    RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                } else {
                    RoundedCornerShape(20.dp)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp)
                        .clickable { expanded = !expanded }
                        .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
                        .testTag("artisan_active_reminders_header"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = "Dispatch Reminders",
                            tint = if (activeReminders.isNotEmpty()) WarningAmber else MaterialTheme.colorScheme.tertiary
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "Dispatch Reminders (3-Day Window)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Daily Popups (${shownSlotsToday.size}/3 shown today)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        val pillBg = if (activeReminders.isNotEmpty()) WarningAmber else SuccessGreen
                        val pillTextColor = if (activeReminders.isNotEmpty()) Color(0xFF1F2937) else Color.White
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = pillBg
                        ) {
                            Text(
                                text = "${activeReminders.size} Active",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = pillTextColor,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                        IconButton(
                            onClick = { expanded = !expanded },
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("artisan_active_reminders_toggle")
                        ) {
                            Icon(
                                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (expanded) "Collapse Dispatch Reminders" else "Expand Dispatch Reminders",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            val slotText = slots.joinToString(", ") { DispatchCalendarEngine.formatMinuteOfDay(it) }
                            Text(
                                text = "Daily Popups (${shownSlotsToday.size}/3 shown today): $slotText",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val scheduleNote = when {
                                nowMinute < slots.first() ->
                                    "Outside active hours — next reminder popup at ${DispatchCalendarEngine.formatMinuteOfDay(slots.first())}"
                                nextSlot != null ->
                                    "Next scheduled popup today at ${DispatchCalendarEngine.formatMinuteOfDay(nextSlot)}"
                                else ->
                                    "Active window (${DispatchCalendarEngine.formatMinuteOfDay(scheduleConfig.activeStartMinute)} – ${DispatchCalendarEngine.formatMinuteOfDay(scheduleConfig.activeEndMinute)}) complete for today"
                            }
                            Text(
                                text = scheduleNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (activeReminders.isEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = SuccessGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "No dispatches active in the 3-day reminder window right now.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        activeReminders.forEach { rem ->
                            val isToday = rem.daysRemaining == 0
                            val badgeColor = if (isToday) CoralWarm else WarningAmber
                            val countdownLabel = when (rem.daysRemaining) {
                                0 -> "Due Today"
                                1 -> "In 1 day"
                                else -> "In ${rem.daysRemaining} days"
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = badgeColor.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("active_reminder_${rem.assignmentId}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "${rem.orderCode} • ${rem.toyName}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Dispatch: ${formatDate(rem.dispatchDateMillis)} • Pending: ${rem.pendingQty} pcs",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = badgeColor.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = countdownLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = badgeColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DispatchReminderPopupDialog(
    prompt: ReminderPopupPrompt,
    onDismiss: () -> Unit
) {
    AppFormDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.NotificationsActive,
                contentDescription = "Dispatch Reminder",
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
        },
        title = "Dispatch Reminder (${prompt.slotIndex + 1}/3 Today)",
        compact = true,
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("dismiss_reminder_popup_button")
            ) {
                Text("Acknowledge")
            }
        }
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = "${prompt.artisanName} • Slot ${prompt.slotIndex + 1} of 3 (${DispatchCalendarEngine.formatMinuteOfDay(prompt.scheduledMinute)})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Daily schedule: ${prompt.allSlotMinutes.joinToString(" • ") { DispatchCalendarEngine.formatMinuteOfDay(it) }}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Text(
            text = "${prompt.reminders.size} upcoming dispatch reminder(s) within 3 days:",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )

        prompt.reminders.forEach { rem ->
            val isToday = rem.daysRemaining == 0
            val badgeColor = if (isToday) CoralWarm else WarningAmber
            val countdownLabel = when (rem.daysRemaining) {
                0 -> "Due Today"
                1 -> "Due in 1 day"
                else -> "Due in ${rem.daysRemaining} days"
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = badgeColor.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("popup_reminder_item_${rem.assignmentId}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${rem.orderCode} • ${rem.toyName}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Dispatch: ${formatDate(rem.dispatchDateMillis)} • ${rem.pendingQty} pcs pending",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = badgeColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = countdownLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarLegendDot(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun pickDayMarkerColor(items: List<CalendarDispatchItem>): Color {
    return when {
        items.any { it.urgency == CalendarDispatchUrgency.OVERDUE || it.urgency == CalendarDispatchUrgency.DUE_TODAY } -> CoralWarm
        items.any { it.urgency == CalendarDispatchUrgency.REMINDER_WINDOW } -> WarningAmber
        items.any { it.urgency == CalendarDispatchUrgency.UPCOMING } -> MaterialTheme.colorScheme.primary
        items.isNotEmpty() -> SuccessGreen
        else -> MaterialTheme.colorScheme.outline
    }
}

@Composable
private fun urgencyColor(urgency: CalendarDispatchUrgency): Color = when (urgency) {
    CalendarDispatchUrgency.OVERDUE, CalendarDispatchUrgency.DUE_TODAY -> CoralWarm
    CalendarDispatchUrgency.REMINDER_WINDOW -> WarningAmber
    CalendarDispatchUrgency.UPCOMING -> MaterialTheme.colorScheme.primary
    CalendarDispatchUrgency.COMPLETED -> SuccessGreen
}

private fun urgencyLabel(urgency: CalendarDispatchUrgency): String = when (urgency) {
    CalendarDispatchUrgency.OVERDUE -> "Overdue"
    CalendarDispatchUrgency.DUE_TODAY -> "Due Today"
    CalendarDispatchUrgency.REMINDER_WINDOW -> "Reminder Active"
    CalendarDispatchUrgency.UPCOMING -> "Scheduled"
    CalendarDispatchUrgency.COMPLETED -> "Dispatched"
}
