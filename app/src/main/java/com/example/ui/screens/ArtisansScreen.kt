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
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Update
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.Artisan
import com.example.model.ArtisanAssignment
import com.example.model.ArtisanChildSession
import com.example.model.ArtisanFinancialSummary
import com.example.model.ArtisanPaymentCollection
import com.example.model.ArtisanProgressEvent
import com.example.model.AssignmentFinancialStatus
import com.example.model.BirthdayWishEngine
import com.example.model.MisriCalendarEngine
import com.example.model.CollectionVerificationStatus
import com.example.model.PaymentMode
import com.example.model.ProgressEventStatus
import com.example.model.Toy
import com.example.model.UserRole
import com.example.model.Validators
import com.example.model.formatDate
import com.example.model.formatDobDate
import com.example.model.formatInr
import com.example.model.startOfDayMillis
import com.example.ui.components.AppFormDialog
import com.example.ui.components.BirthdayCelebrationBanner
import com.example.ui.components.BirthdayWishDialog
import com.example.ui.components.CompactFormTextField
import com.example.ui.components.CompactSearchField
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FormSectionHeader
import com.example.ui.components.MediaPickerField
import com.example.ui.components.MisriDatePickerField
import com.example.ui.components.OptionalDobPickerField
import com.example.ui.components.RoleRestrictedBanner
import com.example.ui.components.WarasCelebrationBanner
import com.example.ui.components.WarasWishDialog
import com.example.ui.components.bringIntoViewOnIme
import com.example.ui.components.rememberSyncedPhotoModel
import com.example.ui.components.formatRecordedByLabel
import com.example.ui.theme.CoralWarm
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber

private data class CollectTarget(
    val artisan: Artisan,
    val status: AssignmentFinancialStatus
)

@Composable
fun ArtisansScreen(
    effectiveRole: UserRole,
    artisans: List<Artisan>,
    toys: List<Toy>,
    assignments: List<ArtisanAssignment>,
    collections: List<ArtisanPaymentCollection>,
    progressEvents: List<ArtisanProgressEvent> = emptyList(),
    childSessions: List<ArtisanChildSession> = emptyList(),
    userProfile: com.example.model.UserProfile? = null,
    usersById: Map<String, com.example.model.UserProfile> = emptyMap(),
    isSubmitting: Boolean,
    onSaveArtisan: (
        editingId: String?, photoUri: String?, artisanName: String, mobileNo: String,
        itsNo: String, panNo: String, aadharNumber: String, accountHolderName: String, bankName: String,
        accountNo: String, branch: String, ifscCode: String,
        backupContactName: String, backupContactNumber: String, artisanEmail: String,
        dobMillis: Long?, warasMillis: Long?, active: Boolean,
        onDone: () -> Unit
    ) -> Unit,
    onToggleArtisanActive: (Artisan, Boolean) -> Unit = { _, _ -> },
    onDeleteArtisan: (String) -> Unit,
    onRecordCollection: (
        artisan: Artisan,
        assignment: ArtisanAssignment,
        amount: Double,
        collectionDateMillis: Long,
        paymentMode: PaymentMode,
        remarks: String,
        currentPaidAmount: Double,
        onDone: () -> Unit
    ) -> Unit,
    onDeleteCollection: (String) -> Unit,
    onDeleteProgress: (String) -> Unit = {},
    onVerifyCollection: (
        collection: ArtisanPaymentCollection,
        approve: Boolean,
        note: String,
        onDone: () -> Unit
    ) -> Unit = { _, _, _, done -> done() },
    onVerifyProgress: (event: ArtisanProgressEvent, approve: Boolean) -> Unit = { _, _ -> },
    onGenerateLinkCode: (Artisan) -> Unit = {},
    onRevokeChildLink: (Artisan) -> Unit = {},
    onPreviewChildPortal: ((Artisan) -> Unit)? = null
) {
    var searchQuery by remember { mutableStateOf("") }
    var activeGroupExpanded by rememberSaveable { mutableStateOf(false) }
    var inactiveGroupExpanded by rememberSaveable { mutableStateOf(false) }
    var editingArtisan by remember { mutableStateOf<Artisan?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var deletingArtisan by remember { mutableStateOf<Artisan?>(null) }
    var collectTarget by remember { mutableStateOf<CollectTarget?>(null) }
    var deletingCollection by remember { mutableStateOf<ArtisanPaymentCollection?>(null) }
    var deletingProgressEvent by remember { mutableStateOf<ArtisanProgressEvent?>(null) }
    var rejectingCollection by remember { mutableStateOf<ArtisanPaymentCollection?>(null) }
    var wishTargetArtisan by remember { mutableStateOf<Artisan?>(null) }
    var warasWishTargetArtisan by remember { mutableStateOf<Artisan?>(null) }

    val canEdit = effectiveRole.canManageMasterData()
    val canCollect = effectiveRole.canCollectPayments()
    val canVerify = effectiveRole.canVerifyCollections()
    val canDelete = effectiveRole.canDeleteRecords()

    val birthdayArtisansToday = remember(artisans) { BirthdayWishEngine.birthdayArtisansToday(artisans) }
    val birthdayAdminName = remember(userProfile, usersById, birthdayArtisansToday) {
        BirthdayWishEngine.resolveAdminDisplayName(userProfile, usersById, birthdayArtisansToday.firstOrNull())
    }
    val warasArtisansToday = remember(artisans) { BirthdayWishEngine.warasArtisansToday(artisans) }
    val warasAdminName = remember(userProfile, usersById, warasArtisansToday) {
        BirthdayWishEngine.resolveAdminDisplayName(userProfile, usersById, warasArtisansToday.firstOrNull())
    }

    val pendingVerificationQueue = remember(collections) {
        collections.filter { it.verificationStatusEnum == CollectionVerificationStatus.PENDING_VERIFICATION }
    }
    val pendingProgressQueue = remember(progressEvents) {
        progressEvents.filter { it.statusEnum == ProgressEventStatus.PENDING_REVIEW }
    }

    val normalizedQuery = remember(searchQuery) {
        searchQuery.trim().replace(Regex("\\s+"), " ")
    }
    val filtered = remember(artisans, normalizedQuery) {
        artisans.filter { artisan ->
            if (normalizedQuery.isBlank()) {
                true
            } else {
                val normalizedName = artisan.artisanName.trim().replace(Regex("\\s+"), " ")
                val queryTokens = normalizedQuery.split(' ')
                normalizedName.contains(normalizedQuery, ignoreCase = true) ||
                    queryTokens.all { token -> normalizedName.contains(token, ignoreCase = true) } ||
                    artisan.artisanEmail.contains(normalizedQuery, ignoreCase = true) ||
                    artisan.mobileNo.contains(normalizedQuery) ||
                    artisan.itsNo.contains(normalizedQuery, ignoreCase = true) ||
                    artisan.aadharNumber.contains(normalizedQuery)
            }
        }
    }
    val activeArtisans = remember(filtered) { filtered.filter { it.active } }
    val inactiveArtisans = remember(filtered) { filtered.filter { !it.active } }
    val activeReceivedSum = remember(activeArtisans, assignments, collections, toys) {
        activeArtisans.sumOf { artisan ->
            Validators.computeArtisanFinancialSummary(artisan.id, assignments, collections, toys).totalPaid
        }
    }
    val activeReceivableSum = remember(activeArtisans, assignments, collections, toys) {
        activeArtisans.sumOf { artisan ->
            Validators.computeArtisanFinancialSummary(artisan.id, assignments, collections, toys).totalUnpaidToCollect
        }
    }
    val inactiveReceivedSum = remember(inactiveArtisans, assignments, collections, toys) {
        inactiveArtisans.sumOf { artisan ->
            Validators.computeArtisanFinancialSummary(artisan.id, assignments, collections, toys).totalPaid
        }
    }
    val inactiveReceivableSum = remember(inactiveArtisans, assignments, collections, toys) {
        inactiveArtisans.sumOf { artisan ->
            Validators.computeArtisanFinancialSummary(artisan.id, assignments, collections, toys).totalUnpaidToCollect
        }
    }
    val showActiveItems = activeGroupExpanded || (normalizedQuery.isNotBlank() && activeArtisans.isNotEmpty())
    val showInactiveItems = inactiveGroupExpanded || (normalizedQuery.isNotBlank() && inactiveArtisans.isNotEmpty())

    val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (canEdit && !isImeVisible) {
                FloatingActionButton(
                    onClick = {
                        editingArtisan = null
                        showDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.testTag("add_artisan_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Artisan")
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
                if (!canEdit) {
                    RoleRestrictedBanner(requiredRoleText = "Admin or Order Manager")
                }

                CompactSearchField(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Search artisan by name, email, mobile, ITS, or Aadhar",
                    modifier = Modifier.testTag("artisan_search_input")
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (birthdayArtisansToday.isNotEmpty()) {
                        item(key = "artisans_birthday_banner") {
                            BirthdayCelebrationBanner(
                                birthdayArtisans = birthdayArtisansToday,
                                adminName = birthdayAdminName,
                                onOpenWishDialog = { wishTargetArtisan = it }
                            )
                        }
                    }

                    if (warasArtisansToday.isNotEmpty()) {
                        item(key = "artisans_waras_banner") {
                            WarasCelebrationBanner(
                                warasArtisans = warasArtisansToday,
                                adminName = warasAdminName,
                                onOpenWishDialog = { warasWishTargetArtisan = it }
                            )
                        }
                    }

                    if (pendingVerificationQueue.isNotEmpty() || pendingProgressQueue.isNotEmpty()) {
                        item {
                            AdminVerificationQueueCard(
                                pendingCollections = pendingVerificationQueue,
                                pendingProgress = pendingProgressQueue,
                                canVerify = canVerify,
                                canDelete = canDelete,
                                isSubmitting = isSubmitting,
                                onApprove = { col ->
                                    onVerifyCollection(col, true, "Verified by Admin") {}
                                },
                                onReject = { col -> rejectingCollection = col },
                                onVerifyProgress = onVerifyProgress,
                                onDeleteProgress = { deletingProgressEvent = it }
                            )
                        }
                    }

                    if (artisans.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No Artisans Registered",
                                subtitle = "Register crochet artisans with KYC (ITS, PAN), bank payout details, and backup contacts.",
                                actionLabel = if (canEdit) "Register Artisan" else null,
                                onAction = if (canEdit) {
                                    { editingArtisan = null; showDialog = true }
                                } else null
                            )
                        }
                    } else if (filtered.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No Matching Artisans",
                                subtitle = "No active or inactive artisans match \"$searchQuery\"."
                            )
                        }
                    } else {
                        item(key = "group_header_active") {
                            ArtisanGroupHeader(
                                title = "Active Artisans",
                                count = activeArtisans.size,
                                receivedSum = activeReceivedSum,
                                receivableSum = activeReceivableSum,
                                expanded = showActiveItems,
                                isActiveGroup = true,
                                onToggle = { activeGroupExpanded = !activeGroupExpanded },
                                testTagName = "artisan_group_active"
                            )
                        }
                        if (showActiveItems) {
                            if (activeArtisans.isEmpty()) {
                                item(key = "empty_active_group") {
                                    ArtisanGroupEmptyNote(text = "No active artisans.")
                                }
                            } else {
                                items(activeArtisans, key = { "${it.userId}:${it.id}" }) { artisan ->
                                    val financialSummary = remember(artisan.id, assignments, collections, toys) {
                                        Validators.computeArtisanFinancialSummary(
                                            artisanId = artisan.id,
                                            assignments = assignments,
                                            collections = collections,
                                            toys = toys
                                        )
                                    }
                                    val artisanCollections = remember(artisan.id, collections) {
                                        collections
                                            .filter { it.artisanId == artisan.id }
                                            .sortedBy {
                                                if (it.verificationStatusEnum == CollectionVerificationStatus.PENDING_VERIFICATION) 0 else 1
                                            }
                                    }
                                    val artisanProgress = remember(artisan.id, progressEvents) {
                                        progressEvents
                                            .filter { it.artisanId == artisan.id }
                                            .sortedBy {
                                                if (it.statusEnum == ProgressEventStatus.PENDING_REVIEW) 0 else 1
                                            }
                                    }
                                    val linkedSession = remember(artisan.id, childSessions) {
                                        childSessions.firstOrNull { it.artisanId == artisan.id && it.active }
                                    }
                                    ArtisanCard(
                                        artisan = artisan,
                                        toys = toys,
                                        usersById = usersById,
                                        financialSummary = financialSummary,
                                        collections = artisanCollections,
                                        progressEvents = artisanProgress,
                                        linkedSession = linkedSession,
                                        canEdit = canEdit,
                                        canCollect = canCollect,
                                        canVerify = canVerify,
                                        canDelete = canDelete,
                                        isSubmitting = isSubmitting,
                                        onToggleActive = { isActive -> onToggleArtisanActive(artisan, isActive) },
                                        onEdit = { editingArtisan = artisan; showDialog = true },
                                        onDelete = { deletingArtisan = artisan },
                                        onCollectOrder = { status -> collectTarget = CollectTarget(artisan, status) },
                                        onDeleteCollection = { deletingCollection = it },
                                        onDeleteProgress = { deletingProgressEvent = it },
                                        onApproveCollection = { col ->
                                            onVerifyCollection(col, true, "Verified by Admin") {}
                                        },
                                        onRejectCollection = { col -> rejectingCollection = col },
                                        onVerifyProgress = onVerifyProgress,
                                        onGenerateLinkCode = { onGenerateLinkCode(artisan) },
                                        onRevokeChildLink = { onRevokeChildLink(artisan) },
                                        onPreviewChildPortal = onPreviewChildPortal?.let { cb -> { cb(artisan) } },
                                        onWishBirthday = { wishTargetArtisan = artisan },
                                        onWishWaras = { warasWishTargetArtisan = artisan }
                                    )
                                }
                            }
                        }

                        item(key = "group_header_inactive") {
                            ArtisanGroupHeader(
                                title = "Inactive Artisans",
                                count = inactiveArtisans.size,
                                receivedSum = inactiveReceivedSum,
                                receivableSum = inactiveReceivableSum,
                                expanded = showInactiveItems,
                                isActiveGroup = false,
                                onToggle = { inactiveGroupExpanded = !inactiveGroupExpanded },
                                testTagName = "artisan_group_inactive"
                            )
                        }
                        if (showInactiveItems) {
                            if (inactiveArtisans.isEmpty()) {
                                item(key = "empty_inactive_group") {
                                    ArtisanGroupEmptyNote(text = "No inactive artisans.")
                                }
                            } else {
                                items(inactiveArtisans, key = { "${it.userId}:${it.id}" }) { artisan ->
                                    val financialSummary = remember(artisan.id, assignments, collections, toys) {
                                        Validators.computeArtisanFinancialSummary(
                                            artisanId = artisan.id,
                                            assignments = assignments,
                                            collections = collections,
                                            toys = toys
                                        )
                                    }
                                    val artisanCollections = remember(artisan.id, collections) {
                                        collections
                                            .filter { it.artisanId == artisan.id }
                                            .sortedBy {
                                                if (it.verificationStatusEnum == CollectionVerificationStatus.PENDING_VERIFICATION) 0 else 1
                                            }
                                    }
                                    val artisanProgress = remember(artisan.id, progressEvents) {
                                        progressEvents
                                            .filter { it.artisanId == artisan.id }
                                            .sortedBy {
                                                if (it.statusEnum == ProgressEventStatus.PENDING_REVIEW) 0 else 1
                                            }
                                    }
                                    val linkedSession = remember(artisan.id, childSessions) {
                                        childSessions.firstOrNull { it.artisanId == artisan.id && it.active }
                                    }
                                    ArtisanCard(
                                        artisan = artisan,
                                        toys = toys,
                                        usersById = usersById,
                                        financialSummary = financialSummary,
                                        collections = artisanCollections,
                                        progressEvents = artisanProgress,
                                        linkedSession = linkedSession,
                                        canEdit = canEdit,
                                        canCollect = canCollect,
                                        canVerify = canVerify,
                                        canDelete = canDelete,
                                        isSubmitting = isSubmitting,
                                        onToggleActive = { isActive -> onToggleArtisanActive(artisan, isActive) },
                                        onEdit = { editingArtisan = artisan; showDialog = true },
                                        onDelete = { deletingArtisan = artisan },
                                        onCollectOrder = { status -> collectTarget = CollectTarget(artisan, status) },
                                        onDeleteCollection = { deletingCollection = it },
                                        onDeleteProgress = { deletingProgressEvent = it },
                                        onApproveCollection = { col ->
                                            onVerifyCollection(col, true, "Verified by Admin") {}
                                        },
                                        onRejectCollection = { col -> rejectingCollection = col },
                                        onVerifyProgress = onVerifyProgress,
                                        onGenerateLinkCode = { onGenerateLinkCode(artisan) },
                                        onRevokeChildLink = { onRevokeChildLink(artisan) },
                                        onPreviewChildPortal = onPreviewChildPortal?.let { cb -> { cb(artisan) } },
                                        onWishBirthday = { wishTargetArtisan = artisan },
                                        onWishWaras = { warasWishTargetArtisan = artisan }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        ArtisanFormDialog(
            editingArtisan = editingArtisan,
            isSubmitting = isSubmitting,
            onSave = { photo, name, mobile, dob, waras, its, pan, aadhar, holder, bank, accNo, branch, ifsc, bName, bNum, email, active ->
                onSaveArtisan(
                    editingArtisan?.id, photo, name, mobile, its, pan, aadhar,
                    holder, bank, accNo, branch, ifsc, bName, bNum, email, dob, waras, active
                ) { showDialog = false }
            },
            onDismiss = { showDialog = false }
        )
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

    collectTarget?.let { target ->
        CollectAmountDialog(
            artisan = target.artisan,
            status = target.status,
            isSubmitting = isSubmitting,
            onSave = { amount, dateMillis, mode, remarks ->
                onRecordCollection(
                    target.artisan,
                    target.status.assignment,
                    amount,
                    dateMillis,
                    mode,
                    remarks,
                    target.status.amountPaid
                ) { collectTarget = null }
            },
            onDismiss = { collectTarget = null }
        )
    }

    deletingArtisan?.let { artisan ->
        ConfirmationDialog(
            title = "Remove Artisan",
            message = "Remove '${artisan.artisanName}' (ITS: ${artisan.itsNo}) from the Artisan Table?",
            confirmLabel = "Remove",
            isDestructive = true,
            onConfirm = { onDeleteArtisan(artisan.id); deletingArtisan = null },
            onDismiss = { deletingArtisan = null }
        )
    }

    deletingCollection?.let { entry ->
        ConfirmationDialog(
            title = "Delete Collection Record",
            message = "Remove ${formatInr(entry.amount)} collection (${entry.orderCode}) recorded on ${formatDate(entry.collectionDateMillis)}?",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = { onDeleteCollection(entry.id); deletingCollection = null },
            onDismiss = { deletingCollection = null }
        )
    }

    deletingProgressEvent?.let { evt ->
        ConfirmationDialog(
            title = "Delete Progress Update",
            message = "Remove progress update of +${evt.qtyCompletedDelta} pcs (${evt.orderCode}) reported on ${formatDate(evt.reportedAtMillis)}?",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = { onDeleteProgress(evt.id); deletingProgressEvent = null },
            onDismiss = { deletingProgressEvent = null }
        )
    }

    rejectingCollection?.let { entry ->
        RejectCollectionDialog(
            collection = entry,
            isSubmitting = isSubmitting,
            onConfirmReject = { note ->
                onVerifyCollection(entry, false, note) { rejectingCollection = null }
            },
            onDismiss = { rejectingCollection = null }
        )
    }
}

@Composable
private fun AdminVerificationQueueCard(
    pendingCollections: List<ArtisanPaymentCollection>,
    pendingProgress: List<ArtisanProgressEvent>,
    canVerify: Boolean,
    canDelete: Boolean = false,
    isSubmitting: Boolean,
    onApprove: (ArtisanPaymentCollection) -> Unit,
    onReject: (ArtisanPaymentCollection) -> Unit,
    onVerifyProgress: (ArtisanProgressEvent, Boolean) -> Unit,
    onDeleteProgress: (ArtisanProgressEvent) -> Unit = {}
) {
    val totalPending = pendingCollections.size + pendingProgress.size
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = WarningAmber.copy(alpha = 0.09f)),
        border = BorderStroke(1.2.dp, WarningAmber.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.testTag("admin_verification_queue_card")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Pending Admin Verification ($totalPending)",
                style = MaterialTheme.typography.titleSmall,
                color = WarningAmber,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (canVerify) {
                    "Verify or reject payments and production progress submitted from Artisan Child devices."
                } else {
                    "Admin role is required to verify or reject Artisan payment and progress submissions."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (pendingCollections.isNotEmpty()) {
                Text(
                    text = "Payments (${pendingCollections.size})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                pendingCollections.forEach { col ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${col.artisanName} • ${col.orderCode}",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    text = "${formatInr(col.amount)} (${col.paymentModeEnum.label}) • ${formatDate(col.collectionDateMillis)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = JetBrainsMonoFontFamily
                                )
                                if (col.remarks.isNotBlank()) {
                                    Text(
                                        text = col.remarks,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (canVerify) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    IconButton(
                                        enabled = !isSubmitting,
                                        onClick = { onApprove(col) },
                                        modifier = Modifier
                                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                            .testTag("verify_approve_${col.id}")
                                    ) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = "Verify payment", tint = SuccessGreen)
                                    }
                                    IconButton(
                                        enabled = !isSubmitting,
                                        onClick = { onReject(col) },
                                        modifier = Modifier
                                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                            .testTag("verify_reject_${col.id}")
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Reject payment", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (pendingProgress.isNotEmpty()) {
                if (pendingCollections.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                }
                Text(
                    text = "Production Progress (${pendingProgress.size})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                pendingProgress.forEach { evt ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${evt.artisanName} • ${evt.orderCode}",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    text = "+${evt.qtyCompletedDelta} pcs ready • ${evt.toyName} • ${formatDate(evt.reportedAtMillis)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = JetBrainsMonoFontFamily
                                )
                                if (evt.note.isNotBlank()) {
                                    Text(
                                        text = evt.note,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (canVerify) {
                                    IconButton(
                                        enabled = !isSubmitting,
                                        onClick = { onVerifyProgress(evt, true) },
                                        modifier = Modifier
                                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                            .testTag("verify_progress_approve_${evt.id}")
                                    ) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = "Verify progress", tint = SuccessGreen)
                                    }
                                    IconButton(
                                        enabled = !isSubmitting,
                                        onClick = { onVerifyProgress(evt, false) },
                                        modifier = Modifier
                                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                            .testTag("verify_progress_dismiss_${evt.id}")
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Dismiss progress", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                                if (canDelete) {
                                    IconButton(
                                        enabled = !isSubmitting,
                                        onClick = { onDeleteProgress(evt) },
                                        modifier = Modifier
                                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                            .testTag("delete_progress_${evt.id}")
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete progress update", tint = MaterialTheme.colorScheme.error)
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

@Composable
private fun RejectCollectionDialog(
    collection: ArtisanPaymentCollection,
    isSubmitting: Boolean,
    onConfirmReject: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var note by remember { mutableStateOf("") }
    AppFormDialog(
        onDismissRequest = onDismiss,
        title = "Reject Submitted Payment",
        compact = true,
        confirmButton = {
            Button(
                enabled = !isSubmitting,
                onClick = { onConfirmReject(note.ifBlank { "Not confirmed by Admin" }) }
            ) {
                Text("Reject")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    ) {
        Text(
            text = "Reject ${formatInr(collection.amount)} from ${collection.artisanName} (${collection.orderCode})?",
            style = MaterialTheme.typography.bodySmall
        )
        val focusManager = LocalFocusManager.current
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

@Composable
private fun ArtisanGroupHeader(
    title: String,
    count: Int,
    receivedSum: Double,
    receivableSum: Double,
    expanded: Boolean,
    isActiveGroup: Boolean,
    onToggle: () -> Unit,
    testTagName: String
) {
    val accent = if (isActiveGroup) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
    Card(
        onClick = onToggle,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isActiveGroup) {
                SuccessGreen.copy(alpha = 0.08f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            }
        ),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .testTag(testTagName)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (isActiveGroup) Icons.Default.CheckCircle else Icons.Default.PauseCircle,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accent.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "$count",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "Received: ${formatInr(receivedSum)} • Receivable: ${formatInr(receivableSum)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = JetBrainsMonoFontFamily
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ArtisanGroupEmptyNote(text: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        )
    }
}

@Composable
private fun readableArtisanAccent(accent: Color): Color {
    val isLightSurface = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    return if (isLightSurface && accent == WarningAmber) Color(0xFFB45309) else accent
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArtisanCard(
    artisan: Artisan,
    toys: List<Toy>,
    usersById: Map<String, com.example.model.UserProfile>,
    financialSummary: ArtisanFinancialSummary,
    collections: List<ArtisanPaymentCollection>,
    progressEvents: List<ArtisanProgressEvent>,
    linkedSession: ArtisanChildSession?,
    canEdit: Boolean,
    canCollect: Boolean,
    canVerify: Boolean,
    canDelete: Boolean,
    isSubmitting: Boolean,
    onToggleActive: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onCollectOrder: (AssignmentFinancialStatus) -> Unit,
    onDeleteCollection: (ArtisanPaymentCollection) -> Unit,
    onDeleteProgress: (ArtisanProgressEvent) -> Unit = {},
    onApproveCollection: (ArtisanPaymentCollection) -> Unit,
    onRejectCollection: (ArtisanPaymentCollection) -> Unit,
    onVerifyProgress: (ArtisanProgressEvent, Boolean) -> Unit,
    onGenerateLinkCode: () -> Unit,
    onRevokeChildLink: () -> Unit,
    onPreviewChildPortal: (() -> Unit)?,
    onWishBirthday: () -> Unit,
    onWishWaras: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val statusColor = if (artisan.active) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
    val isBirthday = remember(artisan.dobMillis) { BirthdayWishEngine.isBirthdayToday(artisan.dobMillis) }
    val isWaras = remember(artisan.effectiveWarasMillis) { BirthdayWishEngine.isWarasToday(artisan.effectiveWarasMillis) }
    var expanded by rememberSaveable(artisan.id) { mutableStateOf(false) }
    val cardShape = RoundedCornerShape(18.dp)
    val orderCount = financialSummary.perOrder.size
    val pendingCollectAmount = financialSummary.totalUnpaidToCollect
    val borderColor = when {
        isBirthday -> CoralWarm
        isWaras -> MaterialTheme.colorScheme.primary
        artisan.active -> SuccessGreen.copy(alpha = 0.75f)
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.50f)
    }

    Card(
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(
            width = 1.5.dp,
            color = borderColor
        ),
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (artisan.active) 5.dp else 2.dp,
                shape = cardShape,
                clip = false,
                ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                spotColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.14f)
            )
            .testTag("artisan_card_${artisan.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top Utility Bar: Status / Sync Chips + Action Icons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (artisan.active) {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.22f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        }
                    )
                    .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = statusColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
                        shadowElevation = 0.dp,
                        modifier = Modifier.testTag("artisan_status_badge_${artisan.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(statusColor)
                            )
                            Text(
                                text = if (artisan.active) "Active" else "Inactive",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = statusColor
                            )
                        }
                    }

                    if (linkedSession != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            shadowElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PhoneAndroid,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "App Linked",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (canEdit) {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit ${artisan.artisanName}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (canDelete) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete ${artisan.artisanName}",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = { expanded = !expanded },
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("toggle_artisan_${artisan.id}")
                    ) {
                        Icon(
                            imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (expanded) "Collapse ${artisan.artisanName}" else "Expand ${artisan.artisanName}",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))

            // Primary Profile & Financial Balance Header (clickable to expand/collapse)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (artisan.active) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        border = BorderStroke(
                            width = 1.5.dp,
                            color = if (artisan.active) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                            } else {
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.30f)
                            }
                        ),
                        shadowElevation = 0.dp,
                        modifier = Modifier.size(48.dp)
                    ) {
                        if (!artisan.photoUri.isNullOrBlank()) {
                            AsyncImage(
                                model = rememberSyncedPhotoModel(artisan.photoUri),
                                contentDescription = artisan.artisanName,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = artisan.artisanName.take(2).uppercase(),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (artisan.active) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = artisan.artisanName,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 17.sp,
                                lineHeight = 22.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = if (artisan.active) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                            },
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("artisan_name_text_${artisan.id}")
                        )
                        FlowRow(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Phone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = artisan.mobileNo,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val digits = remember(artisan.mobileNo) { artisan.mobileNo.filter(Char::isDigit) }
                            if (digits.isNotEmpty()) {
                                Surface(
                                    onClick = {
                                        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$digits"))
                                        runCatching { context.startActivity(dialIntent) }
                                    },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                                    modifier = Modifier
                                        .size(28.dp)
                                        .testTag("call_artisan_${artisan.id}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Call,
                                            contentDescription = "Call ${artisan.artisanName}",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                                Surface(
                                    onClick = {
                                        val waDigits = if (digits.length == 10) "91$digits" else digits
                                        val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$waDigits"))
                                        runCatching { context.startActivity(waIntent) }
                                    },
                                    shape = CircleShape,
                                    color = Color(0xFF25D366).copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, Color(0xFF25D366).copy(alpha = 0.50f)),
                                    modifier = Modifier
                                        .size(28.dp)
                                        .testTag("whatsapp_artisan_${artisan.id}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Chat,
                                            contentDescription = "WhatsApp ${artisan.artisanName}",
                                            tint = Color(0xFF128C7E),
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "•",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$orderCount ${if (orderCount == 1) "order" else "orders"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }

                    // Right-side scannable balance pill
                    val balanceAccent = if (pendingCollectAmount > 0.0) CoralWarm else SuccessGreen
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (orderCount == 0) {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        } else {
                            balanceAccent.copy(alpha = 0.11f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (orderCount == 0) {
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
                            } else {
                                balanceAccent.copy(alpha = 0.30f)
                            }
                        ),
                        shadowElevation = 0.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = when {
                                    orderCount == 0 -> "No Orders"
                                    pendingCollectAmount > 0.0 -> "To Collect"
                                    else -> "Settled"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (orderCount == 0) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    balanceAccent
                                },
                                maxLines = 1
                            )
                            if (orderCount > 0) {
                                Text(
                                    text = formatInr(pendingCollectAmount),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = balanceAccent,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Celebration Quick-Wish Strip (only shown on Birthday / Waras day)
                if (isBirthday || isWaras) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isBirthday) {
                            Surface(
                                onClick = onWishBirthday,
                                shape = RoundedCornerShape(12.dp),
                                color = CoralWarm.copy(alpha = 0.13f),
                                border = BorderStroke(1.dp, CoralWarm.copy(alpha = 0.40f)),
                                shadowElevation = 0.dp,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("wish_artisan_badge_${artisan.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Cake,
                                        contentDescription = "Wish Happy Birthday to ${artisan.artisanName}",
                                        tint = CoralWarm,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Birthday • Wish",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = CoralWarm
                                    )
                                }
                            }
                        }
                        if (isWaras) {
                            val warasAccent = MaterialTheme.colorScheme.primary
                            Surface(
                                onClick = onWishWaras,
                                shape = RoundedCornerShape(12.dp),
                                color = warasAccent.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, warasAccent.copy(alpha = 0.38f)),
                                shadowElevation = 0.dp,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("wish_waras_artisan_badge_${artisan.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Celebration,
                                        contentDescription = "Wish Waras Mubarak to ${artisan.artisanName}",
                                        tint = warasAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Waras • Wish",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = warasAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Expanded Details Section
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))

                    // 1. Identity & Key Dates Card
                    ArtisanSectionCard(
                        icon = Icons.Default.Badge,
                        title = "Identity & Important Dates",
                        accent = MaterialTheme.colorScheme.primary
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ArtisanKeyValueBlock(
                                label = "ITS Number",
                                value = artisan.itsNo,
                                monospace = true,
                                modifier = Modifier.weight(1f)
                            )
                            ArtisanKeyValueBlock(
                                label = "PAN Number",
                                value = artisan.panNo,
                                monospace = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (artisan.aadharNumber.isNotBlank()) {
                            ArtisanKeyValueRow(
                                label = "Aadhar",
                                value = artisan.aadharNumber,
                                monospace = true,
                                valueModifier = Modifier.testTag("artisan_aadhar_text_${artisan.id}")
                            )
                        }

                        if (artisan.dobMillis != null) {
                            ArtisanKeyValueRow(
                                label = "Date of Birth",
                                value = formatDobDate(artisan.dobMillis),
                                monospace = true,
                                valueColor = if (isBirthday) CoralWarm else MaterialTheme.colorScheme.onSurface,
                                boldValue = isBirthday,
                                valueModifier = Modifier.testTag("artisan_dob_text_${artisan.id}")
                            )
                        }

                        val warasMillis = artisan.effectiveWarasMillis
                        if (warasMillis != null) {
                            ArtisanKeyValueRow(
                                label = "Waras Date",
                                value = MisriCalendarEngine.formatMisriDate(warasMillis),
                                monospace = true,
                                valueColor = if (isWaras) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                boldValue = isWaras,
                                valueModifier = Modifier.testTag("artisan_waras_text_${artisan.id}")
                            )
                        }

                        formatRecordedByLabel(
                            artisan.recordedByName,
                            artisan.recordedByRole,
                            artisan.recordedByUid,
                            artisan.userId,
                            usersById
                        )?.let { recordedBy ->
                            Text(
                                text = recordedBy,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (isBirthday || isWaras) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isBirthday) {
                                    FilledTonalButton(
                                        onClick = onWishBirthday,
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("wish_artisan_button_${artisan.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Cake,
                                            contentDescription = null,
                                            tint = CoralWarm,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "Wish Happy Birthday",
                                            color = CoralWarm,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                if (isWaras) {
                                    val warasAccent = MaterialTheme.colorScheme.primary
                                    FilledTonalButton(
                                        onClick = onWishWaras,
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("wish_waras_artisan_button_${artisan.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Celebration,
                                            contentDescription = null,
                                            tint = warasAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "Wish Waras Mubarak",
                                            color = warasAccent,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 2. Availability Toggle Card (Admin/SuperAdmin)
                    if (canEdit) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = statusColor.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.28f)),
                            shadowElevation = 0.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = if (artisan.active) "Status: Active" else "Status: Inactive",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = statusColor
                                    )
                                    Text(
                                        text = if (artisan.active) {
                                            "Available for new production order placements"
                                        } else {
                                            "Hidden from new order placements"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = artisan.active,
                                    onCheckedChange = { checked -> onToggleActive(checked) },
                                    enabled = !isSubmitting,
                                    modifier = Modifier.testTag("artisan_active_switch_${artisan.id}")
                                )
                            }
                        }
                    }

                    // 3. Bank & Backup Contact Card
                    ArtisanSectionCard(
                        icon = Icons.Default.AccountBalance,
                        title = "Bank & Backup Contact",
                        accent = MaterialTheme.colorScheme.secondary
                    ) {
                        ArtisanKeyValueRow(
                            label = "Bank",
                            value = "${artisan.bankName} (${artisan.branch})"
                        )
                        ArtisanKeyValueRow(
                            label = "Account",
                            value = "${artisan.accountNo} • ${artisan.accountHolderName}",
                            monospace = true
                        )
                        ArtisanKeyValueRow(
                            label = "IFSC Code",
                            value = artisan.ifscCode,
                            monospace = true
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
                        ArtisanKeyValueRow(
                            label = "Backup Contact",
                            value = "${artisan.backupContactName} (${artisan.backupContactNumber})"
                        )
                    }

                    // 4. Financial Summary & Assigned Orders
                    ArtisanSectionCard(
                        icon = Icons.Default.Payments,
                        title = "Material Cost & Orders ($orderCount)",
                        accent = MaterialTheme.colorScheme.primary
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FinancialMetricCapsule(
                                label = "Material Cost",
                                value = formatInr(financialSummary.totalAssignedMaterialCost),
                                accent = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            FinancialMetricCapsule(
                                label = "Paid",
                                value = formatInr(financialSummary.totalPaid),
                                accent = SuccessGreen,
                                modifier = Modifier.weight(1f)
                            )
                            FinancialMetricCapsule(
                                label = "To Collect",
                                value = formatInr(financialSummary.totalUnpaidToCollect),
                                accent = if (financialSummary.totalUnpaidToCollect > 0.0) CoralWarm else SuccessGreen,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (financialSummary.totalPendingVerification > 0.0) {
                            val readableAmber = readableArtisanAccent(WarningAmber)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = WarningAmber.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.35f)),
                                shadowElevation = 0.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Schedule,
                                        contentDescription = null,
                                        tint = readableAmber,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Pending Admin Verification: ${formatInr(financialSummary.totalPendingVerification)} (not yet counted in Paid)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = readableAmber
                                    )
                                }
                            }
                        }

                        if (financialSummary.perOrder.isEmpty()) {
                            Text(
                                text = "No production orders assigned yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            val orderProgressPairs = remember(financialSummary.perOrder, progressEvents) {
                                financialSummary.perOrder.map { statusItem ->
                                    statusItem to Validators.computeAssignmentProductionProgress(statusItem.assignment, progressEvents)
                                }
                            }
                            val (activeOrderPairs, completedOrderPairs) = remember(orderProgressPairs) {
                                orderProgressPairs.partition { it.second.pendingPiecesQty > 0L }
                            }
                            var showAllActiveOrders by rememberSaveable(artisan.id) { mutableStateOf(false) }
                            var completedOrdersExpanded by rememberSaveable(artisan.id) { mutableStateOf(false) }
                            val displayedActiveOrders = if (showAllActiveOrders) activeOrderPairs else activeOrderPairs.take(3)

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (activeOrderPairs.isEmpty()) {
                                    Text(
                                        text = "All assigned orders are completed (0 pending pieces).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SuccessGreen
                                    )
                                } else {
                                    displayedActiveOrders.forEach { (item, productionProgress) ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                            shadowElevation = 0.dp,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    val matchingToy = remember(item.assignment.toyId, item.assignment.toyName, toys) {
                                                        toys.firstOrNull { it.id == item.assignment.toyId && !it.photoUri.isNullOrBlank() }
                                                            ?: toys.firstOrNull {
                                                                it.toyName.trim().equals(item.assignment.toyName.trim(), ignoreCase = true) &&
                                                                    !it.photoUri.isNullOrBlank()
                                                            }
                                                            ?: toys.firstOrNull { it.id == item.assignment.toyId }
                                                    }
                                                    val orderToyPhoto = rememberSyncedPhotoModel(
                                                        matchingToy?.photoUri,
                                                        R.drawable.img_toy_placeholder
                                                    )
                                                    val orderToyPlaceholder = painterResource(R.drawable.img_toy_placeholder)
                                                    AsyncImage(
                                                        model = orderToyPhoto,
                                                        contentDescription = item.assignment.toyName,
                                                        placeholder = orderToyPlaceholder,
                                                        error = orderToyPlaceholder,
                                                        modifier = Modifier
                                                            .size(40.dp)
                                                            .clip(RoundedCornerShape(9.dp))
                                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                                            .border(
                                                                1.dp,
                                                                MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                                                                RoundedCornerShape(9.dp)
                                                            ),
                                                        contentScale = ContentScale.Crop
                                                    )
                                                    Text(
                                                        text = "${item.assignment.orderCode} • ${item.assignment.toyName}",
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = MaterialTheme.colorScheme.primaryContainer,
                                                        shadowElevation = 0.dp
                                                    ) {
                                                        Text(
                                                            text = "Mat: ${formatInr(item.assignedMaterialCost)}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontFamily = JetBrainsMonoFontFamily,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                        )
                                                    }
                                                }

                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                                    shadowElevation = 0.dp,
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                        ) {
                                                            ArtisanKeyValueBlock(
                                                                label = "Qty Assigned",
                                                                value = "${item.assignment.qtyAssigned} pcs",
                                                                monospace = true,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            ArtisanKeyValueBlock(
                                                                label = "Pending Pieces",
                                                                value = "${productionProgress.pendingPiecesQty} pcs",
                                                                monospace = true,
                                                                valueColor = if (productionProgress.pendingPiecesQty == 0L) SuccessGreen else MaterialTheme.colorScheme.onSurface,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                        }
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                        ) {
                                                            ArtisanKeyValueBlock(
                                                                label = "Paid Amount",
                                                                value = formatInr(item.amountPaid),
                                                                monospace = true,
                                                                valueColor = SuccessGreen,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            ArtisanKeyValueBlock(
                                                                label = "To Collect",
                                                                value = formatInr(item.unpaidBalance),
                                                                monospace = true,
                                                                valueColor = if (item.unpaidBalance > 0.0) CoralWarm else SuccessGreen,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                        }
                                                    }
                                                }

                                                if (canCollect) {
                                                    FilledTonalButton(
                                                        onClick = { onCollectOrder(item) },
                                                        enabled = item.unpaidBalance > 0.0,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                            .testTag("collect_amount_${item.assignment.id}")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.CurrencyRupee,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("Collect Amount")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    if (activeOrderPairs.size > 3) {
                                        TextButton(
                                            onClick = { showAllActiveOrders = !showAllActiveOrders },
                                            modifier = Modifier
                                                .align(Alignment.CenterHorizontally)
                                                .defaultMinSize(minHeight = 44.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (showAllActiveOrders) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (showAllActiveOrders) "Show Less" else "Show More (${activeOrderPairs.size - 3} more)")
                                        }
                                    }
                                }

                                if (completedOrderPairs.isNotEmpty()) {
                                    Card(
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        border = BorderStroke(1.2.dp, SuccessGreen.copy(alpha = 0.45f)),
                                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { completedOrdersExpanded = !completedOrdersExpanded }
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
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
                                                        text = "${completedOrderPairs.size} orders",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Icon(
                                                    imageVector = if (completedOrdersExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                    contentDescription = if (completedOrdersExpanded) "Collapse completed orders" else "Expand completed orders",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            AnimatedVisibility(visible = completedOrdersExpanded) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                                                    completedOrderPairs.forEach { (item, _) ->
                                                        Surface(
                                                            shape = RoundedCornerShape(10.dp),
                                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                                            border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.35f)),
                                                            modifier = Modifier.fillMaxWidth()
                                                        ) {
                                                            Column(
                                                                modifier = Modifier.padding(10.dp),
                                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                                            ) {
                                                                Row(
                                                                    modifier = Modifier.fillMaxWidth(),
                                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                                    verticalAlignment = Alignment.CenterVertically
                                                                ) {
                                                                    Text(
                                                                        text = "${item.assignment.orderCode} • ${item.assignment.toyName}",
                                                                        style = MaterialTheme.typography.labelLarge,
                                                                        fontWeight = FontWeight.Bold,
                                                                        modifier = Modifier.weight(1f),
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis
                                                                    )
                                                                    Text(
                                                                        text = "${item.assignment.qtyAssigned} pcs",
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        fontFamily = JetBrainsMonoFontFamily,
                                                                        fontWeight = FontWeight.Bold,
                                                                        color = SuccessGreen
                                                                    )
                                                                }
                                                                Row(
                                                                    modifier = Modifier.fillMaxWidth(),
                                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                                ) {
                                                                    Text(
                                                                        text = "Paid: ${formatInr(item.amountPaid)}",
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        color = SuccessGreen
                                                                    )
                                                                    Text(
                                                                        text = "To Collect: ${formatInr(item.unpaidBalance)}",
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        color = if (item.unpaidBalance > 0.0) CoralWarm else SuccessGreen
                                                                    )
                                                                }
                                                                if (canCollect && item.unpaidBalance > 0.0) {
                                                                    TextButton(
                                                                        onClick = { onCollectOrder(item) },
                                                                        modifier = Modifier.align(Alignment.End)
                                                                    ) {
                                                                        Text("Collect Remaining")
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
                    }

                    // 5. Collections & Verification
                    val activeAssignmentIds = remember(financialSummary.perOrder, progressEvents) {
                        financialSummary.perOrder
                            .filter { Validators.computeAssignmentProductionProgress(it.assignment, progressEvents).pendingPiecesQty > 0L }
                            .map { it.assignment.id }
                            .toSet()
                    }
                    if (collections.isNotEmpty()) {
                        val (activeCollections, completedCollections) = remember(collections, activeAssignmentIds) {
                            collections.partition { col ->
                                col.assignmentId in activeAssignmentIds ||
                                    col.verificationStatusEnum == CollectionVerificationStatus.PENDING_VERIFICATION
                            }
                        }
                        var showAllCollections by rememberSaveable(artisan.id) { mutableStateOf(false) }
                        var completedCollectionsExpanded by rememberSaveable(artisan.id) { mutableStateOf(false) }
                        val displayedCollections = if (showAllCollections) activeCollections else activeCollections.take(3)
                        ArtisanSectionCard(
                            icon = Icons.Default.History,
                            title = "Collections & Verification (${collections.size})",
                            accent = MaterialTheme.colorScheme.secondary,
                            compact = true
                        ) {
                            if (activeCollections.isEmpty()) {
                                Text(
                                    text = "No collections for active orders (> 0).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                displayedCollections.forEach { col ->
                                val statusEnum = col.verificationStatusEnum
                                val rawStatusColor = when (statusEnum) {
                                    CollectionVerificationStatus.VERIFIED -> SuccessGreen
                                    CollectionVerificationStatus.PENDING_VERIFICATION -> WarningAmber
                                    CollectionVerificationStatus.REJECTED -> MaterialTheme.colorScheme.error
                                }
                                val colStatusColor = readableArtisanAccent(rawStatusColor)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.2.dp, colStatusColor.copy(alpha = 0.45f)),
                                    shadowElevation = 0.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = col.orderCode,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = formatInr(col.amount),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                color = colStatusColor,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                            Text(
                                                text = "${col.paymentModeEnum.label} • ${formatDate(col.collectionDateMillis)}" +
                                                    (if (col.remarks.isNotBlank()) " — ${col.remarks}" else ""),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (canVerify && statusEnum == CollectionVerificationStatus.PENDING_VERIFICATION) {
                                                IconButton(
                                                    enabled = !isSubmitting,
                                                    onClick = { onApproveCollection(col) },
                                                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.CheckCircle,
                                                        contentDescription = "Verify",
                                                        tint = SuccessGreen,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                IconButton(
                                                    enabled = !isSubmitting,
                                                    onClick = { onRejectCollection(col) },
                                                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Cancel,
                                                        contentDescription = "Reject",
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            } else {
                                                val (statusIcon, statusTint) = when (statusEnum) {
                                                    CollectionVerificationStatus.VERIFIED -> Icons.Default.CheckCircle to SuccessGreen
                                                    CollectionVerificationStatus.PENDING_VERIFICATION -> Icons.Default.Schedule to colStatusColor
                                                    CollectionVerificationStatus.REJECTED -> Icons.Default.Cancel to MaterialTheme.colorScheme.error
                                                }
                                                Box(
                                                    modifier = Modifier.size(36.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = statusIcon,
                                                        contentDescription = statusEnum.label,
                                                        tint = statusTint,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                            if (canDelete) {
                                                IconButton(
                                                    onClick = { onDeleteCollection(col) },
                                                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Delete,
                                                        contentDescription = "Delete collection ${col.orderCode}",
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                }
                                if (activeCollections.size > 3) {
                                    TextButton(
                                        onClick = { showAllCollections = !showAllCollections },
                                        modifier = Modifier
                                            .align(Alignment.CenterHorizontally)
                                            .defaultMinSize(minHeight = 44.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (showAllCollections) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (showAllCollections) "Show Less" else "Show More (${activeCollections.size - 3} more)")
                                    }
                                }
                            }
                            if (completedCollections.isNotEmpty()) {
                                Card(
                                    shape = RoundedCornerShape(10.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.45f)),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { completedCollectionsExpanded = !completedCollectionsExpanded }
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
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
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = SuccessGreen,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                    )
                                                }
                                                Text(
                                                    text = "${completedCollections.size} entries",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Icon(
                                                imageVector = if (completedCollectionsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                contentDescription = if (completedCollectionsExpanded) "Collapse completed collections" else "Expand completed collections",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        AnimatedVisibility(visible = completedCollectionsExpanded) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                completedCollections.forEach { col ->
                                                    val statusEnum = col.verificationStatusEnum
                                                    val colStatusColor = readableArtisanAccent(
                                                        when (statusEnum) {
                                                            CollectionVerificationStatus.VERIFIED -> SuccessGreen
                                                            CollectionVerificationStatus.PENDING_VERIFICATION -> WarningAmber
                                                            CollectionVerificationStatus.REJECTED -> MaterialTheme.colorScheme.error
                                                        }
                                                    )
                                                    Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f),
                                                        border = BorderStroke(1.dp, colStatusColor.copy(alpha = 0.38f)),
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Column(
                                                                modifier = Modifier.weight(1f),
                                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                                            ) {
                                                                Text(
                                                                    text = col.orderCode,
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontFamily = JetBrainsMonoFontFamily,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                                Text(
                                                                    text = formatInr(col.amount),
                                                                    style = MaterialTheme.typography.titleSmall,
                                                                    fontFamily = JetBrainsMonoFontFamily,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = colStatusColor,
                                                                    maxLines = 1,
                                                                    softWrap = false
                                                                )
                                                                Text(
                                                                    text = "${col.paymentModeEnum.label} • ${formatDate(col.collectionDateMillis)}",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                            }
                                                            if (canDelete) {
                                                                IconButton(
                                                                    onClick = { onDeleteCollection(col) },
                                                                    modifier = Modifier.size(36.dp)
                                                                ) {
                                                                    Icon(
                                                                        imageVector = Icons.Default.Delete,
                                                                        contentDescription = "Delete collection ${col.orderCode}",
                                                                        tint = MaterialTheme.colorScheme.error,
                                                                        modifier = Modifier.size(16.dp)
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

                    // 6. Progress Updates & Verification
                    if (progressEvents.isNotEmpty()) {
                        val (activeProgressEvents, completedProgressEvents) = remember(progressEvents, activeAssignmentIds) {
                            progressEvents.partition { evt ->
                                evt.assignmentId in activeAssignmentIds ||
                                    evt.statusEnum == ProgressEventStatus.PENDING_REVIEW
                            }
                        }
                        var showAllProgress by rememberSaveable(artisan.id) { mutableStateOf(false) }
                        var completedProgressExpanded by rememberSaveable(artisan.id) { mutableStateOf(false) }
                        val displayedProgressEvents = if (showAllProgress) activeProgressEvents else activeProgressEvents.take(3)
                        ArtisanSectionCard(
                            icon = Icons.Default.Update,
                            title = "Progress Updates & Verification (${progressEvents.size})",
                            accent = MaterialTheme.colorScheme.primary,
                            compact = true
                        ) {
                            if (activeProgressEvents.isEmpty()) {
                                Text(
                                    text = "No progress updates for active orders (> 0).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                displayedProgressEvents.forEach { evt ->
                                val evtStatus = evt.statusEnum
                                val rawEvtColor = when (evtStatus) {
                                    ProgressEventStatus.ACKNOWLEDGED -> SuccessGreen
                                    ProgressEventStatus.PENDING_REVIEW -> WarningAmber
                                    ProgressEventStatus.DISMISSED -> MaterialTheme.colorScheme.error
                                }
                                val evtColor = readableArtisanAccent(rawEvtColor)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.2.dp, evtColor.copy(alpha = 0.45f)),
                                    shadowElevation = 0.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = evt.orderCode,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "+${evt.qtyCompletedDelta} pcs",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                color = evtColor,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                            Text(
                                                text = "${evt.toyName} • ${formatDate(evt.reportedAtMillis)}" +
                                                    (if (evt.note.isNotBlank()) " — ${evt.note}" else ""),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (canVerify && evtStatus == ProgressEventStatus.PENDING_REVIEW) {
                                                IconButton(
                                                    enabled = !isSubmitting,
                                                    onClick = { onVerifyProgress(evt, true) },
                                                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.CheckCircle,
                                                        contentDescription = "Verify progress",
                                                        tint = SuccessGreen,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                IconButton(
                                                    enabled = !isSubmitting,
                                                    onClick = { onVerifyProgress(evt, false) },
                                                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Cancel,
                                                        contentDescription = "Dismiss progress",
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            } else {
                                                val (evtIcon, evtTint) = when (evtStatus) {
                                                    ProgressEventStatus.ACKNOWLEDGED -> Icons.Default.CheckCircle to SuccessGreen
                                                    ProgressEventStatus.PENDING_REVIEW -> Icons.Default.Schedule to evtColor
                                                    ProgressEventStatus.DISMISSED -> Icons.Default.Cancel to MaterialTheme.colorScheme.error
                                                }
                                                Box(
                                                    modifier = Modifier.size(36.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = evtIcon,
                                                        contentDescription = evtStatus.label,
                                                        tint = evtTint,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                            if (canDelete) {
                                                IconButton(
                                                    onClick = { onDeleteProgress(evt) },
                                                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Delete,
                                                        contentDescription = "Delete progress update ${evt.orderCode}",
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                }
                                if (activeProgressEvents.size > 3) {
                                    TextButton(
                                        onClick = { showAllProgress = !showAllProgress },
                                        modifier = Modifier
                                            .align(Alignment.CenterHorizontally)
                                            .defaultMinSize(minHeight = 44.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (showAllProgress) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (showAllProgress) "Show Less" else "Show More (${activeProgressEvents.size - 3} more)")
                                    }
                                }
                            }
                            if (completedProgressEvents.isNotEmpty()) {
                                Card(
                                    shape = RoundedCornerShape(10.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.45f)),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { completedProgressExpanded = !completedProgressExpanded }
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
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
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = SuccessGreen,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                    )
                                                }
                                                Text(
                                                    text = "${completedProgressEvents.size} entries",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Icon(
                                                imageVector = if (completedProgressExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                contentDescription = if (completedProgressExpanded) "Collapse completed progress updates" else "Expand completed progress updates",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        AnimatedVisibility(visible = completedProgressExpanded) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                completedProgressEvents.forEach { evt ->
                                                    val evtStatus = evt.statusEnum
                                                    val evtColor = readableArtisanAccent(
                                                        when (evtStatus) {
                                                            ProgressEventStatus.ACKNOWLEDGED -> SuccessGreen
                                                            ProgressEventStatus.PENDING_REVIEW -> WarningAmber
                                                            ProgressEventStatus.DISMISSED -> MaterialTheme.colorScheme.error
                                                        }
                                                    )
                                                    Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f),
                                                        border = BorderStroke(1.dp, evtColor.copy(alpha = 0.38f)),
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Column(
                                                                modifier = Modifier.weight(1f),
                                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                                            ) {
                                                                Text(
                                                                    text = evt.orderCode,
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontFamily = JetBrainsMonoFontFamily,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                                Text(
                                                                    text = "+${evt.qtyCompletedDelta} pcs",
                                                                    style = MaterialTheme.typography.titleSmall,
                                                                    fontFamily = JetBrainsMonoFontFamily,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = evtColor,
                                                                    maxLines = 1,
                                                                    softWrap = false
                                                                )
                                                                Text(
                                                                    text = "${evt.toyName} • ${formatDate(evt.reportedAtMillis)}",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                            }
                                                            if (canDelete) {
                                                                IconButton(
                                                                    onClick = { onDeleteProgress(evt) },
                                                                    modifier = Modifier.size(36.dp)
                                                                ) {
                                                                    Icon(
                                                                        imageVector = Icons.Default.Delete,
                                                                        contentDescription = "Delete progress update ${evt.orderCode}",
                                                                        tint = MaterialTheme.colorScheme.error,
                                                                        modifier = Modifier.size(16.dp)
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

                    // 7. Child Device Sync & Pairing Controls
                    val childAccent = when {
                        linkedSession != null -> SuccessGreen
                        artisan.activeLinkCode.isNotBlank() -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    ArtisanSectionCard(
                        icon = Icons.Default.PhoneAndroid,
                        title = "Child App Access & Sync",
                        accent = childAccent,
                        trailingBadge = when {
                            linkedSession != null -> "Linked"
                            artisan.activeLinkCode.isNotBlank() -> "Code Ready"
                            else -> "Not Linked"
                        }
                    ) {
                        if (linkedSession != null) {
                            ArtisanKeyValueRow(
                                label = "Linked Account",
                                value = linkedSession.childEmail.ifBlank { "Device active" },
                                valueColor = SuccessGreen,
                                boldValue = true
                            )
                        }
                        if (artisan.activeLinkCode.isNotBlank()) {
                            ArtisanKeyValueRow(
                                label = "Active Link Code",
                                value = artisan.activeLinkCode,
                                monospace = true,
                                valueColor = MaterialTheme.colorScheme.primary,
                                boldValue = true
                            )
                        }
                        if (artisan.artisanEmail.isNotBlank()) {
                            ArtisanKeyValueRow(
                                label = "Registered Email",
                                value = artisan.artisanEmail
                            )
                        }
                        if (linkedSession == null && artisan.activeLinkCode.isBlank() && artisan.artisanEmail.isBlank()) {
                            Text(
                                text = "Generate a pairing code to link this artisan's device to the Child Portal.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        val syncButtons = buildList<@Composable (Modifier) -> Unit> {
                            if (artisan.activeLinkCode.isNotBlank()) {
                                add { btnMod ->
                                    OutlinedButton(
                                        onClick = { clipboard.setText(AnnotatedString(artisan.activeLinkCode)) },
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = btnMod.defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy link code", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Copy Code", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                            if (onPreviewChildPortal != null) {
                                add { btnMod ->
                                    OutlinedButton(
                                        onClick = onPreviewChildPortal,
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = btnMod.defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Icon(Icons.Default.Visibility, contentDescription = "Preview Child view", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Preview", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                            if (canEdit) {
                                add { btnMod ->
                                    FilledTonalButton(
                                        enabled = !isSubmitting,
                                        onClick = onGenerateLinkCode,
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = btnMod.defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (artisan.activeLinkCode.isBlank()) "Generate Code" else "Rotate Code",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (artisan.activeLinkCode.isNotBlank() || linkedSession != null) {
                                    add { btnMod ->
                                        OutlinedButton(
                                            enabled = !isSubmitting,
                                            onClick = onRevokeChildLink,
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                            modifier = btnMod.defaultMinSize(minHeight = 48.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.LinkOff,
                                                contentDescription = "Revoke Child link",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "Revoke",
                                                color = MaterialTheme.colorScheme.error,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (syncButtons.isNotEmpty()) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                syncButtons.chunked(2).forEach { rowButtons ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        rowButtons.forEach { renderButton ->
                                            renderButton(Modifier.weight(1f))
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

@Composable
private fun ArtisanSectionCard(
    icon: ImageVector,
    title: String,
    accent: Color,
    trailingBadge: String? = null,
    compact: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.45f)),
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 10.dp else 12.dp, vertical = if (compact) 8.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp)
        ) {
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
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!trailingBadge.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accent.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.30f)),
                        shadowElevation = 0.dp
                    ) {
                        Text(
                            text = trailingBadge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            content()
        }
    }
}

@Composable
private fun ArtisanKeyValueRow(
    label: String,
    value: String,
    monospace: Boolean = false,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    boldValue: Boolean = false,
    valueModifier: Modifier = Modifier
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 12.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = if (monospace) JetBrainsMonoFontFamily else MaterialTheme.typography.bodySmall.fontFamily,
            fontWeight = if (boldValue) FontWeight.SemiBold else FontWeight.Medium,
            color = valueColor,
            textAlign = TextAlign.End,
            modifier = valueModifier.weight(1f, fill = false)
        )
    }
}

@Composable
private fun ArtisanKeyValueBlock(
    label: String,
    value: String,
    monospace: Boolean = false,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontFamily = if (monospace) JetBrainsMonoFontFamily else MaterialTheme.typography.labelLarge.fontFamily,
            fontWeight = FontWeight.SemiBold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun FinancialMetricCapsule(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val readableAccent = readableArtisanAccent(accent)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                color = readableAccent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CollectAmountDialog(
    artisan: Artisan,
    status: AssignmentFinancialStatus,
    isSubmitting: Boolean,
    onSave: (amount: Double, dateMillis: Long, mode: PaymentMode, remarks: String) -> Unit,
    onDismiss: () -> Unit
) {
    val today = remember { startOfDayMillis(System.currentTimeMillis()) }
    var amountText by remember {
        mutableStateOf(if (status.unpaidBalance > 0.0) status.unpaidBalance.toString() else "")
    }
    var dateMillis by remember { mutableStateOf(today) }
    var paymentMode by remember { mutableStateOf(PaymentMode.CASH) }
    var remarks by remember { mutableStateOf("") }
    var showValidation by remember { mutableStateOf(false) }

    val focusManager = LocalFocusManager.current
    val parsedAmount = amountText.trim().toDoubleOrNull() ?: 0.0
    val amountErr = if (showValidation) Validators.validatePositiveDouble(amountText, "Collection Amount") else null
    val projectedPaid = Validators.roundCurrency(status.amountPaid + parsedAmount.coerceAtLeast(0.0))
    val projectedUnpaid = Validators.roundCurrency((status.assignedMaterialCost - projectedPaid).coerceAtLeast(0.0))

    AppFormDialog(
        onDismissRequest = onDismiss,
        title = "Collect Amount",
        compact = true,
        confirmButton = {
            Button(
                enabled = !isSubmitting,
                onClick = {
                    showValidation = true
                    if (Validators.validatePositiveDouble(amountText, "Collection Amount") == null) {
                        onSave(amountText.trim().toDouble(), dateMillis, paymentMode, remarks.trim())
                    }
                },
                modifier = Modifier.testTag("save_collection_button")
            ) {
                Text("Record Payment")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${artisan.artisanName} • ${status.assignment.orderCode}",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "${status.assignment.toyName} (${status.assignment.qtyAssigned} pcs)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Assigned Material Cost: ${formatInr(status.assignedMaterialCost)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMonoFontFamily
                        )
                        Text(
                            text = "Paid: ${formatInr(status.amountPaid)}  •  To Collect: ${formatInr(status.unpaidBalance)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = if (status.unpaidBalance > 0.0) CoralWarm else SuccessGreen
                        )
                    }
                }

                CompactFormTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = "Amount (₹) *",
                    placeholder = "e.g. 500.00",
                    errorText = amountErr,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
                    inputModifier = Modifier.testTag("collect_amount_input")
                )

                DatePickerField(
                    label = "Collection Date *",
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
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("payment_mode_${mode.name.lowercase()}")
                        )
                    }
                }

                CompactFormTextField(
                    value = remarks,
                    onValueChange = { remarks = it.take(300) },
                    label = "Remarks (Optional)",
                    placeholder = "e.g., Yarn advance recovered",
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    inputModifier = Modifier.testTag("collect_remarks_input")
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "After collection -> Paid: ${formatInr(projectedPaid)} • Unpaid: ${formatInr(projectedUnpaid)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(8.dp)
                    )
                }
    }
}

@Composable
private fun ArtisanFormDialog(
    editingArtisan: Artisan?,
    isSubmitting: Boolean,
    onSave: (
        photoUri: String?, artisanName: String, mobileNo: String, dobMillis: Long?, warasMillis: Long?, itsNo: String,
        panNo: String, aadharNumber: String, accountHolderName: String, bankName: String, accountNo: String,
        branch: String, ifscCode: String, backupContactName: String, backupContactNumber: String,
        artisanEmail: String, active: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var photoUri by remember { mutableStateOf(editingArtisan?.photoUri) }
    var artisanName by remember { mutableStateOf(editingArtisan?.artisanName ?: "") }
    var mobileNo by remember { mutableStateOf(editingArtisan?.mobileNo ?: "") }
    var dobMillis by remember { mutableStateOf(editingArtisan?.dobMillis) }
    var warasMillis by remember { mutableStateOf(editingArtisan?.warasMillis ?: editingArtisan?.dobMillis) }
    var itsNo by remember { mutableStateOf(editingArtisan?.itsNo ?: "") }
    var panNo by remember { mutableStateOf(editingArtisan?.panNo ?: "") }
    var aadharNumber by remember { mutableStateOf(editingArtisan?.aadharNumber ?: "") }
    var accountHolderName by remember { mutableStateOf(editingArtisan?.accountHolderName ?: "") }
    var bankName by remember { mutableStateOf(editingArtisan?.bankName ?: "") }
    var accountNo by remember { mutableStateOf(editingArtisan?.accountNo ?: "") }
    var branch by remember { mutableStateOf(editingArtisan?.branch ?: "") }
    var ifscCode by remember { mutableStateOf(editingArtisan?.ifscCode ?: "") }
    var backupName by remember { mutableStateOf(editingArtisan?.backupContactName ?: "") }
    var backupNumber by remember { mutableStateOf(editingArtisan?.backupContactNumber ?: "") }
    var artisanEmail by remember { mutableStateOf(editingArtisan?.artisanEmail ?: "") }
    var active by remember { mutableStateOf(editingArtisan?.active ?: true) }
    var showValidation by remember { mutableStateOf(false) }

    val nameErr = if (showValidation) Validators.validateRequired(artisanName, "Artisan Name") else null
    val mobileErr = if (showValidation || mobileNo.isNotEmpty()) Validators.validateMobileNo(mobileNo, "Mobile No.") else null
    val dobErr = BirthdayWishEngine.validateDobMillis(dobMillis)
    val itsErr = if (showValidation) Validators.validateRequired(itsNo, "ITS No.") else null
    val panErr = if (showValidation || panNo.isNotEmpty()) Validators.validatePanNo(panNo) else null
    val aadharErr = if (showValidation || aadharNumber.isNotEmpty()) Validators.validateAadharNo(aadharNumber) else null
    val holderErr = if (showValidation) Validators.validateRequired(accountHolderName, "Account Holder Name") else null
    val bankErr = if (showValidation) Validators.validateRequired(bankName, "Bank Name") else null
    val accErr = if (showValidation || accountNo.isNotEmpty()) Validators.validateAccountNo(accountNo) else null
    val branchErr = if (showValidation) Validators.validateRequired(branch, "Branch") else null
    val ifscErr = if (showValidation || ifscCode.isNotEmpty()) Validators.validateIfscCode(ifscCode) else null
    val backupNameErr = if (showValidation) Validators.validateRequired(backupName, "Backup Contact Name") else null
    val backupNumErr = if (showValidation || backupNumber.isNotEmpty()) {
        Validators.validateMobileNo(backupNumber, "Backup Contact No.")
    } else null

    val focusManager = LocalFocusManager.current
    val nextAction = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })

    AppFormDialog(
        onDismissRequest = onDismiss,
        title = if (editingArtisan == null) "Register Artisan" else "Edit Artisan",
        compact = true,
        confirmButton = {
            Button(
                enabled = !isSubmitting,
                onClick = {
                    showValidation = true
                    val valid = listOfNotNull(
                        Validators.validateRequired(artisanName, "Artisan Name"),
                        Validators.validateMobileNo(mobileNo, "Mobile No."),
                        BirthdayWishEngine.validateDobMillis(dobMillis),
                        Validators.validateRequired(itsNo, "ITS No."),
                        Validators.validatePanNo(panNo),
                        Validators.validateAadharNo(aadharNumber),
                        Validators.validateRequired(accountHolderName, "Account Holder Name"),
                        Validators.validateRequired(bankName, "Bank Name"),
                        Validators.validateAccountNo(accountNo),
                        Validators.validateRequired(branch, "Branch"),
                        Validators.validateIfscCode(ifscCode),
                        Validators.validateRequired(backupName, "Backup Contact Name"),
                        Validators.validateMobileNo(backupNumber, "Backup Contact No.")
                    ).isEmpty()
                    if (valid) {
                        onSave(
                            photoUri, artisanName.trim(), mobileNo.trim(), dobMillis, warasMillis, itsNo.trim(),
                            panNo.trim().uppercase(), aadharNumber.trim(), accountHolderName.trim(), bankName.trim(),
                            accountNo.trim(), branch.trim(), ifscCode.trim().uppercase(),
                            backupName.trim(), backupNumber.trim(), artisanEmail.trim(), active
                        )
                    }
                },
                modifier = Modifier.testTag("save_artisan_button")
            ) {
                Text(if (editingArtisan == null) "Save Artisan" else "Update")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    ) {
                MediaPickerField(
                    label = "Artisan Photo",
                    photoUri = photoUri,
                    onPhotoSelected = { photoUri = it },
                    compact = true
                )

                CompactFormTextField(
                    value = artisanName,
                    onValueChange = { artisanName = it },
                    label = "Artisan Name *",
                    placeholder = "e.g. Fatima Shaikh",
                    errorText = nameErr,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = nextAction,
                    inputModifier = Modifier.testTag("artisan_name_input")
                )

                CompactFormTextField(
                    value = mobileNo,
                    onValueChange = { mobileNo = it.filter(Char::isDigit).take(10) },
                    label = "Mobile No. (10 digits) *",
                    placeholder = "e.g. 9876543210",
                    errorText = mobileErr,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = nextAction,
                    inputModifier = Modifier.testTag("artisan_mobile_input")
                )

                OptionalDobPickerField(
                    label = "Date of Birth (Optional)",
                    selectedMillis = dobMillis,
                    onDateSelected = { pickedDob ->
                        dobMillis = pickedDob
                        if (pickedDob != null) {
                            // Automatically calculate and populate Waras Date in Misri Calendar from DOB
                            warasMillis = pickedDob
                        }
                    },
                    placeholder = "Select Date of Birth",
                    errorMessage = dobErr,
                    modifier = Modifier.testTag("artisan_dob_input")
                )

                MisriDatePickerField(
                    label = "Waras Date",
                    selectedMillis = warasMillis,
                    dobMillis = dobMillis,
                    onDateSelected = { warasMillis = it },
                    onPopulateDobFromWaras = { convertedDob ->
                        dobMillis = convertedDob
                        warasMillis = convertedDob
                    },
                    placeholder = "Select Waras Date",
                    errorMessage = null,
                    modifier = Modifier.testTag("artisan_waras_input")
                )

                CompactFormTextField(
                    value = itsNo,
                    onValueChange = { itsNo = it },
                    label = "ITS No. *",
                    placeholder = "e.g. 30456789",
                    errorText = itsErr,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = nextAction,
                    inputModifier = Modifier.testTag("artisan_its_input")
                )

                CompactFormTextField(
                    value = panNo,
                    onValueChange = { panNo = it.uppercase().take(10) },
                    label = "PAN No. (AAAAA9999A) *",
                    placeholder = "e.g. ABCDE1234F",
                    errorText = panErr,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = nextAction,
                    inputModifier = Modifier.testTag("artisan_pan_input")
                )

                CompactFormTextField(
                    value = aadharNumber,
                    onValueChange = { aadharNumber = it.filter(Char::isDigit).take(12) },
                    label = "Aadhar Number (12 digits) *",
                    placeholder = "e.g. 123456789012",
                    errorText = aadharErr,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = nextAction,
                    inputModifier = Modifier.testTag("artisan_aadhar_input")
                )

                FormSectionHeader(title = "Bank Details", compact = true)

                CompactFormTextField(
                    value = accountHolderName,
                    onValueChange = { accountHolderName = it },
                    label = "Account Holder Name *",
                    placeholder = "e.g. Fatima A. Shaikh",
                    errorText = holderErr,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = nextAction
                )

                CompactFormTextField(
                    value = bankName,
                    onValueChange = { bankName = it },
                    label = "Bank Name *",
                    placeholder = "e.g. State Bank of India",
                    errorText = bankErr,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = nextAction
                )

                CompactFormTextField(
                    value = accountNo,
                    onValueChange = { accountNo = it.filter(Char::isDigit).take(24) },
                    label = "Account No. *",
                    placeholder = "e.g. 301245678901",
                    errorText = accErr,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = nextAction
                )

                CompactFormTextField(
                    value = branch,
                    onValueChange = { branch = it },
                    label = "Branch *",
                    placeholder = "e.g. Pune Main",
                    errorText = branchErr,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = nextAction
                )

                CompactFormTextField(
                    value = ifscCode,
                    onValueChange = { ifscCode = it.uppercase().take(11) },
                    label = "IFSC Code (e.g., SBIN0001234) *",
                    placeholder = "e.g. SBIN0001234",
                    errorText = ifscErr,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = nextAction
                )

                FormSectionHeader(title = "Backup Contact", compact = true)

                CompactFormTextField(
                    value = backupName,
                    onValueChange = { backupName = it },
                    label = "Backup Contact Name *",
                    placeholder = "e.g. Ali Shaikh",
                    errorText = backupNameErr,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = nextAction
                )

                CompactFormTextField(
                    value = backupNumber,
                    onValueChange = { backupNumber = it.filter(Char::isDigit).take(10) },
                    label = "Backup Contact Number (10 digits) *",
                    placeholder = "e.g. 9823012345",
                    errorText = backupNumErr,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = nextAction
                )

                CompactFormTextField(
                    value = artisanEmail,
                    onValueChange = { artisanEmail = it.take(150) },
                    label = "Artisan Google Email (Optional for Child App)",
                    placeholder = "e.g. artisan@gmail.com",
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (active) "Artisan Status: Active" else "Artisan Status: Inactive",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = if (active) "Eligible for new order assignments" else "Excluded from new order placements",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = active,
                        onCheckedChange = { active = it },
                        modifier = Modifier.testTag("artisan_form_active_switch")
                    )
                }
    }
}


