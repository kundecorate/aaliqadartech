package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.MaterialCalculationEngine
import com.example.model.MaterialCalculationLineItem
import com.example.model.MaterialCalculationRecord
import com.example.model.Toy
import com.example.model.ToyMaterialEntry
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.components.ColorSwatchDot
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.formatRecordedByLabel
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaterialCalculationScreen(
    effectiveRole: UserRole,
    toys: List<Toy>,
    savedCalculations: List<MaterialCalculationRecord>,
    usersById: Map<String, UserProfile> = emptyMap(),
    isSubmitting: Boolean,
    onSaveCalculation: (
        toy: Toy,
        toyQuantity: Long,
        items: List<MaterialCalculationLineItem>,
        onSuccess: (String) -> Unit
    ) -> Unit,
    onDeleteCalculation: (MaterialCalculationRecord) -> Unit,
    onNavigateToToys: () -> Unit = {}
) {
    var selectedToyId by rememberSaveable { mutableStateOf("") }
    var toySelectorText by rememberSaveable { mutableStateOf("") }
    var isEditingSelector by remember { mutableStateOf(false) }
    var toyDropdownExpanded by remember { mutableStateOf(false) }

    var toyQuantityRaw by rememberSaveable { mutableStateOf("1") }
    val divisorInputs = remember { mutableStateMapOf<String, String>() }

    var showSaveAttemptErrors by remember { mutableStateOf(false) }
    var saveBannerMessage by remember { mutableStateOf<String?>(null) }
    var validationBannerMessage by remember { mutableStateOf<String?>(null) }
    var deletingRecord by remember { mutableStateOf<MaterialCalculationRecord?>(null) }

    val selectedToy = remember(toys, selectedToyId) {
        toys.firstOrNull { it.id == selectedToyId }
    }

    val filteredToys = remember(toys, toySelectorText, isEditingSelector) {
        val query = if (isEditingSelector) toySelectorText.trim() else ""
        if (query.isEmpty()) {
            toys
        } else {
            toys.filter { toy ->
                toy.toyName.contains(query, ignoreCase = true) ||
                    toy.toyCode.contains(query, ignoreCase = true) ||
                    toy.categoryName.contains(query, ignoreCase = true)
            }
        }
    }

    val quantityValidation = remember(toyQuantityRaw) {
        MaterialCalculationEngine.validateToyQuantity(toyQuantityRaw)
    }
    val validToyQty = quantityValidation.quantity

    val bomRows = remember(selectedToy, validToyQty, divisorInputs.toMap(), showSaveAttemptErrors) {
        val toy = selectedToy ?: return@remember emptyList()
        toy.materialsUsed.mapIndexed { index, entry ->
            val key = materialRowKey(index, entry)
            val divisorRaw = divisorInputs[key] ?: ""
            val divisorValidation = MaterialCalculationEngine.validateDivisor(
                raw = divisorRaw,
                showEmptyError = showSaveAttemptErrors
            )
            val cumulative = if (validToyQty != null) {
                MaterialCalculationEngine.computeCumulativeTotal(entry.gramsUsed, validToyQty)
            } else null
            val result = if (cumulative != null && divisorValidation.divisor != null) {
                MaterialCalculationEngine.computeDivisionResult(cumulative, divisorValidation.divisor)
            } else null
            BomRowUiState(
                index = index,
                key = key,
                entry = entry,
                divisorRaw = divisorRaw,
                divisorValidation = divisorValidation,
                cumulativeTotal = cumulative,
                result = result
            )
        }
    }

    val totalCumulativeAll = remember(bomRows) {
        if (bomRows.any { it.cumulativeTotal == null }) null
        else MaterialCalculationEngine.roundTo4(bomRows.sumOf { it.cumulativeTotal ?: 0.0 })
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 920.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Header Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Calculate,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Material Calculation",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "BOM batch scaling, divisor planning & snapshot archive",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            // 2. Input Section: Toy Selector + Toy Quantity
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Production Parameters",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        if (toys.isEmpty()) {
                            EmptyStateCard(
                                title = "No Toys in Catalog",
                                subtitle = "Add at least one toy with a Bill of Materials in Toy Master to run material calculations.",
                                actionLabel = "Open Toy Master",
                                onAction = onNavigateToToys
                            )
                        } else {
                            // Searchable Toy Selector
                            ExposedDropdownMenuBox(
                                expanded = toyDropdownExpanded,
                                onExpandedChange = { expanded ->
                                    toyDropdownExpanded = expanded
                                    if (expanded && selectedToy != null && !isEditingSelector) {
                                        // Keep list open cleanly without losing current toy unless user edits
                                    }
                                }
                            ) {
                                OutlinedTextField(
                                    value = toySelectorText,
                                    onValueChange = { newText ->
                                        toySelectorText = newText
                                        isEditingSelector = true
                                        toyDropdownExpanded = true
                                        validationBannerMessage = null
                                        saveBannerMessage = null
                                    },
                                    label = { Text("Select Toy (Search by Name, Code, or Category)") },
                                    placeholder = { Text("Search and choose a toy...") },
                                    singleLine = true,
                                    leadingIcon = {
                                        Icon(Icons.Default.Search, contentDescription = null)
                                    },
                                    trailingIcon = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (toySelectorText.isNotEmpty() || selectedToyId.isNotEmpty()) {
                                                IconButton(
                                                    onClick = {
                                                        toySelectorText = ""
                                                        selectedToyId = ""
                                                        isEditingSelector = true
                                                        toyDropdownExpanded = true
                                                        divisorInputs.clear()
                                                        showSaveAttemptErrors = false
                                                        saveBannerMessage = null
                                                        validationBannerMessage = null
                                                    },
                                                    modifier = Modifier
                                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                        .testTag("clear_toy_selector_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Close,
                                                        contentDescription = "Clear toy selection"
                                                    )
                                                }
                                            }
                                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = toyDropdownExpanded)
                                        }
                                    },
                                    modifier = Modifier
                                        .menuAnchor(MenuAnchorType.PrimaryEditable, enabled = true)
                                        .fillMaxWidth()
                                        .testTag("toy_selector_input")
                                )

                                ExposedDropdownMenu(
                                    expanded = toyDropdownExpanded,
                                    onDismissRequest = {
                                        toyDropdownExpanded = false
                                        isEditingSelector = false
                                        if (selectedToy != null) {
                                            toySelectorText = "${selectedToy.toyCode} • ${selectedToy.toyName}"
                                        }
                                    }
                                ) {
                                    if (filteredToys.isEmpty()) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    "No matching toys found",
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            },
                                            onClick = { toyDropdownExpanded = false }
                                        )
                                    } else {
                                        filteredToys.forEach { toy ->
                                            DropdownMenuItem(
                                                text = {
                                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            Surface(
                                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                                shape = RoundedCornerShape(4.dp)
                                                            ) {
                                                                Text(
                                                                    text = toy.toyCode,
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontFamily = JetBrainsMonoFontFamily,
                                                                    fontWeight = FontWeight.Bold,
                                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                                )
                                                            }
                                                            Text(
                                                                text = toy.toyName,
                                                                style = MaterialTheme.typography.bodyMedium,
                                                                fontWeight = FontWeight.SemiBold,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                        Text(
                                                            text = "${toy.categoryName} • ${toy.materialsUsed.size} BOM material(s)",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                },
                                                onClick = {
                                                    selectedToyId = toy.id
                                                    toySelectorText = "${toy.toyCode} • ${toy.toyName}"
                                                    isEditingSelector = false
                                                    toyDropdownExpanded = false
                                                    divisorInputs.clear()
                                                    showSaveAttemptErrors = false
                                                    saveBannerMessage = null
                                                    validationBannerMessage = null
                                                },
                                                modifier = Modifier.testTag("toy_option_${toy.id}")
                                            )
                                        }
                                    }
                                }
                            }

                            // Toy Quantity Input + Stepper Controls
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                OutlinedTextField(
                                    value = toyQuantityRaw,
                                    onValueChange = { raw ->
                                        toyQuantityRaw = raw
                                        saveBannerMessage = null
                                        validationBannerMessage = null
                                    },
                                    label = { Text("Toys to Produce (Positive Whole Number)") },
                                    placeholder = { Text("Minimum 1") },
                                    singleLine = true,
                                    isError = quantityValidation.errorMessage != null,
                                    supportingText = quantityValidation.errorMessage?.let { err ->
                                        { Text(err, color = MaterialTheme.colorScheme.error) }
                                    },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("toy_qty_input")
                                )

                                Row(
                                    modifier = Modifier.padding(top = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    ) {
                                        IconButton(
                                            onClick = {
                                                val current = validToyQty ?: 1L
                                                if (current > 1L) {
                                                    toyQuantityRaw = (current - 1L).toString()
                                                    saveBannerMessage = null
                                                }
                                            },
                                            enabled = (validToyQty ?: 0L) > 1L,
                                            modifier = Modifier
                                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                .testTag("qty_decrement_button")
                                        ) {
                                            Icon(Icons.Default.Remove, contentDescription = "Decrease toy quantity")
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                    ) {
                                        IconButton(
                                            onClick = {
                                                val next = (validToyQty ?: 0L) + 1L
                                                toyQuantityRaw = next.toString()
                                                saveBannerMessage = null
                                                validationBannerMessage = null
                                            },
                                            modifier = Modifier
                                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                .testTag("qty_increment_button")
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = "Increase toy quantity")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Summary Section (Selected Toy + Total Toy Quantity)
            if (selectedToy != null) {
                item {
                    SummarySectionCard(
                        toy = selectedToy,
                        validToyQty = validToyQty,
                        quantityError = quantityValidation.errorMessage,
                        totalCumulativeGrams = totalCumulativeAll
                    )
                }

                // 4. BOM Calculation Table
                item {
                    if (selectedToy.materialsUsed.isEmpty()) {
                        EmptyStateCard(
                            title = "Empty Bill of Materials",
                            subtitle = "${selectedToy.toyName} does not have any yarn materials assigned yet. Add materials in Toy Master first.",
                            actionLabel = "Go to Toy Master",
                            onAction = onNavigateToToys
                        )
                    } else {
                        BomCalculationTableCard(
                            rows = bomRows,
                            onDivisorChange = { key, value ->
                                divisorInputs[key] = value
                                saveBannerMessage = null
                                validationBannerMessage = null
                            }
                        )
                    }
                }

                // 5. Validation & Confirmation Feedback + Save / Reset Controls
                if (selectedToy.materialsUsed.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            AnimatedVisibility(visible = validationBannerMessage != null) {
                                validationBannerMessage?.let { msg ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = WarningAmber.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.55f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("calculation_validation_banner")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Info,
                                                contentDescription = null,
                                                tint = WarningAmber
                                            )
                                            Text(
                                                text = msg,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }

                            AnimatedVisibility(visible = saveBannerMessage != null) {
                                saveBannerMessage?.let { msg ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = SuccessGreen.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.55f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("save_confirmation_banner")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = "Save confirmed",
                                                tint = SuccessGreen
                                            )
                                            Text(
                                                text = msg,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        divisorInputs.clear()
                                        toyQuantityRaw = "1"
                                        showSaveAttemptErrors = false
                                        validationBannerMessage = null
                                        saveBannerMessage = null
                                    },
                                    enabled = !isSubmitting,
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("reset_calculation_button")
                                ) {
                                    Text("Reset")
                                }

                                Button(
                                    onClick = {
                                        showSaveAttemptErrors = true
                                        validationBannerMessage = null
                                        saveBannerMessage = null

                                        val qty = validToyQty
                                        if (qty == null) {
                                            validationBannerMessage = quantityValidation.errorMessage
                                                ?: "Enter a positive whole number (minimum 1) for toy quantity."
                                            return@Button
                                        }

                                        val invalidZeroRows = bomRows.filter { it.divisorValidation.isZero }
                                        if (invalidZeroRows.isNotEmpty()) {
                                            validationBannerMessage = "Cannot divide by zero. Update divisor(s) marked above before saving."
                                            return@Button
                                        }

                                        val missingOrInvalidRows = bomRows.filter {
                                            it.divisorValidation.divisor == null || it.result == null
                                        }
                                        if (missingOrInvalidRows.isNotEmpty()) {
                                            validationBannerMessage = "Enter a valid divisor (> 0) for every material before saving."
                                            return@Button
                                        }

                                        val lineItems = bomRows.mapNotNull { row ->
                                            val cumulative = row.cumulativeTotal ?: return@mapNotNull null
                                            val divisor = row.divisorValidation.divisor ?: return@mapNotNull null
                                            val result = row.result ?: return@mapNotNull null
                                            MaterialCalculationLineItem(
                                                materialId = row.entry.materialId,
                                                colourName = row.entry.colourName,
                                                colourCode = row.entry.colourCode,
                                                qtyPerToyGrams = row.entry.gramsUsed,
                                                cumulativeTotalGrams = cumulative,
                                                divisor = divisor,
                                                calculatedResult = result
                                            )
                                        }

                                        onSaveCalculation(selectedToy, qty, lineItems) {
                                            val ts = MaterialCalculationEngine.formatTimestamp(System.currentTimeMillis())
                                            saveBannerMessage = "Calculation saved for ${selectedToy.toyName} ($qty pcs) at $ts."
                                        }
                                    },
                                    enabled = !isSubmitting,
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("save_calculation_button")
                                ) {
                                    if (isSubmitting) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text("Saving...")
                                    } else {
                                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Save")
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (toys.isNotEmpty()) {
                item {
                    EmptyStateCard(
                        title = "Choose a Toy to Begin",
                        subtitle = "Select a toy from the searchable selector above to load its Bill of Materials and compute batch quantities."
                    )
                }
            }

            // 6. Saved Records Section (Retrieve & Analyze)
            item {
                Spacer(Modifier.height(6.dp))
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
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Saved Calculation Records",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "${savedCalculations.size}",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            if (savedCalculations.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No Saved Calculations Yet",
                        subtitle = "Saved material calculations with timestamps will appear here for future retrieval and analysis."
                    )
                }
            } else {
                items(savedCalculations, key = { "${it.userId}:${it.id}" }) { record ->
                    SavedCalculationCard(
                        record = record,
                        recordedByLabel = formatRecordedByLabel(
                            record.recordedByName,
                            record.recordedByRole,
                            record.recordedByUid,
                            record.userId,
                            usersById
                        ),
                        canDelete = effectiveRole.canDeleteRecords(),
                        onLoadIntoCalculator = {
                            val matchingToy = toys.firstOrNull { it.id == record.toyId }
                                ?: toys.firstOrNull { it.toyCode == record.toyCode }
                            if (matchingToy != null) {
                                selectedToyId = matchingToy.id
                                toySelectorText = "${matchingToy.toyCode} • ${matchingToy.toyName}"
                                isEditingSelector = false
                                toyDropdownExpanded = false
                                toyQuantityRaw = record.toyQuantity.coerceAtLeast(1L).toString()
                                divisorInputs.clear()
                                matchingToy.materialsUsed.forEachIndexed { idx, entry ->
                                    val savedLine = record.items.getOrNull(idx)
                                        ?: record.items.firstOrNull {
                                            it.materialId == entry.materialId && it.colourCode == entry.colourCode
                                        }
                                    if (savedLine != null && savedLine.divisor > 0.0) {
                                        divisorInputs[materialRowKey(idx, entry)] =
                                            MaterialCalculationEngine.formatQuantity(savedLine.divisor)
                                                .replace(",", "")
                                    }
                                }
                                showSaveAttemptErrors = false
                                validationBannerMessage = null
                                saveBannerMessage = "Loaded saved parameters for ${matchingToy.toyName}."
                            } else {
                                validationBannerMessage = "Toy '${record.toyName}' (${record.toyCode}) is no longer in Toy Master."
                            }
                        },
                        onDelete = { deletingRecord = record }
                    )
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    deletingRecord?.let { record ->
        ConfirmationDialog(
            title = "Delete Calculation Record",
            message = "Delete saved material calculation for '${record.toyName}' (${record.toyQuantity} pcs)?",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                onDeleteCalculation(record)
                deletingRecord = null
            },
            onDismiss = { deletingRecord = null }
        )
    }
}

private data class BomRowUiState(
    val index: Int,
    val key: String,
    val entry: ToyMaterialEntry,
    val divisorRaw: String,
    val divisorValidation: com.example.model.DivisorValidation,
    val cumulativeTotal: Double?,
    val result: Double?
)

private fun materialRowKey(index: Int, entry: ToyMaterialEntry): String =
    "${index}_${entry.materialId}_${entry.colourCode}"

@Composable
private fun SummarySectionCard(
    toy: Toy,
    validToyQty: Long?,
    quantityError: String?,
    totalCumulativeGrams: Double?
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("material_calc_summary_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Calculation Summary",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = toy.categoryName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Selected Toy",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${toy.toyName} (${toy.toyCode})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (validToyQty != null) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        WarningAmber.copy(alpha = 0.16f)
                    }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "Total Toy Qty",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (validToyQty != null) "$validToyQty pcs" else (quantityError ?: "Invalid"),
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = if (validToyQty != null) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                WarningAmber
                            }
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "BOM Materials: ${toy.materialsUsed.size}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (totalCumulativeGrams != null) {
                        "Total Required: ${MaterialCalculationEngine.formatQuantity(totalCumulativeGrams)} g"
                    } else {
                        "Total Required: —"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun BomCalculationTableCard(
    rows: List<BomRowUiState>,
    onDivisorChange: (String, String) -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bom_calculation_table")
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isWide = maxWidth >= 660.dp
            val scrollState = rememberScrollState()

            Column(modifier = Modifier.fillMaxWidth()) {
                if (!isWide) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Bill of Materials Table",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SwapHoriz,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Swipe columns",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (!isWide) Modifier.horizontalScroll(scrollState) else Modifier)
                ) {
                    val tableWidthModifier = if (isWide) Modifier.fillMaxWidth() else Modifier.width(610.dp)

                    // Table Header
                    Row(
                        modifier = tableWidthModifier
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TableHeaderCell("Material", if (isWide) Modifier.weight(2.1f) else Modifier.width(176.dp), TextAlign.Start)
                        TableHeaderCell("Qty per Toy", if (isWide) Modifier.weight(1.0f) else Modifier.width(90.dp), TextAlign.End)
                        TableHeaderCell("Cumulative Total", if (isWide) Modifier.weight(1.25f) else Modifier.width(114.dp), TextAlign.End)
                        TableHeaderCell("Divisor", if (isWide) Modifier.weight(1.3f) else Modifier.width(120.dp), TextAlign.Center)
                        TableHeaderCell("Result", if (isWide) Modifier.weight(1.1f) else Modifier.width(100.dp), TextAlign.End)
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    // Table Rows
                    rows.forEachIndexed { idx, row ->
                        BomTableRow(
                            row = row,
                            isWide = isWide,
                            tableWidthModifier = tableWidthModifier,
                            onDivisorChange = { value -> onDivisorChange(row.key, value) }
                        )
                        if (idx < rows.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TableHeaderCell(
    text: String,
    modifier: Modifier,
    textAlign: TextAlign
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = textAlign,
        modifier = modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun BomTableRow(
    row: BomRowUiState,
    isWide: Boolean,
    tableWidthModifier: Modifier,
    onDivisorChange: (String) -> Unit
) {
    val validation = row.divisorValidation
    val hasValidationMsg = validation.validationMessage != null

    Row(
        modifier = tableWidthModifier
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Column 1: Material
        Row(
            modifier = (if (isWide) Modifier.weight(2.1f) else Modifier.width(176.dp))
                .padding(end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ColorSwatchDot(row.entry.colourCode, size = 14.dp)
            Text(
                text = "${row.entry.colourName} - (${row.entry.colourCode})",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Column 2: Qty per Toy
        Text(
            text = "${MaterialCalculationEngine.formatQuantity(row.entry.gramsUsed)} g",
            style = MaterialTheme.typography.bodySmall,
            fontFamily = JetBrainsMonoFontFamily,
            textAlign = TextAlign.End,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = (if (isWide) Modifier.weight(1.0f) else Modifier.width(90.dp))
                .padding(horizontal = 4.dp)
        )

        // Column 3: Cumulative Total
        Box(
            modifier = (if (isWide) Modifier.weight(1.25f) else Modifier.width(114.dp))
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
            ) {
                Text(
                    text = if (row.cumulativeTotal != null) {
                        "${MaterialCalculationEngine.formatQuantity(row.cumulativeTotal)} g"
                    } else "—",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("cumulative_total_${row.index}")
                )
            }
        }

        // Column 4: Divisor Input Field + Graceful Zero Validation Message
        Column(
            modifier = (if (isWide) Modifier.weight(1.3f) else Modifier.width(120.dp))
                .padding(horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            OutlinedTextField(
                value = row.divisorRaw,
                onValueChange = onDivisorChange,
                placeholder = { Text("Divisor", fontSize = 11.sp) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    textAlign = TextAlign.Center
                ),
                isError = hasValidationMsg && !validation.isZero,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("divisor_input_${row.index}")
            )
            if (validation.validationMessage != null) {
                Text(
                    text = validation.validationMessage,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        lineHeight = 12.sp
                    ),
                    color = if (validation.isZero) WarningAmber else MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .padding(top = 3.dp)
                        .testTag("divisor_validation_${row.index}")
                )
            }
        }

        // Column 5: Result (displayed beside Divisor)
        Box(
            modifier = (if (isWide) Modifier.weight(1.1f) else Modifier.width(100.dp))
                .padding(start = 4.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (row.result != null) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                }
            ) {
                Text(
                    text = if (row.result != null) {
                        MaterialCalculationEngine.formatQuantity(row.result)
                    } else "—",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = if (row.result != null) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("division_result_${row.index}")
                )
            }
        }
    }
}

@Composable
private fun SavedCalculationCard(
    record: MaterialCalculationRecord,
    recordedByLabel: String?,
    canDelete: Boolean,
    onLoadIntoCalculator: () -> Unit,
    onDelete: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("saved_calc_card_${record.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.BookmarkAdded,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${record.toyName} (${record.toyCode})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "Qty: ${record.toyQuantity} pcs • Total: ${MaterialCalculationEngine.formatQuantity(record.totalCumulativeGrams)} g • ${record.items.size} material(s)",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = MaterialCalculationEngine.formatTimestamp(record.calculatedAtMillis),
                        style = MaterialTheme.typography.labelSmall,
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

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { expanded = !expanded },
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (expanded) "Collapse details" else "Expand details"
                        )
                    }
                    if (canDelete) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("delete_saved_calc_${record.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete saved calculation",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "Material",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1.8f)
                                )
                                Text(
                                    "Cumul.",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    "Divisor",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(0.9f)
                                )
                                Text(
                                    "Result",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(0.9f)
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                            record.items.forEach { item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1.8f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        ColorSwatchDot(item.colourCode, size = 10.dp)
                                        Text(
                                            text = "${item.colourName} - (${item.colourCode})",
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = "${MaterialCalculationEngine.formatQuantity(item.cumulativeTotalGrams)}g",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = MaterialCalculationEngine.formatQuantity(item.divisor),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(0.9f)
                                    )
                                    Text(
                                        text = MaterialCalculationEngine.formatQuantity(item.calculatedResult),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(0.9f)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = onLoadIntoCalculator,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Default.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Load into Calculator")
                        }
                    }
                }
            }
        }
    }
}
