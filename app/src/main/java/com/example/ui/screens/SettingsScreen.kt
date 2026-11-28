package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.ui.draw.clip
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
import com.example.security.PinActionResult
import com.example.security.PinSecurityState
import com.example.ui.auth.ChangePinDialog
import com.example.ui.auth.formatLockSeconds
import com.example.ui.components.AppFormDialog
import com.example.ui.components.bringIntoViewOnIme
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.previewColors
import androidx.compose.material.icons.filled.Schedule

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
    scheduleConfig: ArtisanScheduleConfig = ArtisanScheduleConfig(),
    isOnline: Boolean,
    isSubmitting: Boolean,
    pinSecurityState: PinSecurityState,
    isPinBusy: Boolean,
    onChangePin: (currentPin: String, newPin: String, confirmPin: String, onResult: (PinActionResult) -> Unit) -> Unit,
    onLockAppNow: () -> Unit,
    onUpdateDisplayName: (String, () -> Unit) -> Unit,
    onSelectPreviewRole: (UserRole?) -> Unit,
    onUpdateMemberRole: (targetUid: String, newRole: UserRole) -> Unit,
    onChangeThemeMode: (ThemeMode) -> Unit,
    onChangeColorPalette: (AppColorPalette) -> Unit,
    onChangeActiveHours: (startMinute: Int, endMinute: Int) -> Unit = { _, _ -> },
    onChangeDefaultLeadTimeDays: (days: Int) -> Unit = {},
    onPairChildRequested: () -> Unit,
    onOpenArtisansTab: () -> Unit,
    onSignOutRequested: () -> Unit
) {
    var showEditNameDialog by remember { mutableStateOf(false) }
    var showChangePinDialog by remember { mutableStateOf(false) }
    var pendingRoleChange by remember { mutableStateOf<Pair<UserProfile, UserRole>?>(null) }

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
            PermissionCapability("Admin & Role Configuration", "Assign team roles and manage safeguards", effectiveRole.canManageConfiguration())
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
            // 1. Account & Profile Header Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = capsuleBorder,
                    modifier = Modifier.testTag("settings_account_card")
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
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AdminPanelSettings,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = userProfile?.displayName?.ifBlank { "Studio Lead" } ?: "Studio Lead",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = userProfile?.email?.ifBlank { "Signed-in Google Account" } ?: "Signed-in Google Account",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showEditNameDialog = true },
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("edit_display_name_button")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit display name")
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusBadge(
                                text = "Actual Role: ${actualRole.displayName}",
                                color = if (actualRole.isFullAdmin()) SuccessGreen else MaterialTheme.colorScheme.primary
                            )
                            if (actualRole == UserRole.ADMIN && effectiveRole != UserRole.ADMIN) {
                                StatusBadge(
                                    text = "Previewing: ${effectiveRole.displayName}",
                                    color = WarningAmber
                                )
                            }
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
            }

            // 1B. System-Wide 4-Digit PIN Security Lock
            item {
                val unlockedState = pinSecurityState as? PinSecurityState.Unlocked
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = capsuleBorder,
                    modifier = Modifier.testTag("settings_pin_security_card")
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
                                    imageVector = Icons.Default.Security,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = "4-Digit PIN Security Lock",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "System-wide app lock (stays unlocked up to 4 hours in memory)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            StatusBadge(
                                text = if (unlockedState != null) "Active" else "Locked",
                                color = if (unlockedState != null) SuccessGreen else WarningAmber
                            )
                        }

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
            }

            // 2. Admin Rights Setup & Permissions Matrix
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = capsuleBorder,
                    modifier = Modifier.testTag("settings_admin_rights_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text(
                                    text = "Admin Rights Setup",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Active permissions for ${effectiveRole.displayName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (actualRole == UserRole.ADMIN) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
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
                                        Text(
                                            text = "Admin UI Role Preview",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                        if (effectiveRole != UserRole.ADMIN) {
                                            TextButton(
                                                onClick = { onSelectPreviewRole(null) },
                                                modifier = Modifier.testTag("restore_full_admin_button")
                                            ) {
                                                Text("Restore Full Admin")
                                            }
                                        }
                                    }
                                    Text(
                                        text = "Test staff permissions safely without changing your saved Admin rights in Firestore.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        UserRole.entries.forEach { role ->
                                            val selected = effectiveRole == role
                                            FilterChip(
                                                selected = selected,
                                                onClick = {
                                                    onSelectPreviewRole(if (role == UserRole.ADMIN) null else role)
                                                },
                                                label = { Text(role.displayName) },
                                                modifier = Modifier.testTag("preview_role_chip_${role.name.lowercase()}")
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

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
            }

            // 3. Team & Role Assignment Directory (Admin Only)
            if (actualRole == UserRole.ADMIN) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = capsuleBorder,
                        modifier = Modifier.testTag("settings_team_roles_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text(
                                        text = "Mother App Team Roles (${allUsers.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Configure Admin, Order Manager, or Dispatcher rights for signed-in Mother App accounts.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (allUsers.isEmpty()) {
                                Text(
                                    text = "No team accounts loaded yet. Signed-in Mother App users appear here automatically.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                items(allUsers, key = { it.userId.ifBlank { it.id } }) { member ->
                    val uid = member.userId.ifBlank { member.id }
                    val isSelf = uid == currentUserId
                    val isOwnerAccount = member.email.equals("kundecorate@gmail.com", ignoreCase = true)
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = capsuleBorder
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                        }
                    }
                }
            }

            // 4. Mother-Child Device Sync & Media Policy
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = capsuleBorder,
                    modifier = Modifier.testTag("settings_child_sync_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "Mother–Child Sync & Media",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = "Linked Child Devices: $activeChildCount • Pending Verifications: $pendingVerificationCount",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Media Policy: Toy photos, Artisan KYC photos, Bundle photos, and PDF receipts remain stored locally on the Mother device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenArtisansTab,
                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(Icons.Default.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Manage Link Codes")
                            }
                            Button(
                                onClick = onPairChildRequested,
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("settings_pair_child_button")
                            ) {
                                Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Pair as Child Device")
                            }
                        }
                    }
                }
            }

            // 4B. Artisan Dispatch Calendar & Reminder Schedule
            item {
                val dailySlotsText = remember(scheduleConfig) {
                    scheduleConfig.dailySlots.joinToString(", ") {
                        DispatchCalendarEngine.formatMinuteOfDay(it)
                    }
                }
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = capsuleBorder,
                    modifier = Modifier.testTag("settings_artisan_schedule_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text(
                                    text = "Artisan Reminder & Lead-Time Schedule",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "3 proportional daily popups during active hours (T-3 days to dispatch date)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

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

            // 5. Appearance & Offline Sync Status
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = capsuleBorder,
                    modifier = Modifier.testTag("settings_appearance_card")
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
                                imageVector = Icons.Default.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = "Appearance, Palette & Sync",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Color Palette operates independently of Light / Dark mode",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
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
            OutlinedTextField(
                value = nameInput,
                onValueChange = { nameInput = it.take(100) },
                label = { Text("Display Name *") },
                placeholder = { Text("e.g. Studio Admin") },
                isError = showErr && nameInput.trim().isEmpty(),
                supportingText = if (showErr && nameInput.trim().isEmpty()) {
                    { Text("Display name is required") }
                } else null,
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
                singleLine = true,
                modifier = Modifier.fillMaxWidth().bringIntoViewOnIme().testTag("settings_display_name_input")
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

    if (showChangePinDialog) {
        ChangePinDialog(
            isSubmitting = isPinBusy,
            onChangePin = onChangePin,
            onDismiss = { showChangePinDialog = false }
        )
    }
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
