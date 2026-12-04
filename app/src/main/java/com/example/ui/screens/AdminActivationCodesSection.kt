package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.GeneratedActivationCodeResult
import com.example.model.ActivationCodeStatus
import com.example.model.RoleActivationCode
import com.example.model.UserRole
import com.example.model.formatDate
import com.example.ui.components.AppFormDialog
import com.example.ui.components.CompactFormTextField
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber

private enum class AdminCodeRoleChoice(val label: String, val userRole: UserRole?) {
    ADMIN("Admin", UserRole.ADMIN),
    ORDER_MANAGER("Order Manager", UserRole.ORDER_MANAGER),
    DISPATCHER("Dispatcher", UserRole.DISPATCHER),
    ARTISAN("Artisan (Existing Records)", null)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminActivationCodesSection(
    codes: List<RoleActivationCode>,
    localPlaintextCodes: Map<String, String>,
    lastGeneratedCode: GeneratedActivationCodeResult?,
    isSubmitting: Boolean,
    onGenerateCode: (role: UserRole, expiresInDays: Int?, note: String) -> Unit,
    onRevokeCode: (codeHash: String) -> Unit,
    onRegenerateCode: (oldCode: RoleActivationCode, expiresInDays: Int?) -> Unit,
    onUpdateCodeNote: (codeHash: String, note: String, onDone: () -> Unit) -> Unit,
    onDeleteCode: (codeHash: String) -> Unit,
    onClearGeneratedBanner: () -> Unit,
    onCopyFeedback: (String) -> Unit,
    onOpenArtisansModule: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var roleExpanded by remember { mutableStateOf(false) }
    var selectedChoice by remember { mutableStateOf(AdminCodeRoleChoice.ORDER_MANAGER) }
    var noteInput by remember { mutableStateOf("") }
    var selectedExpiryDays by remember { mutableStateOf<Int?>(30) }
    var statusFilter by remember { mutableStateOf<ActivationCodeStatus?>(null) }

    var pendingRevokeCode by remember { mutableStateOf<RoleActivationCode?>(null) }
    var pendingRegenerateCode by remember { mutableStateOf<RoleActivationCode?>(null) }
    var pendingDeleteCode by remember { mutableStateOf<RoleActivationCode?>(null) }
    var editingNoteCode by remember { mutableStateOf<RoleActivationCode?>(null) }

    val nowMillis = remember(codes) { System.currentTimeMillis() }
    val filteredCodes = remember(codes, statusFilter, nowMillis) {
        if (statusFilter == null) codes
        else codes.filter { it.effectiveStatus(nowMillis) == statusFilter }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_activation_codes_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.VpnKey,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = "Activation Code Management",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Generate, copy, revoke & track single-use role activation codes — verified automatically on login",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                CodeCountBadge(count = codes.count { it.effectiveStatus(nowMillis) == ActivationCodeStatus.ACTIVE })
            }

            // Role Dropdown
            ExposedDropdownMenuBox(
                expanded = roleExpanded,
                onExpandedChange = { roleExpanded = !roleExpanded }
            ) {
                CompactFormTextField(
                    value = selectedChoice.label,
                    onValueChange = {},
                    label = "Select Role",
                    placeholder = "Select Role",
                    readOnly = true,
                    surfaceModifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .testTag("activation_role_dropdown"),
                    trailingContent = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = roleExpanded) }
                )
                ExposedDropdownMenu(
                    expanded = roleExpanded,
                    onDismissRequest = { roleExpanded = false }
                ) {
                    AdminCodeRoleChoice.entries.forEach { choice ->
                        DropdownMenuItem(
                            text = { Text(choice.label) },
                            onClick = {
                                selectedChoice = choice
                                roleExpanded = false
                            },
                            modifier = Modifier.testTag("activation_role_option_${choice.name.lowercase()}")
                        )
                    }
                }
            }

            if (selectedChoice == AdminCodeRoleChoice.ARTISAN) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Artisan Activation Codes Reuse Existing Artisan Records",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Artisan activation codes are already stored in each Artisan's existing record so no duplicate codes or tables are created. Open Artisans to view, copy, rotate, or revoke Artisan codes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onOpenArtisansModule,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("activation_open_artisans_button")
                        ) {
                            Icon(Icons.Default.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open Existing Artisans Module")
                        }
                    }
                }
            } else {
                CompactFormTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it.take(120) },
                    label = "Label / Note (optional)",
                    placeholder = "e.g. Coordinator invite",
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    inputModifier = Modifier.testTag("activation_note_input")
                )

                Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                    Text(
                        text = "Code Validity",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy((-6).dp)
                    ) {
                        listOf(
                            7 to "7 Days",
                            30 to "30 Days",
                            90 to "90 Days",
                            null to "No Expiry"
                        ).forEach { (days, label) ->
                            FilterChip(
                                selected = selectedExpiryDays == days,
                                onClick = { selectedExpiryDays = days },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        val role = selectedChoice.userRole ?: return@Button
                        onGenerateCode(role, selectedExpiryDays, noteInput)
                        noteInput = ""
                    },
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("generate_activation_code_button")
                ) {
                    Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Generate ${selectedChoice.label} Code")
                }
            }

            if (lastGeneratedCode != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SuccessGreen.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("generated_code_ready_banner")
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
                                text = "New ${lastGeneratedCode.record.roleEnum.displayName} Code Ready",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = SuccessGreen
                            )
                            TextButton(
                                onClick = onClearGeneratedBanner,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Dismiss")
                            }
                        }
                        Text(
                            text = lastGeneratedCode.plaintextCode,
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("generated_code_plaintext")
                        )
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(lastGeneratedCode.plaintextCode))
                                onCopyFeedback("Copied code ${lastGeneratedCode.plaintextCode}")
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("copy_new_activation_code_button")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy Activation Code")
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy((-6).dp)
            ) {
                FilterChip(
                    selected = statusFilter == null,
                    onClick = { statusFilter = null },
                    label = { Text("All (${codes.size})") }
                )
                ActivationCodeStatus.entries.forEach { st ->
                    val count = codes.count { it.effectiveStatus(nowMillis) == st }
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = st },
                        label = { Text("${st.label} ($count)") }
                    )
                }
            }

            if (filteredCodes.isEmpty()) {
                Text(
                    text = "No role activation codes in this filter.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    filteredCodes.forEach { record ->
                        ActivationCodeItemCard(
                            record = record,
                            cachedPlaintext = localPlaintextCodes[record.codeHash],
                            nowMillis = nowMillis,
                            isSubmitting = isSubmitting,
                            onCopy = { codeText ->
                                clipboard.setText(AnnotatedString(codeText))
                                onCopyFeedback("Copied code $codeText")
                            },
                            onEditNote = { editingNoteCode = record },
                            onRevoke = { pendingRevokeCode = record },
                            onRegenerate = { pendingRegenerateCode = record },
                            onDelete = { pendingDeleteCode = record }
                        )
                    }
                }
            }
        }
    }

    pendingRevokeCode?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingRevokeCode = null },
            title = { Text("Revoke Activation Code") },
            text = {
                Text(
                    "Revoke ${target.roleEnum.displayName} code (${target.codePreview})? Once revoked, it cannot be used to activate an account."
                )
            },
            confirmButton = {
                Button(
                    enabled = !isSubmitting,
                    onClick = {
                        val hash = target.codeHash
                        pendingRevokeCode = null
                        onRevokeCode(hash)
                    },
                    modifier = Modifier.testTag("confirm_revoke_code_button")
                ) {
                    Text("Revoke")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRevokeCode = null }) { Text("Cancel") }
            }
        )
    }

    pendingRegenerateCode?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingRegenerateCode = null },
            title = { Text("Regenerate Activation Code") },
            text = {
                Text(
                    "Generate a fresh ${target.roleEnum.displayName} code and revoke the previous code (${target.codePreview})?"
                )
            },
            confirmButton = {
                Button(
                    enabled = !isSubmitting,
                    onClick = {
                        val copyTarget = target
                        pendingRegenerateCode = null
                        onRegenerateCode(copyTarget, 30)
                    },
                    modifier = Modifier.testTag("confirm_regenerate_code_button")
                ) {
                    Text("Regenerate")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRegenerateCode = null }) { Text("Cancel") }
            }
        )
    }

    pendingDeleteCode?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteCode = null },
            title = { Text("Delete Unused Activation Code") },
            text = {
                Text(
                    "Permanently delete unused ${target.roleEnum.displayName} code (${target.codePreview})? This cannot be undone."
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
                        val hash = target.codeHash
                        pendingDeleteCode = null
                        onDeleteCode(hash)
                    },
                    modifier = Modifier.testTag("confirm_delete_code_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteCode = null }) { Text("Cancel") }
            }
        )
    }

    editingNoteCode?.let { target ->
        var noteDraft by remember(target.codeHash) { mutableStateOf(target.note) }
        AppFormDialog(
            onDismissRequest = { editingNoteCode = null },
            title = "Edit Code Note",
            compact = true,
            confirmButton = {
                Button(
                    enabled = !isSubmitting,
                    onClick = {
                        onUpdateCodeNote(target.codeHash, noteDraft) {
                            editingNoteCode = null
                        }
                    },
                    modifier = Modifier.testTag("save_code_note_button")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingNoteCode = null }) { Text("Cancel") }
            }
        ) {
            CompactFormTextField(
                value = noteDraft,
                onValueChange = { noteDraft = it.take(120) },
                label = "Note",
                placeholder = "e.g. Coordinator invite",
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                inputModifier = Modifier.testTag("edit_code_note_input")
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActivationCodeItemCard(
    record: RoleActivationCode,
    cachedPlaintext: String?,
    nowMillis: Long,
    isSubmitting: Boolean,
    onCopy: (String) -> Unit,
    onEditNote: () -> Unit,
    onRevoke: () -> Unit,
    onRegenerate: () -> Unit,
    onDelete: () -> Unit
) {
    val effectiveStatus = record.effectiveStatus(nowMillis)
    val statusColor: Color = when (effectiveStatus) {
        ActivationCodeStatus.ACTIVE -> SuccessGreen
        ActivationCodeStatus.USED -> MaterialTheme.colorScheme.primary
        ActivationCodeStatus.REVOKED -> MaterialTheme.colorScheme.error
        ActivationCodeStatus.EXPIRED -> WarningAmber
    }
    val displayCode = cachedPlaintext ?: record.codePreview
    val createdMillis = record.createdAt?.toDate()?.time ?: 0L

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("activation_code_card_${record.codeHash.take(8)}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = displayCode,
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (cachedPlaintext != null) {
                        IconButton(
                            onClick = { onCopy(cachedPlaintext) },
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("copy_code_${record.codeHash.take(8)}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy activation code",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = effectiveStatus.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.align(Alignment.CenterVertically)
                ) {
                    Text(
                        text = record.roleEnum.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = "Role verified by code on login",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
            }

            if (record.note.isNotBlank()) {
                Text(
                    text = "Note: ${record.note}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            val metaParts = buildList {
                if (createdMillis > 0L) add("Created ${formatDate(createdMillis)}")
                if (record.issuedByName.isNotBlank()) add("By ${record.issuedByName}")
                if (record.expiresAtMillis > 0L) add("Expires ${formatDate(record.expiresAtMillis)}")
            }
            if (metaParts.isNotEmpty()) {
                Text(
                    text = metaParts.joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (record.status == ActivationCodeStatus.USED.name && record.usedByEmail.isNotBlank()) {
                Text(
                    text = "Redeemed by ${record.usedByEmail}" +
                        if (record.usedAtMillis > 0L) " on ${formatDate(record.usedAtMillis)}" else "",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
            } else if (cachedPlaintext == null && effectiveStatus == ActivationCodeStatus.ACTIVE) {
                Text(
                    text = "Issued from another device — regenerate to copy a fresh full code on this device.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            val compactButtonPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalArrangement = Arrangement.spacedBy((-4).dp)
            ) {
                TextButton(
                    onClick = onEditNote,
                    enabled = !isSubmitting,
                    contentPadding = compactButtonPadding,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("Edit Note")
                }
                if (effectiveStatus == ActivationCodeStatus.ACTIVE) {
                    TextButton(
                        onClick = onRevoke,
                        enabled = !isSubmitting,
                        contentPadding = compactButtonPadding,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("revoke_code_${record.codeHash.take(8)}")
                    ) {
                        Icon(
                            Icons.Default.Block,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text("Revoke", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(
                    onClick = onRegenerate,
                    enabled = !isSubmitting,
                    contentPadding = compactButtonPadding,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("regenerate_code_${record.codeHash.take(8)}")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("Regenerate")
                }
                if (effectiveStatus != ActivationCodeStatus.USED && record.isDeletable) {
                    TextButton(
                        onClick = onDelete,
                        enabled = !isSubmitting,
                        contentPadding = compactButtonPadding,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("delete_code_${record.codeHash.take(8)}")
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Delete unused activation code",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun CodeCountBadge(count: Int) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Text(
            text = "$count Active",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
