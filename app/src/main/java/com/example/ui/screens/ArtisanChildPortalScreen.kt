package com.example.ui.screens

import android.content.Intent
import android.net.Uri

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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Update
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.Artisan
import com.example.model.ArtisanAssignment
import com.example.model.ArtisanPaymentCollection
import com.example.model.ArtisanProgressEvent
import com.example.model.ArtisanScheduleConfig
import com.example.model.AssignmentFinancialStatus
import com.example.model.CollectionVerificationStatus
import com.example.model.DispatchCalendarEngine
import com.example.model.DispatchReminder
import com.example.model.HtOfficePayment
import com.example.model.HtOfficePaymentUtils
import com.example.model.PaymentMode
import com.example.model.ProgressEventStatus
import com.example.model.Toy
import com.example.model.ToyOrder
import com.example.model.Validators
import com.example.model.currentLocalDaytimeGreeting
import com.example.model.formatDate
import com.example.model.formatInr
import com.example.model.startOfDayMillis
import com.example.ui.components.ActiveDispatchRemindersCard
import com.example.ui.components.AppFormDialog
import com.example.ui.components.BrandAttributionTagline
import com.example.ui.components.CompactFormTextField
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ReadOnlyDispatchCalendarCard
import com.example.ui.components.bringIntoViewOnIme
import com.example.ui.components.rememberSyncedPhotoModel
import com.example.ui.theme.CoralWarm
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.model.BirthdayWishEngine
import com.example.ui.components.BirthdayWishDialog
import com.example.ui.components.ChildBirthdayBanner
import com.example.ui.components.OtherUsersBirthdayBanner
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.delay

private enum class ChildDashboardSection(val label: String) {
    ALL("Overview"),
    SCHEDULE("Calendar"),
    ORDERS("Orders"),
    ACTIVITY("Payments & Log")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ArtisanChildPortalScreen(
    artisanId: String,
    artisanName: String,
    artisanProfile: Artisan?,
    adminName: String = "Admin",
    fellowBirthdayArtisans: List<Artisan> = emptyList(),
    linkCode: String,
    isPreviewMode: Boolean,
    isOnline: Boolean,
    isSubmitting: Boolean,
    toys: List<Toy>,
    assignments: List<ArtisanAssignment>,
    collections: List<ArtisanPaymentCollection>,
    progressEvents: List<ArtisanProgressEvent>,
    dispatchReminders: List<DispatchReminder> = emptyList(),
    htOfficePayments: List<HtOfficePayment> = emptyList(),
    ordersById: Map<String, ToyOrder> = emptyMap(),
    scheduleConfig: ArtisanScheduleConfig = ArtisanScheduleConfig(),
    shownPopupSlotsToday: Set<Int> = emptySet(),
    onSubmitCollection: (
        assignment: ArtisanAssignment,
        amount: Double,
        dateMillis: Long,
        mode: PaymentMode,
        remarks: String,
        onDone: () -> Unit
    ) -> Unit,
    onSubmitProgress: (
        assignment: ArtisanAssignment,
        qtyCompletedDelta: Long,
        note: String,
        onDone: () -> Unit
    ) -> Unit,
    onDisconnectOrExitPreview: () -> Unit
) {
    val financialSummary = remember(artisanId, assignments, collections, toys) {
        Validators.computeArtisanFinancialSummary(
            artisanId = artisanId,
            assignments = assignments,
            collections = collections,
            toys = toys
        )
    }
    val toyById = remember(toys) { toys.associateBy { it.id } }
    val nowMillis = remember(assignments, dispatchReminders) { System.currentTimeMillis() }
    val todayStart = remember(nowMillis) { startOfDayMillis(nowMillis) }
    val calendarItems = remember(assignments, dispatchReminders, ordersById, scheduleConfig.defaultLeadTimeDays, nowMillis) {
        DispatchCalendarEngine.buildCalendarItems(
            assignments = assignments,
            reminders = dispatchReminders,
            ordersById = ordersById,
            defaultLeadTimeDays = scheduleConfig.defaultLeadTimeDays,
            nowMillis = nowMillis
        )
    }
    val activeReminders = remember(assignments, dispatchReminders, ordersById, scheduleConfig.defaultLeadTimeDays, nowMillis) {
        DispatchCalendarEngine.buildActiveReminders(
            assignments = assignments,
            reminders = dispatchReminders,
            ordersById = ordersById,
            defaultLeadTimeDays = scheduleConfig.defaultLeadTimeDays,
            nowMillis = nowMillis
        )
    }
    val dispatchDateByAssignmentId = remember(calendarItems) {
        calendarItems.associate { it.assignmentId to it.dispatchDateMillis }
    }

    val totalAssignedQty = remember(assignments) { assignments.sumOf { it.qtyAssigned } }
    val totalCompletedQty = remember(assignments) { assignments.sumOf { it.completedQty } }
    val totalPendingQty = remember(assignments) { assignments.sumOf { it.pendingBalanceQty } }
    val productionProgress = if (totalAssignedQty > 0L) {
        (totalCompletedQty.toFloat() / totalAssignedQty.toFloat()).coerceIn(0f, 1f)
    } else 0f

    var selectedSection by remember { mutableStateOf(ChildDashboardSection.ALL) }
    var collectTarget by remember { mutableStateOf<AssignmentFinancialStatus?>(null) }
    var progressTarget by remember { mutableStateOf<ArtisanAssignment?>(null) }
    var wishTargetArtisan by remember { mutableStateOf<Artisan?>(null) }
    var showUnpairConfirm by remember { mutableStateOf(false) }

    var currentDayKey by remember { mutableStateOf(DispatchCalendarEngine.formatLocalDateKey()) }
    var daytimeGreeting by remember { mutableStateOf(currentLocalDaytimeGreeting()) }
    LaunchedEffect(Unit) {
        while (true) {
            val latest = DispatchCalendarEngine.formatLocalDateKey()
            if (latest != currentDayKey) currentDayKey = latest
            val latestGreeting = currentLocalDaytimeGreeting()
            if (latestGreeting != daytimeGreeting) daytimeGreeting = latestGreeting
            delay(30_000L)
        }
    }

    val isOwnBirthdayToday = remember(artisanProfile, currentDayKey) {
        artisanProfile != null && BirthdayWishEngine.isBirthdayToday(artisanProfile.dobMillis)
    }
    val otherBirthdayArtisansToday = remember(fellowBirthdayArtisans, artisanId, currentDayKey) {
        BirthdayWishEngine.otherBirthdayArtisansToday(
            artisans = fellowBirthdayArtisans,
            excludeArtisanId = artisanId
        )
    }

    val displayName = artisanProfile?.artisanName?.ifBlank { null } ?: artisanName.ifBlank { "Artisan" }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Artisan Profile Banner
            item(key = "child_hero_banner") {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    border = BorderStroke(1.3.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            AsyncImage(
                                model = R.drawable.img_hero_workshop,
                                contentDescription = "Handmade crochet workspace",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(148.dp)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentScale = ContentScale.Crop
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(148.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.Black.copy(alpha = 0.22f),
                                                Color.Black.copy(alpha = 0.78f)
                                            )
                                        )
                                    )
                            )

                            // Top Status Badges + Exit/Unpair Button
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                    .align(Alignment.TopCenter),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (isOnline) {
                                        SuccessGreen.copy(alpha = 0.9f)
                                    } else {
                                        WarningAmber.copy(alpha = 0.92f)
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isOnline) Icons.Default.CloudDone else Icons.Default.CloudOff,
                                            contentDescription = null,
                                            tint = if (isOnline) Color.White else Color(0xFF1F2937),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = if (isOnline) "Live Sync Active" else "Offline Queue",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isOnline) Color.White else Color(0xFF1F2937)
                                        )
                                    }
                                }

                                Surface(
                                    onClick = {
                                        if (isPreviewMode) {
                                            onDisconnectOrExitPreview()
                                        } else {
                                            showUnpairConfirm = true
                                        }
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.Black.copy(alpha = 0.55f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag("child_exit_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.LinkOff,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = if (isPreviewMode) "Exit Preview" else "Unpair",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }

                            // Bottom Greeting & Avatar
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomStart)
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (!artisanProfile?.photoUri.isNullOrBlank()) {
                                    val avatarModel = rememberSyncedPhotoModel(artisanProfile?.photoUri)
                                    AsyncImage(
                                        model = avatarModel,
                                        contentDescription = displayName,
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(CircleShape)
                                            .border(2.dp, Color.White, CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                            .border(2.dp, Color.White, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = displayName.take(2).uppercase(),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "$daytimeGreeting, $displayName",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = buildString {
                                            append(if (isPreviewMode) "Artisan Portal Preview" else "Paired Artisan Workspace")
                                            if (linkCode.isNotBlank()) append(" • $linkCode")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = Color.White.copy(alpha = 0.88f)
                                    )
                                }
                            }
                        }

                        // Production Progress Strip inside Hero Card
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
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
                                        imageVector = Icons.Default.Inventory2,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Craft Production Progress",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "${(productionProgress * 100f).toInt()}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                progress = { productionProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                color = if (totalPendingQty == 0L && totalAssignedQty > 0L) SuccessGreen else MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "$totalCompletedQty of $totalAssignedQty pcs completed",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "$totalPendingQty pcs pending",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = if (totalPendingQty > 0L) CoralWarm else SuccessGreen,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${financialSummary.perOrder.size} assigned ${if (financialSummary.perOrder.size == 1) "order" else "orders"}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                val context = LocalContext.current
                                OutlinedButton(
                                    onClick = {
                                        val intent = Intent(
                                            Intent.ACTION_VIEW,
                                            Uri.parse("https://docs.google.com/forms/d/e/1FAIpQLSe-8Ec59IfoY-2qt5mRc8QmB_nrBCpBuIGdRSuIEaGJ_TTD4Q/viewform")
                                        )
                                        context.startActivity(intent)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.padding(start = 8.dp)
                                ) {
                                    Text(
                                        text = "Payment\nHelp",
                                        style = MaterialTheme.typography.labelMedium,
                                        textAlign = TextAlign.Center,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            val birthdayArtisan = artisanProfile
            if (isOwnBirthdayToday && birthdayArtisan != null) {
                item(key = "child_birthday_banner") {
                    ChildBirthdayBanner(
                        artisan = birthdayArtisan,
                        adminName = adminName
                    )
                }
            }

            if (otherBirthdayArtisansToday.isNotEmpty()) {
                item(key = "child_other_users_birthday_banner") {
                    OtherUsersBirthdayBanner(
                        birthdayArtisans = otherBirthdayArtisansToday,
                        adminName = adminName,
                        onOpenWishDialog = { wishTargetArtisan = it }
                    )
                }
            }

            // 2x2 Financial KPI Grid
            item(key = "child_kpi_grid") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ChildMetricTile(
                            label = "Material Cost",
                            value = formatInr(financialSummary.totalAssignedMaterialCost),
                            subtitle = "${financialSummary.perOrder.size} assigned",
                            icon = Icons.Default.AccountBalanceWallet,
                            accent = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        ChildMetricTile(
                            label = "Verified Paid",
                            value = formatInr(financialSummary.totalPaid),
                            subtitle = "${collections.count { it.verificationStatusEnum == CollectionVerificationStatus.VERIFIED }} approved",
                            icon = Icons.Default.Verified,
                            accent = SuccessGreen,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ChildMetricTile(
                            label = "Pending Verify",
                            value = formatInr(financialSummary.totalPendingVerification),
                            subtitle = "${collections.count { it.verificationStatusEnum == CollectionVerificationStatus.PENDING_VERIFICATION }} awaiting",
                            icon = Icons.Default.Schedule,
                            accent = WarningAmber,
                            modifier = Modifier.weight(1f)
                        )
                        ChildMetricTile(
                            label = "To Collect",
                            value = formatInr(financialSummary.totalUnpaidToCollect),
                            subtitle = if (financialSummary.totalUnpaidToCollect > 0.0) "Balance due" else "All settled",
                            icon = Icons.Default.Payments,
                            accent = if (financialSummary.totalUnpaidToCollect > 0.0) CoralWarm else SuccessGreen,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Section Filter Bar
            item(key = "child_section_chips") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ChildDashboardSection.entries.forEach { section ->
                        val countBadge = when (section) {
                            ChildDashboardSection.ALL -> null
                            ChildDashboardSection.SCHEDULE -> activeReminders.size.takeIf { it > 0 }
                            ChildDashboardSection.ORDERS -> financialSummary.perOrder.size.takeIf { it > 0 }
                            ChildDashboardSection.ACTIVITY -> (collections.size + progressEvents.size).takeIf { it > 0 }
                        }
                        val label = if (countBadge != null) "${section.label} ($countBadge)" else section.label
                        FilterChip(
                            selected = selectedSection == section,
                            onClick = { selectedSection = section },
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selectedSection == section) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("child_filter_${section.name.lowercase()}")
                        )
                    }
                }
            }

            // Read-Only Dispatch Calendar & Active Reminders
            if (selectedSection == ChildDashboardSection.ALL || selectedSection == ChildDashboardSection.SCHEDULE) {
                item(key = "child_dispatch_calendar") {
                    ReadOnlyDispatchCalendarCard(
                        calendarItems = calendarItems,
                        nowMillis = nowMillis
                    )
                }

                item(key = "child_active_reminders") {
                    ActiveDispatchRemindersCard(
                        activeReminders = activeReminders,
                        scheduleConfig = scheduleConfig,
                        shownSlotsToday = shownPopupSlotsToday,
                        nowMillis = nowMillis
                    )
                }
            }

            // Assigned Orders Section (Collapsible Capsule, default false)
            if (selectedSection == ChildDashboardSection.ALL || selectedSection == ChildDashboardSection.ORDERS) {
                item(key = "child_assigned_orders_capsule") {
                    ChildAssignedOrdersCapsule(
                        perOrder = financialSummary.perOrder,
                        totalPendingQty = totalPendingQty,
                        toys = toys,
                        toyById = toyById,
                        dispatchDateByAssignmentId = dispatchDateByAssignmentId,
                        todayStartMillis = todayStart,
                        onUpdateProgress = { progressTarget = it },
                        onSubmitPayment = { collectTarget = it }
                    )
                }

                item(key = "child_ht_office_payments_capsule") {
                    HtOfficeReceivedCapsule(
                        payments = htOfficePayments
                    )
                }
            }

            // Payments & Progress Log Section
            if (selectedSection == ChildDashboardSection.ALL || selectedSection == ChildDashboardSection.ACTIVITY) {
                if (collections.isNotEmpty() || selectedSection == ChildDashboardSection.ACTIVITY) {
                    item(key = "child_collections_header") {
                        ChildSectionHeader(
                            icon = Icons.Default.Payments,
                            title = "Payment Submissions & Verification",
                            count = collections.size,
                            accent = SuccessGreen
                        )
                    }
                    if (collections.isEmpty()) {
                        item(key = "child_collections_empty") {
                            EmptyStateCard(
                                title = "No Payment Submissions Yet",
                                subtitle = "Use 'Submit Pay' on any order above to record your payment for Admin verification."
                            )
                        }
                    } else {
                        items(collections.take(10), key = { "col_${it.id}" }) { col ->
                            ChildCollectionSubmissionCard(col = col)
                        }
                    }
                }

                if (progressEvents.isNotEmpty() || selectedSection == ChildDashboardSection.ACTIVITY) {
                    item(key = "child_progress_header") {
                        ChildSectionHeader(
                            icon = Icons.Default.History,
                            title = "Recent Progress Sync Log",
                            count = progressEvents.size,
                            accent = MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (progressEvents.isEmpty()) {
                        item(key = "child_progress_empty") {
                            EmptyStateCard(
                                title = "No Progress Updates Sent",
                                subtitle = "Tap 'Progress' on an order to notify the center when pieces are ready."
                            )
                        }
                    } else {
                        items(progressEvents.take(6), key = { "evt_${it.id}" }) { evt ->
                            ChildProgressLogCard(evt = evt)
                        }
                    }
                }
            }

            // Subtle Footer Info Note
            item(key = "child_footer_note") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Bundle photos and PDF receipts stay on the Mother Device; Toy photos sync automatically to the Artisan Dashboard.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            BrandAttributionTagline()
                        }
                    }
                }
            }
        }
    }

    collectTarget?.let { status ->
        ChildPaymentSubmissionDialog(
            status = status,
            isSubmitting = isSubmitting,
            onSubmit = { amount, dateMillis, mode, remarks ->
                onSubmitCollection(status.assignment, amount, dateMillis, mode, remarks) {
                    collectTarget = null
                }
            },
            onDismiss = { collectTarget = null }
        )
    }

    progressTarget?.let { assignment ->
        ChildProgressUpdateDialog(
            assignment = assignment,
            isSubmitting = isSubmitting,
            onSubmit = { qtyDelta, note ->
                onSubmitProgress(assignment, qtyDelta, note) {
                    progressTarget = null
                }
            },
            onDismiss = { progressTarget = null }
        )
    }

    if (showUnpairConfirm) {
        ConfirmationDialog(
            title = "Unpair Device",
            message = "Unpair this device from $displayName's Artisan Dashboard? You can re-link later using an active Artisan link code.",
            confirmLabel = "Unpair",
            isDestructive = true,
            onConfirm = {
                showUnpairConfirm = false
                onDisconnectOrExitPreview()
            },
            onDismiss = { showUnpairConfirm = false }
        )
    }

    wishTargetArtisan?.let { target ->
        BirthdayWishDialog(
            artisan = target,
            adminName = adminName,
            onDismiss = { wishTargetArtisan = null }
        )
    }
}

@Composable
private fun ChildSectionHeader(
    icon: ImageVector,
    title: String,
    count: Int,
    accent: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelMedium,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChildAssignedOrderCard(
    status: AssignmentFinancialStatus,
    toy: Toy?,
    dispatchDateMillis: Long,
    todayStartMillis: Long,
    onUpdateProgress: () -> Unit,
    onSubmitPayment: () -> Unit
) {
    val asg = status.assignment
    val progressRatio = if (asg.qtyAssigned > 0L) {
        (asg.completedQty.toFloat() / asg.qtyAssigned.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val dispatchStart = if (dispatchDateMillis > 0L) startOfDayMillis(dispatchDateMillis) else 0L
    val (statusLabel, statusColor) = when {
        asg.pendingBalanceQty == 0L -> "Completed" to SuccessGreen
        dispatchStart in 1L until todayStartMillis -> "Overdue" to CoralWarm
        dispatchStart == todayStartMillis -> "Due Today" to CoralWarm
        dispatchStart > 0L && (dispatchStart - todayStartMillis) <= 3L * 86_400_000L -> "Due Soon" to WarningAmber
        else -> "In Progress" to MaterialTheme.colorScheme.primary
    }
    val readableStatusText = readableAccentColor(statusColor)
    var expanded by rememberSaveable(asg.id) { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, statusColor.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("child_order_card_${asg.id}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Compact Header matching SavedCalculationCard with synced Toy Photo beside Toy Name & Order Placed
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val toyPhotoModel = rememberSyncedPhotoModel(toy?.photoUri, R.drawable.img_toy_placeholder)
                    val toyPlaceholder = painterResource(R.drawable.img_toy_placeholder)
                    AsyncImage(
                        model = toyPhotoModel,
                        contentDescription = asg.toyName,
                        placeholder = toyPlaceholder,
                        error = toyPlaceholder,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                                RoundedCornerShape(10.dp)
                            )
                            .testTag("child_order_toy_photo_${asg.id}"),
                        contentScale = ContentScale.Crop
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = asg.orderCode,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = statusColor.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = readableStatusText,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = asg.toyName,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "Toy Code: ${toy?.toyCode?.takeIf { it.isNotBlank() } ?: "—"}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("child_order_toy_code_${asg.id}")
                            )
                            Text(
                                text = "• Price: ${toy?.let { formatInr(it.price) } ?: "—"}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("child_order_toy_price_${asg.id}")
                            )
                        }
                        Text(
                            text = "${asg.completedQty}/${asg.qtyAssigned} pcs • Mat: ${formatInr(status.assignedMaterialCost)} • To Collect: ${formatInr(status.unpaidBalance)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            fontFamily = JetBrainsMonoFontFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("toggle_child_order_${asg.id}")
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Collapse ${asg.orderCode}" else "Expand ${asg.orderCode}",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))

            // Dates & Quantity Progress Bar
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Progress (${(progressRatio * 100f).toInt()}%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${asg.completedQty}/${asg.qtyAssigned} pcs",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = readableStatusText
                    )
                }
                LinearProgressIndicator(
                    progress = { progressRatio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(6.dp)),
                    color = statusColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.EventAvailable,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Assigned: ${formatDate(asg.artisanOrderDateMillis)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (dispatchDateMillis > 0L) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Dispatch: ${formatDate(dispatchDateMillis)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = readableStatusText
                            )
                        }
                    }
                }
            }

            // Toy Dimensions & Material Pills
            if (toy != null) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Straighten,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${toy.height}${toy.heightUnit} × ${toy.width}${toy.widthUnit}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    toy.materialsUsed.forEach { mat ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        ) {
                            Text(
                                text = "${mat.colourName} (${mat.gramsUsed}g)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Clean Financial Summary Capsule (Vertical Stack across Separate Lines)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Paid",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = formatInr(status.amountPaid),
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = SuccessGreen
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Pending Verify",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = formatInr(status.pendingVerificationAmount),
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = if (status.pendingVerificationAmount > 0.0) {
                                readableAccentColor(WarningAmber)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "To Collect",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = formatInr(status.unpaidBalance),
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = if (status.unpaidBalance > 0.0) CoralWarm else SuccessGreen
                        )
                    }
                }
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onUpdateProgress,
                    enabled = asg.pendingBalanceQty > 0L,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("child_progress_${asg.id}")
                ) {
                    Icon(Icons.Default.Update, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Progress", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                FilledTonalButton(
                    onClick = onSubmitPayment,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("child_submit_payment_${asg.id}")
                ) {
                    Icon(Icons.Default.CurrencyRupee, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Submit Pay", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
                }
            }
        }
    }
}

@Composable
private fun readableAccentColor(accent: Color): Color {
    val isLightSurface = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    return if (isLightSurface && accent == WarningAmber) Color(0xFFB45309) else accent
}

@Composable
private fun ChildCollectionSubmissionCard(col: ArtisanPaymentCollection) {
    val statusEnum = col.verificationStatusEnum
    val (badgeColor, statusIcon) = when (statusEnum) {
        CollectionVerificationStatus.VERIFIED -> SuccessGreen to Icons.Default.CheckCircle
        CollectionVerificationStatus.PENDING_VERIFICATION -> WarningAmber to Icons.Default.Schedule
        CollectionVerificationStatus.REJECTED -> MaterialTheme.colorScheme.error to Icons.Default.Cancel
    }
    val readableBadgeText = readableAccentColor(badgeColor)
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, badgeColor.copy(alpha = 0.52f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(badgeColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = statusIcon,
                    contentDescription = null,
                    tint = readableBadgeText,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "${col.orderCode} • ${formatInr(col.amount)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${col.paymentModeEnum.label} • ${formatDate(col.collectionDateMillis)}" +
                        if (col.remarks.isNotBlank()) " — ${col.remarks}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (col.verificationNote.isNotBlank()) {
                    Text(
                        text = "Admin Note: ${col.verificationNote}",
                        style = MaterialTheme.typography.labelSmall,
                        color = readableBadgeText,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = badgeColor.copy(alpha = 0.14f)
            ) {
                Text(
                    text = statusEnum.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = readableBadgeText,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun ChildProgressLogCard(evt: ArtisanProgressEvent) {
    val statusColor = when (evt.statusEnum) {
        ProgressEventStatus.ACKNOWLEDGED -> SuccessGreen
        ProgressEventStatus.PENDING_REVIEW -> WarningAmber
        ProgressEventStatus.DISMISSED -> MaterialTheme.colorScheme.error
    }
    val readableStatusText = readableAccentColor(statusColor)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, statusColor.copy(alpha = 0.5f)),
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(statusColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Update,
                    contentDescription = null,
                    tint = readableStatusText,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${evt.orderCode} • +${evt.qtyCompletedDelta} pcs ready",
                    style = MaterialTheme.typography.labelLarge,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = buildString {
                        append(evt.toyName)
                        append(" • ${formatDate(evt.reportedAtMillis)}")
                        if (evt.note.isNotBlank()) append(" — ${evt.note}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = statusColor.copy(alpha = 0.14f)
            ) {
                Text(
                    text = evt.statusEnum.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = readableStatusText,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun ChildMetricTile(
    label: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val readableAccent = readableAccentColor(accent)
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.3.dp, accent.copy(alpha = 0.55f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = readableAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                color = readableAccent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChildPaymentSubmissionDialog(
    status: AssignmentFinancialStatus,
    isSubmitting: Boolean,
    onSubmit: (amount: Double, dateMillis: Long, mode: PaymentMode, remarks: String) -> Unit,
    onDismiss: () -> Unit
) {
    val today = remember { startOfDayMillis(System.currentTimeMillis()) }
    var amountText by remember {
        mutableStateOf(if (status.unpaidBalance > 0.0) status.unpaidBalance.toString() else "")
    }
    var dateMillis by remember { mutableStateOf(today) }
    var paymentMode by remember { mutableStateOf(PaymentMode.UPI) }
    var remarks by remember { mutableStateOf("") }
    var showValidation by remember { mutableStateOf(false) }

    val focusManager = LocalFocusManager.current
    val amountErr = if (showValidation) Validators.validatePositiveDouble(amountText, "Payment Amount") else null

    AppFormDialog(
        onDismissRequest = onDismiss,
        title = "Submit Payment (Needs Admin Verification)",
        compact = true,
        confirmButton = {
            Button(
                enabled = !isSubmitting,
                onClick = {
                    showValidation = true
                    if (Validators.validatePositiveDouble(amountText, "Payment Amount") == null) {
                        onSubmit(amountText.trim().toDouble(), dateMillis, paymentMode, remarks.trim())
                    }
                },
                modifier = Modifier.testTag("submit_child_payment_button")
            ) {
                Text("Submit for Verification")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    ) {
                Text(
                    text = "${status.assignment.orderCode} • ${status.assignment.toyName}\nUnpaid Balance: ${formatInr(status.unpaidBalance)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                CompactFormTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = "Amount Paid (₹) *",
                    placeholder = "e.g. 250.00",
                    errorText = amountErr,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
                    inputModifier = Modifier.testTag("child_payment_amount_input")
                )
                DatePickerField(
                    label = "Payment Date *",
                    selectedMillis = dateMillis,
                    onDateSelected = { dateMillis = startOfDayMillis(it) },
                    compact = true
                )
                Text(
                    text = "Payment Mode *",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    PaymentMode.entries.forEach { mode ->
                        FilterChip(
                            selected = paymentMode == mode,
                            onClick = { paymentMode = mode },
                            label = { Text(mode.label) }
                        )
                    }
                }
                CompactFormTextField(
                    value = remarks,
                    onValueChange = { remarks = it.take(300) },
                    label = "UPI Ref / Remarks",
                    placeholder = "e.g. UPI Ref #482910",
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = WarningAmber.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.PendingActions, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(16.dp))
                        Text(
                            text = "This entry stays 'Pending Verification' until the Mother App Admin approves it.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
    }
}

@Composable
private fun ChildProgressUpdateDialog(
    assignment: ArtisanAssignment,
    isSubmitting: Boolean,
    onSubmit: (qtyDelta: Long, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    var qtyText by remember { mutableStateOf("1") }
    var note by remember { mutableStateOf("") }
    var showValidation by remember { mutableStateOf(false) }
    val pending = assignment.pendingBalanceQty
    val parsed = qtyText.trim().toLongOrNull()
    val qtyErr = if (showValidation) {
        when {
            parsed == null || parsed <= 0L -> "Enter completed pieces (>= 1)"
            parsed > pending -> "Exceeds remaining pending qty ($pending)"
            else -> null
        }
    } else null

    val focusManager = LocalFocusManager.current
    AppFormDialog(
        onDismissRequest = onDismiss,
        title = "Report Production Progress",
        compact = true,
        confirmButton = {
            Button(
                enabled = !isSubmitting,
                onClick = {
                    showValidation = true
                    val q = qtyText.trim().toLongOrNull()
                    if (q != null && q in 1L..pending) {
                        onSubmit(q, note.trim())
                    }
                },
                modifier = Modifier.testTag("submit_child_progress_button")
            ) {
                Text("Queue Update")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    ) {
                Text(
                    text = "${assignment.orderCode} • ${assignment.toyName}\nRemaining Pending: $pending pcs",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                CompactFormTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it.filter(Char::isDigit) },
                    label = "Pieces Ready Now *",
                    placeholder = "e.g. 5",
                    errorText = qtyErr,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
                    inputModifier = Modifier.testTag("child_progress_qty_input")
                )
                CompactFormTextField(
                    value = note,
                    onValueChange = { note = it.take(300) },
                    label = "Note for Foundation Center",
                    placeholder = "e.g. Ready for pickup tomorrow",
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
                )
    }
}

@Composable
fun PairChildDeviceDialog(
    isSubmitting: Boolean,
    onPairWithCode: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var code by remember { mutableStateOf("") }
    var showValidation by remember { mutableStateOf(false) }
    val cleanCode = code.trim().uppercase()
    val codeErr = if (showValidation && !cleanCode.matches(Regex("^CC[A-Z0-9]{6,10}$"))) {
        "Enter valid Mother Link Code (e.g. CC4K9M2P)"
    } else null

    AppFormDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Link, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = "Pair as Artisan Child Device",
        compact = true,
        confirmButton = {
            Button(
                enabled = !isSubmitting,
                onClick = {
                    showValidation = true
                    if (cleanCode.matches(Regex("^CC[A-Z0-9]{6,10}$"))) {
                        onPairWithCode(cleanCode)
                    }
                },
                modifier = Modifier.testTag("confirm_pair_child_button")
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Pair Device")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    ) {
                Text(
                    text = "Enter the Link Code generated by your foundation Admin on the Mother App. Your device will sync only your assigned orders, material breakdowns, and payment status.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val focusManager = LocalFocusManager.current
                CompactFormTextField(
                    value = code,
                    onValueChange = { code = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(12) },
                    label = "Artisan Link Code *",
                    placeholder = "e.g. CC4K9M2P",
                    errorText = codeErr,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            showValidation = true
                            if (cleanCode.matches(Regex("^CC[A-Z0-9]{6,10}$"))) {
                                focusManager.clearFocus()
                                onPairWithCode(cleanCode)
                            }
                        }
                    ),
                    inputModifier = Modifier.testTag("pair_child_code_input")
                )
    }
}

@Composable
private fun ChildAssignedOrdersCapsule(
    perOrder: List<AssignmentFinancialStatus>,
    totalPendingQty: Long,
    toys: List<Toy>,
    toyById: Map<String, Toy>,
    dispatchDateByAssignmentId: Map<String, Long>,
    todayStartMillis: Long,
    onUpdateProgress: (ArtisanAssignment) -> Unit,
    onSubmitPayment: (AssignmentFinancialStatus) -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val secondaryAccent = MaterialTheme.colorScheme.secondary

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.4.dp, secondaryAccent.copy(alpha = 0.58f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("child_assigned_orders_capsule")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 56.dp)
                    .clickable { expanded = !expanded }
                    .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
                    .testTag("child_assigned_orders_capsule_header"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(secondaryAccent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShoppingBag,
                            contentDescription = null,
                            tint = secondaryAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "My Assigned Orders",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${perOrder.size} ${if (perOrder.size == 1) "order" else "orders"} • $totalPendingQty pcs pending",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (totalPendingQty > 0L) secondaryAccent else SuccessGreen
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = secondaryAccent.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "${perOrder.size}",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = secondaryAccent,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                        )
                    }
                    IconButton(
                        onClick = { expanded = !expanded },
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("child_assigned_orders_capsule_toggle")
                    ) {
                        Icon(
                            imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (expanded) "Collapse My Assigned Orders" else "Expand My Assigned Orders",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                    if (perOrder.isEmpty()) {
                        EmptyStateCard(
                            title = "No Assigned Orders Yet",
                            subtitle = "Orders assigned to you on the Mother App will appear here automatically."
                        )
                    } else {
                        perOrder.forEach { status ->
                            val toy = toyById[status.assignment.toyId]
                                ?: toys.firstOrNull { it.toyName.equals(status.assignment.toyName, ignoreCase = true) }
                            val dispatchDate = dispatchDateByAssignmentId[status.assignment.id] ?: 0L
                            ChildAssignedOrderCard(
                                status = status,
                                toy = toy,
                                dispatchDateMillis = dispatchDate,
                                todayStartMillis = todayStartMillis,
                                onUpdateProgress = { onUpdateProgress(status.assignment) },
                                onSubmitPayment = { onSubmitPayment(status) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HtOfficeReceivedCapsule(
    payments: List<HtOfficePayment>
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val sortedPayments = remember(payments) {
        HtOfficePaymentUtils.sortDescending(payments)
    }
    val totalAmount = remember(sortedPayments) {
        sortedPayments.sumOf { it.amount }
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.4.dp, SuccessGreen.copy(alpha = 0.58f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("child_ht_office_capsule")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("child_ht_office_capsule_header"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(SuccessGreen.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountBalanceWallet,
                            contentDescription = null,
                            tint = SuccessGreen,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "Amount received from HT Office",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${sortedPayments.size} record(s) • Total ${formatInr(totalAmount)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (sortedPayments.isNotEmpty()) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("child_ht_office_capsule_toggle")
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Collapse Amount received from HT Office" else "Expand Amount received from HT Office",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    if (sortedPayments.isEmpty()) {
                        Text(
                            text = "No HT Office payments recorded for your Bank A/C yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "RefID",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Date",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1.2f)
                            )
                            Text(
                                text = "Amount",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        sortedPayments.forEach { item ->
                            val dateDisplay = item.paymentDateText.ifBlank {
                                if (item.paymentDateMillis > 0L) formatDate(item.paymentDateMillis) else "-"
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("child_ht_office_row_${item.refId}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = item.refId,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = dateDisplay,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1.2f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = formatInr(item.amount),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = SuccessGreen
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

