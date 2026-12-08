package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Update
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.Artisan
import com.example.model.ArtisanAssignment
import com.example.model.ArtisanPaymentCollection
import com.example.model.ArtisanProgressEvent
import com.example.model.BirthdayWishEngine
import com.example.model.CollectionVerificationStatus
import com.example.model.DispatchCalendarEngine
import com.example.model.OrderDispatch
import com.example.model.ProgressEventStatus
import com.example.model.Toy
import com.example.model.ToyOrder
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.model.currentLocalDaytimeGreeting
import com.example.model.formatDate
import com.example.model.formatInr
import com.example.ui.components.AppFormDialog
import com.example.ui.components.BirthdayCelebrationBanner
import com.example.ui.components.BirthdayWishDialog
import com.example.ui.components.CompactFormTextField
import com.example.ui.components.DawoodiBohraDateDisplayChip
import com.example.ui.components.OtherUsersBirthdayBanner
import com.example.ui.components.OtherUsersWarasBanner
import com.example.ui.components.WarasCelebrationBanner
import com.example.ui.components.WarasWishDialog
import com.example.ui.components.bringIntoViewOnIme
import com.example.ui.components.formatRecordedByLabel
import com.example.ui.theme.CoralWarm
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.delay

enum class AppTab(val label: String) {
    DASHBOARD("Dashboard"),
    TOYS("Toys"),
    MATERIAL_CALC("Material Calc"),
    ARTISANS("Artisans"),
    ORDERS("Orders"),
    DISPATCH("Dispatch"),
    REPORTS("Reports"),
    HT_OFFICE_PAYMENTS("HT Payment Received"),
    SETTINGS("Settings"),
    ACTIVATION_CODES("Activation Codes")
}

@Composable
fun DashboardScreen(
    userProfile: UserProfile?,
    effectiveRole: UserRole,
    toys: List<Toy>,
    artisans: List<Artisan>,
    orders: List<ToyOrder>,
    assignments: List<ArtisanAssignment>,
    dispatches: List<OrderDispatch>,
    collections: List<ArtisanPaymentCollection> = emptyList(),
    progressEvents: List<ArtisanProgressEvent> = emptyList(),
    usersById: Map<String, UserProfile> = emptyMap(),
    isSubmitting: Boolean = false,
    onVerifyCollection: (
        collection: ArtisanPaymentCollection,
        approve: Boolean,
        note: String,
        onDone: () -> Unit
    ) -> Unit = { _, _, _, done -> done() },
    onVerifyProgress: (event: ArtisanProgressEvent, approve: Boolean) -> Unit = { _, _ -> },
    onNavigateTab: (AppTab) -> Unit
) {
    val totalOrderedQty = orders.sumOf { it.quantity }
    val totalDispatchedQty = orders.sumOf { it.dispatchedQty }
    val pendingOrderBalance = (totalOrderedQty - totalDispatchedQty).coerceAtLeast(0L)
    val artisanPendingQty = assignments.sumOf { it.pendingBalanceQty }
    val fulfillmentRatio = if (totalOrderedQty > 0L) {
        (totalDispatchedQty.toFloat() / totalOrderedQty.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val (activeOrders, completedOrders) = remember(orders) {
        orders.partition { (it.quantity - it.dispatchedQty) > 0L }
    }
    var showAllActiveOrders by rememberSaveable { mutableStateOf(false) }
    var showAllRecentDispatches by rememberSaveable { mutableStateOf(false) }
    val pendingCollections = collections.filter {
        it.verificationStatusEnum == CollectionVerificationStatus.PENDING_VERIFICATION
    }
    val pendingProgress = progressEvents.filter {
        it.statusEnum == ProgressEventStatus.PENDING_REVIEW
    }
    var rejectingCollection by remember { mutableStateOf<ArtisanPaymentCollection?>(null) }
    var wishTargetArtisan by remember { mutableStateOf<Artisan?>(null) }
    var warasWishTargetArtisan by remember { mutableStateOf<Artisan?>(null) }
    var quickActionsExpanded by rememberSaveable { mutableStateOf(false) }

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

    val birthdayArtisansToday = remember(artisans, currentDayKey) {
        BirthdayWishEngine.birthdayArtisansToday(artisans)
    }
    val otherBirthdayArtisansToday = remember(artisans, currentDayKey, userProfile?.email) {
        BirthdayWishEngine.otherBirthdayArtisansToday(
            artisans = artisans,
            excludeEmail = userProfile?.email
        )
    }
    val birthdayAdminName = remember(userProfile, usersById, birthdayArtisansToday) {
        BirthdayWishEngine.resolveAdminDisplayName(userProfile, usersById, birthdayArtisansToday.firstOrNull())
    }
    val warasArtisansToday = remember(artisans, currentDayKey) {
        BirthdayWishEngine.warasArtisansToday(artisans)
    }
    val otherWarasArtisansToday = remember(artisans, currentDayKey, userProfile?.email) {
        BirthdayWishEngine.otherWarasArtisansToday(
            artisans = artisans,
            excludeEmail = userProfile?.email
        )
    }
    val warasAdminName = remember(userProfile, usersById, warasArtisansToday) {
        BirthdayWishEngine.resolveAdminDisplayName(userProfile, usersById, warasArtisansToday.firstOrNull())
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.48f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AsyncImage(
                            model = R.drawable.img_hero_workshop,
                            contentDescription = "Handmade crochet workshop",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(164.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(164.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Black.copy(alpha = 0.15f),
                                            Color.Black.copy(alpha = 0.68f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp)
                        ) {
                            Text(
                                text = "$daytimeGreeting, ${userProfile?.displayName?.ifBlank { "Studio Lead" } ?: "Studio Lead"}",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "${effectiveRole.displayName} • ${toys.size} Toys • ${artisans.size} Artisans",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }

            item(key = "dashboard_dawoodi_bohra_date_chip") {
                DawoodiBohraDateDisplayChip(
                    chipTestTag = "dashboard_dawoodi_bohra_date_chip",
                    dateTextTestTag = "dashboard_misri_date_text"
                )
            }

            if (effectiveRole == UserRole.ADMIN) {
                if (birthdayArtisansToday.isNotEmpty()) {
                    item(key = "dashboard_birthday_banner") {
                        BirthdayCelebrationBanner(
                            birthdayArtisans = birthdayArtisansToday,
                            adminName = birthdayAdminName,
                            onOpenWishDialog = { wishTargetArtisan = it }
                        )
                    }
                }
                if (warasArtisansToday.isNotEmpty()) {
                    item(key = "dashboard_waras_banner") {
                        WarasCelebrationBanner(
                            warasArtisans = warasArtisansToday,
                            adminName = warasAdminName,
                            onOpenWishDialog = { warasWishTargetArtisan = it }
                        )
                    }
                }
            } else {
                if (otherBirthdayArtisansToday.isNotEmpty()) {
                    item(key = "dashboard_other_users_birthday_banner") {
                        OtherUsersBirthdayBanner(
                            birthdayArtisans = otherBirthdayArtisansToday,
                            adminName = birthdayAdminName,
                            onOpenWishDialog = { wishTargetArtisan = it }
                        )
                    }
                }
                if (otherWarasArtisansToday.isNotEmpty()) {
                    item(key = "dashboard_other_users_waras_banner") {
                        OtherUsersWarasBanner(
                            warasArtisans = otherWarasArtisansToday,
                            adminName = warasAdminName,
                            onOpenWishDialog = { warasWishTargetArtisan = it }
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiCard(
                        title = "Total Ordered",
                        value = totalOrderedQty.toString(),
                        subtitle = "${orders.size} orders",
                        icon = Icons.Default.AddShoppingCart,
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Dispatched",
                        value = totalDispatchedQty.toString(),
                        subtitle = "${dispatches.size} bundles",
                        icon = Icons.Default.LocalShipping,
                        accent = SuccessGreen,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiCard(
                        title = "Pending Orders",
                        value = pendingOrderBalance.toString(),
                        subtitle = "$artisanPendingQty with artisans",
                        icon = Icons.Default.PendingActions,
                        accent = WarningAmber,
                        modifier = Modifier.weight(1f)
                    )
                    val activeArtisansCount = artisans.count { it.active }
                    KpiCard(
                        title = "Active Catalog",
                        value = "${toys.size} / $activeArtisansCount",
                        subtitle = "Toys / Active Artisans",
                        icon = Icons.Default.Inventory2,
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.3.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Overall Fulfillment", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${(fulfillmentRatio * 100f).toInt()}%",
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { fulfillmentRatio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(8.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Text(
                            text = "$totalDispatchedQty of $totalOrderedQty ordered dolls dispatched across foundation centers",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (pendingCollections.isNotEmpty() || pendingProgress.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.4.dp, WarningAmber.copy(alpha = 0.65f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                        modifier = Modifier.testTag("dashboard_child_sync_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Update,
                                        contentDescription = null,
                                        tint = WarningAmber
                                    )
                                    Text(
                                        text = "Artisan Child Sync Inbox",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                TextButton(onClick = { onNavigateTab(AppTab.ARTISANS) }) {
                                    Text("Open Artisans")
                                }
                            }

                            if (pendingCollections.isNotEmpty()) {
                                Text(
                                    text = "${pendingCollections.size} payment collection(s) awaiting Admin verification (${formatInr(pendingCollections.sumOf { it.amount })})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarningAmber,
                                    fontWeight = FontWeight.SemiBold
                                )
                                pendingCollections.take(3).forEach { col ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${col.artisanName} • ${col.orderCode}",
                                                    style = MaterialTheme.typography.labelLarge
                                                )
                                                Text(
                                                    text = "${formatInr(col.amount)} via ${col.paymentModeEnum.label} • ${formatDate(col.collectionDateMillis)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (effectiveRole.canVerifyCollections()) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    IconButton(
                                                        enabled = !isSubmitting,
                                                        onClick = { onVerifyCollection(col, true, "Verified by Admin", {}) },
                                                        modifier = Modifier
                                                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                            .testTag("dashboard_verify_btn_${col.id}")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.CheckCircle,
                                                            contentDescription = "Verify payment ${col.orderCode}",
                                                            tint = SuccessGreen
                                                        )
                                                    }
                                                    IconButton(
                                                        enabled = !isSubmitting,
                                                        onClick = { rejectingCollection = col },
                                                        modifier = Modifier
                                                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                            .testTag("dashboard_reject_btn_${col.id}")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Close,
                                                            contentDescription = "Reject payment ${col.orderCode}",
                                                            tint = MaterialTheme.colorScheme.error
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                if (pendingCollections.size > 3) {
                                    Text(
                                        text = "+${pendingCollections.size - 3} more payment(s) in Open Artisans",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (pendingProgress.isNotEmpty()) {
                                if (pendingCollections.isNotEmpty()) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                                }
                                Text(
                                    text = "${pendingProgress.size} production progress update(s) awaiting Admin verification",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                pendingProgress.take(3).forEach { ev ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${ev.artisanName}: +${ev.qtyCompletedDelta} pcs ready (${ev.orderCode})",
                                                    style = MaterialTheme.typography.labelLarge
                                                )
                                                Text(
                                                    text = ev.note.ifBlank { ev.toyName },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (effectiveRole.canVerifyCollections()) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    IconButton(
                                                        enabled = !isSubmitting,
                                                        onClick = { onVerifyProgress(ev, true) },
                                                        modifier = Modifier
                                                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                            .testTag("dashboard_verify_progress_${ev.id}")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.CheckCircle,
                                                            contentDescription = "Verify progress ${ev.orderCode}",
                                                            tint = SuccessGreen
                                                        )
                                                    }
                                                    IconButton(
                                                        enabled = !isSubmitting,
                                                        onClick = { onVerifyProgress(ev, false) },
                                                        modifier = Modifier
                                                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                            .testTag("dashboard_dismiss_progress_${ev.id}")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Close,
                                                            contentDescription = "Dismiss progress ${ev.orderCode}",
                                                            tint = MaterialTheme.colorScheme.error
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                if (pendingProgress.size > 3) {
                                    Text(
                                        text = "+${pendingProgress.size - 3} more progress update(s) in Open Artisans",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                val primaryColor = MaterialTheme.colorScheme.primary
                val secondaryColor = MaterialTheme.colorScheme.secondary
                val quickActions = buildList {
                    if (effectiveRole.canManageMasterData()) {
                        add(DashboardQuickAction("Toy Master", Icons.Default.Inventory2, primaryColor, AppTab.TOYS, "quick_toys"))
                        add(DashboardQuickAction("Artisans", Icons.Default.Groups, secondaryColor, AppTab.ARTISANS, "quick_artisans"))
                    }
                    if (effectiveRole.canManageOrders()) {
                        add(DashboardQuickAction("Orders & Assign", Icons.Default.AddShoppingCart, WarningAmber, AppTab.ORDERS, "quick_orders"))
                    }
                    add(DashboardQuickAction("Dispatch", Icons.Default.LocalShipping, SuccessGreen, AppTab.DISPATCH, "quick_dispatch"))
                    if (effectiveRole.canManageMasterData()) {
                        add(DashboardQuickAction("Material Calc", Icons.Default.Calculate, secondaryColor, AppTab.MATERIAL_CALC, "quick_material_calc"))
                        add(DashboardQuickAction("HT Payment Received", Icons.Default.Payments, CoralWarm, AppTab.HT_OFFICE_PAYMENTS, "quick_ht_office_payments"))
                    }
                    add(DashboardQuickAction("Reports & Export", Icons.Default.Assessment, primaryColor, AppTab.REPORTS, "quick_reports"))
                    add(
                        DashboardQuickAction(
                            label = if (effectiveRole.isFullAdmin()) "Settings & Admin" else "Settings",
                            icon = Icons.Default.Settings,
                            tint = primaryColor,
                            tab = AppTab.SETTINGS,
                            tag = "quick_settings"
                        )
                    )
                    if (effectiveRole.isFullAdmin()) {
                        add(
                            DashboardQuickAction(
                                label = "Activation Codes",
                                icon = Icons.Default.VpnKey,
                                tint = secondaryColor,
                                tab = AppTab.ACTIVATION_CODES,
                                tag = "quick_activation_codes"
                            )
                        )
                    }
                }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.3.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_quick_actions_capsule")
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { quickActionsExpanded = !quickActionsExpanded }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .testTag("dashboard_quick_actions_header"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = "Quick Actions",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${quickActions.size} module shortcuts",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { quickActionsExpanded = !quickActionsExpanded },
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("dashboard_quick_actions_toggle")
                            ) {
                                Icon(
                                    imageVector = if (quickActionsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = if (quickActionsExpanded) "Collapse Quick Actions" else "Expand Quick Actions",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        AnimatedVisibility(visible = quickActionsExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
                                quickActions.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        pair.forEach { action ->
                                            QuickActionTile(
                                                label = action.label,
                                                icon = action.icon,
                                                tint = action.tint,
                                                onClick = { onNavigateTab(action.tab) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag(action.tag)
                                            )
                                        }
                                        if (pair.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (completedOrders.isNotEmpty()) {
                item(key = "dashboard_completed_orders_capsule") {
                    var completedExpanded by rememberSaveable { mutableStateOf(false) }
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.2.dp, SuccessGreen.copy(alpha = 0.45f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_completed_orders_capsule")
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { completedExpanded = !completedExpanded }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = SuccessGreen.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = "Orders Completed",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = SuccessGreen,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Text(
                                        text = "${completedOrders.size} orders",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { completedExpanded = !completedExpanded },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = if (completedExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = if (completedExpanded) "Collapse completed orders" else "Expand completed orders",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            AnimatedVisibility(visible = completedExpanded) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                                    completedOrders.forEach { order ->
                                        val recordedBy = formatRecordedByLabel(
                                            order.recordedByName, order.recordedByRole, order.recordedByUid, order.userId, usersById
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                            border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.30f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "${order.orderCode} • ${order.toyName}",
                                                        style = MaterialTheme.typography.titleSmall,
                                                        maxLines = 2
                                                    )
                                                    Text(
                                                        text = "Completed & Dispatched ${formatDate(order.desiredDispatchDateMillis)}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    if (recordedBy != null) {
                                                        Text(
                                                            text = recordedBy,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = SuccessGreen.copy(alpha = 0.16f)
                                                ) {
                                                    Text(
                                                        text = "${order.dispatchedQty}/${order.quantity}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontFamily = JetBrainsMonoFontFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        color = SuccessGreen,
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

            if (activeOrders.isNotEmpty()) {
                item {
                    Text(
                        text = "Active Production Orders (${activeOrders.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                val displayedActiveOrders = if (showAllActiveOrders) activeOrders else activeOrders.take(3)
                items(displayedActiveOrders, key = { "${it.userId}:${it.id}" }) { order ->
                    val recordedBy = formatRecordedByLabel(
                        order.recordedByName, order.recordedByRole, order.recordedByUid, order.userId, usersById
                    )
                    val pendingQty = (order.quantity - order.dispatchedQty).coerceAtLeast(0L)
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.48f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFFDF0E5),
                                border = BorderStroke(1.2.dp, Color(0xFFECCDB8)),
                                shadowElevation = 0.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = order.orderCode,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 14.sp,
                                        lineHeight = 17.sp,
                                        letterSpacing = 0.3.sp
                                    ),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF3E2723),
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = order.toyName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2
                                    )
                                    Text(
                                        text = "Ordered ${formatDate(order.orderDateMillis)} • Due ${formatDate(order.desiredDispatchDateMillis)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2
                                    )
                                    if (recordedBy != null) {
                                        Text(
                                            text = recordedBy,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        horizontalAlignment = Alignment.End
                                    ) {
                                        Text(
                                            text = "Bal: $pendingQty",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            text = "${order.dispatchedQty}/${order.quantity} disp.",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            fontFamily = JetBrainsMonoFontFamily,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (activeOrders.size > 3) {
                    item(key = "dashboard_active_orders_show_more") {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            TextButton(
                                onClick = { showAllActiveOrders = !showAllActiveOrders },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 44.dp)
                                    .testTag("dashboard_active_orders_show_more")
                            ) {
                                Icon(
                                    imageVector = if (showAllActiveOrders) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (showAllActiveOrders) "Show Less" else "Show More (${activeOrders.size - 3} more)")
                            }
                        }
                    }
                }
            }

            if (dispatches.isNotEmpty()) {
                item {
                    Text(
                        text = "Recent Dispatches (${dispatches.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                val displayedDispatches = if (showAllRecentDispatches) dispatches else dispatches.take(3)
                items(displayedDispatches, key = { "${it.userId}:${it.id}" }) { dispatch ->
                    val recordedBy = formatRecordedByLabel(
                        dispatch.recordedByName, dispatch.recordedByRole, dispatch.recordedByUid, dispatch.userId, usersById
                    )
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.2.dp, SuccessGreen.copy(alpha = 0.50f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Verified,
                                    contentDescription = null,
                                    tint = SuccessGreen
                                )
                                Column {
                                    Text(
                                        text = "${dispatch.dispatchCode} -> ${dispatch.dispatchCity}",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "By ${dispatch.dispatchedBy} • ${dispatch.bundleWeightKg} kg" +
                                            (if (dispatch.courierCharges > 0.0) " • ${formatInr(dispatch.courierCharges)}" else "") +
                                            " • ${formatDate(dispatch.dispatchDateMillis)}" +
                                            (if (recordedBy != null) " • $recordedBy" else ""),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = "${dispatch.totalCompletedQty} pcs",
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = SuccessGreen
                            )
                        }
                    }
                }
                if (dispatches.size > 3) {
                    item(key = "dashboard_recent_dispatches_show_more") {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            TextButton(
                                onClick = { showAllRecentDispatches = !showAllRecentDispatches },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 44.dp)
                                    .testTag("dashboard_recent_dispatches_show_more")
                            ) {
                                Icon(
                                    imageVector = if (showAllRecentDispatches) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (showAllRecentDispatches) "Show Less" else "Show More (${dispatches.size - 3} more)")
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    rejectingCollection?.let { entry ->
        var note by remember(entry.id) { mutableStateOf("") }
        val focusManager = LocalFocusManager.current
        AppFormDialog(
            onDismissRequest = { rejectingCollection = null },
            title = "Reject Submitted Payment",
            compact = true,
            confirmButton = {
                Button(
                    enabled = !isSubmitting,
                    onClick = {
                        onVerifyCollection(entry, false, note.ifBlank { "Not confirmed by Admin" }) {
                            rejectingCollection = null
                        }
                    }
                ) {
                    Text("Reject")
                }
            },
            dismissButton = {
                TextButton(onClick = { rejectingCollection = null }) { Text("Cancel") }
            }
        ) {
            Text(
                text = "Reject ${formatInr(entry.amount)} from ${entry.artisanName} (${entry.orderCode})?",
                style = MaterialTheme.typography.bodySmall
            )
            CompactFormTextField(
                value = note,
                onValueChange = { note = it.take(300) },
                label = "Reason / Note for Artisan",
                placeholder = "e.g. Transaction ID not matched",
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
            )
        }
    }

    wishTargetArtisan?.let { celebrant ->
        val dialogAdminName = remember(userProfile, usersById, celebrant.id) {
            BirthdayWishEngine.resolveAdminDisplayName(userProfile, usersById, celebrant)
        }
        BirthdayWishDialog(
            artisan = celebrant,
            adminName = dialogAdminName,
            onDismiss = { wishTargetArtisan = null }
        )
    }

    warasWishTargetArtisan?.let { celebrant ->
        val dialogAdminName = remember(userProfile, usersById, celebrant.id) {
            BirthdayWishEngine.resolveAdminDisplayName(userProfile, usersById, celebrant)
        }
        WarasWishDialog(
            artisan = celebrant,
            adminName = dialogAdminName,
            onDismiss = { warasWishTargetArtisan = null }
        )
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.3.dp, accent.copy(alpha = 0.55f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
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
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontFamily = JetBrainsMonoFontFamily,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.1.dp, tint.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class DashboardQuickAction(
    val label: String,
    val icon: ImageVector,
    val tint: Color,
    val tab: AppTab,
    val tag: String
)



