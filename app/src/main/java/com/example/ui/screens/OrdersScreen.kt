package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.AssignmentInd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PostAdd
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AssignmentPlacementDraft
import com.example.model.Artisan
import com.example.model.ArtisanAssignment
import com.example.model.ArtisanPaymentCollection
import com.example.model.ArtisanScheduleConfig
import com.example.model.DispatchCalendarEngine
import com.example.model.OrderDispatch
import com.example.model.OrderStatus
import com.example.model.Toy
import com.example.model.ToyOrder
import com.example.model.UserRole
import com.example.model.Validators
import com.example.model.formatDate
import com.example.model.startOfDayMillis
import com.example.ui.components.AppFormDialog
import com.example.ui.components.CollapsibleSectionCapsule
import com.example.ui.components.CompactFormTextField
import com.example.ui.components.CompactSearchField
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FormSectionHeader
import com.example.ui.components.LocalShowRecordedBy
import com.example.ui.components.RoleRestrictedBanner
import com.example.ui.components.bringIntoViewOnIme
import com.example.ui.components.formatRecordedByLabel
import com.example.ui.components.rememberSyncedPhotoModel
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber

private enum class OrdersSubTab(val label: String) {
    NEW_ORDER("New Order"),
    PLACEMENT("Artisan Placement")
}

private data class PlacementRowState(
    val key: Long,
    val selectedArtisan: Artisan? = null,
    val qtyText: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdersScreen(
    effectiveRole: UserRole,
    toys: List<Toy>,
    artisans: List<Artisan>,
    orders: List<ToyOrder>,
    assignments: List<ArtisanAssignment>,
    dispatches: List<OrderDispatch> = emptyList(),
    collections: List<ArtisanPaymentCollection> = emptyList(),
    usersById: Map<String, com.example.model.UserProfile> = emptyMap(),
    isSubmitting: Boolean,
    defaultLeadTimeDays: Int = ArtisanScheduleConfig.DEFAULT_LEAD_TIME_DAYS,
    onCreateOrder: (orderDateMillis: Long, toy: Toy, qty: Long, desiredDispatchMillis: Long, onDone: (String) -> Unit) -> Unit,
    onUpdateOrder: (order: ToyOrder, onDone: () -> Unit) -> Unit = { _, onDone -> onDone() },
    onDeleteOrder: (String) -> Unit,
    onPlaceOrderToArtisans: (order: ToyOrder, artisanOrderDateMillis: Long, drafts: List<AssignmentPlacementDraft>, onDone: () -> Unit) -> Unit,
    onDeleteAssignment: (String) -> Unit = {}
) {
    var subTab by remember { mutableStateOf(OrdersSubTab.NEW_ORDER) }
    val canManage = effectiveRole.canManageOrders()
    val canEditOrders = effectiveRole.canEditOrders()
    val canDeleteOrders = effectiveRole.canDeleteOrders()
    val canOverrideDispatched = effectiveRole.canOverrideDispatchedOrders()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                OrdersSubTab.entries.forEachIndexed { idx, tab ->
                    SegmentedButton(
                        selected = subTab == tab,
                        onClick = { subTab = tab },
                        shape = SegmentedButtonDefaults.itemShape(idx, OrdersSubTab.entries.size),
                        modifier = Modifier.testTag("orders_subtab_${tab.name.lowercase()}")
                    ) {
                        Text(tab.label)
                    }
                }
            }

            if (!canManage) {
                RoleRestrictedBanner(requiredRoleText = "Admin or Order Manager")
            }

            when (subTab) {
                OrdersSubTab.NEW_ORDER -> NewOrderTabContent(
                    canManage = canManage,
                    canEditOrders = canEditOrders,
                    canDeleteOrders = canDeleteOrders,
                    canOverrideDispatched = canOverrideDispatched,
                    toys = toys,
                    orders = orders,
                    assignments = assignments,
                    dispatches = dispatches,
                    collections = collections,
                    usersById = usersById,
                    isSubmitting = isSubmitting,
                    defaultLeadTimeDays = defaultLeadTimeDays,
                    onCreateOrder = onCreateOrder,
                    onUpdateOrder = onUpdateOrder,
                    onDeleteOrder = onDeleteOrder
                )

                OrdersSubTab.PLACEMENT -> ArtisanPlacementTabContent(
                    canManage = canManage,
                    canDelete = canDeleteOrders,
                    canOverrideDispatched = canOverrideDispatched,
                    toys = toys,
                    artisans = artisans,
                    orders = orders,
                    assignments = assignments,
                    usersById = usersById,
                    isSubmitting = isSubmitting,
                    onPlaceOrderToArtisans = onPlaceOrderToArtisans,
                    onDeleteAssignment = onDeleteAssignment
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewOrderTabContent(
    canManage: Boolean,
    canEditOrders: Boolean,
    canDeleteOrders: Boolean,
    canOverrideDispatched: Boolean,
    toys: List<Toy>,
    orders: List<ToyOrder>,
    assignments: List<ArtisanAssignment>,
    dispatches: List<OrderDispatch>,
    collections: List<ArtisanPaymentCollection>,
    usersById: Map<String, com.example.model.UserProfile>,
    isSubmitting: Boolean,
    defaultLeadTimeDays: Int,
    onCreateOrder: (Long, Toy, Long, Long, (String) -> Unit) -> Unit,
    onUpdateOrder: (ToyOrder, () -> Unit) -> Unit,
    onDeleteOrder: (String) -> Unit
) {
    val today = remember { startOfDayMillis(System.currentTimeMillis()) }
    var orderDateMillis by remember { mutableStateOf(today) }
    var desiredDispatchMillis by remember(defaultLeadTimeDays) {
        mutableStateOf(DispatchCalendarEngine.addDaysStartOfDay(today, defaultLeadTimeDays))
    }
    var selectedToy by remember(toys) { mutableStateOf(toys.firstOrNull()) }
    var toyExpanded by remember { mutableStateOf(false) }
    var qtyText by remember { mutableStateOf("") }
    var showValidation by remember { mutableStateOf(false) }
    var showConfirm by remember { mutableStateOf(false) }
    var showAddAnotherNewOrderDialog by remember { mutableStateOf(false) }
    var editingOrder by remember { mutableStateOf<ToyOrder?>(null) }
    var deletingOrder by remember { mutableStateOf<ToyOrder?>(null) }
    var newOrderExpanded by rememberSaveable { mutableStateOf(false) }

    val focusManager = LocalFocusManager.current
    val toyErr = if (showValidation && selectedToy == null) "Select a toy from Toy Master" else null
    val qtyErr = if (showValidation) Validators.validatePositiveInt(qtyText, "Quantity") else null
    val dateErr = if (desiredDispatchMillis < orderDateMillis) "Dispatch date cannot be before Order date" else null

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (canManage) {
            item(key = "new_order_capsule") {
                CollapsibleSectionCapsule(
                    title = "New Order",
                    subtitle = "Tap to expand and generate a new production order",
                    icon = Icons.Default.PostAdd,
                    expanded = newOrderExpanded,
                    onToggle = { newOrderExpanded = !newOrderExpanded },
                    badgeText = if (toys.isNotEmpty()) "${toys.size} toys" else null,
                    borderColor = MaterialTheme.colorScheme.primary,
                    headerTestTag = "new_order_capsule_header",
                    modifier = Modifier.testTag("new_order_capsule")
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                            // Group 1: Order Details
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
                                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        FormSectionHeader(
                                            title = "Order Details",
                                            compact = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = "Lead: ${defaultLeadTimeDays}d",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    DatePickerField(
                                        label = "Order Date *",
                                        selectedMillis = orderDateMillis,
                                        onDateSelected = { orderDateMillis = startOfDayMillis(it) }
                                    )

                                    ExposedDropdownMenuBox(
                                        expanded = toyExpanded,
                                        onExpandedChange = { toyExpanded = it }
                                    ) {
                                        OutlinedTextField(
                                            value = selectedToy?.let { "${it.toyName} (${it.toyCode})" } ?: "",
                                            onValueChange = {},
                                            readOnly = true,
                                            singleLine = true,
                                            label = { Text("Toy Name *") },
                                            isError = toyErr != null,
                                            supportingText = toyErr?.let { { Text(it) } },
                                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = toyExpanded) },
                                            modifier = Modifier
                                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                                .fillMaxWidth()
                                        )
                                        ExposedDropdownMenu(
                                            expanded = toyExpanded,
                                            onDismissRequest = { toyExpanded = false },
                                            modifier = Modifier.background(MaterialTheme.colorScheme.surface)
                                        ) {
                                            toys.forEachIndexed { idx, toy ->
                                                val isSelected = selectedToy?.id == toy.id
                                                val rowBg = when {
                                                    isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
                                                    idx % 2 == 0 -> MaterialTheme.colorScheme.surface
                                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)
                                                }
                                                val primaryTextColor = if (isSelected) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                }
                                                val secondaryTextColor = if (isSelected) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                                DropdownMenuItem(
                                                    text = {
                                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                            Text(
                                                                text = "${toy.toyName} (${toy.toyCode})",
                                                                style = MaterialTheme.typography.bodyMedium,
                                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                                color = primaryTextColor,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            Text(
                                                                text = toy.categoryName,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = secondaryTextColor
                                                            )
                                                        }
                                                    },
                                                    trailingIcon = if (isSelected) {
                                                        {
                                                            Icon(
                                                                imageVector = Icons.Default.Check,
                                                                contentDescription = "Selected",
                                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                    } else null,
                                                    colors = MenuDefaults.itemColors(
                                                        textColor = primaryTextColor,
                                                        trailingIconColor = primaryTextColor
                                                    ),
                                                    onClick = {
                                                        selectedToy = toy
                                                        toyExpanded = false
                                                    },
                                                    modifier = Modifier.background(rowBg)
                                                )
                                            }
                                        }
                                    }

                                    OutlinedTextField(
                                        value = qtyText,
                                        onValueChange = { qtyText = it.filter(Char::isDigit) },
                                        label = { Text("Order Quantity *") },
                                        placeholder = { Text("e.g. 25") },
                                        isError = qtyErr != null,
                                        supportingText = qtyErr?.let { { Text(it) } },
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Number,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().bringIntoViewOnIme().testTag("order_qty_input")
                                    )

                                    DatePickerField(
                                        label = "Desired Dispatch Date *",
                                        selectedMillis = desiredDispatchMillis,
                                        onDateSelected = { desiredDispatchMillis = startOfDayMillis(it) },
                                        errorMessage = dateErr
                                    )
                                }
                            }

                            // Group 2: Order Summary & Primary CTA
                            val parsedQty = qtyText.toLongOrNull() ?: 0L
                            if (selectedToy != null && parsedQty > 0L) {
                                Surface(
                                    color = if (dateErr != null) MaterialTheme.colorScheme.errorContainer
                                    else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                    border = BorderStroke(
                                        1.2.dp,
                                        if (dateErr != null) MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
                                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "Order Quantity",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (dateErr != null) MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                                                else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                            )
                                            Text(
                                                text = "$parsedQty pcs",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                color = if (dateErr != null) MaterialTheme.colorScheme.onErrorContainer
                                                else MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "Target Dispatch",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (dateErr != null) MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                                                else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                            )
                                            Text(
                                                text = formatDate(desiredDispatchMillis),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                color = if (dateErr != null) MaterialTheme.colorScheme.onErrorContainer
                                                else MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }
                            }

                        Button(
                            enabled = !isSubmitting,
                            onClick = {
                                showValidation = true
                                val validQty = Validators.validatePositiveInt(qtyText, "Quantity") == null
                                if (selectedToy != null && validQty && dateErr == null) {
                                    showConfirm = true
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("generate_order_button")
                        ) {
                            Text("Generate New Order", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        item {
            var ordersLedgerExpanded by rememberSaveable { mutableStateOf(false) }
            CollapsibleSectionCapsule(
                title = "Orders Ledger (${orders.size})",
                subtitle = if (orders.isEmpty()) "No orders created yet" else "${orders.size} orders recorded",
                icon = Icons.Default.AddShoppingCart,
                expanded = ordersLedgerExpanded,
                onToggle = { ordersLedgerExpanded = !ordersLedgerExpanded },
                badgeText = "${orders.size}",
                borderColor = MaterialTheme.colorScheme.primary,
                headerTestTag = "orders_ledger_capsule_header",
                modifier = Modifier.testTag("orders_ledger_capsule")
            ) {
                if (!canEditOrders || !canDeleteOrders || !canOverrideDispatched) {
                    val ruleBannerText = if (!canEditOrders || !canDeleteOrders) {
                        "Role Rule: Only Admin or Order Manager can edit or delete orders."
                    } else {
                        "Order Manager Rule: You can edit or delete non-dispatched orders to fix typing mistakes. Dispatched overrides require Admin."
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_order_rule_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = ruleBannerText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (orders.isEmpty()) {
                    EmptyStateCard(
                        title = "No Orders Created Yet",
                        subtitle = "Select a toy and quantity above to generate a tracked production order with a unique Order ID."
                    )
                } else {
                    var ordersLedgerSearchQuery by rememberSaveable { mutableStateOf("") }
                    var showAllLedgerOrders by rememberSaveable { mutableStateOf(false) }
                    val showRecordedBy = LocalShowRecordedBy.current
                    val filteredOrders = remember(orders, ordersLedgerSearchQuery, showRecordedBy) {
                        val q = ordersLedgerSearchQuery.trim().lowercase()
                        if (q.isEmpty()) orders
                        else orders.filter { order ->
                            order.orderCode.lowercase().contains(q) ||
                                order.toyName.lowercase().contains(q) ||
                                order.toyCode.lowercase().contains(q) ||
                                order.categoryName.lowercase().contains(q) ||
                                order.statusEnum.label.lowercase().contains(q) ||
                                (showRecordedBy && order.recordedByName.lowercase().contains(q))
                        }
                    }
                    val activeOrders = remember(filteredOrders) { filteredOrders.filter { (it.quantity - it.dispatchedQty) > 0L } }
                    val completedOrders = remember(filteredOrders) { filteredOrders.filter { (it.quantity - it.dispatchedQty) <= 0L } }
                    val orderedLedger = remember(activeOrders, completedOrders) { activeOrders + completedOrders }
                    val displayedLedgerOrders = if (showAllLedgerOrders) orderedLedger else orderedLedger.take(3)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CompactSearchField(
                            query = ordersLedgerSearchQuery,
                            onQueryChange = { ordersLedgerSearchQuery = it },
                            placeholder = "Search order no., toy, code, or status...",
                            modifier = Modifier.testTag("orders_ledger_search_input")
                        )
                        if (orderedLedger.isEmpty()) {
                            EmptyStateCard(
                                title = "No Matching Orders",
                                subtitle = "Try a different order no., toy name, toy code, or status."
                            )
                        } else {
                            displayedLedgerOrders.forEachIndexed { idx, order ->
                                val isCompletedOrder = (order.quantity - order.dispatchedQty) <= 0L
                                val prevIsActive = idx > 0 && (displayedLedgerOrders[idx - 1].quantity - displayedLedgerOrders[idx - 1].dispatchedQty) > 0L
                                if (isCompletedOrder && (prevIsActive || (idx == 0 && activeOrders.isEmpty()))) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = SuccessGreen.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.35f))
                                    ) {
                                        Text(
                                            text = "Completed Orders (${completedOrders.size})",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = SuccessGreen,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                val canEditThisOrder = canEditOrders && (order.statusEnum != OrderStatus.DISPATCHED || canOverrideDispatched)
                                val canDeleteThisOrder = canDeleteOrders && ((order.statusEnum != OrderStatus.DISPATCHED && order.dispatchedQty == 0L) || canOverrideDispatched)
                                val recordedBy = formatRecordedByLabel(
                                    order.recordedByName, order.recordedByRole, order.recordedByUid, order.userId, usersById
                                )
                                val matchingToy = remember(order.toyId, order.toyCode, order.toyName, toys) {
                                    toys.firstOrNull { it.id == order.toyId && !it.photoUri.isNullOrBlank() }
                                        ?: toys.firstOrNull { it.toyCode.equals(order.toyCode, ignoreCase = true) && !it.photoUri.isNullOrBlank() }
                                        ?: toys.firstOrNull { it.toyName.trim().equals(order.toyName.trim(), ignoreCase = true) && !it.photoUri.isNullOrBlank() }
                                        ?: toys.firstOrNull { it.id == order.toyId }
                                }
                                OrderCard(
                                    order = order,
                                    toyPhotoUri = matchingToy?.photoUri,
                                    recordedByLabel = recordedBy,
                                    canEditOrders = canEditThisOrder,
                                    canDeleteOrders = canDeleteThisOrder,
                                    onEditOrder = { editingOrder = order },
                                    onDelete = { deletingOrder = order }
                                )
                            }
                            if (orderedLedger.size > 3) {
                                TextButton(
                                    onClick = { showAllLedgerOrders = !showAllLedgerOrders },
                                    modifier = Modifier
                                        .align(Alignment.CenterHorizontally)
                                        .defaultMinSize(minHeight = 44.dp)
                                        .testTag("orders_ledger_show_more_button")
                                ) {
                                    Icon(
                                        imageVector = if (showAllLedgerOrders) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (showAllLedgerOrders) "Show Less" else "Show More (${orderedLedger.size - 3} more)",
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showConfirm && selectedToy != null) {
        val qty = qtyText.toLongOrNull() ?: 0L
        ConfirmationDialog(
            title = "Confirm New Order",
            message = "Generate order for $qty pcs of ${selectedToy!!.toyName} (${selectedToy!!.toyCode}) with dispatch by ${formatDate(desiredDispatchMillis)}?",
            confirmLabel = "Generate",
            onConfirm = {
                showConfirm = false
                onCreateOrder(orderDateMillis, selectedToy!!, qty, desiredDispatchMillis) {
                    qtyText = ""
                    showValidation = false
                    showAddAnotherNewOrderDialog = true
                }
            },
            onDismiss = { showConfirm = false }
        )
    }

    if (showAddAnotherNewOrderDialog) {
        ConfirmationDialog(
            title = "Order Recorded",
            message = "New order saved successfully. Do you want to add another order?",
            confirmLabel = "Yes",
            dismissLabel = "No",
            iconVector = Icons.Default.CheckCircle,
            iconTint = SuccessGreen,
            onConfirm = {
                showAddAnotherNewOrderDialog = false
                newOrderExpanded = true
            },
            onDismiss = {
                val nowToday = startOfDayMillis(System.currentTimeMillis())
                orderDateMillis = nowToday
                desiredDispatchMillis = DispatchCalendarEngine.addDaysStartOfDay(nowToday, defaultLeadTimeDays)
                selectedToy = toys.firstOrNull()
                qtyText = ""
                showValidation = false
                newOrderExpanded = false
                showAddAnotherNewOrderDialog = false
            }
        )
    }

    editingOrder?.let { targetOrder ->
        val toyLocked = targetOrder.assignedQty > 0L || targetOrder.dispatchedQty > 0L
        var updatedOrderDate by remember(targetOrder.id) { mutableStateOf(targetOrder.orderDateMillis) }
        var updatedDispatchDate by remember(targetOrder.id) { mutableStateOf(targetOrder.desiredDispatchDateMillis) }
        var updatedQtyText by remember(targetOrder.id) { mutableStateOf(targetOrder.quantity.toString()) }
        val initialToy = remember(targetOrder.id, toys) {
            toys.firstOrNull { it.id == targetOrder.toyId }
        }
        var selectedEditToy by remember(targetOrder.id) { mutableStateOf(initialToy) }
        var editToyExpanded by remember { mutableStateOf(false) }

        val effectiveToyId = if (toyLocked) targetOrder.toyId else (selectedEditToy?.id ?: targetOrder.toyId)
        val editErr = Validators.validateAdminOrderEdit(
            original = targetOrder,
            newOrderDateMillis = updatedOrderDate,
            newToyId = effectiveToyId,
            newQuantityRaw = updatedQtyText,
            newDesiredDispatchMillis = updatedDispatchDate
        )
        val parsedQty = updatedQtyText.trim().toLongOrNull() ?: targetOrder.quantity
        val previewStatus = Validators.computeOrderStatus(
            quantity = parsedQty.coerceAtLeast(1L),
            assignedQty = targetOrder.assignedQty,
            dispatchedQty = targetOrder.dispatchedQty
        )
        val editFocusManager = LocalFocusManager.current

        AppFormDialog(
            onDismissRequest = { editingOrder = null },
            icon = { Icon(Icons.Default.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer) },
            title = "Edit Order ${targetOrder.orderCode}",
            compact = true,
            confirmButton = {
                Button(
                    enabled = !isSubmitting && editErr == null,
                    onClick = {
                        val qtyVal = updatedQtyText.trim().toLongOrNull() ?: return@Button
                        val chosenToy = if (!toyLocked) selectedEditToy else null
                        val updatedOrder = targetOrder.copy(
                            orderDateMillis = updatedOrderDate,
                            toyId = chosenToy?.id ?: targetOrder.toyId,
                            toyName = chosenToy?.toyName ?: targetOrder.toyName,
                            toyCode = chosenToy?.toyCode ?: targetOrder.toyCode,
                            categoryName = chosenToy?.categoryName ?: targetOrder.categoryName,
                            unitPrice = chosenToy?.price ?: targetOrder.unitPrice,
                            quantity = qtyVal,
                            desiredDispatchDateMillis = updatedDispatchDate,
                            status = Validators.computeOrderStatus(
                                quantity = qtyVal,
                                assignedQty = targetOrder.assignedQty,
                                dispatchedQty = targetOrder.dispatchedQty
                            ).name
                        )
                        onUpdateOrder(updatedOrder) {
                            editingOrder = null
                        }
                    },
                    modifier = Modifier.testTag("save_admin_order_edit_button")
                ) {
                    Text("Save Order")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingOrder = null }) {
                    Text("Cancel")
                }
            }
        ) {
            if (targetOrder.statusEnum == OrderStatus.DISPATCHED) {
                Surface(
                    color = WarningAmber.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Admin Override: Editing a Dispatched order recalculates fulfillment status and syncs active artisan schedules.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            DatePickerField(
                label = "Order Date *",
                selectedMillis = updatedOrderDate,
                onDateSelected = { updatedOrderDate = startOfDayMillis(it) },
                compact = true
            )

            ExposedDropdownMenuBox(
                expanded = !toyLocked && editToyExpanded,
                onExpandedChange = { if (!toyLocked) editToyExpanded = it }
            ) {
                CompactFormTextField(
                    value = if (toyLocked) {
                        "${targetOrder.toyName} (${targetOrder.toyCode})"
                    } else {
                        selectedEditToy?.let { "${it.toyName} (${it.toyCode})" }
                            ?: "${targetOrder.toyName} (${targetOrder.toyCode})"
                    },
                    onValueChange = {},
                    readOnly = true,
                    enabled = !toyLocked,
                    label = "Toy *",
                    placeholder = "Select toy",
                    supportingText = if (toyLocked) {
                        "Toy locked: ${targetOrder.assignedQty} assigned / ${targetOrder.dispatchedQty} dispatched"
                    } else null,
                    trailingContent = {
                        if (!toyLocked) {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = editToyExpanded)
                        } else {
                            Icon(Icons.Default.Lock, contentDescription = "Toy locked", modifier = Modifier.size(18.dp))
                        }
                    },
                    surfaceModifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .testTag("edit_order_toy_field")
                )
                if (!toyLocked) {
                    ExposedDropdownMenu(
                        expanded = editToyExpanded,
                        onDismissRequest = { editToyExpanded = false }
                    ) {
                        toys.forEach { toy ->
                            DropdownMenuItem(
                                text = { Text("${toy.toyName} (${toy.toyCode}) • ${toy.categoryName}") },
                                onClick = {
                                    selectedEditToy = toy
                                    editToyExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            val minAllowed = maxOf(1L, targetOrder.assignedQty, targetOrder.dispatchedQty)
            val qtyError = if (editErr != null && editErr.contains("Quantity", ignoreCase = true)) editErr else null
            CompactFormTextField(
                value = updatedQtyText,
                onValueChange = { updatedQtyText = it.filter(Char::isDigit) },
                label = "Order Quantity *",
                placeholder = "e.g. $minAllowed",
                errorText = qtyError,
                supportingText = "Minimum allowed: $minAllowed (Assigned: ${targetOrder.assignedQty}, Dispatched: ${targetOrder.dispatchedQty})",
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { editFocusManager.clearFocus() }),
                inputModifier = Modifier.testTag("edit_order_qty_input")
            )

            DatePickerField(
                label = "Desired Dispatch Date *",
                selectedMillis = updatedDispatchDate,
                onDateSelected = { updatedDispatchDate = startOfDayMillis(it) },
                errorMessage = if (editErr != null && editErr.contains("dispatch date", ignoreCase = true)) editErr else null,
                compact = true
            )

            if (editErr != null && !editErr.contains("dispatch date", ignoreCase = true) && qtyError == null) {
                Text(
                    text = editErr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Resulting Status: ${previewStatus.label} • Updates artisan calendars & 3-day reminders",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(8.dp)
                )
            }
        }
    }

    deletingOrder?.let { order ->
        val impact = remember(order.id, assignments, dispatches, collections) {
            Validators.evaluateAdminOrderDeleteImpact(order, assignments, dispatches, collections)
        }
        var confirmForceDelete by remember(order.id) { mutableStateOf(false) }
        val canProceedDelete = !impact.requiresForceOverride || confirmForceDelete

        AppFormDialog(
            onDismissRequest = { deletingOrder = null },
            icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = "Delete Order ${order.orderCode}",
            compact = true,
            confirmButton = {
                Button(
                    enabled = !isSubmitting && canProceedDelete,
                    onClick = {
                        onDeleteOrder(order.id)
                        deletingOrder = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_admin_delete_order_button")
                ) {
                    Text(if (impact.requiresForceOverride) "Force Delete Order" else "Delete Order")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingOrder = null }) {
                    Text("Cancel")
                }
            }
        ) {
            Text(
                text = "Delete ${order.orderCode} (${order.toyName} • ${order.quantity} pcs)?",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Cascade Cleanup:\n" +
                        "• Linked Artisan Placements: ${impact.assignmentsCount}\n" +
                        "• Active Dispatch Reminders & Progress Logs: removed\n" +
                        "• Recorded Dispatches referencing order: ${impact.dispatchesCount}\n" +
                        "• Artisan Payment Collections referencing order: ${impact.collectionsCount}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(10.dp)
                )
            }

            if (impact.requiresForceOverride) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Admin Safeguard: This order already has recorded dispatches (${order.dispatchedQty} pcs) or payment collections. Historical dispatch & payment records remain for audit.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = confirmForceDelete,
                                onCheckedChange = { confirmForceDelete = it },
                                modifier = Modifier.testTag("confirm_force_delete_checkbox")
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "I understand — delete order & linked assignments",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderCard(
    order: ToyOrder,
    toyPhotoUri: String? = null,
    recordedByLabel: String?,
    canEditOrders: Boolean,
    canDeleteOrders: Boolean,
    onEditOrder: () -> Unit,
    onDelete: () -> Unit
) {
    val statusColor = when (order.statusEnum) {
        OrderStatus.DISPATCHED -> SuccessGreen
        OrderStatus.PARTIALLY_DISPATCHED, OrderStatus.IN_PRODUCTION -> MaterialTheme.colorScheme.primary
        OrderStatus.PARTIALLY_ASSIGNED -> WarningAmber
        OrderStatus.PENDING -> MaterialTheme.colorScheme.secondary
    }
    val (statusIcon, statusLabel) = when (order.statusEnum) {
        OrderStatus.DISPATCHED -> Icons.Default.CheckCircle to order.statusEnum.label
        OrderStatus.IN_PRODUCTION, OrderStatus.PARTIALLY_DISPATCHED -> Icons.Default.Sync to order.statusEnum.label
        OrderStatus.PARTIALLY_ASSIGNED, OrderStatus.PENDING -> Icons.Default.Schedule to order.statusEnum.label
    }
    var expanded by rememberSaveable(order.id) { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.2.dp, statusColor.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("order_card_${order.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top Title pill with Order No. and Delete / Expand buttons right next to Order No.
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFFDF0E5),
                border = BorderStroke(1.2.dp, Color(0xFFECCDB8)),
                shadowElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .testTag("order_title_chip_${order.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = order.orderCode,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.sp,
                            lineHeight = 18.sp,
                            letterSpacing = 0.3.sp
                        ),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF3E2723),
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.weight(1f)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { expanded = !expanded },
                            modifier = Modifier
                                .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                                .testTag("toggle_order_${order.id}")
                        ) {
                            Icon(
                                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (expanded) "Collapse order ${order.orderCode}" else "Expand order ${order.orderCode}",
                                tint = Color(0xFF3E2723),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        if (canDeleteOrders) {
                            IconButton(
                                onClick = onDelete,
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                                    .testTag("delete_order_${order.id}")
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Delete order ${order.orderCode}",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Full-width row with toy photo, status pill, and non-truncated toy details
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val photoModel = rememberSyncedPhotoModel(toyPhotoUri, R.drawable.img_toy_placeholder)
                val placeholderPainter = painterResource(R.drawable.img_toy_placeholder)
                AsyncImage(
                    model = photoModel,
                    contentDescription = order.toyName,
                    placeholder = placeholderPainter,
                    error = placeholderPainter,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                            RoundedCornerShape(12.dp)
                        ),
                    contentScale = ContentScale.Crop
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = statusColor.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
                        shadowElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = statusIcon,
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                color = statusColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = "${order.toyName} (${order.toyCode})",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                        fontWeight = FontWeight.SemiBold,
                        softWrap = true
                    )
                    Text(
                        text = "${order.quantity} ordered • ${order.assignedQty} assigned • ${order.dispatchedQty} disp.",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                        fontFamily = JetBrainsMonoFontFamily,
                        color = MaterialTheme.colorScheme.primary,
                        softWrap = true
                    )
                    Text(
                        text = buildString {
                            append("Due ${formatDate(order.desiredDispatchDateMillis)}")
                            if (recordedByLabel != null) {
                                append(" • ")
                                append(recordedByLabel)
                            }
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        softWrap = true
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        border = BorderStroke(1.2.dp, statusColor.copy(alpha = 0.42f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            OrderSummaryRow(label = "Ordered", value = "${order.quantity} pcs")
                            OrderSummaryRow(label = "Assigned", value = "${order.assignedQty} pcs")
                            OrderSummaryRow(label = "Pending Assign", value = "${order.pendingToAssignQty} pcs")
                            OrderSummaryRow(label = "Dispatched", value = "${order.dispatchedQty} pcs")
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Order Date: ${formatDate(order.orderDateMillis)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Desired Dispatch: ${formatDate(order.desiredDispatchDateMillis)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (recordedByLabel != null) {
                                Text(
                                    text = recordedByLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (canEditOrders) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = onEditOrder,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("edit_order_${order.id}")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Edit Order", style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderSummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ArtisanPlacementTabContent(
    canManage: Boolean,
    canDelete: Boolean,
    canOverrideDispatched: Boolean,
    toys: List<Toy>,
    artisans: List<Artisan>,
    orders: List<ToyOrder>,
    assignments: List<ArtisanAssignment>,
    usersById: Map<String, com.example.model.UserProfile>,
    isSubmitting: Boolean,
    onPlaceOrderToArtisans: (ToyOrder, Long, List<AssignmentPlacementDraft>, () -> Unit) -> Unit,
    onDeleteAssignment: (String) -> Unit
) {
    val today = remember { startOfDayMillis(System.currentTimeMillis()) }
    var artisanOrderDateMillis by remember { mutableStateOf(today) }
    var selectedToy by remember(toys) { mutableStateOf(toys.firstOrNull()) }
    var toyExpanded by remember { mutableStateOf(false) }

    val pendingOrdersForToy = remember(orders, selectedToy) {
        orders.filter { it.toyId == selectedToy?.id && it.pendingToAssignQty > 0L }
    }
    var selectedOrder by remember(pendingOrdersForToy) {
        mutableStateOf(pendingOrdersForToy.firstOrNull())
    }
    var orderExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(pendingOrdersForToy) {
        if (selectedOrder == null || pendingOrdersForToy.none { it.id == selectedOrder?.id }) {
            selectedOrder = pendingOrdersForToy.firstOrNull()
        }
    }

    val activeArtisans = remember(artisans) { artisans.filter { it.active } }

    var rowSeed by remember { mutableStateOf(1L) }
    val gridRows = remember {
        mutableStateListOf(PlacementRowState(key = 0L, selectedArtisan = activeArtisans.firstOrNull(), qtyText = ""))
    }
    LaunchedEffect(activeArtisans) {
        val activeIds = activeArtisans.map { it.id }.toSet()
        for (i in gridRows.indices) {
            val current = gridRows[i].selectedArtisan
            if (current != null && current.id !in activeIds) {
                gridRows[i] = gridRows[i].copy(selectedArtisan = activeArtisans.firstOrNull())
            } else if (current == null && activeArtisans.isNotEmpty()) {
                gridRows[i] = gridRows[i].copy(selectedArtisan = activeArtisans.firstOrNull())
            }
        }
    }
    var showValidation by remember { mutableStateOf(false) }
    var showConfirm by remember { mutableStateOf(false) }
    var showAddAnotherPlacementDialog by remember { mutableStateOf(false) }
    var pendingRemoveRowIndex by remember { mutableStateOf<Int?>(null) }
    var deletingAssignment by remember { mutableStateOf<ArtisanAssignment?>(null) }
    var toySearchQuery by rememberSaveable { mutableStateOf("") }
    var assignmentSearchQuery by rememberSaveable { mutableStateOf("") }
    var artisanPlacementExpanded by rememberSaveable { mutableStateOf(false) }
    var assignmentsExpanded by rememberSaveable { mutableStateOf(false) }
    var showAllAssignments by rememberSaveable { mutableStateOf(false) }

    val filteredToys = remember(toys, toySearchQuery) {
        val q = toySearchQuery.trim().lowercase()
        if (q.isEmpty()) toys
        else toys.filter {
            it.toyName.lowercase().contains(q) ||
                it.toyCode.lowercase().contains(q) ||
                it.categoryName.lowercase().contains(q)
        }
    }

    val focusManager = LocalFocusManager.current
    val pendingQty = selectedOrder?.pendingToAssignQty ?: 0L
    val totalGridQty = gridRows.sumOf { it.qtyText.toLongOrNull() ?: 0L }
    val exceedsPending = selectedOrder != null && totalGridQty > pendingQty

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (canManage) {
            item(key = "artisan_placement_capsule") {
                CollapsibleSectionCapsule(
                    title = "Artisan Placement",
                    subtitle = if (activeArtisans.isEmpty()) {
                        "No active artisans available for placement"
                    } else {
                        "Tap to expand and assign pending orders to artisans"
                    },
                    icon = Icons.Default.AssignmentInd,
                    expanded = artisanPlacementExpanded,
                    onToggle = { artisanPlacementExpanded = !artisanPlacementExpanded },
                    badgeText = if (activeArtisans.isNotEmpty()) "${activeArtisans.size} active" else null,
                    borderColor = MaterialTheme.colorScheme.primary,
                    headerTestTag = "artisan_placement_capsule_header",
                    modifier = Modifier.testTag("artisan_placement_capsule")
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                            // Group 1: Order & Schedule Selection
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
                                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        FormSectionHeader(
                                            title = "Order Details",
                                            compact = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (selectedOrder != null) {
                                            Spacer(Modifier.width(8.dp))
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer
                                            ) {
                                                Text(
                                                    text = "Avail: $pendingQty pcs",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }

                                    DatePickerField(
                                        label = "Artisan Order Date *",
                                        selectedMillis = artisanOrderDateMillis,
                                        onDateSelected = { artisanOrderDateMillis = startOfDayMillis(it) }
                                    )

                                    OutlinedTextField(
                                        value = toySearchQuery,
                                        onValueChange = { toySearchQuery = it },
                                        placeholder = { Text("Search toy by name, code, or category...") },
                                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search toy") },
                                        trailingIcon = if (toySearchQuery.isNotEmpty()) {
                                            {
                                                IconButton(onClick = { toySearchQuery = "" }) {
                                                    Icon(Icons.Default.Close, contentDescription = "Clear toy search")
                                                }
                                            }
                                        } else null,
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("placement_toy_search_input")
                                    )

                                    ExposedDropdownMenuBox(
                                        expanded = toyExpanded,
                                        onExpandedChange = { toyExpanded = it }
                                    ) {
                                        OutlinedTextField(
                                            value = selectedToy?.let { "${it.toyName} (${it.toyCode})" } ?: "",
                                            onValueChange = {},
                                            readOnly = true,
                                            label = { Text("Toy Selected *") },
                                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = toyExpanded) },
                                            modifier = Modifier
                                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                                .fillMaxWidth()
                                        )
                                        ExposedDropdownMenu(
                                            expanded = toyExpanded,
                                            onDismissRequest = { toyExpanded = false },
                                            modifier = Modifier.background(MaterialTheme.colorScheme.surface)
                                        ) {
                                            if (filteredToys.isEmpty()) {
                                                DropdownMenuItem(
                                                    text = { Text("No matching toys") },
                                                    onClick = { toyExpanded = false }
                                                )
                                            } else {
                                                filteredToys.forEach { toy ->
                                                    val toyPending = orders.filter { it.toyId == toy.id }.sumOf { it.pendingToAssignQty }
                                                    DropdownMenuItem(
                                                        text = {
                                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                                Text(
                                                                    text = toy.toyName,
                                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                                        fontFamily = FontFamily.SansSerif,
                                                                        fontWeight = FontWeight.Bold,
                                                                        fontSize = 15.sp
                                                                    )
                                                                )
                                                                Text(
                                                                    text = "${toy.toyCode} • ${toy.categoryName} • Pending: $toyPending",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                )
                                                            }
                                                        },
                                                        onClick = {
                                                            selectedToy = toy
                                                            toyExpanded = false
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (selectedToy != null) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                                            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = selectedToy!!.toyName,
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontFamily = FontFamily.SansSerif,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 18.sp,
                                                        lineHeight = 22.sp
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "${selectedToy!!.toyCode} • ${selectedToy!!.categoryName}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }

                                    ExposedDropdownMenuBox(
                                        expanded = orderExpanded,
                                        onExpandedChange = { orderExpanded = it }
                                    ) {
                                        OutlinedTextField(
                                            value = selectedOrder?.let {
                                                "${it.orderCode} • Pending Qty: ${it.pendingToAssignQty} of ${it.quantity}"
                                            } ?: "No pending orders for this toy",
                                            onValueChange = {},
                                            readOnly = true,
                                            label = { Text("Pending Order *") },
                                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = orderExpanded) },
                                            modifier = Modifier
                                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                                .fillMaxWidth()
                                        )
                                        ExposedDropdownMenu(
                                            expanded = orderExpanded,
                                            onDismissRequest = { orderExpanded = false }
                                        ) {
                                            pendingOrdersForToy.forEach { ord ->
                                                DropdownMenuItem(
                                                    text = { Text("${ord.orderCode} • Pending: ${ord.pendingToAssignQty} (Due ${formatDate(ord.desiredDispatchDateMillis)})") },
                                                    onClick = {
                                                        selectedOrder = ord
                                                        orderExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Group 2: Artisan Assignment Grid
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                FormSectionHeader(
                                    title = "Artisan Assignment Grid",
                                    compact = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                if (activeArtisans.isEmpty()) {
                                    Surface(
                                        color = WarningAmber.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.4f)),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Warning,
                                                contentDescription = null,
                                                tint = WarningAmber,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "No active artisans available. Mark an artisan Active in the Artisans tab to assign orders.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = WarningAmber
                                            )
                                        }
                                    }
                                }

                                gridRows.forEachIndexed { index, row ->
                                    var artExpanded by remember(row.key) { mutableStateOf(false) }
                                    val qtyVal = row.qtyText.toLongOrNull() ?: 0L
                                    val rowErr = if (showValidation) {
                                        when {
                                            row.selectedArtisan == null -> "Select artisan"
                                            qtyVal <= 0L -> "Qty > 0"
                                            else -> null
                                        }
                                    } else null

                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
                                        border = BorderStroke(
                                            1.2.dp,
                                            if (rowErr != null) MaterialTheme.colorScheme.error.copy(alpha = 0.65f)
                                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                                ) {
                                                    Text(
                                                        text = "Artisan #${index + 1}",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                                    )
                                                }
                                                if (gridRows.size > 1) {
                                                    IconButton(
                                                        onClick = { pendingRemoveRowIndex = index },
                                                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Default.RemoveCircleOutline,
                                                            contentDescription = "Remove artisan row",
                                                            tint = MaterialTheme.colorScheme.error
                                                        )
                                                    }
                                                }
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                ExposedDropdownMenuBox(
                                                    expanded = artExpanded,
                                                    onExpandedChange = { artExpanded = it },
                                                    modifier = Modifier.weight(1.45f)
                                                ) {
                                                    OutlinedTextField(
                                                        value = row.selectedArtisan?.artisanName ?: "",
                                                        onValueChange = {},
                                                        readOnly = true,
                                                        singleLine = true,
                                                        label = { Text("Artisan") },
                                                        isError = rowErr != null && row.selectedArtisan == null,
                                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = artExpanded) },
                                                        modifier = Modifier
                                                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                                            .fillMaxWidth()
                                                    )
                                                    ExposedDropdownMenu(
                                                        expanded = artExpanded,
                                                        onDismissRequest = { artExpanded = false },
                                                        modifier = Modifier.background(MaterialTheme.colorScheme.surface)
                                                    ) {
                                                        activeArtisans.forEachIndexed { artIdx, artisan ->
                                                            val isSelected = row.selectedArtisan?.id == artisan.id
                                                            val rowBg = when {
                                                                isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
                                                                artIdx % 2 == 0 -> MaterialTheme.colorScheme.surface
                                                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)
                                                            }
                                                            val primaryTextColor = if (isSelected) {
                                                                MaterialTheme.colorScheme.onPrimaryContainer
                                                            } else {
                                                                MaterialTheme.colorScheme.onSurface
                                                            }
                                                            val secondaryTextColor = if (isSelected) {
                                                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                                            } else {
                                                                MaterialTheme.colorScheme.onSurfaceVariant
                                                            }
                                                            DropdownMenuItem(
                                                                text = {
                                                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                                        Text(
                                                                            text = artisan.artisanName,
                                                                            style = MaterialTheme.typography.bodyMedium,
                                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                                            color = primaryTextColor,
                                                                            maxLines = 1,
                                                                            overflow = TextOverflow.Ellipsis
                                                                        )
                                                                        Text(
                                                                            text = artisan.mobileNo,
                                                                            style = MaterialTheme.typography.labelSmall,
                                                                            fontFamily = JetBrainsMonoFontFamily,
                                                                            color = secondaryTextColor
                                                                        )
                                                                    }
                                                                },
                                                                trailingIcon = if (isSelected) {
                                                                    {
                                                                        Icon(
                                                                            imageVector = Icons.Default.Check,
                                                                            contentDescription = "Selected",
                                                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                                            modifier = Modifier.size(18.dp)
                                                                        )
                                                                    }
                                                                } else null,
                                                                colors = MenuDefaults.itemColors(
                                                                    textColor = primaryTextColor,
                                                                    trailingIconColor = primaryTextColor
                                                                ),
                                                                onClick = {
                                                                    gridRows[index] = row.copy(selectedArtisan = artisan)
                                                                    artExpanded = false
                                                                },
                                                                modifier = Modifier.background(rowBg)
                                                            )
                                                        }
                                                    }
                                                }

                                                OutlinedTextField(
                                                    value = row.qtyText,
                                                    onValueChange = { input ->
                                                        gridRows[index] = row.copy(qtyText = input.filter(Char::isDigit))
                                                    },
                                                    label = { Text("Qty") },
                                                    placeholder = { Text("e.g. 10") },
                                                    isError = rowErr != null || exceedsPending,
                                                    supportingText = rowErr?.let { { Text(it) } },
                                                    keyboardOptions = KeyboardOptions(
                                                        keyboardType = KeyboardType.Number,
                                                        imeAction = if (index < gridRows.lastIndex) ImeAction.Next else ImeAction.Done
                                                    ),
                                                    keyboardActions = KeyboardActions(
                                                        onNext = { focusManager.moveFocus(androidx.compose.ui.focus.FocusDirection.Down) },
                                                        onDone = { focusManager.clearFocus() }
                                                    ),
                                                    singleLine = true,
                                                    modifier = Modifier
                                                        .weight(0.75f)
                                                        .bringIntoViewOnIme()
                                                )
                                            }
                                        }
                                    }
                                }

                                OutlinedButton(
                                    enabled = activeArtisans.isNotEmpty(),
                                    onClick = {
                                        gridRows.add(PlacementRowState(key = rowSeed++, selectedArtisan = activeArtisans.firstOrNull()))
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag("add_artisan_row_button")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Add Artisan", fontWeight = FontWeight.SemiBold)
                                }
                            }

                            // Group 3: Allocation Summary & Submit
                            Surface(
                                color = if (exceedsPending) MaterialTheme.colorScheme.errorContainer
                                else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                border = BorderStroke(
                                    1.2.dp,
                                    if (exceedsPending) MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
                                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (exceedsPending) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Warning,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "Total assigned ($totalGridQty) exceeds pending order qty ($pendingQty)!",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        }
                                    } else {
                                        Column {
                                            Text(
                                                text = "Total Assigning",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                            )
                                            Text(
                                                text = "$totalGridQty pcs",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "Pending Available",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                            )
                                            Text(
                                                text = "$pendingQty pcs",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }
                            }

                        Button(
                            enabled = !isSubmitting && selectedOrder != null && !exceedsPending && totalGridQty > 0L,
                            onClick = {
                                showValidation = true
                                val validRows = gridRows.all {
                                    it.selectedArtisan != null && (it.qtyText.toLongOrNull() ?: 0L) > 0L
                                }
                                if (selectedOrder != null && validRows && !exceedsPending && totalGridQty > 0L) {
                                    showConfirm = true
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("submit_placement_button")
                        ) {
                            Text("Confirm Artisan Placement", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        item(key = "active_artisan_assignments_capsule") {
            CollapsibleSectionCapsule(
                title = "Active Artisan Assignments",
                subtitle = if (assignments.isEmpty()) "No placements recorded yet" else "Tap to expand or collapse assigned orders",
                icon = Icons.AutoMirrored.Filled.Assignment,
                expanded = assignmentsExpanded,
                onToggle = { assignmentsExpanded = !assignmentsExpanded },
                badgeText = "${assignments.size}",
                borderColor = MaterialTheme.colorScheme.secondary,
                headerTestTag = "active_artisan_assignments_header",
                modifier = Modifier.testTag("active_artisan_assignments_capsule")
            ) {
                if (assignments.isEmpty()) {
                    EmptyStateCard(
                        title = "No Artisan Placements Yet",
                        subtitle = "Assign pending order quantities to artisans above to start crochet production."
                    )
                } else {
                    val filteredAssignments = remember(assignments, assignmentSearchQuery) {
                        val q = assignmentSearchQuery.trim().lowercase()
                        if (q.isEmpty()) assignments
                        else assignments.filter {
                            it.artisanName.lowercase().contains(q) ||
                                it.orderCode.lowercase().contains(q) ||
                                it.toyName.lowercase().contains(q)
                        }
                    }
                    val displayedAssignments = if (showAllAssignments) filteredAssignments else filteredAssignments.take(3)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        CompactSearchField(
                            query = assignmentSearchQuery,
                            onQueryChange = { assignmentSearchQuery = it },
                            placeholder = "Search artisan, order no., or toy...",
                            modifier = Modifier.testTag("active_assignments_search_input")
                        )

                        if (filteredAssignments.isEmpty()) {
                            EmptyStateCard(
                                title = "No Matching Assignments",
                                subtitle = "Try a different artisan name, order number, or toy name."
                            )
                        } else {
                            displayedAssignments.forEach { assignment ->
                                val recordedBy = formatRecordedByLabel(
                                    assignment.recordedByName, assignment.recordedByRole, assignment.recordedByUid, assignment.userId, usersById
                                )
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.42f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        // Top bar: Order No. on left, Balance + Delete on top right next to Order No.
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = Color(0xFFFDF0E5),
                                                border = BorderStroke(1.dp, Color(0xFFECCDB8))
                                            ) {
                                                Text(
                                                    text = assignment.orderCode,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF3E2723),
                                                    softWrap = false,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = if (assignment.pendingBalanceQty > 0L) WarningAmber.copy(alpha = 0.14f) else SuccessGreen.copy(alpha = 0.14f)
                                                ) {
                                                    Text(
                                                        text = "Bal: ${assignment.pendingBalanceQty}/${assignment.qtyAssigned}",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontFamily = JetBrainsMonoFontFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (assignment.pendingBalanceQty > 0L) WarningAmber else SuccessGreen,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    )
                                                }
                                                if (canDelete && (assignment.completedQty == 0L || canOverrideDispatched)) {
                                                    IconButton(
                                                        onClick = { deletingAssignment = assignment },
                                                        modifier = Modifier
                                                            .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                                                            .testTag("delete_assignment_${assignment.id}")
                                                    ) {
                                                        Icon(
                                                            Icons.Default.Delete,
                                                            contentDescription = "Delete assignment ${assignment.orderCode}",
                                                            tint = MaterialTheme.colorScheme.error,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Text(
                                            text = assignment.artisanName,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = FontFamily.SansSerif,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 17.sp,
                                                lineHeight = 22.sp
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            softWrap = true
                                        )

                                        Text(
                                            text = assignment.toyName,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontFamily = FontFamily.SansSerif,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 15.5.sp,
                                                lineHeight = 20.sp
                                            ),
                                            color = MaterialTheme.colorScheme.primary,
                                            softWrap = true
                                        )

                                        Text(
                                            text = "Assigned: ${formatDate(assignment.artisanOrderDateMillis)} • Completed: ${assignment.completedQty} pcs" +
                                                (if (recordedBy != null) " • $recordedBy" else ""),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            softWrap = true
                                        )
                                    }
                                }
                            }
                            if (filteredAssignments.size > 3) {
                                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    TextButton(
                                        onClick = { showAllAssignments = !showAllAssignments },
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 44.dp)
                                            .testTag("active_assignments_show_more")
                                    ) {
                                        Icon(
                                            imageVector = if (showAllAssignments) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (showAllAssignments) "Show Less" else "Show More (${filteredAssignments.size - 3} more)")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    deletingAssignment?.let { asg ->
        ConfirmationDialog(
            title = "Delete Artisan Placement",
            message = "Remove placement of ${asg.qtyAssigned} pcs (${asg.orderCode}) for ${asg.artisanName}?",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                onDeleteAssignment(asg.id)
                deletingAssignment = null
            },
            onDismiss = { deletingAssignment = null }
        )
    }

    pendingRemoveRowIndex?.let { removeIdx ->
        val row = gridRows.getOrNull(removeIdx)
        val artisanLabel = row?.selectedArtisan?.artisanName ?: "Artisan #${removeIdx + 1}"
        ConfirmationDialog(
            title = "Remove Artisan Entry",
            message = "Remove Artisan #${removeIdx + 1} ($artisanLabel) from Artisan Assignment Grid?",
            confirmLabel = "Remove",
            isDestructive = true,
            onConfirm = {
                if (removeIdx in gridRows.indices && gridRows.size > 1) {
                    gridRows.removeAt(removeIdx)
                }
                pendingRemoveRowIndex = null
            },
            onDismiss = { pendingRemoveRowIndex = null }
        )
    }

    if (showConfirm && selectedOrder != null) {
        val unitMaterialCost = toys.firstOrNull { it.id == selectedOrder!!.toyId }?.totalMaterialCost ?: 0.0
        val drafts = gridRows.mapNotNull { row ->
            val art = row.selectedArtisan ?: return@mapNotNull null
            val q = row.qtyText.toLongOrNull() ?: return@mapNotNull null
            if (q > 0L) AssignmentPlacementDraft(art, q, unitMaterialCost) else null
        }
        ConfirmationDialog(
            title = "Confirm Order Placement",
            message = "Assign ${drafts.sumOf { it.qtyAssigned }} pcs of ${selectedOrder!!.orderCode} across ${drafts.size} artisan(s)?",
            confirmLabel = "Assign",
            onConfirm = {
                showConfirm = false
                onPlaceOrderToArtisans(selectedOrder!!, artisanOrderDateMillis, drafts) {
                    gridRows.clear()
                    gridRows.add(PlacementRowState(key = rowSeed++, selectedArtisan = activeArtisans.firstOrNull()))
                    showValidation = false
                    showAddAnotherPlacementDialog = true
                }
            },
            onDismiss = { showConfirm = false }
        )
    }

    if (showAddAnotherPlacementDialog) {
        ConfirmationDialog(
            title = "Artisan Placement Recorded",
            message = "Artisan placement saved successfully. Do you want to assign another order?",
            confirmLabel = "Yes",
            dismissLabel = "No",
            iconVector = Icons.Default.CheckCircle,
            iconTint = SuccessGreen,
            onConfirm = {
                showAddAnotherPlacementDialog = false
                artisanPlacementExpanded = true
            },
            onDismiss = {
                artisanOrderDateMillis = startOfDayMillis(System.currentTimeMillis())
                toySearchQuery = ""
                gridRows.clear()
                gridRows.add(PlacementRowState(key = rowSeed++, selectedArtisan = activeArtisans.firstOrNull()))
                showValidation = false
                artisanPlacementExpanded = false
                showAddAnotherPlacementDialog = false
            }
        )
    }
}
