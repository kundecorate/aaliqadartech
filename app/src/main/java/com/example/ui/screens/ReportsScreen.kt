package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ReportExporter
import com.example.model.ArtisanCompletionMetric
import com.example.model.ReportGroupBy
import com.example.model.ReportPeriodFilter
import com.example.model.ReportRow
import com.example.model.ReportSummary
import com.example.model.UserRole
import com.example.model.formatDate
import com.example.model.formatInr
import com.example.ui.components.AppFormDialog
import com.example.ui.components.CollapsibleSectionCapsule
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SuccessGreen
import com.example.viewmodel.ReportFilterState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportsScreen(
    effectiveRole: UserRole,
    summary: ReportSummary,
    filters: ReportFilterState,
    onSelectPeriod: (ReportPeriodFilter) -> Unit,
    onSelectGroupBy: (ReportGroupBy) -> Unit,
    onSelectCustomRange: (Long, Long) -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    var showCustomRangeDialog by remember { mutableStateOf(false) }
    val canExport = effectiveRole.canExportReports()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.4.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DateRange,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier
                                        .padding(8.dp)
                                        .size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Period Filter",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Showing: ${formatDate(summary.periodStartMillis)} – ${formatDate(summary.periodEndMillis)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ReportPeriodFilter.entries.forEach { period ->
                                FilterChip(
                                    selected = filters.periodFilter == period,
                                    onClick = {
                                        if (period == ReportPeriodFilter.CUSTOM) {
                                            showCustomRangeDialog = true
                                        } else {
                                            onSelectPeriod(period)
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = period.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (filters.periodFilter == period) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = filters.periodFilter == period,
                                        borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                        selectedBorderColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                        Text(
                            text = "Group By",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            ReportGroupBy.entries.forEachIndexed { idx, group ->
                                SegmentedButton(
                                    selected = filters.groupBy == group,
                                    onClick = { onSelectGroupBy(group) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, ReportGroupBy.entries.size)
                                ) {
                                    val multilineLabel = group.label.split("-").joinToString("\n") { part ->
                                        part.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                                    }
                                    Text(
                                        text = multilineLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        lineHeight = 14.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SummaryStatCard(
                        title = "Total Ordered",
                        value = summary.totalOrderedQty.toString(),
                        subtitle = formatInr(summary.totalOrderedValueInr),
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryStatCard(
                        title = "Total Dispatched",
                        value = summary.totalDispatchedQty.toString(),
                        subtitle = "${"%.1f".format(summary.fulfillmentPercent)}% fulfilled" +
                            if (summary.totalCourierChargesInr > 0.0) " • Courier ${formatInr(summary.totalCourierChargesInr)}" else "",
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        enabled = canExport,
                        onClick = {
                            ReportExporter.exportPdf(
                                context, summary, filters.periodFilter, filters.groupBy
                            ).fold(
                                onSuccess = { uri ->
                                    ReportExporter.shareExportedFile(
                                        context, uri, "application/pdf", "Share Crochet Craft PDF Report"
                                    )
                                },
                                onFailure = { onFeedback(it.localizedMessage ?: "PDF export failed") }
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("export_pdf_button"),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Export PDF",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    OutlinedButton(
                        enabled = canExport,
                        onClick = {
                            ReportExporter.exportCsv(
                                context, summary, filters.periodFilter, filters.groupBy
                            ).fold(
                                onSuccess = { uri ->
                                    ReportExporter.shareExportedFile(
                                        context, uri, "text/csv", "Share Crochet Craft Excel CSV Report"
                                    )
                                },
                                onFailure = { onFeedback(it.localizedMessage ?: "CSV export failed") }
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("export_excel_button"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SuccessGreen),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.TableView, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Export Excel",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            item {
                ArtisanCompletionTimeChartCard(
                    metrics = summary.artisanCompletionTimes,
                    overallAvgDays = summary.overallAvgCompletionDays
                )
            }

            if (summary.rows.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No Data In Selected Period",
                        subtitle = "Create orders, assign them to artisans, and record dispatches to view comparative bar charts and tables."
                    )
                }
            } else {
                item {
                    OrderedVsDispatchedChartCard(rows = summary.rows)
                }

                item {
                    FulfillmentTrendLineChartCard(rows = summary.rows)
                }

                item {
                    ReportDataTableCard(
                        groupLabel = filters.groupBy.label.removeSuffix("-wise"),
                        rows = summary.rows
                    )
                }
            }
        }
    }

    if (showCustomRangeDialog) {
        CustomDateRangeDialog(
            initialStart = summary.periodStartMillis,
            initialEnd = summary.periodEndMillis,
            onApply = { start, end ->
                showCustomRangeDialog = false
                onSelectCustomRange(start, end)
            },
            onDismiss = { showCustomRangeDialog = false }
        )
    }
}

@Composable
private fun SummaryStatCard(
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontFamily = JetBrainsMonoFontFamily,
                color = accent
            )
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ArtisanCompletionTimeChartCard(
    metrics: List<ArtisanCompletionMetric>,
    overallAvgDays: Double
) {
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
    val fastestColor = SuccessGreen
    val standardColor = MaterialTheme.colorScheme.primary
    val slowestColor = MaterialTheme.colorScheme.tertiary

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier.testTag("artisan_completion_time_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Avg Toy Completion Time per Artisan",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Days from order placement to dispatch completion",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (metrics.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "Avg ${"%.1f".format(overallAvgDays)}d",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (metrics.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No completed dispatches in this period yet. Record a dispatch against assigned artisan orders to compare average completion days per artisan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                val maxDays = (metrics.maxOfOrNull { it.averageCompletionDays } ?: 1.0).coerceAtLeast(1.0)
                val minAvg = metrics.minOfOrNull { it.averageCompletionDays } ?: 0.0
                val maxAvg = metrics.maxOfOrNull { it.averageCompletionDays } ?: 0.0

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot(color = fastestColor, label = "Fastest")
                    LegendDot(color = standardColor, label = "Standard")
                    if (metrics.size > 2 && maxAvg > minAvg) {
                        LegendDot(color = slowestColor, label = "Longest")
                    }
                }

                // Vertical Comparison Bar Chart with Y-axis day labels
                val chartBarHeight = 140.dp
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("completion_time_bar_chart"),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier
                            .height(chartBarHeight + 22.dp)
                            .padding(end = 8.dp, top = 16.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "${"%.1f".format(maxDays)}d",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${"%.1f".format(maxDays / 2.0)}d",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "0d",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .let { mod ->
                                if (metrics.size > 5) mod.horizontalScroll(rememberScrollState()) else mod
                            }
                    ) {
                        val barTrackModifier = if (metrics.size > 5) Modifier.width((metrics.size * 76).dp) else Modifier.fillMaxWidth()
                        Box(modifier = barTrackModifier) {
                            Canvas(
                                modifier = Modifier
                                    .matchParentSize()
                                    .padding(top = 20.dp, bottom = 56.dp)
                            ) {
                                for (i in 0..2) {
                                    val y = size.height * i / 2f
                                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                metrics.forEach { metric ->
                                    val fraction = (metric.averageCompletionDays / maxDays).toFloat().coerceIn(0.06f, 1f)
                                    val barColor = when {
                                        metric.averageCompletionDays <= minAvg -> fastestColor
                                        metrics.size > 2 && metric.averageCompletionDays >= maxAvg -> slowestColor
                                        else -> standardColor
                                    }
                                    Column(
                                        modifier = if (metrics.size > 5) Modifier.width(72.dp) else Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Bottom
                                    ) {
                                        Box(
                                            modifier = Modifier.height(chartBarHeight + 20.dp),
                                            contentAlignment = Alignment.BottomCenter
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Bottom
                                            ) {
                                                Text(
                                                    text = "${"%.1f".format(metric.averageCompletionDays)}d",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    color = barColor
                                                )
                                                Spacer(Modifier.height(2.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .width(26.dp)
                                                        .height((chartBarHeight.value * fraction).dp.coerceAtLeast(8.dp))
                                                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                                        .background(barColor)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = metric.artisanName,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 10.sp,
                                            lineHeight = 13.sp,
                                            textAlign = TextAlign.Center,
                                            maxLines = 4,
                                            softWrap = true,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .height(50.dp)
                                                .padding(horizontal = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                Row(modifier = Modifier.fillMaxWidth()) {
                    Text("Artisan", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.7f))
                    Text("Toys", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.7f))
                    Text("Avg Days", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.9f))
                    Text("Range", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.0f))
                }
                metrics.forEach { metric ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = metric.artisanName,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 3,
                            softWrap = true,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1.7f)
                        )
                        Text(
                            text = "${metric.completedToysQty}",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            modifier = Modifier.weight(0.7f)
                        )
                        Text(
                            text = "${"%.1f".format(metric.averageCompletionDays)} d",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = if (metric.averageCompletionDays <= minAvg) fastestColor else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(0.9f)
                        )
                        Text(
                            text = "${"%.1f".format(metric.fastestDays)}–${"%.1f".format(metric.slowestDays)}d",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1.0f)
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                }
            }
        }
    }
}

@Composable
private fun OrderedVsDispatchedChartCard(rows: List<ReportRow>) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val visibleRows = rows.take(8)
    val maxVal = (visibleRows.maxOfOrNull { maxOf(it.orderedQty, it.dispatchedQty) } ?: 1L).coerceAtLeast(1L)
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    val orderedColor = MaterialTheme.colorScheme.primary
    val dispatchedColor = MaterialTheme.colorScheme.secondary
    val totalOrdered = visibleRows.sumOf { it.orderedQty }
    val totalDispatched = visibleRows.sumOf { it.dispatchedQty }
    val fulfillmentPct = if (totalOrdered > 0) ((totalDispatched * 100.0) / totalOrdered) else 0.0
    val chartHeight = 150.dp

    CollapsibleSectionCapsule(
        title = "Ordered vs Dispatched",
        subtitle = if (rows.size > 8) "Top 8 of ${rows.size} groups" else "${rows.size} group(s) compared",
        icon = Icons.Default.BarChart,
        expanded = expanded,
        onToggle = { expanded = !expanded },
        headerTestTag = "ordered_vs_dispatched_header",
        badgeText = "${"%.0f".format(fulfillmentPct)}%",
        modifier = Modifier.testTag("report_bar_chart_card")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = orderedColor.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, orderedColor.copy(alpha = 0.35f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(orderedColor)
                            )
                            Text(
                                text = "Ordered",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = orderedColor
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = dispatchedColor.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, dispatchedColor.copy(alpha = 0.35f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(dispatchedColor)
                            )
                            Text(
                                text = "Dispatched",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = dispatchedColor
                            )
                        }
                    }
                }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bar_chart_plot_area"),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier
                        .height(chartHeight + 22.dp)
                        .padding(end = 8.dp, top = 16.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "$maxVal",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${(maxVal * 2) / 3}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${maxVal / 3}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "0",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .let { mod ->
                            if (visibleRows.size > 4) mod.horizontalScroll(rememberScrollState()) else mod
                        }
                ) {
                    val trackModifier = if (visibleRows.size > 4) {
                        Modifier.width((visibleRows.size * 84).dp)
                    } else {
                        Modifier.fillMaxWidth()
                    }

                    Box(modifier = trackModifier) {
                        Canvas(
                            modifier = Modifier
                                .matchParentSize()
                                .padding(top = 22.dp, bottom = 64.dp)
                        ) {
                            for (i in 0..3) {
                                val y = size.height * i / 3f
                                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            visibleRows.forEach { row ->
                                val orderedFraction = (row.orderedQty.toFloat() / maxVal.toFloat()).coerceIn(0.04f, 1f)
                                val dispatchedFraction = (row.dispatchedQty.toFloat() / maxVal.toFloat()).coerceIn(0.04f, 1f)

                                Column(
                                    modifier = if (visibleRows.size > 4) Modifier.width(82.dp) else Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom
                                ) {
                                    Box(
                                        modifier = Modifier.height(chartHeight + 22.dp),
                                        contentAlignment = Alignment.BottomCenter
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.Bottom
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Bottom
                                            ) {
                                                Text(
                                                    text = "${row.orderedQty}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.sp,
                                                    color = orderedColor
                                                )
                                                Spacer(Modifier.height(3.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .width(18.dp)
                                                        .height((chartHeight.value * orderedFraction).dp.coerceAtLeast(6.dp))
                                                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                                        .background(orderedColor)
                                                )
                                            }

                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Bottom
                                            ) {
                                                Text(
                                                    text = "${row.dispatchedQty}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.sp,
                                                    color = dispatchedColor
                                                )
                                                Spacer(Modifier.height(3.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .width(18.dp)
                                                        .height((chartHeight.value * dispatchedFraction).dp.coerceAtLeast(6.dp))
                                                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                                        .background(dispatchedColor)
                                                )
                                            }
                                        }
                                    }

                                    Spacer(Modifier.height(6.dp))

                                    Text(
                                        text = row.groupName,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.5.sp,
                                        lineHeight = 13.sp,
                                        textAlign = TextAlign.Center,
                                        maxLines = 3,
                                        softWrap = true,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .height(36.dp)
                                            .padding(horizontal = 2.dp)
                                    )

                                    Spacer(Modifier.height(2.dp))

                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = if (row.fulfillmentPercent >= 100f) {
                                            SuccessGreen.copy(alpha = 0.15f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        }
                                    ) {
                                        Text(
                                            text = "${row.fulfillmentPercent.toInt()}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (row.fulfillmentPercent >= 100f) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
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
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Total Ordered",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$totalOrdered pcs",
                                style = MaterialTheme.typography.bodyMedium,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = orderedColor
                            )
                        }

                        Column {
                            Text(
                                text = "Total Dispatched",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$totalDispatched pcs",
                                style = MaterialTheme.typography.bodyMedium,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = dispatchedColor
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (totalOrdered > 0 && totalDispatched >= totalOrdered) {
                            SuccessGreen.copy(alpha = 0.18f)
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        }
                    ) {
                        val fulfillmentPct = if (totalOrdered > 0) ((totalDispatched * 100.0) / totalOrdered) else 0.0
                        Text(
                            text = "${"%.1f".format(fulfillmentPct)}% Fulfilled",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = if (totalOrdered > 0 && totalDispatched >= totalOrdered) SuccessGreen else MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FulfillmentTrendLineChartCard(rows: List<ReportRow>) {
    val visibleRows = rows.take(8)
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
    val lineColor = MaterialTheme.colorScheme.primary
    val dotColor = MaterialTheme.colorScheme.secondary

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Fulfillment Rate % (Line Chart)", style = MaterialTheme.typography.titleMedium)

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
            ) {
                val count = visibleRows.size
                val bottomY = size.height - 12f
                val usableHeight = size.height - 24f

                for (i in 0..2) {
                    val y = bottomY - (usableHeight * i / 2f)
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                }

                if (count >= 1) {
                    val path = Path()
                    val stepX = if (count == 1) 0f else (size.width - 32f) / (count - 1)
                    visibleRows.forEachIndexed { idx, row ->
                        val x = if (count == 1) size.width / 2f else 16f + idx * stepX
                        val y = bottomY - (row.fulfillmentPercent / 100f).coerceIn(0f, 1f) * usableHeight
                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    if (count > 1) {
                        drawPath(path = path, color = lineColor, style = Stroke(width = 5f))
                    }
                    visibleRows.forEachIndexed { idx, row ->
                        val x = if (count == 1) size.width / 2f else 16f + idx * stepX
                        val y = bottomY - (row.fulfillmentPercent / 100f).coerceIn(0f, 1f) * usableHeight
                        drawCircle(color = dotColor, radius = 8f, center = Offset(x, y))
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportDataTableCard(groupLabel: String, rows: List<ReportRow>) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    CollapsibleSectionCapsule(
        title = "Breakdown Table",
        subtitle = "$groupLabel-wise ordered, dispatched & pending counts",
        icon = Icons.Default.TableView,
        expanded = expanded,
        onToggle = { expanded = !expanded },
        headerTestTag = "breakdown_table_header",
        badgeText = "${rows.size} rows",
        modifier = Modifier.testTag("report_breakdown_table_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(groupLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.8f))
                    Text("Ord", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(0.8f))
                    Text("Disp", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(0.8f))
                    Text("Bal", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(0.8f))
                    Text("%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(0.8f))
                }
            }

            rows.forEachIndexed { idx, row ->
                val rowBg = if (idx % 2 == 1) {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.24f)
                } else {
                    Color.Transparent
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(rowBg)
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = row.groupName,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        maxLines = 3,
                        softWrap = true,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1.8f)
                    )
                    Text(
                        text = row.orderedQty.toString(),
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.8f)
                    )
                    Text(
                        text = row.dispatchedQty.toString(),
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.8f)
                    )
                    Text(
                        text = row.pendingQty.toString(),
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.8f)
                    )
                    Text(
                        text = "${row.fulfillmentPercent.toInt()}%",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = if (row.fulfillmentPercent >= 100f) SuccessGreen else MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.8f)
                    )
                }
                if (idx < rows.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(10.dp).background(color, RoundedCornerShape(3.dp)))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun CustomDateRangeDialog(
    initialStart: Long,
    initialEnd: Long,
    onApply: (Long, Long) -> Unit,
    onDismiss: () -> Unit
) {
    var startMillis by remember { mutableStateOf(initialStart) }
    var endMillis by remember { mutableStateOf(initialEnd) }
    val invalid = endMillis < startMillis

    AppFormDialog(
        onDismissRequest = onDismiss,
        title = "Custom Date Range",
        compact = true,
        confirmButton = {
            Button(
                enabled = !invalid,
                onClick = { onApply(startMillis, endMillis) }
            ) {
                Text("Apply")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    ) {
        DatePickerField(
            label = "Start Date",
            selectedMillis = startMillis,
            onDateSelected = { startMillis = it },
            compact = true
        )
        DatePickerField(
            label = "End Date",
            selectedMillis = endMillis,
            onDateSelected = { endMillis = it },
            errorMessage = if (invalid) "End date must be on or after start date" else null,
            compact = true
        )
    }
}
