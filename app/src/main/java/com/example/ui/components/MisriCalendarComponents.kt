package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.MisriCalendarEngine
import com.example.model.MisriDate
import com.example.model.formatDobDate
import com.example.ui.theme.CoralWarm
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun MisriDatePickerField(
    label: String,
    selectedMillis: Long?,
    dobMillis: Long? = null,
    onDateSelected: (Long?) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Select Waras Date (Fatimi Calendar)",
    errorMessage: String? = null
) {
    var showDialog by remember { mutableStateOf(false) }

    val formattedMisri = remember(selectedMillis) {
        if (selectedMillis != null) MisriCalendarEngine.formatMisriDate(selectedMillis) else null
    }
    val activeMiqaats = remember(selectedMillis) {
        if (selectedMillis != null) {
            val misri = MisriCalendarEngine.toMisriDate(selectedMillis)
            MisriCalendarEngine.getMiqaatsForDate(misri)
        } else emptyList()
    }

    val isAutoSyncedWithDob = remember(selectedMillis, dobMillis) {
        selectedMillis != null && dobMillis != null && selectedMillis == dobMillis
    }

    val borderColor = if (errorMessage != null) {
        MaterialTheme.colorScheme.error
    } else if (selectedMillis != null) {
        CoralWarm.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                fontWeight = FontWeight.SemiBold,
                color = if (errorMessage != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (dobMillis != null && !isAutoSyncedWithDob) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.clickable { onDateSelected(dobMillis) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Sync,
                            contentDescription = "Sync with DOB",
                            modifier = Modifier.size(11.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Sync with DOB",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            } else if (isAutoSyncedWithDob) {
                Text(
                    text = "Auto-synced from DOB",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = CoralWarm,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .clickable { showDialog = true }
                .testTag("artisan_waras_field_surface")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = "Misri calendar icon",
                        tint = if (selectedMillis != null) CoralWarm else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = formattedMisri ?: placeholder,
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = if (formattedMisri != null) JetBrainsMonoFontFamily else null,
                            fontWeight = if (formattedMisri != null) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (formattedMisri != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (selectedMillis != null) {
                            Text(
                                text = "Gregorian: ${formatDobDate(selectedMillis)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (selectedMillis != null) {
                        IconButton(
                            onClick = { onDateSelected(null) },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("clear_artisan_waras_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear Waras date",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = { showDialog = true },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = "Open Misri calendar picker",
                            modifier = Modifier.size(18.dp),
                            tint = CoralWarm
                        )
                    }
                }
            }
        }

        if (activeMiqaats.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(CoralWarm)
                )
                Text(
                    text = "Miqaat: ${activeMiqaats.first().title}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CoralWarm,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (errorMessage != null) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }

    if (showDialog) {
        MisriDatePickerDialog(
            initialMillis = selectedMillis ?: dobMillis,
            dobMillis = dobMillis,
            onDismissRequest = { showDialog = false },
            onDateSelected = {
                onDateSelected(it)
                showDialog = false
            }
        )
    }
}

@Composable
fun MisriDatePickerDialog(
    initialMillis: Long?,
    dobMillis: Long? = null,
    onDismissRequest: () -> Unit,
    onDateSelected: (Long?) -> Unit
) {
    val initialDate = remember(initialMillis) {
        MisriCalendarEngine.toMisriDate(initialMillis ?: System.currentTimeMillis())
    }

    var selectedYear by remember { mutableIntStateOf(initialDate.year) }
    var selectedMonth by remember { mutableIntStateOf(initialDate.monthNumber) }
    var selectedDay by remember { mutableIntStateOf(initialDate.day) }
    var showMonthMenu by remember { mutableStateOf(false) }

    val daysInCurrentMonth = remember(selectedYear, selectedMonth) {
        MisriCalendarEngine.getDaysInMonth(selectedYear, selectedMonth)
    }

    if (selectedDay > daysInCurrentMonth) {
        selectedDay = daysInCurrentMonth
    }

    val currentMisriDate = remember(selectedDay, selectedMonth, selectedYear) {
        val monthName = MisriCalendarEngine.monthNames.getOrElse(selectedMonth - 1) { "" }
        MisriDate(selectedDay, selectedMonth, monthName, selectedYear)
    }

    val calculatedMillis = remember(selectedDay, selectedMonth, selectedYear) {
        MisriCalendarEngine.misriDateToMillis(selectedDay, selectedMonth, selectedYear)
    }

    val gregorianFormatted = remember(calculatedMillis) {
        formatDobDate(calculatedMillis)
    }

    val miqaatsForDay = remember(currentMisriDate) {
        MisriCalendarEngine.getMiqaatsForDate(currentMisriDate)
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        modifier = Modifier.testTag("misri_date_picker_dialog"),
        shape = RoundedCornerShape(24.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = CoralWarm,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Waras Date Picker",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "Dawoodi Bohra Fatimi Calendar",
                    style = MaterialTheme.typography.labelSmall,
                    color = CoralWarm
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header Display Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CoralWarm.copy(alpha = 0.12f),
                    border = BorderStroke(1.2.dp, CoralWarm.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Selected Misri Date",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = currentMisriDate.formatted,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = CoralWarm
                        )
                        Text(
                            text = "Gregorian: $gregorianFormatted",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (miqaatsForDay.isNotEmpty()) {
                            Text(
                                text = "Miqaat: ${miqaatsForDay.first().title}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Month and Year Navigation Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Month Dropdown
                    Box {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .clickable { showMonthMenu = true }
                                .testTag("misri_month_selector")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = MisriCalendarEngine.monthNames.getOrElse(selectedMonth - 1) { "" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Select Misri month",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showMonthMenu,
                            onDismissRequest = { showMonthMenu = false }
                        ) {
                            MisriCalendarEngine.monthNames.forEachIndexed { idx, name ->
                                val monthNum = idx + 1
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "$monthNum. $name",
                                            fontWeight = if (monthNum == selectedMonth) FontWeight.Bold else FontWeight.Normal,
                                            color = if (monthNum == selectedMonth) CoralWarm else MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    onClick = {
                                        selectedMonth = monthNum
                                        showMonthMenu = false
                                    }
                                )
                            }
                        }
                    }

                    // Year Stepper Controls
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = { selectedYear-- },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Previous year",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ) {
                            Text(
                                text = "$selectedYear AH",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                fontFamily = JetBrainsMonoFontFamily,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                        IconButton(
                            onClick = { selectedYear++ },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Next year",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Month Quick Stepper
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            if (selectedMonth > 1) {
                                selectedMonth--
                            } else {
                                selectedMonth = 12
                                selectedYear--
                            }
                        }
                    ) {
                        Text("← Prev Month", style = MaterialTheme.typography.labelSmall)
                    }

                    Text(
                        text = "$daysInCurrentMonth Days",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    TextButton(
                        onClick = {
                            if (selectedMonth < 12) {
                                selectedMonth++
                            } else {
                                selectedMonth = 1
                                selectedYear++
                            }
                        }
                    ) {
                        Text("Next Month →", style = MaterialTheme.typography.labelSmall)
                    }
                }

                // Day Selection Grid (1 to 29/30)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(7),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(daysInCurrentMonth) { index ->
                        val dayNumber = index + 1
                        val isSelected = dayNumber == selectedDay
                        val hasMiqaat = remember(dayNumber, selectedMonth) {
                            MisriCalendarEngine.predefinedMiqaats.any { it.islamicMonth == selectedMonth && it.islamicDay == dayNumber }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) CoralWarm else if (hasMiqaat) CoralWarm.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = if (isSelected) null else if (hasMiqaat) BorderStroke(1.dp, CoralWarm.copy(alpha = 0.45f)) else null,
                            modifier = Modifier
                                .size(36.dp)
                                .clickable { selectedDay = dayNumber }
                                .testTag("misri_day_button_$dayNumber")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(2.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = dayNumber.toString(),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected || hasMiqaat) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) MaterialTheme.colorScheme.surface else if (hasMiqaat) CoralWarm else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (hasMiqaat && !isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .size(3.dp)
                                                .clip(CircleShape)
                                                .background(CoralWarm)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Reset to DOB Button if available
                if (dobMillis != null) {
                    OutlinedButton(
                        onClick = {
                            val dobMisri = MisriCalendarEngine.toMisriDate(dobMillis)
                            selectedYear = dobMisri.year
                            selectedMonth = dobMisri.monthNumber
                            selectedDay = dobMisri.day
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Sync,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Set to DOB's Misri Date",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onDateSelected(calculatedMillis) },
                modifier = Modifier.testTag("misri_confirm_button")
            ) {
                Text("Confirm")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = { onDateSelected(null) },
                    modifier = Modifier.testTag("misri_clear_button")
                ) {
                    Text("Clear")
                }
                TextButton(onClick = onDismissRequest) {
                    Text("Cancel")
                }
            }
        }
    )
}
