package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.MaterialItem
import com.example.model.Toy
import com.example.model.ToyCategory
import com.example.model.ToyMaterialEntry
import com.example.model.UserRole
import com.example.model.Validators
import com.example.model.formatInr
import com.example.ui.components.AppFormDialog
import com.example.ui.components.ColorSwatchDot
import com.example.ui.components.CompactFormTextField
import com.example.ui.components.CompactSearchField
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FormSectionHeader
import com.example.ui.components.MediaPickerField
import com.example.ui.components.RoleRestrictedBanner
import com.example.ui.components.bringIntoViewOnIme
import com.example.ui.components.formatRecordedByLabel
import com.example.ui.components.rememberSyncedPhotoModel
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SuccessGreen

private enum class CatalogSubTab(val label: String) {
    TOYS("Toy Master"),
    MATERIALS("Materials"),
    CATEGORIES("Categories")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToysAndMaterialsScreen(
    effectiveRole: UserRole,
    toys: List<Toy>,
    materials: List<MaterialItem>,
    categories: List<ToyCategory>,
    usersById: Map<String, com.example.model.UserProfile> = emptyMap(),
    isSubmitting: Boolean,
    onSaveToy: (
        editingId: String?, toyName: String, toyCode: String, price: Double,
        photoUri: String?, height: Double, heightUnit: String, width: Double, widthUnit: String,
        categoryId: String, categoryName: String, materialsUsed: List<ToyMaterialEntry>,
        onDone: () -> Unit
    ) -> Unit,
    onDeleteToy: (String) -> Unit,
    onSaveMaterial: (
        editingId: String?, colourName: String, colourCode: String,
        gramsUsed: Double, amountPerGram: Double, onDone: () -> Unit
    ) -> Unit,
    onDeleteMaterial: (String) -> Unit,
    onAddCategory: (String, (String) -> Unit) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onOpenMaterialCalc: () -> Unit = {}
) {
    var subTab by remember { mutableStateOf(CatalogSubTab.TOYS) }
    var searchQuery by remember { mutableStateOf("") }

    var editingToy by remember { mutableStateOf<Toy?>(null) }
    var showToyDialog by remember { mutableStateOf(false) }
    var deletingToy by remember { mutableStateOf<Toy?>(null) }

    var editingMaterial by remember { mutableStateOf<MaterialItem?>(null) }
    var showMaterialDialog by remember { mutableStateOf(false) }
    var deletingMaterial by remember { mutableStateOf<MaterialItem?>(null) }

    var showCategoryDialog by remember { mutableStateOf(false) }
    var deletingCategory by remember { mutableStateOf<ToyCategory?>(null) }

    val canEdit = effectiveRole.canManageMasterData()
    val canDelete = effectiveRole.canDeleteRecords()

    val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (canEdit && !isImeVisible) {
                FloatingActionButton(
                    onClick = {
                        when (subTab) {
                            CatalogSubTab.TOYS -> {
                                editingToy = null
                                showToyDialog = true
                            }
                            CatalogSubTab.MATERIALS -> {
                                editingMaterial = null
                                showMaterialDialog = true
                            }
                            CatalogSubTab.CATEGORIES -> {
                                showCategoryDialog = true
                            }
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.testTag("catalog_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add ${subTab.label}")
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    CatalogSubTab.entries.forEachIndexed { index, tab ->
                        SegmentedButton(
                            selected = subTab == tab,
                            onClick = { subTab = tab },
                            shape = SegmentedButtonDefaults.itemShape(index, CatalogSubTab.entries.size),
                            modifier = Modifier.testTag("subtab_${tab.name.lowercase()}")
                        ) {
                            Text(tab.label, maxLines = 1)
                        }
                    }
                }

                OutlinedButton(
                    onClick = onOpenMaterialCalc,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("open_material_calc_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Calculate,
                        contentDescription = "Open Material Calculation",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Calculate Batch Material Requirements")
                }

                if (!canEdit) {
                    RoleRestrictedBanner(requiredRoleText = "Admin or Order Manager")
                }

                if (subTab != CatalogSubTab.CATEGORIES) {
                    CompactSearchField(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = if (subTab == CatalogSubTab.TOYS) "Search toy name, code, or category"
                        else "Search yarn colour or code",
                        modifier = Modifier.testTag("catalog_search_input")
                    )
                }

                when (subTab) {
                    CatalogSubTab.TOYS -> {
                        val filtered = toys.filter {
                            searchQuery.isBlank() ||
                                it.toyName.contains(searchQuery, ignoreCase = true) ||
                                it.toyCode.contains(searchQuery, ignoreCase = true) ||
                                it.categoryName.contains(searchQuery, ignoreCase = true)
                        }
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (filtered.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        title = "No Crochet Toys Yet",
                                        subtitle = "Add handmade toy SKUs with unique codes, dimensions, categories, and yarn breakdowns.",
                                        actionLabel = if (canEdit) "Add New Toy" else null,
                                        onAction = if (canEdit) {
                                            { editingToy = null; showToyDialog = true }
                                        } else null
                                    )
                                }
                            } else {
                                items(filtered, key = { "${it.userId}:${it.id}" }) { toy ->
                                    ToyCard(
                                        toy = toy,
                                        recordedByLabel = formatRecordedByLabel(
                                            toy.recordedByName, toy.recordedByRole, toy.recordedByUid, toy.userId, usersById
                                        ),
                                        canEdit = canEdit,
                                        canDelete = canDelete,
                                        onEdit = { editingToy = toy; showToyDialog = true },
                                        onDelete = { deletingToy = toy }
                                    )
                                }
                            }
                        }
                    }

                    CatalogSubTab.MATERIALS -> {
                        val filtered = materials.filter {
                            searchQuery.isBlank() ||
                                it.colourName.contains(searchQuery, ignoreCase = true) ||
                                it.colourCode.contains(searchQuery, ignoreCase = true)
                        }
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (filtered.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        title = "No Yarn Materials Added",
                                        subtitle = "Define cotton yarn colours, grams used, and rate per gram for automatic toy costing.",
                                        actionLabel = if (canEdit) "Add Material" else null,
                                        onAction = if (canEdit) {
                                            { editingMaterial = null; showMaterialDialog = true }
                                        } else null
                                    )
                                }
                            } else {
                                items(filtered, key = { "${it.userId}:${it.id}" }) { mat ->
                                    MaterialCard(
                                        material = mat,
                                        recordedByLabel = formatRecordedByLabel(
                                            mat.recordedByName, mat.recordedByRole, mat.recordedByUid, mat.userId, usersById
                                        ),
                                        canEdit = canEdit,
                                        canDelete = canDelete,
                                        onEdit = { editingMaterial = mat; showMaterialDialog = true },
                                        onDelete = { deletingMaterial = mat }
                                    )
                                }
                            }
                        }
                    }

                    CatalogSubTab.CATEGORIES -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (categories.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        title = "No Toy Categories",
                                        subtitle = "Create categories like Amigurumi Dolls, Baby Rattles, or Animal Plushies.",
                                        actionLabel = if (canEdit) "Add Category" else null,
                                        onAction = if (canEdit) { { showCategoryDialog = true } } else null
                                    )
                                }
                            } else {
                                items(categories, key = { "${it.userId}:${it.id}" }) { cat ->
                                    Card(
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(cat.name, style = MaterialTheme.typography.titleSmall)
                                            if (canDelete) {
                                                IconButton(
                                                    onClick = { deletingCategory = cat },
                                                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Default.Delete,
                                                        contentDescription = "Delete ${cat.name}",
                                                        tint = MaterialTheme.colorScheme.error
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
        }
    }

    if (showToyDialog) {
        ToyFormDialog(
            editingToy = editingToy,
            existingToys = toys,
            categories = categories,
            materials = materials,
            isSubmitting = isSubmitting,
            onQuickAddCategory = { name, onCreated -> onAddCategory(name, onCreated) },
            onSave = { name, code, price, photo, h, hU, w, wU, catId, catName, mats ->
                onSaveToy(
                    editingToy?.id, name, code, price, photo, h, hU, w, wU, catId, catName, mats
                ) { showToyDialog = false }
            },
            onDismiss = { showToyDialog = false }
        )
    }

    if (showMaterialDialog) {
        MaterialFormDialog(
            editingMaterial = editingMaterial,
            isSubmitting = isSubmitting,
            onSave = { colourName, colourCode, grams, amt, onSaved ->
                onSaveMaterial(editingMaterial?.id, colourName, colourCode, grams, amt) {
                    onSaved()
                    showMaterialDialog = false
                }
            },
            onDismiss = { showMaterialDialog = false }
        )
    }

    if (showCategoryDialog) {
        AddCategoryDialog(
            onSave = { name ->
                onAddCategory(name) { showCategoryDialog = false }
            },
            onDismiss = { showCategoryDialog = false }
        )
    }

    deletingToy?.let { toy ->
        ConfirmationDialog(
            title = "Delete Toy",
            message = "Delete '${toy.toyName}' (${toy.toyCode}) from Toy Master?",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = { onDeleteToy(toy.id); deletingToy = null },
            onDismiss = { deletingToy = null }
        )
    }

    deletingMaterial?.let { mat ->
        ConfirmationDialog(
            title = "Delete Material",
            message = "Remove '${mat.colourName}' (${mat.colourCode}) from Materials Table?",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = { onDeleteMaterial(mat.id); deletingMaterial = null },
            onDismiss = { deletingMaterial = null }
        )
    }

    deletingCategory?.let { cat ->
        ConfirmationDialog(
            title = "Delete Category",
            message = "Delete category '${cat.name}'?",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = { onDeleteCategory(cat.id); deletingCategory = null },
            onDismiss = { deletingCategory = null }
        )
    }
}

@Composable
private fun ToyCard(
    toy: Toy,
    recordedByLabel: String?,
    canEdit: Boolean,
    canDelete: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var expanded by rememberSaveable(toy.id) { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("toy_card_${toy.id}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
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
                    val collapsedPhotoModel = rememberSyncedPhotoModel(toy.photoUri, R.drawable.img_toy_placeholder)
                    val placeholderPainter = painterResource(R.drawable.img_toy_placeholder)
                    AsyncImage(
                        model = collapsedPhotoModel,
                        contentDescription = toy.toyName,
                        placeholder = placeholderPainter,
                        error = placeholderPainter,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentScale = ContentScale.Crop
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${toy.toyName} (${toy.toyCode})",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${toy.categoryName} • ${formatInr(toy.price)} • ${toy.materialsUsed.size} mats",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            fontFamily = JetBrainsMonoFontFamily,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildString {
                                append("${toy.height}${toy.heightUnit} H × ${toy.width}${toy.widthUnit} W")
                                if (recordedByLabel != null) {
                                    append(" • ")
                                    append(recordedByLabel)
                                }
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { expanded = !expanded },
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("toggle_toy_${toy.id}")
                    ) {
                        Icon(
                            imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (expanded) "Collapse ${toy.toyName}" else "Expand ${toy.toyName}",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (canDelete) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("delete_toy_${toy.id}")
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Delete ${toy.toyName}",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        val expandedPhotoModel = rememberSyncedPhotoModel(toy.photoUri, R.drawable.img_toy_placeholder)
                        val expandedPlaceholderPainter = painterResource(R.drawable.img_toy_placeholder)
                        AsyncImage(
                            model = expandedPhotoModel,
                            contentDescription = toy.toyName,
                            placeholder = expandedPlaceholderPainter,
                            error = expandedPlaceholderPainter,
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentScale = ContentScale.Crop
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = toy.toyCode,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = toy.categoryName,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${toy.height}${toy.heightUnit} H × ${toy.width}${toy.widthUnit} W",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Price: ${formatInr(toy.price)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = JetBrainsMonoFontFamily,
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

                    if (toy.materialsUsed.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Material Breakdown (${toy.materialsUsed.size})",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Yarn Cost: ${formatInr(toy.totalMaterialCost)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = SuccessGreen
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
                                toy.materialsUsed.forEach { entry ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            ColorSwatchDot(entry.colourCode, size = 14.dp)
                                            Column(verticalArrangement = Arrangement.spacedBy(1.dp), modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${entry.colourName} - (${entry.colourCode})",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${entry.gramsUsed}g @ ${formatInr(entry.amountPerGram)}/g",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Text(
                                            text = formatInr(entry.totalCost),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (canEdit) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = onEdit,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("edit_toy_${toy.id}")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Edit Toy", style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MaterialCard(
    material: MaterialItem,
    recordedByLabel: String?,
    canEdit: Boolean,
    canDelete: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var expanded by rememberSaveable(material.id) { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("material_card_${material.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    ColorSwatchDot(material.colourCode, size = 34.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${material.colourName} (${material.colourCode})",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${material.gramsUsed}g × ${formatInr(material.amountPerGram)}/gm • ${formatInr(material.totalCost)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            fontFamily = JetBrainsMonoFontFamily,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (recordedByLabel != null) {
                            Text(
                                text = recordedByLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { expanded = !expanded },
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("toggle_material_${material.id}")
                    ) {
                        Icon(
                            imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (expanded) "Collapse ${material.colourName}" else "Expand ${material.colourName}",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (canDelete) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("delete_material_${material.id}")
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Delete ${material.colourName}",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.42f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Colour Code",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = material.colourCode,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Usage Rate",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${material.gramsUsed}g × ${formatInr(material.amountPerGram)}/gm",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Total Cost",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatInr(material.totalCost),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    if (canEdit) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = onEdit,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("edit_material_${material.id}")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Edit Material", style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ToyFormDialog(
    editingToy: Toy?,
    existingToys: List<Toy>,
    categories: List<ToyCategory>,
    materials: List<MaterialItem>,
    isSubmitting: Boolean,
    onQuickAddCategory: (String, (String) -> Unit) -> Unit,
    onSave: (
        name: String, code: String, price: Double, photoUri: String?,
        height: Double, heightUnit: String, width: Double, widthUnit: String,
        catId: String, catName: String, selectedMaterials: List<ToyMaterialEntry>
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var toyName by remember(editingToy?.id) { mutableStateOf(editingToy?.toyName ?: "") }
    var toyCode by remember(editingToy?.id) { mutableStateOf(editingToy?.toyCode ?: "") }
    var priceText by remember(editingToy?.id) { mutableStateOf(editingToy?.price?.toString() ?: "") }
    var photoUri by remember(editingToy?.id) { mutableStateOf(editingToy?.photoUri) }
    var heightText by remember(editingToy?.id) { mutableStateOf(editingToy?.height?.toString() ?: "") }
    var heightUnit by remember(editingToy?.id) { mutableStateOf(editingToy?.heightUnit ?: "cm") }
    var widthText by remember(editingToy?.id) { mutableStateOf(editingToy?.width?.toString() ?: "") }
    var widthUnit by remember(editingToy?.id) { mutableStateOf(editingToy?.widthUnit ?: "cm") }
    var selectedCategory by remember(categories, editingToy?.id) {
        mutableStateOf(
            categories.firstOrNull { it.id == editingToy?.categoryId } ?: categories.firstOrNull()
        )
    }
    var selectedMaterialIds by remember(editingToy?.id) {
        mutableStateOf(editingToy?.materialsUsed?.map { it.materialId }?.toSet() ?: emptySet())
    }

    var catExpanded by remember { mutableStateOf(false) }
    var showQuickCat by remember { mutableStateOf(false) }
    var showValidation by remember { mutableStateOf(false) }

    val nameErr = if (showValidation) Validators.validateRequired(toyName, "Toy Name") else null
    val codeErr = if (showValidation || toyCode.isNotEmpty()) {
        Validators.validateToyCode(toyCode, existingToys, editingToy?.id)
    } else null
    val priceErr = if (showValidation) Validators.validatePositiveDouble(priceText, "Price") else null
    val heightErr = if (showValidation) Validators.validatePositiveDouble(heightText, "Height") else null
    val widthErr = if (showValidation) Validators.validatePositiveDouble(widthText, "Width") else null
    val catErr = if (showValidation && selectedCategory == null) "Select or add a category" else null

    val selectedEntries = materials
        .filter { it.id in selectedMaterialIds }
        .map {
            ToyMaterialEntry(
                materialId = it.id,
                colourName = it.colourName,
                colourCode = it.colourCode,
                gramsUsed = it.gramsUsed,
                amountPerGram = it.amountPerGram,
                totalCost = it.totalCost
            )
        }
    val focusManager = LocalFocusManager.current
    val totalMatCost = Validators.calculateToyMaterialsTotal(selectedEntries)

    AppFormDialog(
        onDismissRequest = onDismiss,
        title = if (editingToy == null) "New Toy Master" else "Edit Toy",
        compact = true,
        confirmButton = {
            Button(
                enabled = !isSubmitting,
                onClick = {
                    showValidation = true
                    val nErr = Validators.validateRequired(toyName, "Toy Name")
                    val cErr = Validators.validateToyCode(toyCode, existingToys, editingToy?.id)
                    val pErr = Validators.validatePositiveDouble(priceText, "Price")
                    val hErr = Validators.validatePositiveDouble(heightText, "Height")
                    val wErr = Validators.validatePositiveDouble(widthText, "Width")
                    val cat = selectedCategory
                    if (nErr == null && cErr == null && pErr == null && hErr == null && wErr == null && cat != null) {
                        onSave(
                            toyName.trim(),
                            toyCode.trim().uppercase(),
                            priceText.trim().toDouble(),
                            photoUri,
                            heightText.trim().toDouble(),
                            heightUnit,
                            widthText.trim().toDouble(),
                            widthUnit,
                            cat.id,
                            cat.name,
                            selectedEntries
                        )
                    }
                },
                modifier = Modifier.testTag("save_toy_button")
            ) {
                Text(if (editingToy == null) "Save Toy" else "Update Toy")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    ) {
                MediaPickerField(
                    label = "Toy Photo",
                    photoUri = photoUri,
                    onPhotoSelected = { photoUri = it },
                    compact = true
                )

                CompactFormTextField(
                    value = toyName,
                    onValueChange = { toyName = it },
                    label = "Toy Name *",
                    placeholder = "e.g. Amigurumi Bunny",
                    errorText = nameErr,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
                    inputModifier = Modifier.testTag("toy_name_input")
                )

                CompactFormTextField(
                    value = toyCode,
                    onValueChange = { toyCode = it.uppercase() },
                    label = "Toy Code * (e.g., TOY01A)",
                    placeholder = "e.g. TOY01A",
                    errorText = codeErr,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
                    inputModifier = Modifier.testTag("toy_code_input")
                )

                CompactFormTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = "Price (₹) *",
                    placeholder = "e.g. 499.00",
                    errorText = priceErr,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
                    inputModifier = Modifier.testTag("toy_price_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                    CompactFormTextField(
                        value = heightText,
                        onValueChange = { heightText = it },
                        label = "Height *",
                        placeholder = "e.g. 18",
                        errorText = heightErr,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) }
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    UnitToggleChips(
                        selected = heightUnit,
                        onSelect = { heightUnit = it },
                        modifier = Modifier.padding(top = 18.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                    CompactFormTextField(
                        value = widthText,
                        onValueChange = { widthText = it },
                        label = "Width *",
                        placeholder = "e.g. 12",
                        errorText = widthErr,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { focusManager.clearFocus() }
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    UnitToggleChips(
                        selected = widthUnit,
                        onSelect = { widthUnit = it },
                        modifier = Modifier.padding(top = 18.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExposedDropdownMenuBox(
                        expanded = catExpanded,
                        onExpandedChange = { catExpanded = it },
                        modifier = Modifier.weight(1f)
                    ) {
                        CompactFormTextField(
                            value = selectedCategory?.name ?: "",
                            onValueChange = {},
                            readOnly = true,
                            label = "Category *",
                            placeholder = "Select category",
                            errorText = catErr,
                            trailingContent = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                            surfaceModifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = catExpanded,
                            onDismissRequest = { catExpanded = false }
                        ) {
                            categories.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat.name) },
                                    onClick = {
                                        selectedCategory = cat
                                        catExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { showQuickCat = true },
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("+ New")
                    }
                }

                FormSectionHeader(title = "Materials Used (Multi-Select)", compact = true)
                if (materials.isEmpty()) {
                    Text(
                        text = "No materials defined yet. Add yarn materials in the Materials tab to attach them.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            materials.forEach { mat ->
                                val checked = mat.id in selectedMaterialIds
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedMaterialIds = if (checked) {
                                                selectedMaterialIds - mat.id
                                            } else {
                                                selectedMaterialIds + mat.id
                                            }
                                        }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { isChecked ->
                                            selectedMaterialIds = if (isChecked) {
                                                selectedMaterialIds + mat.id
                                            } else {
                                                selectedMaterialIds - mat.id
                                            }
                                        }
                                    )
                                    ColorSwatchDot(mat.colourCode, size = 18.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${mat.colourName} - (${mat.colourCode})",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            "${mat.gramsUsed}g × ${formatInr(mat.amountPerGram)}/g = ${formatInr(mat.totalCost)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (selectedEntries.isNotEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Selected Material Breakdown (${selectedEntries.size})",
                                style = MaterialTheme.typography.labelLarge
                            )
                            selectedEntries.forEach { entry ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${entry.colourName} - (${entry.colourCode})",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        formatInr(entry.totalCost),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = JetBrainsMonoFontFamily
                                    )
                                }
                            }
                            HorizontalDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Total Material Cost", style = MaterialTheme.typography.labelMedium)
                                Text(
                                    formatInr(totalMatCost),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
    }

    if (showQuickCat) {
        AddCategoryDialog(
            onSave = { newName ->
                onQuickAddCategory(newName) { createdId ->
                    selectedCategory = ToyCategory(id = createdId, name = newName)
                    showQuickCat = false
                }
            },
            onDismiss = { showQuickCat = false }
        )
    }
}

@Composable
private fun UnitToggleChips(
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = modifier) {
        listOf("cm", "in").forEach { unit ->
            FilterChip(
                selected = selected == unit,
                onClick = { onSelect(unit) },
                label = { Text(unit) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MaterialFormDialog(
    editingMaterial: MaterialItem?,
    isSubmitting: Boolean,
    onSave: (colourName: String, colourCode: String, grams: Double, amtPerGram: Double, onSaved: () -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    var colourName by remember { mutableStateOf(editingMaterial?.colourName ?: "") }
    var colourCode by remember { mutableStateOf(editingMaterial?.colourCode ?: "") }
    var gramsText by remember { mutableStateOf(editingMaterial?.gramsUsed?.toString() ?: "") }
    var amtText by remember { mutableStateOf(editingMaterial?.amountPerGram?.toString() ?: "") }
    var showValidation by remember { mutableStateOf(false) }

    val gramsVal = gramsText.trim().toDoubleOrNull() ?: 0.0
    val amtVal = amtText.trim().toDoubleOrNull() ?: 0.0
    val calculatedTotal = Validators.calculateMaterialTotal(gramsVal.coerceAtLeast(0.0), amtVal.coerceAtLeast(0.0))

    val nameErr = if (showValidation) Validators.validateRequired(colourName, "Colour Name") else null
    val codeErr = if (showValidation) Validators.validateRequired(colourCode, "Colour Code") else null
    val gramsErr = if (showValidation) Validators.validatePositiveDouble(gramsText, "Grams Used") else null
    val amtErr = if (showValidation) Validators.validateNonNegativeDouble(amtText, "Amount/gm") else null

    val focusManager = LocalFocusManager.current

    AppFormDialog(
        onDismissRequest = onDismiss,
        title = if (editingMaterial == null) "Add Yarn Material" else "Edit Material",
        compact = true,
        confirmButton = {
            Button(
                enabled = !isSubmitting,
                onClick = {
                    showValidation = true
                    if (
                        Validators.validateRequired(colourName, "Colour Name") == null &&
                        Validators.validateRequired(colourCode, "Colour Code") == null &&
                        Validators.validatePositiveDouble(gramsText, "Grams Used") == null &&
                        Validators.validateNonNegativeDouble(amtText, "Amount/gm") == null
                    ) {
                        onSave(
                            formatInitialCaps(colourName),
                            colourCode.trim().uppercase(),
                            gramsText.trim().toDouble(),
                            amtText.trim().toDouble()
                        ) {
                            colourCode = ""
                            showValidation = false
                        }
                    }
                },
                modifier = Modifier.testTag("save_material_button")
            ) {
                Text(if (editingMaterial == null) "Save Material" else "Update")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    ) {
                CompactFormTextField(
                    value = colourName,
                    onValueChange = { colourName = it },
                    label = "Colour Name *",
                    placeholder = "e.g. Coral Cotton Yarn",
                    errorText = nameErr,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
                    inputModifier = Modifier.testTag("material_name_input")
                )

                CompactFormTextField(
                    value = colourCode,
                    onValueChange = { colourCode = it },
                    label = "Colour Code / Hex *",
                    placeholder = "e.g. #F97316",
                    errorText = codeErr,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
                    inputModifier = Modifier.testTag("material_code_input")
                )

                CompactFormTextField(
                    value = gramsText,
                    onValueChange = { gramsText = it },
                    label = "Grams Used *",
                    placeholder = "e.g. 50.0",
                    errorText = gramsErr,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
                    inputModifier = Modifier.testTag("material_grams_input")
                )

                CompactFormTextField(
                    value = amtText,
                    onValueChange = { amtText = it },
                    label = "Amount per Gram (₹/gm) *",
                    placeholder = "e.g. 2.50",
                    errorText = amtErr,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { focusManager.clearFocus() }
                    ),
                    inputModifier = Modifier.testTag("material_rate_input")
                )

                CompactFormTextField(
                    value = formatInr(calculatedTotal),
                    onValueChange = {},
                    readOnly = true,
                    enabled = false,
                    label = "Calculated Total (Grams × Amt/gm)",
                    placeholder = "₹0.00"
                )
    }
}

@Composable
private fun AddCategoryDialog(
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    AppFormDialog(
        onDismissRequest = onDismiss,
        title = "New Toy Category",
        compact = true,
        confirmButton = {
            Button(
                onClick = {
                    showError = true
                    if (name.trim().isNotEmpty()) {
                        onSave(name.trim())
                    }
                },
                modifier = Modifier.testTag("save_category_button")
            ) {
                Text("Add")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    ) {
        CompactFormTextField(
            value = name,
            onValueChange = { name = it },
            label = "Category Name *",
            placeholder = "e.g. Amigurumi Dolls",
            errorText = if (showError && name.isBlank()) "Category name is required" else null,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    showError = true
                    if (name.trim().isNotEmpty()) {
                        focusManager.clearFocus()
                        onSave(name.trim())
                    }
                }
            ),
            inputModifier = Modifier.testTag("category_name_input")
        )
    }
}

private fun formatInitialCaps(text: String): String {
    return text.trim().split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .joinToString(" ") { word ->
            word.lowercase().replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }
}

