package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.BirthdayWishEngine
import com.example.model.MiqaatCategory
import com.example.model.MisriCalendarEngine
import com.example.model.MisriDate
import com.example.model.formatDobDate
import com.example.ui.theme.CoralWarm
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
private fun miqaatCategoryColor(category: MiqaatCategory): Color = when (category) {
    MiqaatCategory.EID -> SuccessGreen
    MiqaatCategory.MILAD -> MaterialTheme.colorScheme.primary
    MiqaatCategory.URS_MUBARAK -> CoralWarm
    MiqaatCategory.ASHARA_SHAHADAT -> MaterialTheme.colorScheme.error
    MiqaatCategory.WASHEQ_IBAADAT -> MaterialTheme.colorScheme.secondary
    MiqaatCategory.DAREES_PEHLI_RAAT -> WarningAmber
}

@Composable
fun MisriDatePickerField(
    label: String,
    selectedMillis: Long?,
    dobMillis: Long? = null,
    onDateSelected: (Long?) -> Unit,
    onPopulateDobFromWaras: ((Long) -> Unit)? = null,
    modifier: Modifier = Modifier,
    placeholder: String = "Select Waras Date",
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
        selectedMillis != null && dobMillis != null &&
            BirthdayWishEngine.normalizeToUtcMidnight(selectedMillis) == BirthdayWishEngine.normalizeToUtcMidnight(dobMillis)
    }

    val normalizedWarasForDob = remember(selectedMillis) {
        selectedMillis?.let { BirthdayWishEngine.normalizeToUtcMidnight(it) }
    }
    val canPopulateDobFromField = remember(normalizedWarasForDob, isAutoSyncedWithDob, onPopulateDobFromWaras) {
        normalizedWarasForDob != null &&
            !isAutoSyncedWithDob &&
            onPopulateDobFromWaras != null &&
            BirthdayWishEngine.validateDobMillis(normalizedWarasForDob) == null
    }

    val borderColor = if (errorMessage != null) {
        MaterialTheme.colorScheme.error
    } else if (selectedMillis != null) {
        CoralWarm.copy(alpha = 0.65f)
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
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

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (dobMillis != null && !isAutoSyncedWithDob) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier
                            .clickable { onDateSelected(dobMillis) }
                            .testTag("sync_waras_with_dob_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Sync,
                                contentDescription = "Sync Waras with DOB",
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
                }
                if (canPopulateDobFromField && normalizedWarasForDob != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = CoralWarm.copy(alpha = 0.14f),
                        modifier = Modifier
                            .clickable { onPopulateDobFromWaras?.invoke(normalizedWarasForDob) }
                            .testTag("populate_dob_from_waras_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SwapVert,
                                contentDescription = "Set DOB from Waras",
                                modifier = Modifier.size(11.dp),
                                tint = CoralWarm
                            )
                            Text(
                                text = "Set DOB",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = FontWeight.Medium,
                                color = CoralWarm
                            )
                        }
                    }
                }
                if (isAutoSyncedWithDob) {
                    Text(
                        text = "Synced with DOB",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = CoralWarm,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.2.dp, borderColor),
            shadowElevation = 0.dp,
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
                        contentDescription = "Calendar icon",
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
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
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
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = "Open calendar picker",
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
                    text = activeMiqaats.joinToString(" • ") { it.title },
                    style = MaterialTheme.typography.labelSmall,
                    color = CoralWarm,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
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
            },
            onPopulateDobFromWaras = onPopulateDobFromWaras?.let { populate ->
                { convertedDobMillis ->
                    populate(convertedDobMillis)
                    showDialog = false
                }
            }
        )
    }
}

@Composable
fun MisriDatePickerDialog(
    initialMillis: Long?,
    dobMillis: Long? = null,
    onDismissRequest: () -> Unit,
    onDateSelected: (Long?) -> Unit,
    onPopulateDobFromWaras: ((Long) -> Unit)? = null
) {
    val initialDate = remember(initialMillis) {
        MisriCalendarEngine.toMisriDate(initialMillis ?: BirthdayWishEngine.todayUtcMidnightMillis())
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

    val normalizedGregorianDobMillis = remember(calculatedMillis) {
        BirthdayWishEngine.normalizeToUtcMidnight(calculatedMillis)
    }

    val dobValidationError = remember(normalizedGregorianDobMillis) {
        BirthdayWishEngine.validateDobMillis(normalizedGregorianDobMillis)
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
                    text = "Dawoodi Bohra Calendar",
                    style = MaterialTheme.typography.labelSmall,
                    color = CoralWarm
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header Display Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CoralWarm.copy(alpha = 0.12f),
                    border = BorderStroke(1.2.dp, CoralWarm.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Selected Waras Date",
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
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (miqaatsForDay.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                miqaatsForDay.forEach { miqaat ->
                                    Text(
                                        text = "• ${miqaat.title}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Month and Year Navigation Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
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
                                    contentDescription = "Select month",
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

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = { selectedYear-- },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Previous year",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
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
                            modifier = Modifier.size(34.dp)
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
                        .height(196.dp),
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

                // Bidirectional Sync Buttons: DOB -> Waras and Vice Versa (Waras -> Gregorian DOB)
                if (dobMillis != null || onPopulateDobFromWaras != null) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (dobMillis != null) {
                            OutlinedButton(
                                onClick = {
                                    val dobMisri = MisriCalendarEngine.toMisriDate(dobMillis)
                                    selectedYear = dobMisri.year
                                    selectedMonth = dobMisri.monthNumber
                                    selectedDay = dobMisri.day
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("misri_set_to_dob_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Sync,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Set Waras to DOB (${formatDobDate(dobMillis)})",
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (onPopulateDobFromWaras != null) {
                            FilledTonalButton(
                                onClick = {
                                    if (dobValidationError == null) {
                                        onPopulateDobFromWaras(normalizedGregorianDobMillis)
                                    }
                                },
                                enabled = dobValidationError == null,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = CoralWarm.copy(alpha = 0.16f),
                                    contentColor = CoralWarm
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("misri_populate_dob_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SwapVert,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Populate DOB ($gregorianFormatted)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (dobValidationError != null) {
                                Text(
                                    text = "Select today or an earlier date to populate Gregorian DOB.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                            }
                        }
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

@Composable
fun DawoodiBohraDateDisplayChip(
    modifier: Modifier = Modifier,
    initialMillis: Long = BirthdayWishEngine.todayUtcMidnightMillis(),
    chipTestTag: String = "dashboard_dawoodi_bohra_date_chip",
    dateTextTestTag: String = "dashboard_misri_date_text"
) {
    val todayMillis = remember(initialMillis) { initialMillis }
    val todayMisri = remember(todayMillis) { MisriCalendarEngine.toMisriDate(todayMillis) }
    val todayMiqaats = remember(todayMisri) { MisriCalendarEngine.getMiqaatsForDate(todayMisri) }
    var showCalendarDialog by remember { mutableStateOf(false) }

    val hijriMonthName = remember(todayMisri.monthNumber) {
        when (todayMisri.monthNumber) {
            1 -> "Moharram"
            2 -> "Safar"
            3 -> "Rabi al-Awwal"
            4 -> "Rabi al-Aakhar"
            5 -> "Jamadil-Awwal"
            6 -> "Jamadil-Ukhra"
            7 -> "Rajab"
            8 -> "Shaban"
            9 -> "Ramadan"
            10 -> "Shawwal"
            11 -> "Zilqad"
            12 -> "Zilhaj"
            else -> todayMisri.monthName
        }
    }

    val (gregorianLine1, gregorianLine2) = remember(todayMillis) {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = todayMillis }
        val dayOfWeek = SimpleDateFormat("EEEE", Locale.ENGLISH).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date(todayMillis))
        val dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
        val monthName = SimpleDateFormat("MMMM", Locale.ENGLISH).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date(todayMillis))
        val year = cal.get(Calendar.YEAR)
        val suffix = when {
            dayOfMonth in 11..13 -> "th"
            dayOfMonth % 10 == 1 -> "st"
            dayOfMonth % 10 == 2 -> "nd"
            dayOfMonth % 10 == 3 -> "rd"
            else -> "th"
        }
        Pair("$dayOfWeek, $dayOfMonth$suffix", "$monthName $year")
    }

    val outerChipShape = RoundedCornerShape(16.dp)
    val iconBadgeShape = RoundedCornerShape(10.dp)
    val badgeBg = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
    val hijriPurple = Color(0xFF6B21A8)
    val dateBlue = Color(0xFF0284C7)

    Surface(
        shape = outerChipShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, CoralWarm.copy(alpha = 0.45f)),
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 6.dp,
                shape = outerChipShape,
                clip = false,
                ambientColor = CoralWarm.copy(alpha = 0.24f),
                spotColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.18f)
            )
            .testTag(chipTestTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(CoralWarm.copy(alpha = 0.10f))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: HIJRI DATE directly in Fatimi Chip (clickable to open Fatimi Miqaat Calendar)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showCalendarDialog = true }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(iconBadgeShape)
                            .background(badgeBg)
                            .border(1.dp, hijriPurple.copy(alpha = 0.22f), iconBadgeShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.DarkMode,
                            contentDescription = "Hijri Date",
                            tint = hijriPurple,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = "HIJRI DATE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                letterSpacing = 1.0.sp
                            ),
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Text(
                            text = "${todayMisri.day} $hijriMonthName",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 13.sp,
                                lineHeight = 15.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = hijriPurple,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag(dateTextTestTag)
                        )
                        Text(
                            text = "${todayMisri.year}H",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 13.sp,
                                lineHeight = 15.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = hijriPurple,
                            maxLines = 1
                        )
                    }
                }

                // Right: DATE directly in Fatimi Chip (non-clickable Gregorian display)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(iconBadgeShape)
                            .background(badgeBg)
                            .border(1.dp, dateBlue.copy(alpha = 0.22f), iconBadgeShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = "Gregorian Date",
                            tint = dateBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = "DATE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                letterSpacing = 1.0.sp
                            ),
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Text(
                            text = gregorianLine1,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 13.sp,
                                lineHeight = 15.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = dateBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = gregorianLine2,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 13.sp,
                                lineHeight = 15.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = dateBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            HorizontalDivider(color = CoralWarm.copy(alpha = 0.20f))

            // Miqaat display (non-clickable)
            if (todayMiqaats.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    todayMiqaats.forEach { m ->
                        val catColor = miqaatCategoryColor(m.category)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(catColor)
                            )
                            Text(
                                text = m.title,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = "No scheduled Miqaat on this day",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showCalendarDialog) {
        DawoodiBohraMiqaatCalendarDialog(
            initialMillis = todayMillis,
            onDismissRequest = { showCalendarDialog = false }
        )
    }
}


@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DawoodiBohraMiqaatCalendarDialog(
    initialMillis: Long = BirthdayWishEngine.todayUtcMidnightMillis(),
    onDismissRequest: () -> Unit
) {
    val todayMisri = remember(initialMillis) { MisriCalendarEngine.toMisriDate(initialMillis) }
    var selectedYear by remember { mutableIntStateOf(todayMisri.year) }
    var selectedMonth by remember { mutableIntStateOf(todayMisri.monthNumber) }
    var selectedDay by remember { mutableIntStateOf(todayMisri.day) }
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
    val selectedGregorian = remember(selectedDay, selectedMonth, selectedYear) {
        formatDobDate(MisriCalendarEngine.misriDateToMillis(selectedDay, selectedMonth, selectedYear))
    }
    val monthMiqaats = remember(selectedMonth) {
        MisriCalendarEngine.getMiqaatsForMonth(selectedMonth)
    }
    val miqaatsByDay = remember(monthMiqaats) {
        monthMiqaats.groupBy { it.islamicDay }
    }
    val selectedDayMiqaats = remember(monthMiqaats, selectedDay) {
        monthMiqaats.filter { it.islamicDay == selectedDay }
    }
    val isTodaySelected = selectedYear == todayMisri.year &&
        selectedMonth == todayMisri.monthNumber &&
        selectedDay == todayMisri.day

    val miqaatListState = rememberLazyListState()
    LaunchedEffect(selectedMonth, selectedDay, monthMiqaats) {
        if (monthMiqaats.isEmpty()) return@LaunchedEffect
        val exactIndex = monthMiqaats.indexOfFirst { it.islamicDay == selectedDay }
        val targetIndex = when {
            exactIndex >= 0 -> exactIndex
            else -> monthMiqaats.indexOfFirst { it.islamicDay >= selectedDay }
                .takeIf { it >= 0 } ?: monthMiqaats.lastIndex
        }
        miqaatListState.animateScrollToItem(targetIndex)
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.3.dp, CoralWarm.copy(alpha = 0.45f)),
            shadowElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp)
                .widthIn(max = 520.dp)
                .testTag("dawoodi_bohra_miqaat_calendar_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Gradient Header Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    CoralWarm.copy(alpha = 0.20f),
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                                    MaterialTheme.colorScheme.surface
                                )
                            )
                        )
                        .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = CoralWarm.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, CoralWarm.copy(alpha = 0.45f))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = null,
                                    tint = CoralWarm,
                                    modifier = Modifier
                                        .padding(9.dp)
                                        .size(22.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Dawoodi Bohra Calendar & Miqaats",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${monthMiqaats.size} Miqaat(s) in ${currentMisriDate.monthName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CoralWarm
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .clickable {
                                        selectedYear = todayMisri.year
                                        selectedMonth = todayMisri.monthNumber
                                        selectedDay = todayMisri.day
                                    }
                                    .testTag("dawoodi_bohra_calendar_today_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Today,
                                        contentDescription = "Jump to Today",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Today",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            IconButton(
                                onClick = onDismissRequest,
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("dawoodi_bohra_calendar_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close calendar",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = CoralWarm.copy(alpha = 0.25f))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Selected Date Highlight Card
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CoralWarm.copy(alpha = 0.10f),
                        border = BorderStroke(1.2.dp, CoralWarm.copy(alpha = 0.45f)),
                        shadowElevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = currentMisriDate.formatted,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = CoralWarm,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isTodaySelected) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = SuccessGreen.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.4f))
                                    ) {
                                        Text(
                                            text = "Today",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = SuccessGreen,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "Gregorian: $selectedGregorian",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (selectedDayMiqaats.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    selectedDayMiqaats.forEach { m ->
                                        val catColor = miqaatCategoryColor(m.category)
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(catColor)
                                            )
                                            Text(
                                                text = m.title,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = "No scheduled Miqaat on this day",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Month & Year Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    if (selectedMonth > 1) {
                                        selectedMonth--
                                    } else {
                                        selectedMonth = 12
                                        selectedYear--
                                    }
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "Previous month",
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Box {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .clickable { showMonthMenu = true }
                                        .testTag("dawoodi_bohra_calendar_month_selector")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = MisriCalendarEngine.monthNames.getOrElse(selectedMonth - 1) { "" },
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowDown,
                                            contentDescription = "Select month",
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

                            IconButton(
                                onClick = {
                                    if (selectedMonth < 12) {
                                        selectedMonth++
                                    } else {
                                        selectedMonth = 1
                                        selectedYear++
                                    }
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Next month",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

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
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = "$selectedYear AH",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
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

                    // 7-column calendar day grid container
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val dayRows = (1..daysInCurrentMonth).toList().chunked(7)
                        Column(
                            modifier = Modifier.padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            dayRows.forEach { weekDays ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    weekDays.forEach { dayNumber ->
                                        val isSelected = dayNumber == selectedDay
                                        val isTodayCell = selectedYear == todayMisri.year &&
                                            selectedMonth == todayMisri.monthNumber &&
                                            dayNumber == todayMisri.day
                                        val dayMiqaats = miqaatsByDay[dayNumber].orEmpty()
                                        val hasMiqaat = dayMiqaats.isNotEmpty()
                                        val dotColor = dayMiqaats.firstOrNull()?.let { miqaatCategoryColor(it.category) } ?: CoralWarm

                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = when {
                                                isSelected -> CoralWarm
                                                hasMiqaat -> dotColor.copy(alpha = 0.14f)
                                                else -> MaterialTheme.colorScheme.surface
                                            },
                                            border = when {
                                                isSelected -> BorderStroke(1.5.dp, CoralWarm)
                                                isTodayCell -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                                hasMiqaat -> BorderStroke(1.dp, dotColor.copy(alpha = 0.45f))
                                                else -> BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                                            },
                                            shadowElevation = 0.dp,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(36.dp)
                                                .clickable { selectedDay = dayNumber }
                                                .testTag("dawoodi_bohra_calendar_day_$dayNumber")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.Center
                                                ) {
                                                    Text(
                                                        text = dayNumber.toString(),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = if (isSelected || hasMiqaat || isTodayCell) FontWeight.Bold else FontWeight.Medium,
                                                        color = when {
                                                            isSelected -> Color.White
                                                            hasMiqaat -> dotColor
                                                            else -> MaterialTheme.colorScheme.onSurface
                                                        }
                                                    )
                                                    if (hasMiqaat && !isSelected) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(4.dp)
                                                                .clip(CircleShape)
                                                                .background(dotColor)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    repeat(7 - weekDays.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    // Month Miqaats Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Event,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Miqaats in ${currentMisriDate.monthName}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = "Tap to focus",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Scrollable Miqaat List (auto-scrolls to focused item when a date is selected)
                    LazyColumn(
                        state = miqaatListState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(215.dp)
                            .testTag("dawoodi_bohra_miqaats_list"),
                        contentPadding = PaddingValues(vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        items(monthMiqaats) { miqaat ->
                            val isDaySelected = miqaat.islamicDay == selectedDay
                            val catColor = miqaatCategoryColor(miqaat.category)
                            val gregText = formatDobDate(
                                MisriCalendarEngine.misriDateToMillis(
                                    miqaat.islamicDay.coerceAtMost(daysInCurrentMonth),
                                    selectedMonth,
                                    selectedYear
                                )
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isDaySelected) catColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    width = if (isDaySelected) 1.6.dp else 1.dp,
                                    color = if (isDaySelected) catColor.copy(alpha = 0.8f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                ),
                                shadowElevation = 0.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedDay = miqaat.islamicDay.coerceAtMost(daysInCurrentMonth) }
                                    .testTag("miqaat_list_item_${miqaat.islamicMonth}_${miqaat.islamicDay}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isDaySelected) catColor else catColor.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = "${miqaat.islamicDay}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            color = if (isDaySelected) Color.White else catColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = miqaat.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = catColor.copy(alpha = 0.12f)
                                            ) {
                                                Text(
                                                    text = miqaat.category.label,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = catColor,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                )
                                            }
                                            Text(
                                                text = gregText,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (miqaat.location.isNotBlank()) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Place,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                    Text(
                                                        text = miqaat.location,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(
                            onClick = onDismissRequest,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("dawoodi_bohra_calendar_done_button")
                        ) {
                            Text("Close")
                        }
                    }
                }
            }
        }
    }
}
