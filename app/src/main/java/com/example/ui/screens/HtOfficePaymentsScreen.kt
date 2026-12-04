package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.ExtractedPdfPaymentRow
import com.example.model.Artisan
import com.example.model.HtOfficePayment
import com.example.model.HtOfficePaymentUtils
import com.example.model.UserRole
import com.example.model.formatDate
import com.example.model.formatInr
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RoleRestrictedBanner
import com.example.ui.theme.CoralWarm
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.PdfImportUiState

private enum class PdfRowDuplicateStatus {
    NEW_READY,
    ALREADY_IN_DATABASE,
    DUPLICATE_IN_PDF,
    INVALID_ROW
}

private data class PdfGridRowDisplay(
    val row: ExtractedPdfPaymentRow,
    val status: PdfRowDuplicateStatus,
    val matchedArtisan: Artisan?
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HtOfficePaymentsScreen(
    effectiveRole: UserRole,
    artisans: List<Artisan>,
    savedPayments: List<HtOfficePayment>,
    pdfImportState: PdfImportUiState,
    isSubmitting: Boolean,
    onPickPdf: (uri: Uri, preferDayFirstDate: Boolean) -> Unit,
    onReparseDateOrder: (preferDayFirstDate: Boolean) -> Unit,
    onToggleRowSelection: (rowId: String, selected: Boolean) -> Unit,
    onSelectAllNewRows: () -> Unit,
    onSaveSelectedRows: (List<ExtractedPdfPaymentRow>) -> Unit,
    onClearImport: () -> Unit,
    onDeleteSavedPayment: (paymentId: String, ownerUid: String) -> Unit,
    onBackToDashboard: () -> Unit
) {
    val canManage = effectiveRole.canManageMasterData()
    var preferDayFirstDate by rememberSaveable { mutableStateOf(true) }
    var savedPaymentsExpanded by rememberSaveable { mutableStateOf(false) }
    var deleteConfirmTarget by remember { mutableStateOf<HtOfficePayment?>(null) }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onPickPdf(uri, preferDayFirstDate)
        }
    }

    val artisansByNormAccount = remember(artisans) {
        artisans
            .filter { it.accountNo.isNotBlank() }
            .associateBy { HtOfficePaymentUtils.normalizeAccountNo(it.accountNo) }
    }
    val artisansById = remember(artisans) {
        artisans.associateBy { it.id }
    }

    val existingSavedKeys = remember(savedPayments) {
        savedPayments.map { HtOfficePaymentUtils.dedupKey(it.refId, it.accountNo) }.toSet()
    }
    val sortedSavedPayments = remember(savedPayments) {
        HtOfficePaymentUtils.sortDescending(savedPayments)
    }
    val totalSavedAmount = remember(sortedSavedPayments) {
        sortedSavedPayments.sumOf { it.amount }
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
            item(key = "ht_payments_header") {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.3.dp, CoralWarm.copy(alpha = 0.52f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        CoralWarm.copy(alpha = 0.12f),
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                                    )
                                )
                            )
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = onBackToDashboard,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("ht_payments_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to Dashboard",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(CoralWarm.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountBalanceWallet,
                                contentDescription = null,
                                tint = CoralWarm,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        ) {
                            Text(
                                text = "HT Payment Received",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Import HT Office PDF statements, review grid records & prevent duplicates",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (!canManage) {
                item(key = "ht_payments_restricted") {
                    RoleRestrictedBanner(
                        requiredRoleText = "Admin or Order Manager access is required to import and save HT Office payment PDFs."
                    )
                }
            } else {
                // Upload & Date Format Controls Card
                item(key = "ht_payments_upload_card") {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.4.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.58f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = CoralWarm.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, CoralWarm.copy(alpha = 0.4f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PictureAsPdf,
                                        contentDescription = null,
                                        tint = CoralWarm,
                                        modifier = Modifier
                                            .padding(9.dp)
                                            .size(22.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Import Payment PDF",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Extracts Ref ID, Name, A/C Number, Date, and Sum of Amount",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(0.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "PDF Date\nFormat:",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .align(Alignment.CenterVertically)
                                        .padding(end = 2.dp)
                                )
                                FilterChip(
                                    selected = preferDayFirstDate,
                                    onClick = {
                                        if (!preferDayFirstDate) {
                                            preferDayFirstDate = true
                                            if (pdfImportState is PdfImportUiState.Loaded) {
                                                onReparseDateOrder(true)
                                            }
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = "DD/MM/YYYY",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = preferDayFirstDate,
                                        borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                                        selectedBorderColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                                FilterChip(
                                    selected = !preferDayFirstDate,
                                    onClick = {
                                        if (preferDayFirstDate) {
                                            preferDayFirstDate = false
                                            if (pdfImportState is PdfImportUiState.Loaded) {
                                                onReparseDateOrder(false)
                                            }
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = "MM/DD/YYYY",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = !preferDayFirstDate,
                                        borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                                        selectedBorderColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
                                    enabled = !isSubmitting && pdfImportState !is PdfImportUiState.Parsing,
                                    shape = RoundedCornerShape(12.dp),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("select_payment_pdf_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.UploadFile,
                                        contentDescription = "Select Payment PDF",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Select Payment PDF",
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                if (pdfImportState is PdfImportUiState.Loaded || pdfImportState is PdfImportUiState.Error) {
                                    OutlinedButton(
                                        onClick = onClearImport,
                                        enabled = !isSubmitting,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.72f)),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("clear_pdf_import_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Clear extracted PDF",
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Clear", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }

                // Parsing / Error / Loaded Preview Grid
                when (pdfImportState) {
                    is PdfImportUiState.Idle -> Unit

                    is PdfImportUiState.Parsing -> {
                        item(key = "ht_payments_parsing") {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ),
                                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                                    Column {
                                        Text(
                                            text = "Extracting PDF records...",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = pdfImportState.fileName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    is PdfImportUiState.Error -> {
                        item(key = "ht_payments_error") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.78f),
                                border = BorderStroke(1.4.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f)),
                                shadowElevation = 3.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                    Text(
                                        text = pdfImportState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                    }

                    is PdfImportUiState.Loaded -> {
                        item(key = "ht_payments_grid_card") {
                            val doc = pdfImportState.document
                            val displayRows = remember(doc.rows, existingSavedKeys, artisansByNormAccount) {
                                val seenInDoc = mutableSetOf<String>()
                                doc.rows.map { row ->
                                    val key = HtOfficePaymentUtils.dedupKey(row.refId, row.accountNo)
                                    val matchedArtisan = artisansByNormAccount[
                                        HtOfficePaymentUtils.normalizeAccountNo(row.accountNo)
                                    ]
                                    val status = when {
                                        !row.isValid -> PdfRowDuplicateStatus.INVALID_ROW
                                        key in existingSavedKeys -> PdfRowDuplicateStatus.ALREADY_IN_DATABASE
                                        !seenInDoc.add(key) -> PdfRowDuplicateStatus.DUPLICATE_IN_PDF
                                        else -> PdfRowDuplicateStatus.NEW_READY
                                    }
                                    PdfGridRowDisplay(row = row, status = status, matchedArtisan = matchedArtisan)
                                }
                            }
                            val selectableRows = displayRows.filter {
                                it.status == PdfRowDuplicateStatus.NEW_READY &&
                                    it.row.rowId in pdfImportState.selectedRowIds
                            }.map { it.row }
                            val duplicateCount = displayRows.count {
                                it.status == PdfRowDuplicateStatus.ALREADY_IN_DATABASE ||
                                    it.status == PdfRowDuplicateStatus.DUPLICATE_IN_PDF
                            }
                            val matchedCount = displayRows.count { it.matchedArtisan != null }
                            val totalPdfAmount = displayRows.filter { it.row.isValid }.sumOf { it.row.amount }

                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.5.dp, CoralWarm.copy(alpha = 0.65f)),
                                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pdf_extracted_grid_card")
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
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Description,
                                                contentDescription = null,
                                                tint = CoralWarm
                                            )
                                            Column {
                                                Text(
                                                    text = doc.fileName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${doc.rows.size} row(s) • Total ${formatInr(totalPdfAmount)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        if (doc.mouze.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                                            ) {
                                                Text(
                                                    text = "Mouze: ${doc.mouze}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }

                                    // Suppressed space between status chips
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        SummaryCountChip(
                                            text = "${selectableRows.size} Ready to Save",
                                            containerColor = SuccessGreen.copy(alpha = 0.14f),
                                            contentColor = SuccessGreen
                                        )
                                        SummaryCountChip(
                                            text = "$matchedCount A/C Matched",
                                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                            contentColor = MaterialTheme.colorScheme.primary
                                        )
                                        if (duplicateCount > 0) {
                                            SummaryCountChip(
                                                text = "$duplicateCount Duplicate Skipped",
                                                containerColor = WarningAmber.copy(alpha = 0.16f),
                                                contentColor = WarningAmber
                                            )
                                        }
                                    }

                                    pdfImportState.lastSaveSummary?.let { summary ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = SuccessGreen.copy(alpha = 0.12f),
                                            border = BorderStroke(1.2.dp, SuccessGreen.copy(alpha = 0.58f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = null,
                                                    tint = SuccessGreen,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = summary,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = SuccessGreen
                                                )
                                            }
                                        }
                                    }

                                    if (displayRows.isEmpty()) {
                                        EmptyStateCard(
                                            title = "No Payment Rows Found",
                                            subtitle = "Verify that the PDF includes columns: Ref ID, Name, A/C Number, Date, and Sum of Amount."
                                        )
                                    } else {
                                        val hScroll = rememberScrollState()
                                        val gridBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                                        val gridColumnLineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.42f)

                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.78f)),
                                            color = MaterialTheme.colorScheme.surface,
                                            shadowElevation = 2.dp
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(hScroll)
                                            ) {
                                                // Grid Header Row with visible column borders
                                                Row(
                                                    modifier = Modifier
                                                        .height(IntrinsicSize.Min)
                                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f)),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "Save",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier
                                                            .width(52.dp)
                                                            .padding(vertical = 10.dp),
                                                        textAlign = TextAlign.Center
                                                    )
                                                    GridVerticalBorder(gridColumnLineColor)
                                                    GridHeaderCell("RefID", 84.dp)
                                                    GridVerticalBorder(gridColumnLineColor)
                                                    GridHeaderCell("Name", 210.dp)
                                                    GridVerticalBorder(gridColumnLineColor)
                                                    GridHeaderCell("A/C Number", 136.dp)
                                                    GridVerticalBorder(gridColumnLineColor)
                                                    GridHeaderCell("Date", 104.dp)
                                                    GridVerticalBorder(gridColumnLineColor)
                                                    GridHeaderCell("Sum of Amount", 112.dp, TextAlign.End)
                                                    GridVerticalBorder(gridColumnLineColor)
                                                    GridHeaderCell("Status / Artisan Ref", 174.dp)
                                                }
                                                HorizontalDivider(thickness = 1.5.dp, color = gridBorderColor)

                                                displayRows.forEachIndexed { idx, entry ->
                                                    val row = entry.row
                                                    val isReady = entry.status == PdfRowDuplicateStatus.NEW_READY
                                                    val checked = isReady && row.rowId in pdfImportState.selectedRowIds
                                                    Row(
                                                        modifier = Modifier
                                                            .height(IntrinsicSize.Min)
                                                            .background(
                                                                if (idx % 2 == 1) {
                                                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.24f)
                                                                } else {
                                                                    MaterialTheme.colorScheme.surface
                                                                }
                                                            ),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .width(52.dp)
                                                                .padding(vertical = 2.dp),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Checkbox(
                                                                checked = checked,
                                                                enabled = isReady && !pdfImportState.isSaving,
                                                                onCheckedChange = { onToggleRowSelection(row.rowId, it) },
                                                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                            )
                                                        }
                                                        GridVerticalBorder(gridColumnLineColor)
                                                        GridValueCell(row.refId.ifBlank { "-" }, 84.dp, monospace = true)
                                                        GridVerticalBorder(gridColumnLineColor)
                                                        GridValueCell(row.artisanName.ifBlank { "-" }, 210.dp)
                                                        GridVerticalBorder(gridColumnLineColor)
                                                        GridValueCell(row.accountNo.ifBlank { "-" }, 136.dp, monospace = true)
                                                        GridVerticalBorder(gridColumnLineColor)
                                                        GridValueCell(row.paymentDateText.ifBlank { "-" }, 104.dp, monospace = true)
                                                        GridVerticalBorder(gridColumnLineColor)
                                                        GridValueCell(
                                                            text = if (row.amount > 0.0) formatInr(row.amount) else "-",
                                                            width = 112.dp,
                                                            monospace = true,
                                                            align = TextAlign.End,
                                                            bold = true
                                                        )
                                                        GridVerticalBorder(gridColumnLineColor)
                                                        Box(
                                                            modifier = Modifier
                                                                .width(174.dp)
                                                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                                        ) {
                                                            when (entry.status) {
                                                                PdfRowDuplicateStatus.ALREADY_IN_DATABASE -> {
                                                                    StatusPill("Already Saved", WarningAmber)
                                                                }
                                                                PdfRowDuplicateStatus.DUPLICATE_IN_PDF -> {
                                                                    StatusPill("Duplicate in PDF", WarningAmber)
                                                                }
                                                                PdfRowDuplicateStatus.INVALID_ROW -> {
                                                                    StatusPill(
                                                                        row.validationNote.ifBlank { "Invalid" },
                                                                        MaterialTheme.colorScheme.error
                                                                    )
                                                                }
                                                                PdfRowDuplicateStatus.NEW_READY -> {
                                                                    if (entry.matchedArtisan != null) {
                                                                        StatusPill(
                                                                            "Linked: ${entry.matchedArtisan.artisanName}",
                                                                            SuccessGreen
                                                                        )
                                                                    } else {
                                                                        StatusPill(
                                                                            "A/C Ref Pending Link",
                                                                            MaterialTheme.colorScheme.primary
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                    if (idx < displayRows.lastIndex) {
                                                        HorizontalDivider(
                                                            thickness = 1.dp,
                                                            color = gridColumnLineColor
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            FilledTonalButton(
                                                onClick = onSelectAllNewRows,
                                                enabled = !pdfImportState.isSaving &&
                                                    displayRows.any { it.status == PdfRowDuplicateStatus.NEW_READY },
                                                shape = RoundedCornerShape(12.dp),
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.SelectAll,
                                                    contentDescription = "Select all new records",
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Select New", fontWeight = FontWeight.SemiBold)
                                            }

                                            Button(
                                                onClick = { onSaveSelectedRows(selectableRows) },
                                                enabled = selectableRows.isNotEmpty() && !pdfImportState.isSaving && !isSubmitting,
                                                shape = RoundedCornerShape(12.dp),
                                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .testTag("save_pdf_payments_button")
                                            ) {
                                                if (pdfImportState.isSaving) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.size(18.dp),
                                                        strokeWidth = 2.dp,
                                                        color = MaterialTheme.colorScheme.onPrimary
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Default.Save,
                                                        contentDescription = "Save Data",
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = if (selectableRows.isNotEmpty()) {
                                                        "Save Data (${selectableRows.size})"
                                                    } else {
                                                        "Save Data"
                                                    },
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

                // Collapsible Saved HT Office Payments Capsule (Default collapsed = false)
                item(key = "ht_payments_saved_capsule") {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.5.dp, SuccessGreen.copy(alpha = 0.62f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ht_saved_payments_capsule")
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 56.dp)
                                    .clickable { savedPaymentsExpanded = !savedPaymentsExpanded }
                                    .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp)
                                    .testTag("ht_saved_payments_capsule_header"),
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
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(SuccessGreen.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AccountBalance,
                                            contentDescription = null,
                                            tint = SuccessGreen,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                        Text(
                                            text = "Saved HT Office Payments",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${sortedSavedPayments.size} record(s) • Total ${formatInr(totalSavedAmount)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (sortedSavedPayments.isNotEmpty()) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = SuccessGreen.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.4f))
                                    ) {
                                        Text(
                                            text = "${sortedSavedPayments.size}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = SuccessGreen,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { savedPaymentsExpanded = !savedPaymentsExpanded },
                                        modifier = Modifier
                                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                            .testTag("ht_saved_payments_capsule_toggle")
                                    ) {
                                        Icon(
                                            imageVector = if (savedPaymentsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = if (savedPaymentsExpanded) "Collapse Saved HT Office Payments" else "Expand Saved HT Office Payments",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(visible = savedPaymentsExpanded) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    HorizontalDivider(
                                        thickness = 1.2.dp,
                                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                                    )
                                    if (sortedSavedPayments.isEmpty()) {
                                        EmptyStateCard(
                                            title = "No Saved HT Office Payments Yet",
                                            subtitle = "Upload a PDF payment sheet above and tap Save Data to store records referencing Artisan Bank A/C numbers."
                                        )
                                    } else {
                                        sortedSavedPayments.forEach { item ->
                                            val linkedArtisan = artisansById[item.artisanId]
                                                ?: artisansByNormAccount[item.accountNoNormalized.ifBlank {
                                                    HtOfficePaymentUtils.normalizeAccountNo(item.accountNo)
                                                }]
                                            SavedHtOfficePaymentCard(
                                                payment = item,
                                                linkedArtisanName = linkedArtisan?.artisanName,
                                                canDelete = effectiveRole.isFullAdmin(),
                                                onDeleteRequested = { deleteConfirmTarget = item }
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

    deleteConfirmTarget?.let { target ->
        ConfirmationDialog(
            title = "Delete Payment Record",
            message = "Remove RefID ${target.refId} (${formatInr(target.amount)}) for ${target.artisanName}?",
            confirmLabel = "Delete",
            onConfirm = {
                onDeleteSavedPayment(target.id, target.userId)
                deleteConfirmTarget = null
            },
            onDismiss = { deleteConfirmTarget = null }
        )
    }
}

@Composable
private fun GridVerticalBorder(color: Color) {
    VerticalDivider(
        thickness = 1.dp,
        color = color,
        modifier = Modifier.fillMaxHeight()
    )
}

@Composable
private fun SummaryCountChip(
    text: String,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.42f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun GridHeaderCell(
    text: String,
    width: Dp,
    align: TextAlign = TextAlign.Start
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = align,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .width(width)
            .padding(horizontal = 8.dp, vertical = 10.dp)
    )
}

@Composable
private fun GridValueCell(
    text: String,
    width: Dp,
    monospace: Boolean = false,
    align: TextAlign = TextAlign.Start,
    bold: Boolean = false
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        fontFamily = if (monospace) JetBrainsMonoFontFamily else null,
        fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = align,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .width(width)
            .padding(horizontal = 8.dp, vertical = 8.dp)
    )
}

@Composable
private fun StatusPill(
    text: String,
    color: Color
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.42f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun SavedHtOfficePaymentCard(
    payment: HtOfficePayment,
    linkedArtisanName: String?,
    canDelete: Boolean,
    onDeleteRequested: () -> Unit
) {
    val dateLabel = payment.paymentDateText.ifBlank {
        if (payment.paymentDateMillis > 0L) formatDate(payment.paymentDateMillis) else "-"
    }
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.3.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.62f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("saved_ht_payment_card_${payment.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = CoralWarm.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, CoralWarm.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "Ref #${payment.refId}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = CoralWarm,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = payment.artisanName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AccountBalance,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "A/C: ${payment.accountNo}" + (
                            if (!linkedArtisanName.isNullOrBlank()) " • $linkedArtisanName" else ""
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (!linkedArtisanName.isNullOrBlank()) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (payment.mouze.isNotBlank()) {
                    Text(
                        text = "Mouze: ${payment.mouze}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = formatInr(payment.amount),
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = SuccessGreen
                )
                if (canDelete) {
                    IconButton(
                        onClick = onDeleteRequested,
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete payment ${payment.refId}",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}
