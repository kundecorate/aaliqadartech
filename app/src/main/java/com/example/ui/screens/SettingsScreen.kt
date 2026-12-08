package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.BackupArchive
import com.example.data.RestoreMode
import com.example.model.AppColorPalette
import com.example.model.ArtisanChildSession
import com.example.model.ArtisanPaymentCollection
import com.example.model.ArtisanProgressEvent
import com.example.model.ArtisanScheduleConfig
import com.example.model.CollectionVerificationStatus
import com.example.model.DispatchCalendarEngine
import com.example.model.ProgressEventStatus
import com.example.model.ThemeMode
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.model.formatDate
import com.example.security.PinActionResult
import com.example.security.PinSecurityState
import com.example.ui.auth.ChangePinDialog
import com.example.ui.auth.formatLockSeconds
import com.example.ui.components.AppFormDialog
import com.example.ui.components.BrandAttributionTagline
import com.example.ui.components.CompactFormTextField
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.previewColors
import com.example.viewmodel.BackupOperationState

private data class PermissionCapability(
    val label: String,
    val detail: String,
    val granted: Boolean
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    currentUserId: String,
    userProfile: UserProfile?,
    actualRole: UserRole,
    effectiveRole: UserRole,
    allUsers: List<UserProfile>,
    childSessions: List<ArtisanChildSession>,
    collections: List<ArtisanPaymentCollection>,
    progressEvents: List<ArtisanProgressEvent> = emptyList(),
    themeMode: ThemeMode,
    colorPalette: AppColorPalette,
    showRecordedBy: Boolean = true,
    scheduleConfig: ArtisanScheduleConfig = ArtisanScheduleConfig(),
    isOnline: Boolean,
    isSubmitting: Boolean,
    pinSecurityState: PinSecurityState,
    isPinBusy: Boolean,
    workspaceRecordCount: Int = 0,
    backupOperationState: BackupOperationState = BackupOperationState.Idle,
    pendingRestorePreview: BackupArchive? = null,
    lastBackupStatusMessage: String? = null,
    defaultBackupFileNameProvider: () -> String = { "crochet_craft_backup.json" },
    onExportBackupToUri: (Uri, Boolean) -> Unit = { _, _ -> },
    onShareBackupArchive: (Boolean, (Uri, String) -> Unit) -> Unit = { _, _ -> },
    onInspectBackupUri: (Uri) -> Unit = {},
    onConfirmRestoreBackup: (RestoreMode, Boolean) -> Unit = { _, _ -> },
    onDismissRestorePreview: () -> Unit = {},
    onChangePin: (currentPin: String, newPin: String, confirmPin: String, onResult: (PinActionResult) -> Unit) -> Unit,
    onLockAppNow: () -> Unit,
    onUpdateDisplayName: (String, () -> Unit) -> Unit,
    onUpdateMemberRole: (targetUid: String, newRole: UserRole) -> Unit,
    onUnregisterMember: (targetUid: String) -> Unit = {},
    onChangeThemeMode: (ThemeMode) -> Unit,
    onChangeColorPalette: (AppColorPalette) -> Unit,
    onChangeShowRecordedBy: (Boolean) -> Unit = {},
    onChangeActiveHours: (startMinute: Int, endMinute: Int) -> Unit = { _, _ -> },
    onChangeDefaultLeadTimeDays: (days: Int) -> Unit = {},
    onOpenArtisansTab: () -> Unit,
    onSignOutRequested: () -> Unit
) {
    val context = LocalContext.current
    var showEditNameDialog by remember { mutableStateOf(false) }
    var showChangePinDialog by remember { mutableStateOf(false) }
    var pendingRoleChange by remember { mutableStateOf<Pair<UserProfile, UserRole>?>(null) }
    var pendingUnregisterMember by remember { mutableStateOf<UserProfile?>(null) }

    var accountExpanded by rememberSaveable { mutableStateOf(false) }
    var pinExpanded by rememberSaveable { mutableStateOf(false) }
    var adminRightsExpanded by rememberSaveable { mutableStateOf(false) }
    var teamRolesExpanded by rememberSaveable { mutableStateOf(false) }
    var childSyncExpanded by rememberSaveable { mutableStateOf(false) }
    var scheduleExpanded by rememberSaveable { mutableStateOf(false) }
    var recordedByExpanded by rememberSaveable { mutableStateOf(false) }
    var appearanceExpanded by rememberSaveable { mutableStateOf(false) }
    var backupExpanded by rememberSaveable { mutableStateOf(false) }
    var includePrefsInBackup by rememberSaveable { mutableStateOf(true) }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onExportBackupToUri(uri, includePrefsInBackup)
        }
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onInspectBackupUri(uri)
        }
    }

    val activeChildCount = remember(childSessions) { childSessions.count { it.active } }
    val pendingVerificationCount = remember(collections, progressEvents) {
        collections.count { it.verificationStatusEnum == CollectionVerificationStatus.PENDING_VERIFICATION } +
            progressEvents.count { it.statusEnum == ProgressEventStatus.PENDING_REVIEW }
    }
    val isBootstrappedOwner = userProfile?.email.equals("kundecorate@gmail.com", ignoreCase = true)

    val capabilities = remember(effectiveRole) {
        listOf(
            PermissionCapability("Master Data (Toys, Materials, Artisans)", "Create and edit catalog & artisan KYC", effectiveRole.canManageMasterData()),
            PermissionCapability("Create, Edit & Delete Orders", "Create orders, fix typing mistakes, and remove non-dispatched orders", effectiveRole.canEditOrders() && effectiveRole.canDeleteOrders()),
            PermissionCapability("Override Dispatched Orders (Admin)", "Edit or force-delete already Dispatched orders", effectiveRole.canOverrideDispatchedOrders()),
            PermissionCapability("Record Dispatches (Mother App)", "Log city, bundle weight, photo & PDF receipt", effectiveRole.canDispatch()),
            PermissionCapability("Collect Artisan Payments", "Record payments against assigned orders", effectiveRole.canCollectPayments()),
            PermissionCapability("Verify Child Payments & Progress", "Approve/reject pending Child payment & progress submissions", effectiveRole.canVerifyCollections()),
            PermissionCapability("Reports & PDF / Excel Export", "Generate analytics and export files", effectiveRole.canExportReports()),
            PermissionCapability("Delete Master & Dispatch Records", "Remove toys, artisans, dispatches, or collections", effectiveRole.canDeleteRecords()),
            PermissionCapability("Admin & Role Configuration", "Assign team roles and manage safeguards", effectiveRole.canManageConfiguration()),
            PermissionCapability("Workspace Backup & Restore (Admin)", "Export & restore full JSON snapshots of workspace data", effectiveRole.isFullAdmin())
        )
    }

    val capsuleBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Account & Profile Header Card (Collapsible)
            item {
                CollapsibleSettingsCapsule(
                    title = userProfile?.displayName?.ifBlank { "Studio Lead" } ?: "Studio Lead",
                    subtitle = userProfile?.email?.ifBlank { "Signed-in Google Account" } ?: "Signed-in Google Account",
                    icon = Icons.Default.AdminPanelSettings,
                    useIconContainer = true,
                    expanded = accountExpanded,
                    onToggle = { accountExpanded = !accountExpanded },
                    capsuleBorder = capsuleBorder,
                    cardTestTag = "settings_account_card",
                    trailingAction = {
                        IconButton(
                            onClick = { showEditNameDialog = true },
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("edit_display_name_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit display name")
                        }
                    }
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusBadge(
                            text = "Role: ${actualRole.displayName}",
                            color = if (actualRole.isFullAdmin()) SuccessGreen else MaterialTheme.colorScheme.primary
                        )
                        if (isBootstrappedOwner) {
                            StatusBadge(
                                text = "Protected Foundation Owner",
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        OutlinedButton(
                            onClick = onSignOutRequested,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("settings_sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sign Out")
                        }
                    }
                }
            }

            // 1B. System-Wide 4-Digit PIN Security Lock (Collapsible)
            item {
                val unlockedState = pinSecurityState as? PinSecurityState.Unlocked
                CollapsibleSettingsCapsule(
                    title = "4-Digit PIN Security Lock",
                    subtitle = "System-wide app lock (stays unlocked up to 4 hours in memory)",
                    icon = Icons.Default.Security,
                    expanded = pinExpanded,
                    onToggle = { pinExpanded = !pinExpanded },
                    capsuleBorder = capsuleBorder,
                    cardTestTag = "settings_pin_security_card",
                    trailingBadge = {
                        StatusBadge(
                            text = if (unlockedState != null) "Active" else "Locked",
                            color = if (unlockedState != null) SuccessGreen else WarningAmber
                        )
                    }
                ) {
                    if (unlockedState != null) {
                        Text(
                            text = "Current session auto-locks in ${formatLockSeconds(unlockedState.sessionRemainingSeconds)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("settings_pin_session_timer")
                        )
                    }

                    Text(
                        text = "PINs are salted & hashed locally, protected by hardware-backed encryption, and enforce temporary cooldown after 5 incorrect attempts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = { showChangePinDialog = true },
                            enabled = !isPinBusy,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("settings_change_pin_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Change 4-Digit PIN")
                        }
                        OutlinedButton(
                            onClick = onLockAppNow,
                            enabled = !isPinBusy,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("settings_lock_now_button")
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Lock App Now")
                        }
                    }
                }
            }

            // 2. Admin Rights Setup & Permissions Matrix (Collapsible)
            item {
                CollapsibleSettingsCapsule(
                    title = "Admin Rights Setup",
                    subtitle = "Active permissions for ${effectiveRole.displayName}",
                    icon = Icons.Default.Shield,
                    expanded = adminRightsExpanded,
                    onToggle = { adminRightsExpanded = !adminRightsExpanded },
                    capsuleBorder = capsuleBorder,
                    cardTestTag = "settings_admin_rights_card"
                ) {
                    capabilities.forEach { cap ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (cap.granted) Icons.Default.CheckCircle else Icons.Default.Lock,
                                contentDescription = if (cap.granted) "Granted" else "Restricted",
                                tint = if (cap.granted) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cap.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (cap.granted) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = cap.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Admin Access Safeguards Active",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = "• Self-demotion block prevents active Admins from revoking their own Admin access.\n" +
                                    "• Last-Admin lock ensures at least one Admin always remains.\n" +
                                    "• Bootstrapped owner (kundecorate@gmail.com) auto-recovers Admin rights.\n" +
                                    "• Admin & Order Manager can edit/delete non-dispatched orders to fix mistakes; Dispatched overrides remain Admin-only.\n" +
                                    "• Server-side Firestore rules enforce role & ownership checks on every write.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 3. Team & Role Assignment Directory (Admin Only, Collapsible)
            if (actualRole == UserRole.ADMIN) {
                item {
                    CollapsibleSettingsCapsule(
                        title = "Mother App Team Roles (${allUsers.size})",
                        subtitle = "Configure Admin, Order Manager, or Dispatcher rights for signed-in Mother App accounts.",
                        icon = Icons.Default.VerifiedUser,
                        expanded = teamRolesExpanded,
                        onToggle = { teamRolesExpanded = !teamRolesExpanded },
                        capsuleBorder = capsuleBorder,
                        cardTestTag = "settings_team_roles_card"
                    ) {
                        if (allUsers.isEmpty()) {
                            Text(
                                text = "No team accounts loaded yet. Signed-in Mother App users appear here automatically.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                allUsers.forEach { member ->
                                    val uid = member.userId.ifBlank { member.id }
                                    val isSelf = uid == currentUserId
                                    val isOwnerAccount = member.email.equals("kundecorate@gmail.com", ignoreCase = true)
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = member.displayName.ifBlank { "Member" } + if (isSelf) " (You)" else "",
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                    Text(
                                                        text = member.email,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                StatusBadge(
                                                    text = member.roleEnum.displayName,
                                                    color = if (member.roleEnum == UserRole.ADMIN) SuccessGreen else MaterialTheme.colorScheme.primary
                                                )
                                            }

                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                UserRole.entries.forEach { role ->
                                                    val isCurrent = member.roleEnum == role
                                                    val canTap = !isSubmitting &&
                                                        !isCurrent &&
                                                        !(isSelf && member.roleEnum == UserRole.ADMIN && role != UserRole.ADMIN) &&
                                                        !(isOwnerAccount && role != UserRole.ADMIN)
                                                    FilterChip(
                                                        selected = isCurrent,
                                                        enabled = isCurrent || canTap,
                                                        onClick = {
                                                            if (canTap) {
                                                                pendingRoleChange = member to role
                                                            }
                                                        },
                                                        label = { Text(role.displayName) }
                                                    )
                                                }
                                            }
                                            if (isSelf && member.roleEnum == UserRole.ADMIN) {
                                                Text(
                                                    text = "Safeguard: Active Admin cannot self-demote.",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (!isSelf && !isOwnerAccount) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.End
                                                ) {
                                                    TextButton(
                                                        enabled = !isSubmitting,
                                                        onClick = { pendingUnregisterMember = member },
                                                        colors = ButtonDefaults.textButtonColors(
                                                            contentColor = MaterialTheme.colorScheme.error
                                                        ),
                                                        modifier = Modifier
                                                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                            .testTag("unregister_member_button_$uid")
                                                    ) {
                                                        Icon(
                                                            Icons.Default.Delete,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("Unregister & Delete Records")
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

            // 4. Mother-Child Device Sync & Media Policy (Admin & Order Manager, Collapsible)
            if (effectiveRole.canManageMasterData()) {
                item {
                    CollapsibleSettingsCapsule(
                        title = "Mother–Child Sync & Media",
                        subtitle = "$activeChildCount Linked • $pendingVerificationCount Pending",
                        icon = Icons.Default.PhoneAndroid,
                        expanded = childSyncExpanded,
                        onToggle = { childSyncExpanded = !childSyncExpanded },
                        capsuleBorder = capsuleBorder,
                        cardTestTag = "settings_child_sync_card"
                    ) {
                        Text(
                            text = "Linked Child Devices: $activeChildCount • Pending Verifications: $pendingVerificationCount",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Media Policy: Toy photos, Artisan KYC photos, Bundle photos, and PDF receipts remain stored locally on the Mother device. Artisans activate their own Google account via their Artisan link code.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = onOpenArtisansTab,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("settings_manage_link_codes_button")
                        ) {
                            Icon(Icons.Default.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Manage Artisan Link Codes")
                        }
                    }
                }

                // 4B. Artisan Dispatch Calendar & Reminder Schedule (Collapsible)
                item {
                    val dailySlotsText = remember(scheduleConfig) {
                        scheduleConfig.dailySlots.joinToString(", ") {
                            DispatchCalendarEngine.formatMinuteOfDay(it)
                        }
                    }
                    CollapsibleSettingsCapsule(
                        title = "Artisan Reminder & Lead-Time Schedule",
                        subtitle = "3 proportional daily popups during active hours (T-3 days to dispatch date)",
                        icon = Icons.Default.Schedule,
                        expanded = scheduleExpanded,
                        onToggle = { scheduleExpanded = !scheduleExpanded },
                        capsuleBorder = capsuleBorder,
                        cardTestTag = "settings_artisan_schedule_card"
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Scheduled Popups: $dailySlotsText",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(10.dp)
                            )
                        }

                        Text("Active Start Time", style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(7 * 60, 8 * 60, 9 * 60, 10 * 60).forEach { startMin ->
                                FilterChip(
                                    selected = scheduleConfig.activeStartMinute == startMin,
                                    onClick = {
                                        val safeEnd = scheduleConfig.activeEndMinute.coerceAtLeast(startMin + 60)
                                        onChangeActiveHours(startMin, safeEnd)
                                    },
                                    label = { Text(DispatchCalendarEngine.formatMinuteOfDay(startMin)) }
                                )
                            }
                        }

                        Text("Active End Time", style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(18 * 60, 20 * 60, 21 * 60, 22 * 60).forEach { endMin ->
                                FilterChip(
                                    selected = scheduleConfig.activeEndMinute == endMin,
                                    enabled = endMin >= scheduleConfig.activeStartMinute + 60,
                                    onClick = {
                                        onChangeActiveHours(scheduleConfig.activeStartMinute, endMin)
                                    },
                                    label = { Text(DispatchCalendarEngine.formatMinuteOfDay(endMin)) }
                                )
                            }
                        }

                        Text("Default Processing Lead Time (Days)", style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(3, 5, 7, 10, 14).forEach { days ->
                                FilterChip(
                                    selected = scheduleConfig.defaultLeadTimeDays == days,
                                    onClick = { onChangeDefaultLeadTimeDays(days) },
                                    label = { Text("$days days") }
                                )
                            }
                        }
                    }
                }
            }

            // 4C. Global "Recorded by" Visibility (Collapsible, collapsed by default)
            item(key = "settings_recorded_by_visibility_card") {
                CollapsibleSettingsCapsule(
                    title = "\"Recorded by\" Visibility",
                    subtitle = if (showRecordedBy) {
                        "Attribution labels shown on records"
                    } else {
                        "Attribution labels hidden across app"
                    },
                    icon = if (showRecordedBy) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                    expanded = recordedByExpanded,
                    onToggle = { recordedByExpanded = !recordedByExpanded },
                    capsuleBorder = capsuleBorder,
                    cardTestTag = "settings_recorded_by_card",
                    trailingBadge = {
                        StatusBadge(
                            text = if (showRecordedBy) "Visible" else "Hidden",
                            color = if (showRecordedBy) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Controls whether \"Recorded by Name (Role)\" appears on Orders, Dispatches, Toys, Materials, Artisans, Assignments, and Material Calculations.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (showRecordedBy) {
                            SuccessGreen.copy(alpha = 0.08f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        },
                        border = BorderStroke(
                            width = 1.2.dp,
                            color = if (showRecordedBy) {
                                SuccessGreen.copy(alpha = 0.42f)
                            } else {
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onChangeShowRecordedBy(!showRecordedBy) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 56.dp)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Show \"Recorded by\" Labels",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (showRecordedBy) {
                                        "On — visible throughout the project"
                                    } else {
                                        "Off — hidden throughout the project"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (showRecordedBy) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = showRecordedBy,
                                onCheckedChange = onChangeShowRecordedBy,
                                modifier = Modifier.testTag("settings_recorded_by_switch")
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Preview on Order / Dispatch Cards",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (showRecordedBy) {
                                    "Recorded by ${userProfile?.displayName?.ifBlank { "Studio Lead" } ?: "Studio Lead"} (${effectiveRole.displayName})"
                                } else {
                                    "Hidden — card attribution line will not be shown"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = if (showRecordedBy) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 5. Appearance & Offline Sync Status (Collapsible)
            item {
                CollapsibleSettingsCapsule(
                    title = "Appearance, Palette & Sync",
                    subtitle = "${themeMode.label} • ${colorPalette.label}",
                    icon = Icons.Default.Palette,
                    expanded = appearanceExpanded,
                    onToggle = { appearanceExpanded = !appearanceExpanded },
                    capsuleBorder = capsuleBorder,
                    cardTestTag = "settings_appearance_card"
                ) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEachIndexed { idx, mode ->
                            SegmentedButton(
                                selected = themeMode == mode,
                                onClick = { onChangeThemeMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(idx, ThemeMode.entries.size),
                                icon = {
                                    Icon(
                                        imageVector = when (mode) {
                                            ThemeMode.SYSTEM -> Icons.Default.SettingsBrightness
                                            ThemeMode.LIGHT -> Icons.Default.LightMode
                                            ThemeMode.DARK -> Icons.Default.DarkMode
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            ) {
                                Text(mode.label, maxLines = 1)
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Color Palette (${AppColorPalette.entries.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        StatusBadge(
                            text = colorPalette.label,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppColorPalette.entries.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { palette ->
                                    ColorPaletteOptionTile(
                                        palette = palette,
                                        selected = colorPalette == palette,
                                        onClick = { onChangeColorPalette(palette) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isOnline) Icons.Default.CloudDone else Icons.Default.CloudOff,
                            contentDescription = null,
                            tint = if (isOnline) SuccessGreen else WarningAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isOnline) {
                                "Cloud Firestore real-time sync active"
                            } else {
                                "Offline persistence cache active — edits queue automatically"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isOnline) SuccessGreen else WarningAmber
                        )
                    }
                }
            }

            // 5B. Workspace Backup & Restore (Admin Only, Collapsible)
            if (effectiveRole.isFullAdmin()) {
                item {
                    val isBackupBusy = backupOperationState != BackupOperationState.Idle
                    CollapsibleSettingsCapsule(
                        title = "Backup & Restore",
                        subtitle = "$workspaceRecordCount workspace records • JSON snapshot",
                        icon = Icons.Default.Backup,
                        expanded = backupExpanded,
                        onToggle = { backupExpanded = !backupExpanded },
                        capsuleBorder = capsuleBorder,
                        cardTestTag = "settings_backup_restore_card",
                        trailingBadge = {
                            StatusBadge(
                                text = "Admin",
                                color = SuccessGreen
                            )
                        }
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Security,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Exports categories, materials, toys (with synced photos), artisans (KYC/bank), orders, assignments, reminders, collections, progress logs, dispatches, and calculations. Activation codes, device links, and PINs are never exported.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = !isBackupBusy) {
                                    includePrefsInBackup = !includePrefsInBackup
                                }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = includePrefsInBackup,
                                onCheckedChange = { if (!isBackupBusy) includePrefsInBackup = it },
                                modifier = Modifier.testTag("backup_include_prefs_checkbox")
                            )
                            Text(
                                text = "Include theme, palette & reminder schedule settings",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        if (isBackupBusy) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                when (backupOperationState) {
                                    is BackupOperationState.Exporting -> {
                                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                        Text(
                                            text = "Preparing workspace backup...",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    is BackupOperationState.ParsingBackup -> {
                                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                        Text(
                                            text = "Validating backup file...",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    is BackupOperationState.Restoring -> {
                                        val progressFraction = if (backupOperationState.total > 0) {
                                            (backupOperationState.processed.toFloat() / backupOperationState.total.toFloat())
                                                .coerceIn(0f, 1f)
                                        } else 0f
                                        LinearProgressIndicator(
                                            progress = { progressFraction },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Text(
                                            text = "${backupOperationState.stage} (${backupOperationState.processed}/${backupOperationState.total})",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    BackupOperationState.Idle -> Unit
                                }
                            }
                        }

                        if (!lastBackupStatusMessage.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = lastBackupStatusMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .padding(10.dp)
                                        .testTag("backup_last_status_text")
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    createBackupLauncher.launch(defaultBackupFileNameProvider())
                                },
                                enabled = !isBackupBusy && !isSubmitting,
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("settings_export_backup_button")
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Save Backup (.json)")
                            }

                            OutlinedButton(
                                onClick = {
                                    onShareBackupArchive(includePrefsInBackup) { shareUri, fileName ->
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "application/json"
                                            putExtra(Intent.EXTRA_STREAM, shareUri)
                                            putExtra(Intent.EXTRA_SUBJECT, "Crochet Craft Backup - $fileName")
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, "Share Workspace Backup"))
                                    }
                                },
                                enabled = !isBackupBusy && !isSubmitting,
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("settings_share_backup_button")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share Backup")
                            }

                            OutlinedButton(
                                onClick = {
                                    openBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                },
                                enabled = !isBackupBusy && !isSubmitting,
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("settings_restore_backup_button")
                            ) {
                                Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Restore Backup")
                            }
                        }
                    }
                }
            }

            // 6. About (Unchanged — always visible, non-collapsible)
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = capsuleBorder,
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    modifier = Modifier.testTag("settings_about_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.about_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${stringResource(R.string.app_name)} • v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            BrandAttributionTagline(
                                modifier = Modifier
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("about_tagline_text")
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditNameDialog) {
        var nameInput by remember { mutableStateOf(userProfile?.displayName ?: "") }
        var showErr by remember { mutableStateOf(false) }
        val focusManager = LocalFocusManager.current
        AppFormDialog(
            onDismissRequest = { showEditNameDialog = false },
            title = "Update Display Name",
            compact = true,
            confirmButton = {
                Button(
                    enabled = !isSubmitting,
                    onClick = {
                        showErr = true
                        if (nameInput.trim().isNotEmpty()) {
                            onUpdateDisplayName(nameInput.trim()) { showEditNameDialog = false }
                        }
                    },
                    modifier = Modifier.testTag("save_display_name_button")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) { Text("Cancel") }
            }
        ) {
            CompactFormTextField(
                value = nameInput,
                onValueChange = { nameInput = it.take(100) },
                label = "Display Name *",
                placeholder = "e.g. Studio Admin",
                errorText = if (showErr && nameInput.trim().isEmpty()) "Display name is required" else null,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        showErr = true
                        if (nameInput.trim().isNotEmpty()) {
                            focusManager.clearFocus()
                            onUpdateDisplayName(nameInput.trim()) { showEditNameDialog = false }
                        }
                    }
                ),
                inputModifier = Modifier.testTag("settings_display_name_input")
            )
        }
    }

    pendingRoleChange?.let { (member, targetRole) ->
        AlertDialog(
            onDismissRequest = { pendingRoleChange = null },
            title = { Text("Change Team Role") },
            text = {
                Text(
                    "Assign ${targetRole.displayName} rights to ${member.displayName.ifBlank { member.email }}?\n\n${targetRole.description}"
                )
            },
            confirmButton = {
                Button(
                    enabled = !isSubmitting,
                    onClick = {
                        val uid = member.userId.ifBlank { member.id }
                        pendingRoleChange = null
                        onUpdateMemberRole(uid, targetRole)
                    }
                ) {
                    Text("Assign ${targetRole.displayName}")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRoleChange = null }) { Text("Cancel") }
            }
        )
    }

    pendingUnregisterMember?.let { member ->
        AlertDialog(
            onDismissRequest = { pendingUnregisterMember = null },
            title = { Text("Unregister Team Member") },
            text = {
                Text(
                    "Unregister ${member.displayName.ifBlank { member.email }} (${member.email}) and delete all associated records across team roles, artisans, linked sessions, codes, and admin rules?"
                )
            },
            confirmButton = {
                Button(
                    enabled = !isSubmitting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    onClick = {
                        val uid = member.userId.ifBlank { member.id }
                        pendingUnregisterMember = null
                        onUnregisterMember(uid)
                    }
                ) {
                    Text("Unregister & Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingUnregisterMember = null }) { Text("Cancel") }
            }
        )
    }

    if (showChangePinDialog) {
        ChangePinDialog(
            isSubmitting = isPinBusy,
            onChangePin = onChangePin,
            onDismiss = { showChangePinDialog = false }
        )
    }

    pendingRestorePreview?.let { archive ->
        RestorePreviewConfirmationDialog(
            archive = archive,
            onConfirm = { mode, restorePrefs ->
                onConfirmRestoreBackup(mode, restorePrefs)
            },
            onDismiss = onDismissRestorePreview
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RestorePreviewConfirmationDialog(
    archive: BackupArchive,
    onConfirm: (RestoreMode, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedMode by remember { mutableStateOf(RestoreMode.MERGE) }
    var restorePrefs by remember { mutableStateOf(archive.preferences != null) }

    val counts = remember(archive) {
        listOf(
            "Categories" to archive.categories.size,
            "Materials" to archive.materials.size,
            "Toys" to archive.toys.size,
            "Artisans" to archive.artisans.size,
            "Orders" to archive.orders.size,
            "Assignments" to archive.assignments.size,
            "Reminders" to archive.dispatchReminders.size,
            "Collections" to archive.artisanCollections.size,
            "Progress Logs" to archive.progressEvents.size,
            "Dispatches" to archive.dispatches.size,
            "Calculations" to archive.materialCalculations.size
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Restore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text("Confirm Backup Restore")
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Backup Snapshot • ${archive.totalRecords} records",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Exported: ${formatDate(archive.exportedAtMillis)}" +
                                if (archive.appVersionName.isNotBlank()) " • v${archive.appVersionName}" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (archive.exportedByEmail.isNotBlank()) {
                            Text(
                                text = "By: ${archive.exportedByEmail}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    counts.forEach { (label, count) ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (count > 0) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            }
                        ) {
                            Text(
                                text = "$label: $count",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFontFamily,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                Text(
                    text = "Restore Mode",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )

                RestoreMode.entries.forEach { mode ->
                    val isSelected = selectedMode == mode
                    val isReplace = mode == RestoreMode.REPLACE
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = when {
                            isSelected && isReplace -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
                            isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                        },
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = when {
                                isSelected && isReplace -> MaterialTheme.colorScheme.error
                                isSelected -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selectedMode = mode }
                            .testTag("restore_mode_${mode.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { selectedMode = mode }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isReplace && isSelected) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                Text(
                                    text = mode.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (selectedMode == RestoreMode.REPLACE) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Warning: Existing workspace records not in this backup will be permanently deleted before restoring.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }

                if (archive.preferences != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { restorePrefs = !restorePrefs },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = restorePrefs,
                            onCheckedChange = { restorePrefs = it },
                            modifier = Modifier.testTag("restore_preferences_checkbox")
                        )
                        Text(
                            text = "Also restore theme, palette & reminder schedule",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedMode, restorePrefs) },
                colors = if (selectedMode == RestoreMode.REPLACE) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                } else {
                    ButtonDefaults.buttonColors()
                },
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("confirm_restore_backup_button")
            ) {
                Text(
                    if (selectedMode == RestoreMode.REPLACE) "Replace & Restore" else "Merge Backup"
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun ColorPaletteOptionTile(
    palette: AppColorPalette,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val preview = remember(palette) { palette.previewColors() }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        },
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
            }
        ),
        modifier = modifier
            .defaultMinSize(minHeight = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("palette_option_${palette.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy((-4).dp)) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(preview.primary)
                        .border(1.dp, MaterialTheme.colorScheme.surface, CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(preview.secondary)
                        .border(1.dp, MaterialTheme.colorScheme.surface, CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(preview.lightBackground)
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), CircleShape)
                )
            }
            Text(
                text = palette.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Selected palette",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun CollapsibleSettingsCapsule(
    title: String,
    subtitle: String? = null,
    icon: ImageVector,
    expanded: Boolean,
    onToggle: () -> Unit,
    capsuleBorder: BorderStroke,
    cardTestTag: String,
    useIconContainer: Boolean = false,
    trailingBadge: (@Composable () -> Unit)? = null,
    trailingAction: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = capsuleBorder,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(cardTestTag)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 56.dp)
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag("${cardTestTag}_header"),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (useIconContainer) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = if (expanded) 3 else 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                trailingBadge?.invoke()
                trailingAction?.invoke()

                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(animationSpec = spring()) + fadeIn(),
                exit = shrinkVertically(animationSpec = spring()) + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                    content()
                }
            }
        }
    }
}

@Composable
private fun StatusBadge(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.14f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
