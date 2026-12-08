package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DispatchEntryDraft
import com.example.model.ArtisanAssignment
import com.example.model.ArtisanProgressEvent
import com.example.model.OrderDispatch
import com.example.model.ProgressEventStatus
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.model.Validators
import com.example.model.formatDate
import com.example.model.formatInr
import com.example.model.startOfDayMillis
import com.example.ui.components.CollapsibleSectionCapsule
import com.example.ui.components.CompactSearchField
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FormSectionHeader
import com.example.ui.components.LocalShowRecordedBy
import com.example.ui.components.MediaPickerField
import com.example.ui.components.RoleRestrictedBanner
import com.example.ui.components.bringIntoViewOnIme
import com.example.ui.components.formatRecordedByLabel
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SuccessGreen

private data class DispatchRowState(
    val key: Long,
    val selectedArtisanId: String? = null,
    val selectedArtisanName: String = "",
    val selectedAssignment: ArtisanAssignment? = null,
    val completedNowText: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DispatchScreen(
    userProfile: UserProfile?,
    effectiveRole: UserRole,
    assignments: List<ArtisanAssignment>,
    progressEvents: List<ArtisanProgressEvent> = emptyList(),
    dispatches: List<OrderDispatch>,
    usersById: Map<String, UserProfile> = emptyMap(),
    isSubmitting: Boolean,
    onCreateDispatch: (
        dispatchDateMillis: Long, dispatchCity: String, dispatchedBy: String,
        bundleWeightKg: Double, courierCharges: Double, bundlePhotoUri: String?,
        receiptUri: String?, receiptName: String?,
        entries: List<DispatchEntryDraft>, onDone: (String) -> Unit
    ) -> Unit,
    onDeleteDispatch: (String) -> Unit = {},
    onNavigateToOrders: () -> Unit = {}
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val canDispatch = effectiveRole.canDispatch()
    val canDelete = effectiveRole.canDeleteRecords()
    val today = remember { startOfDayMillis(System.currentTimeMillis()) }

    val productionByAssignment = remember(assignments, progressEvents) {
        assignments.associate { asg ->
            asg.id to Validators.computeAssignmentProductionProgress(asg, progressEvents)
        }
    }
    // Only assignments & artisans with verified received quantity that has not yet been dispatched (readyToDispatchQty > 0)
    val eligibleAssignments = remember(assignments, productionByAssignment) {
        assignments.filter { asg ->
            val prod = productionByAssignment[asg.id]
            asg.pendingBalanceQty > 0L && (prod?.readyToDispatchQty ?: 0L) > 0L
        }
    }
    val eligibleAssignmentIds = remember(eligibleAssignments) {
        eligibleAssignments.map { it.id }.toSet()
    }
    val eligibleArtisans = remember(eligibleAssignments) {
        eligibleAssignments
            .groupBy { it.artisanId }
            .map { (id, list) -> id to list.first().artisanName }
            .sortedBy { it.second }
    }

    val dispatchCityOptions = remember { listOf("Surat", "Mumbai") }
    var dispatchDateMillis by remember { mutableStateOf(today) }
    var dispatchCity by remember { mutableStateOf("") }
    var dispatchCityExpanded by remember { mutableStateOf(false) }
    var dispatchedBy by remember {
        mutableStateOf(userProfile?.displayName?.ifBlank { "" } ?: "")
    }
    LaunchedEffect(userProfile?.displayName) {
        val name = userProfile?.displayName?.trim().orEmpty()
        if (dispatchedBy.isBlank() && name.isNotEmpty()) {
            dispatchedBy = name
        }
    }
    var bundleWeightText by remember { mutableStateOf("") }
    var courierChargesText by remember { mutableStateOf("") }
    var bundlePhotoUri by remember { mutableStateOf<String?>(null) }
    var receiptUri by remember { mutableStateOf<String?>(null) }
    var receiptName by remember { mutableStateOf<String?>(null) }

    var rowSeed by remember { mutableStateOf(1L) }
    val gridRows = remember { mutableStateListOf(DispatchRowState(key = 0L)) }
    LaunchedEffect(eligibleAssignments, eligibleAssignmentIds) {
        for (i in gridRows.indices) {
            val currentRow = gridRows[i]
            val artId = currentRow.selectedArtisanId ?: continue
            val selectedAsg = currentRow.selectedAssignment
            if (selectedAsg != null && selectedAsg.id !in eligibleAssignmentIds) {
                val nextOrd = eligibleAssignments.firstOrNull { it.artisanId == artId }
                if (nextOrd != null) {
                    val readyQty = (productionByAssignment[nextOrd.id]?.readyToDispatchQty ?: 0L)
                        .coerceIn(0L, nextOrd.pendingBalanceQty)
                    gridRows[i] = currentRow.copy(
                        selectedAssignment = nextOrd,
                        completedNowText = if (readyQty > 0L) readyQty.toString() else ""
                    )
                } else {
                    gridRows[i] = DispatchRowState(key = currentRow.key)
                }
            }
        }
    }
    var showValidation by remember { mutableStateOf(false) }
    var showConfirm by remember { mutableStateOf(false) }
    var showAddAnotherDialog by remember { mutableStateOf(false) }
    var pendingRemoveRowIndex by remember { mutableStateOf<Int?>(null) }
    var deletingDispatch by remember { mutableStateOf<OrderDispatch?>(null) }
    var recordDispatchExpanded by rememberSaveable { mutableStateOf(false) }
    var dispatchListExpanded by rememberSaveable { mutableStateOf(false) }

    val receiptLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            receiptUri = uri.toString()
            receiptName = queryFileDisplayName(context, uri) ?: "dispatch_receipt.pdf"
        }
    }

    val cityErr = if (showValidation) Validators.validateRequired(dispatchCity, "Dispatch City") else null
    val byErr = if (showValidation) Validators.validateRequired(dispatchedBy, "Dispatched By") else null
    val weightErr = if (showValidation) Validators.validatePositiveDouble(bundleWeightText, "Bundle Weight") else null
    val courierErr = if (showValidation && courierChargesText.isNotBlank()) {
        Validators.validateNonNegativeDouble(courierChargesText, "Courier Charges")
    } else null

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!canDispatch) {
                item {
                    RoleRestrictedBanner(requiredRoleText = "Admin or Dispatcher")
                }
            }

            if (canDispatch) {
                item(key = "record_order_dispatch_capsule") {
                    CollapsibleSectionCapsule(
                        title = "Record Order Dispatch",
                        subtitle = if (eligibleArtisans.isEmpty()) {
                            "No pending artisan orders ready to dispatch"
                        } else {
                            "Tap to expand and record a new dispatch bundle"
                        },
                        icon = Icons.Default.LocalShipping,
                        expanded = recordDispatchExpanded,
                        onToggle = { recordDispatchExpanded = !recordDispatchExpanded },
                        headerTestTag = "record_order_dispatch_capsule_header",
                        badgeText = if (eligibleArtisans.isNotEmpty()) "${eligibleArtisans.size} ready" else null,
                        borderColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("record_order_dispatch_capsule")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                                // Group 1: Dispatch Details
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
                                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        FormSectionHeader(title = "Dispatch Details", compact = true)

                                        DatePickerField(
                                            label = "Dispatch Date *",
                                            selectedMillis = dispatchDateMillis,
                                            onDateSelected = { dispatchDateMillis = startOfDayMillis(it) }
                                        )

                                        ExposedDropdownMenuBox(
                                            expanded = dispatchCityExpanded,
                                            onExpandedChange = { dispatchCityExpanded = it }
                                        ) {
                                            OutlinedTextField(
                                                value = dispatchCity,
                                                onValueChange = {},
                                                readOnly = true,
                                                label = { Text("Dispatch City *") },
                                                placeholder = { Text("Select city") },
                                                isError = cityErr != null,
                                                supportingText = cityErr?.let { { Text(it) } },
                                                trailingIcon = {
                                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = dispatchCityExpanded)
                                                },
                                                singleLine = true,
                                                modifier = Modifier
                                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                                    .fillMaxWidth()
                                                    .testTag("dispatch_city_input")
                                            )
                                            ExposedDropdownMenu(
                                                expanded = dispatchCityExpanded,
                                                onDismissRequest = { dispatchCityExpanded = false },
                                                modifier = Modifier.background(MaterialTheme.colorScheme.surface)
                                            ) {
                                                dispatchCityOptions.forEachIndexed { idx, city ->
                                                    val isSelected = dispatchCity == city
                                                    val rowBg = when {
                                                        isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
                                                        idx % 2 == 0 -> MaterialTheme.colorScheme.surface
                                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)
                                                    }
                                                    val contentColor = if (isSelected) {
                                                        MaterialTheme.colorScheme.onPrimaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    }
                                                    DropdownMenuItem(
                                                        text = {
                                                            Text(
                                                                text = city,
                                                                style = MaterialTheme.typography.bodyMedium,
                                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                                color = contentColor
                                                            )
                                                        },
                                                        trailingIcon = if (isSelected) {
                                                            {
                                                                Icon(
                                                                    imageVector = Icons.Default.Check,
                                                                    contentDescription = "Selected",
                                                                    tint = contentColor,
                                                                    modifier = Modifier.size(18.dp)
                                                                )
                                                            }
                                                        } else null,
                                                        colors = MenuDefaults.itemColors(
                                                            textColor = contentColor,
                                                            trailingIconColor = contentColor
                                                        ),
                                                        onClick = {
                                                            dispatchCity = city
                                                            dispatchCityExpanded = false
                                                        },
                                                        modifier = Modifier
                                                            .background(rowBg)
                                                            .testTag("dispatch_city_option_${city.lowercase()}")
                                                    )
                                                }
                                            }
                                        }

                                        OutlinedTextField(
                                            value = dispatchedBy,
                                            onValueChange = { dispatchedBy = it },
                                            label = { Text("Dispatched By (Name) *") },
                                            placeholder = { Text("e.g. Studio Coordinator") },
                                            isError = byErr != null,
                                            supportingText = byErr?.let { { Text(it) } },
                                            keyboardOptions = KeyboardOptions(
                                                capitalization = KeyboardCapitalization.Words,
                                                imeAction = ImeAction.Next
                                            ),
                                            keyboardActions = KeyboardActions(
                                                onNext = { focusManager.moveFocus(FocusDirection.Down) }
                                            ),
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth().bringIntoViewOnIme().testTag("dispatched_by_input")
                                        )
                                    }
                                }

                                // Group 2: Dispatch Grid
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    FormSectionHeader(
                                        title = "Dispatch Grid",
                                        compact = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    if (eligibleArtisans.isEmpty()) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(14.dp),
                                                verticalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Text(
                                                    text = "No artisans currently have verified received toys waiting to be dispatched. Once an artisan submits progress and Admin verifies it, they appear here until dispatched.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                OutlinedButton(
                                                    onClick = onNavigateToOrders,
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier
                                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                        .testTag("dispatch_go_to_orders_button")
                                                ) {
                                                    Text("Go to Orders & Placement")
                                                }
                                            }
                                        }
                                    } else {
                                        gridRows.forEachIndexed { index, row ->
                                            val artisanReceivedOrders = remember(eligibleAssignments, row.selectedArtisanId) {
                                                eligibleAssignments.filter { it.artisanId == row.selectedArtisanId }
                                            }
                                            var artExpanded by remember(row.key) { mutableStateOf(false) }
                                            var ordExpanded by remember(row.key) { mutableStateOf(false) }

                                            val selectedProdForRow = row.selectedAssignment?.let { asg ->
                                                productionByAssignment[asg.id]
                                                    ?: Validators.computeAssignmentProductionProgress(asg, progressEvents)
                                            }
                                            val remainingAssigned = row.selectedAssignment?.pendingBalanceQty ?: 0L
                                            val receivedQty = (selectedProdForRow?.readyToDispatchQty ?: 0L)
                                                .coerceIn(0L, remainingAssigned)
                                            val balanceBaseQty = receivedQty
                                            val completedNow = row.completedNowText.toLongOrNull() ?: 0L
                                            val balanceAfter = (balanceBaseQty - completedNow).coerceAtLeast(0L)
                                            val qtyInvalid = row.selectedAssignment != null &&
                                                (completedNow <= 0L || completedNow > balanceBaseQty)
                                            val entryHasError = (showValidation && (row.selectedArtisanId == null || row.selectedAssignment == null || qtyInvalid)) ||
                                                (row.completedNowText.isNotEmpty() && qtyInvalid)

                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
                                                border = BorderStroke(
                                                    1.2.dp,
                                                    if (entryHasError) MaterialTheme.colorScheme.error.copy(alpha = 0.75f)
                                                    else MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
                                                ),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                                                text = "Entry #${index + 1}",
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
                                                                    contentDescription = "Remove entry",
                                                                    tint = MaterialTheme.colorScheme.error
                                                                )
                                                            }
                                                        }
                                                    }

                                                    ExposedDropdownMenuBox(
                                                        expanded = artExpanded,
                                                        onExpandedChange = { artExpanded = it }
                                                    ) {
                                                        OutlinedTextField(
                                                            value = row.selectedArtisanName,
                                                            onValueChange = {},
                                                            readOnly = true,
                                                            label = { Text("Artisan Name (Pending > 0) *") },
                                                            isError = showValidation && row.selectedArtisanId == null,
                                                            supportingText = if (showValidation && row.selectedArtisanId == null) {
                                                                { Text("Select an artisan with pending qty") }
                                                            } else null,
                                                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = artExpanded) },
                                                            modifier = Modifier
                                                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                                                .fillMaxWidth()
                                                        )
                                                        ExposedDropdownMenu(
                                                            expanded = artExpanded,
                                                            onDismissRequest = { artExpanded = false }
                                                        ) {
                                                            eligibleArtisans.forEach { (artId, artName) ->
                                                                DropdownMenuItem(
                                                                    text = { Text(artName) },
                                                                    onClick = {
                                                                        val firstOrd = eligibleAssignments.firstOrNull { it.artisanId == artId }
                                                                        val initialQty = firstOrd?.let { asg ->
                                                                            (productionByAssignment[asg.id]?.readyToDispatchQty
                                                                                ?: Validators.computeAssignmentProductionProgress(asg, progressEvents).readyToDispatchQty)
                                                                                .coerceIn(0L, asg.pendingBalanceQty)
                                                                        } ?: 0L
                                                                        gridRows[index] = row.copy(
                                                                            selectedArtisanId = artId,
                                                                            selectedArtisanName = artName,
                                                                            selectedAssignment = firstOrd,
                                                                            completedNowText = if (initialQty > 0L) initialQty.toString() else ""
                                                                        )
                                                                        artExpanded = false
                                                                    }
                                                                )
                                                            }
                                                        }
                                                    }

                                                    if (row.selectedArtisanId != null) {
                                                        val selectedProd = row.selectedAssignment?.let { asg ->
                                                            productionByAssignment[asg.id] ?: Validators.computeAssignmentProductionProgress(asg, progressEvents)
                                                        }
                                                        val selectedReceivedQty = row.selectedAssignment?.let { asg ->
                                                            (selectedProd?.readyToDispatchQty ?: 0L).coerceIn(0L, asg.pendingBalanceQty)
                                                        } ?: 0L
                                                        val selectedPendingBal = selectedProd?.pendingPiecesQty ?: (row.selectedAssignment?.pendingBalanceQty ?: 0L)

                                                        val displayOrderText = row.selectedAssignment?.let { asg ->
                                                            "${asg.toyName} (${asg.orderCode}) • Received: $selectedReceivedQty pcs • Pending: $selectedPendingBal pcs (of ${asg.qtyAssigned})"
                                                        } ?: ""

                                                        ExposedDropdownMenuBox(
                                                            expanded = ordExpanded,
                                                            onExpandedChange = { ordExpanded = it }
                                                        ) {
                                                            OutlinedTextField(
                                                                value = displayOrderText,
                                                                onValueChange = {},
                                                                readOnly = true,
                                                                label = { Text("Assigned Order *") },
                                                                isError = showValidation && row.selectedAssignment == null,
                                                                supportingText = if (showValidation && row.selectedAssignment == null) {
                                                                    { Text("Select an assigned order") }
                                                                } else null,
                                                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = ordExpanded) },
                                                                modifier = Modifier
                                                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                                                    .fillMaxWidth()
                                                            )
                                                            ExposedDropdownMenu(
                                                                expanded = ordExpanded,
                                                                onDismissRequest = { ordExpanded = false }
                                                            ) {
                                                                artisanReceivedOrders.forEach { asg ->
                                                                    val prodProgress = productionByAssignment[asg.id]
                                                                        ?: Validators.computeAssignmentProductionProgress(asg, progressEvents)
                                                                    val readyQty = prodProgress.readyToDispatchQty.coerceIn(0L, asg.pendingBalanceQty)
                                                                    val pendingBal = prodProgress.pendingPiecesQty
                                                                    DropdownMenuItem(
                                                                        text = {
                                                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                                                Text(
                                                                                    text = "${asg.toyName} • ${asg.orderCode}",
                                                                                    style = MaterialTheme.typography.bodyMedium,
                                                                                    fontWeight = FontWeight.SemiBold
                                                                                )
                                                                                Text(
                                                                                    text = "Assigned: ${asg.qtyAssigned} pcs • Received: $readyQty pcs • Pending Balance: $pendingBal pcs",
                                                                                    style = MaterialTheme.typography.bodySmall,
                                                                                    color = if (readyQty > 0L) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                                                                    fontFamily = JetBrainsMonoFontFamily
                                                                                )
                                                                            }
                                                                        },
                                                                        onClick = {
                                                                            gridRows[index] = row.copy(
                                                                                selectedAssignment = asg,
                                                                                completedNowText = if (readyQty > 0L) readyQty.toString() else ""
                                                                            )
                                                                            ordExpanded = false
                                                                        }
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }

                                                    if (row.selectedAssignment != null) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                            verticalAlignment = Alignment.Top
                                                        ) {
                                                            OutlinedTextField(
                                                                value = row.completedNowText,
                                                                onValueChange = { input ->
                                                                    val digits = input.filter(Char::isDigit)
                                                                    val parsed = digits.toLongOrNull()
                                                                    if (digits.isEmpty() || parsed == null || balanceBaseQty <= 0L || parsed <= balanceBaseQty) {
                                                                        gridRows[index] = row.copy(completedNowText = digits)
                                                                    }
                                                                },
                                                                label = { Text("Completed Qty *") },
                                                                placeholder = { Text("e.g. $balanceBaseQty") },
                                                                isError = (showValidation || row.completedNowText.isNotEmpty()) && qtyInvalid,
                                                                supportingText = if ((showValidation || row.completedNowText.isNotEmpty()) && qtyInvalid) {
                                                                    { Text("1 to $balanceBaseQty") }
                                                                } else null,
                                                                keyboardOptions = KeyboardOptions(
                                                                    keyboardType = KeyboardType.Number,
                                                                    imeAction = ImeAction.Next
                                                                ),
                                                                keyboardActions = KeyboardActions(
                                                                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                                                                ),
                                                                singleLine = true,
                                                                modifier = Modifier.weight(1f).bringIntoViewOnIme()
                                                            )
                                                            OutlinedTextField(
                                                                value = balanceAfter.toString(),
                                                                onValueChange = {},
                                                                readOnly = true,
                                                                label = { Text("Balance Qty (Auto)") },
                                                                singleLine = true,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        OutlinedButton(
                                            enabled = eligibleArtisans.isNotEmpty(),
                                            onClick = { gridRows.add(DispatchRowState(key = rowSeed++)) },
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                .testTag("add_dispatch_row")
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Add Dispatch Entry", fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }

                                // Group 3: Bundle, Shipping & Attachments
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
                                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        FormSectionHeader(title = "Bundle & Shipping", compact = true)

                                        OutlinedTextField(
                                            value = bundleWeightText,
                                            onValueChange = { bundleWeightText = it },
                                            label = { Text("Bundle Weight (kg) *") },
                                            placeholder = { Text("e.g. 2.5") },
                                            isError = weightErr != null,
                                            supportingText = weightErr?.let { { Text(it) } },
                                            keyboardOptions = KeyboardOptions(
                                                keyboardType = KeyboardType.Decimal,
                                                imeAction = ImeAction.Next
                                            ),
                                            keyboardActions = KeyboardActions(
                                                onNext = { focusManager.moveFocus(FocusDirection.Down) }
                                            ),
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth().bringIntoViewOnIme().testTag("bundle_weight_input")
                                        )

                                        OutlinedTextField(
                                            value = courierChargesText,
                                            onValueChange = { courierChargesText = it },
                                            label = { Text("Courier Charges (₹)") },
                                            placeholder = { Text("e.g. 150.00 (optional)") },
                                            isError = courierErr != null,
                                            supportingText = courierErr?.let { { Text(it) } },
                                            keyboardOptions = KeyboardOptions(
                                                keyboardType = KeyboardType.Decimal,
                                                imeAction = ImeAction.Done
                                            ),
                                            keyboardActions = KeyboardActions(
                                                onDone = { focusManager.clearFocus() }
                                            ),
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth().bringIntoViewOnIme().testTag("courier_charges_input")
                                        )

                                        MediaPickerField(
                                            label = "Bundle Photo",
                                            photoUri = bundlePhotoUri,
                                            onPhotoSelected = { bundlePhotoUri = it }
                                        )

                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Text("Dispatch Receipt (PDF / File)", style = MaterialTheme.typography.labelLarge)
                                                    Text(
                                                        text = receiptName ?: "No receipt attached",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = if (receiptName != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Spacer(Modifier.width(8.dp))
                                                OutlinedButton(
                                                    onClick = {
                                                        receiptLauncher.launch(arrayOf("application/pdf", "image/*"))
                                                    },
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                ) {
                                                    Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Attach")
                                                }
                                            }
                                        }
                                    }
                                }

                                val totalDispatchQty = gridRows.sumOf { it.completedNowText.toLongOrNull() ?: 0L }
                                val rowsValid = gridRows.all { row ->
                                    val asg = row.selectedAssignment ?: return@all false
                                    val prod = productionByAssignment[asg.id]
                                        ?: Validators.computeAssignmentProductionProgress(asg, progressEvents)
                                    val maxQty = prod.readyToDispatchQty.coerceIn(0L, asg.pendingBalanceQty)
                                    val q = row.completedNowText.toLongOrNull() ?: 0L
                                    maxQty > 0L && q in 1L..maxQty
                                } && gridRows.groupBy { it.selectedAssignment?.id }.all { (id, rowsForAsg) ->
                                    if (id == null) true
                                    else {
                                        val asg = rowsForAsg.first().selectedAssignment!!
                                        val prod = productionByAssignment[asg.id]
                                            ?: Validators.computeAssignmentProductionProgress(asg, progressEvents)
                                        val maxQty = prod.readyToDispatchQty.coerceIn(0L, asg.pendingBalanceQty)
                                        rowsForAsg.sumOf { it.completedNowText.toLongOrNull() ?: 0L } <= maxQty
                                    }
                                }

                                if (eligibleArtisans.isNotEmpty() && totalDispatchQty > 0L) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Dispatching Total (${gridRows.size} ${if (gridRows.size == 1) "entry" else "entries"})",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            Text(
                                                text = "$totalDispatchQty pcs",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }

                                if (showValidation && !rowsValid && eligibleArtisans.isNotEmpty()) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.errorContainer,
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
                                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "Select an artisan, order, and valid Completed Qty for every Dispatch Grid entry.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        }
                                    }
                                }

                                Button(
                                    enabled = !isSubmitting && eligibleArtisans.isNotEmpty(),
                                    onClick = {
                                        showValidation = true
                                        val headerValid = Validators.validateRequired(dispatchCity, "City") == null &&
                                            Validators.validateRequired(dispatchedBy, "Dispatched By") == null &&
                                            Validators.validatePositiveDouble(bundleWeightText, "Weight") == null &&
                                            (courierChargesText.isBlank() ||
                                                Validators.validateNonNegativeDouble(courierChargesText, "Courier Charges") == null)
                                        if (headerValid && rowsValid) {
                                            showConfirm = true
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag("submit_dispatch_button")
                                ) {
                                    Text("Submit Dispatch", fontWeight = FontWeight.SemiBold)
                                }
                        }
                    }
                }
            }

            item(key = "dispatch_list_capsule") {
                CollapsibleSectionCapsule(
                    title = "Dispatch List",
                    subtitle = if (dispatches.isEmpty()) "No dispatches recorded yet" else "Tap to expand or collapse dispatch records",
                    icon = Icons.Default.LocalShipping,
                    expanded = dispatchListExpanded,
                    onToggle = { dispatchListExpanded = !dispatchListExpanded },
                    headerTestTag = "dispatch_list_capsule_header",
                    badgeText = "${dispatches.size}",
                    borderColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.testTag("dispatch_list_capsule")
                ) {
                    if (dispatches.isEmpty()) {
                        EmptyStateCard(
                            title = "No Dispatches Recorded",
                            subtitle = "Recorded dispatch bundles will appear here with city, weight, receipt, and balance updates."
                        )
                    } else {
                        var dispatchSearchQuery by rememberSaveable { mutableStateOf("") }
                        var showAllDispatches by rememberSaveable { mutableStateOf(false) }
                        val showRecordedBy = LocalShowRecordedBy.current
                        val filteredDispatches = remember(dispatches, dispatchSearchQuery, showRecordedBy) {
                            val q = dispatchSearchQuery.trim().lowercase()
                            val sorted = dispatches.sortedByDescending { it.dispatchDateMillis }
                            if (q.isEmpty()) sorted
                            else sorted.filter { dispatch ->
                                dispatch.dispatchCode.lowercase().contains(q) ||
                                    dispatch.dispatchCity.lowercase().contains(q) ||
                                    dispatch.dispatchedBy.lowercase().contains(q) ||
                                    (showRecordedBy && dispatch.recordedByName.lowercase().contains(q)) ||
                                    dispatch.items.any { item ->
                                        item.artisanName.lowercase().contains(q) ||
                                            item.orderCode.lowercase().contains(q) ||
                                            item.toyName.lowercase().contains(q)
                                    }
                            }
                        }
                        val displayDispatches = if (showAllDispatches) filteredDispatches else filteredDispatches.take(3)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            CompactSearchField(
                                query = dispatchSearchQuery,
                                onQueryChange = { dispatchSearchQuery = it },
                                placeholder = "Search dispatch no., city, artisan, or toy...",
                                modifier = Modifier.testTag("dispatch_list_search_input")
                            )
                            if (filteredDispatches.isEmpty()) {
                                EmptyStateCard(
                                    title = "No Matching Dispatches",
                                    subtitle = "Try a different dispatch no., city, artisan, order no., or toy name."
                                )
                            } else {
                                displayDispatches.forEachIndexed { idx, dispatch ->
                                    val recordedBy = formatRecordedByLabel(
                                        dispatch.recordedByName, dispatch.recordedByRole, dispatch.recordedByUid, dispatch.userId, usersById
                                    )
                                    DispatchHistoryCard(
                                        dispatch = dispatch,
                                        rowIndex = idx,
                                        recordedByLabel = recordedBy,
                                        canDelete = canDelete,
                                        onDelete = { deletingDispatch = dispatch }
                                    )
                                }
                                if (filteredDispatches.size > 3) {
                                    TextButton(
                                        onClick = { showAllDispatches = !showAllDispatches },
                                        modifier = Modifier
                                            .align(Alignment.CenterHorizontally)
                                            .defaultMinSize(minHeight = 44.dp)
                                            .testTag("dispatch_list_show_more_button")
                                    ) {
                                        Icon(
                                            imageVector = if (showAllDispatches) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (showAllDispatches) "Show Less" else "Show More (${filteredDispatches.size - 3} more)")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showConfirm) {
        val drafts = gridRows.mapNotNull { row ->
            val asg = row.selectedAssignment ?: return@mapNotNull null
            val q = row.completedNowText.toLongOrNull() ?: return@mapNotNull null
            DispatchEntryDraft(asg, q)
        }
        val parsedCourier = courierChargesText.trim().toDoubleOrNull() ?: 0.0
        ConfirmationDialog(
            title = "Confirm Dispatch",
            message = "Dispatch ${drafts.sumOf { it.completedNowQty }} pcs (${bundleWeightText} kg) to ${dispatchCity.trim()}" +
                (if (parsedCourier > 0.0) " • Courier: ${formatInr(parsedCourier)}?" else "?"),
            confirmLabel = "Dispatch",
            onConfirm = {
                showConfirm = false
                onCreateDispatch(
                    dispatchDateMillis,
                    dispatchCity.trim(),
                    dispatchedBy.trim(),
                    bundleWeightText.trim().toDouble(),
                    parsedCourier,
                    bundlePhotoUri,
                    receiptUri,
                    receiptName,
                    drafts
                ) {
                    dispatchCity = ""
                    bundleWeightText = ""
                    courierChargesText = ""
                    bundlePhotoUri = null
                    receiptUri = null
                    receiptName = null
                    gridRows.clear()
                    gridRows.add(DispatchRowState(key = rowSeed++))
                    showValidation = false
                    showAddAnotherDialog = true
                }
            },
            onDismiss = { showConfirm = false }
        )
    }

    if (showAddAnotherDialog) {
        ConfirmationDialog(
            title = "Dispatch Recorded",
            message = "Dispatch bundle saved successfully. Do you want to record another dispatch?",
            confirmLabel = "Yes",
            dismissLabel = "No",
            iconVector = Icons.Default.CheckCircle,
            iconTint = SuccessGreen,
            onConfirm = {
                showAddAnotherDialog = false
                recordDispatchExpanded = true
            },
            onDismiss = {
                dispatchDateMillis = startOfDayMillis(System.currentTimeMillis())
                dispatchCity = ""
                bundleWeightText = ""
                courierChargesText = ""
                bundlePhotoUri = null
                receiptUri = null
                receiptName = null
                gridRows.clear()
                gridRows.add(DispatchRowState(key = rowSeed++))
                showValidation = false
                recordDispatchExpanded = false
                showAddAnotherDialog = false
            }
        )
    }

    pendingRemoveRowIndex?.let { removeIdx ->
        val row = gridRows.getOrNull(removeIdx)
        val rowDesc = row?.selectedArtisanName?.takeIf { it.isNotBlank() } ?: "Entry #${removeIdx + 1}"
        ConfirmationDialog(
            title = "Remove Dispatch Entry",
            message = "Remove Entry #${removeIdx + 1} ($rowDesc) from Dispatch Grid?",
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

    deletingDispatch?.let { dispatch ->
        ConfirmationDialog(
            title = "Delete Dispatch",
            message = "Delete dispatch ${dispatch.dispatchCode} (${dispatch.totalCompletedQty} pcs to ${dispatch.dispatchCity}) and restore pending quantities?",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                onDeleteDispatch(dispatch.id)
                deletingDispatch = null
            },
            onDismiss = { deletingDispatch = null }
        )
    }
}

@Composable
private fun DispatchHistoryCard(
    dispatch: OrderDispatch,
    rowIndex: Int,
    recordedByLabel: String?,
    canDelete: Boolean,
    onDelete: () -> Unit
) {
    val isEven = rowIndex % 2 == 0
    val cardContainerColor = if (isEven) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)
    } else {
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.24f)
    }
    val cardBorderColor = if (isEven) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.48f)
    } else {
        MaterialTheme.colorScheme.secondary.copy(alpha = 0.48f)
    }
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.3.dp, cardBorderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardContainerColor)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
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
                    Icon(Icons.Default.LocalShipping, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(
                            text = dispatch.dispatchCode,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 17.sp,
                                lineHeight = 20.sp
                            ),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text("${dispatch.dispatchCity} • ${formatDate(dispatch.dispatchDateMillis)}", style = MaterialTheme.typography.titleSmall)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = SuccessGreen.copy(alpha = 0.14f), shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = "${dispatch.totalCompletedQty} pcs",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = SuccessGreen,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    if (canDelete) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("delete_dispatch_${dispatch.id}")
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Delete dispatch ${dispatch.dispatchCode}",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
            Text(
                text = "By ${dispatch.dispatchedBy} • Bundle: ${dispatch.bundleWeightKg} kg" +
                    (if (dispatch.courierCharges > 0.0) " • Courier: ${formatInr(dispatch.courierCharges)}" else "") +
                    (dispatch.receiptName?.let { " • Receipt: $it" } ?: ""),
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
            HorizontalDivider(color = cardBorderColor.copy(alpha = 0.35f))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                dispatch.items.forEachIndexed { itemIdx, item ->
                    val itemRowBg = if (itemIdx % 2 == 0) {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = itemRowBg,
                        border = BorderStroke(1.dp, cardBorderColor.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = item.artisanName,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = FontFamily.SansSerif,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${item.orderCode} (${item.toyName})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Done ${item.completedQty} | Bal ${item.balanceQty}",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun queryFileDisplayName(context: android.content.Context, uri: Uri): String? {
    return try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    } catch (_: Exception) {
        null
    }
}
