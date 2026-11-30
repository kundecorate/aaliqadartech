package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.MaterialCalculationEngine
import com.example.model.MaterialCalculationLineItem
import com.example.model.MaterialCalculationRecord
import com.example.model.Toy
import com.example.model.ToyMaterialEntry
import com.example.model.UserProfile
import com.example.model.UserRole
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
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Compact Production Controls Bar (Suppressed Toy Selector + Batch Qty Stepper)
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (toys.isEmpty()) {
                            EmptyStateCard(
                                title = "No Toys in Catalog",
                                subtitle = "Add at least one toy with a Bill of Materials in Toy Master to run calculations.",
                                actionLabel = "Open Toy Master",
                                onAction = onNavigateToToys
                            )
                        } else {
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                val sideBySide = maxWidth >= 540.dp

                                val toySelectorContent: @Composable (Modifier) -> Unit = { mod ->
                                    Column(
                                        modifier = mod,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Toy BOM",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        ExposedDropdownMenuBox(
                                            expanded = toyDropdownExpanded,
                                            onExpandedChange = { expanded ->
                                                toyDropdownExpanded = expanded
                                            }
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f),
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (toyDropdownExpanded || selectedToy != null) {
                                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                                    } else {
                                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.42f)
                                                    }
                                                ),
                                                modifier = Modifier
                                                    .menuAnchor(MenuAnchorType.PrimaryEditable, enabled = true)
                                                    .fillMaxWidth()
                                                    .defaultMinSize(minHeight = 48.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(start = 10.dp, end = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Search,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp),
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Box(
                                                        modifier = Modifier.weight(1f),
                                                        contentAlignment = Alignment.CenterStart
                                                    ) {
                                                        if (toySelectorText.isEmpty()) {
                                                            Text(
                                                                text = "Select or search toy...",
                                                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                        BasicTextField(
                                                            value = toySelectorText,
                                                            onValueChange = { newText ->
                                                                toySelectorText = newText
                                                                isEditingSelector = true
                                                                toyDropdownExpanded = true
                                                                validationBannerMessage = null
                                                                saveBannerMessage = null
                                                            },
                                                            singleLine = true,
                                                            textStyle = MaterialTheme.typography.bodySmall.copy(
                                                                fontSize = 13.sp,
                                                                fontWeight = FontWeight.Medium,
                                                                color = MaterialTheme.colorScheme.onSurface
                                                            ),
                                                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .testTag("toy_selector_input")
                                                        )
                                                    }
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
                                                                contentDescription = "Clear toy selection",
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                    ExposedDropdownMenuDefaults.TrailingIcon(
                                                        expanded = toyDropdownExpanded
                                                    )
                                                }
                                            }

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
                                                                text = "No matching toys found",
                                                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        },
                                                        onClick = { toyDropdownExpanded = false }
                                                    )
                                                } else {
                                                    filteredToys.forEach { toy ->
                                                        DropdownMenuItem(
                                                            text = {
                                                                Row(
                                                                    modifier = Modifier.fillMaxWidth(),
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                                                ) {
                                                                    Surface(
                                                                        color = MaterialTheme.colorScheme.primaryContainer,
                                                                        shape = RoundedCornerShape(4.dp)
                                                                    ) {
                                                                        Text(
                                                                            text = toy.toyCode,
                                                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                                            fontFamily = JetBrainsMonoFontFamily,
                                                                            fontWeight = FontWeight.Bold,
                                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                                        )
                                                                    }
                                                                    Text(
                                                                        text = toy.toyName,
                                                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                                                                        fontWeight = FontWeight.Medium,
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis,
                                                                        modifier = Modifier.weight(1f)
                                                                    )
                                                                    Text(
                                                                        text = "${toy.materialsUsed.size} mats",
                                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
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
                                    }
                                }

                                val qtyStepperContent: @Composable (Modifier, Boolean) -> Unit = { mod, showLabelAbove ->
                                    Column(
                                        modifier = mod,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (showLabelAbove) {
                                            Text(
                                                text = "Batch Qty",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (!showLabelAbove) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "Batch Quantity",
                                                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                                                        fontWeight = FontWeight.Medium,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = "Whole number (min 1)",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f),
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (quantityValidation.errorMessage != null) {
                                                        MaterialTheme.colorScheme.error
                                                    } else {
                                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.42f)
                                                    }
                                                ),
                                                modifier = if (showLabelAbove) {
                                                    Modifier.fillMaxWidth()
                                                } else {
                                                    Modifier.width(164.dp)
                                                }
                                            ) {
                                                Row(
                                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                                    verticalAlignment = Alignment.CenterVertically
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
                                                        Icon(
                                                            imageVector = Icons.Default.Remove,
                                                            contentDescription = "Decrease toy quantity",
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                    Box(
                                                        modifier = Modifier.weight(1f),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        if (toyQuantityRaw.isEmpty()) {
                                                            Text(
                                                                text = "1",
                                                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                                                fontFamily = JetBrainsMonoFontFamily,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                                            )
                                                        }
                                                        BasicTextField(
                                                            value = toyQuantityRaw,
                                                            onValueChange = { raw ->
                                                                toyQuantityRaw = raw
                                                                saveBannerMessage = null
                                                                validationBannerMessage = null
                                                            },
                                                            singleLine = true,
                                                            textStyle = MaterialTheme.typography.bodySmall.copy(
                                                                fontSize = 13.sp,
                                                                fontFamily = JetBrainsMonoFontFamily,
                                                                fontWeight = FontWeight.SemiBold,
                                                                textAlign = TextAlign.Center,
                                                                color = MaterialTheme.colorScheme.onSurface
                                                            ),
                                                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .testTag("toy_qty_input")
                                                        )
                                                    }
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
                                                        Icon(
                                                            imageVector = Icons.Default.Add,
                                                            contentDescription = "Increase toy quantity",
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        quantityValidation.errorMessage?.let { err ->
                                            Text(
                                                text = err,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }

                                if (sideBySide) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        toySelectorContent(Modifier.weight(1f))
                                        qtyStepperContent(Modifier.width(172.dp), true)
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        toySelectorContent(Modifier.fillMaxWidth())
                                        qtyStepperContent(Modifier.fillMaxWidth(), false)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Summary Section + 5-Column BOM Calculation Table
            if (selectedToy != null) {
                item {
                    SummarySectionCard(
                        toy = selectedToy,
                        validToyQty = validToyQty,
                        quantityError = quantityValidation.errorMessage,
                        totalCumulativeGrams = totalCumulativeAll
                    )
                }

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

                // 3. Feedback Banners + Save / Reset Controls
                if (selectedToy.materialsUsed.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            AnimatedVisibility(visible = validationBannerMessage != null) {
                                validationBannerMessage?.let { msg ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = WarningAmber.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.5f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("calculation_validation_banner")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Info,
                                                contentDescription = null,
                                                tint = WarningAmber,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = msg,
                                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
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
                                        shape = RoundedCornerShape(12.dp),
                                        color = SuccessGreen.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.5f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("save_confirmation_banner")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = "Save confirmed",
                                                tint = SuccessGreen,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = msg,
                                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("reset_calculation_button")
                                ) {
                                    Text(
                                        text = "Reset",
                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp)
                                    )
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
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("save_calculation_button")
                                ) {
                                    if (isSubmitting) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "Saving...",
                                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Save,
                                            contentDescription = null,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(Modifier.width(7.dp))
                                        Text(
                                            text = "Save",
                                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (toys.isNotEmpty()) {
                item {
                    EmptyStateCard(
                        title = "Choose a Toy to Calculate",
                        subtitle = "Pick a toy above to load its Bill of Materials and calculate batch totals."
                    )
                }
            }

            // 4. Saved Records History
            item {
                Spacer(Modifier.height(4.dp))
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
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Saved Calculations",
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "${savedCalculations.size}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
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

            item { Spacer(Modifier.height(20.dp)) }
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

private fun materialRowKey(index: Int, entry: ToyMaterialEntry): String =
    "${index}_${entry.materialId}_${entry.colourCode}"
