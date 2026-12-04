package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.GeneratedActivationCodeResult
import com.example.model.ActivationCodeStatus
import com.example.model.RoleActivationCode
import com.example.model.UserRole
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SuccessGreen

@Composable
fun ActivationCodesScreen(
    effectiveRole: UserRole,
    roleActivationCodes: List<RoleActivationCode>,
    localPlaintextCodes: Map<String, String>,
    lastGeneratedCodeResult: GeneratedActivationCodeResult?,
    isSubmitting: Boolean,
    onGenerateActivationCode: (role: UserRole, expiresInDays: Int?, note: String) -> Unit,
    onRevokeActivationCode: (codeHash: String) -> Unit,
    onRegenerateActivationCode: (oldCode: RoleActivationCode, expiresInDays: Int?) -> Unit,
    onUpdateActivationCodeNote: (codeHash: String, note: String, onDone: () -> Unit) -> Unit,
    onDeleteActivationCode: (codeHash: String) -> Unit,
    onClearGeneratedCodeBanner: () -> Unit,
    onCopyFeedback: (String) -> Unit,
    onOpenArtisansModule: () -> Unit,
    onBackToDashboard: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("activation_codes_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        if (!effectiveRole.isFullAdmin()) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .padding(16.dp)
                    .testTag("activation_codes_restricted_card")
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = "Admin Access Required",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Only Admin users can issue, revoke, regenerate, or delete role activation codes.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onBackToDashboard,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("activation_codes_back_dashboard_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Back to Dashboard")
                    }
                }
            }
            return@Box
        }

        val nowMillis = remember(roleActivationCodes) { System.currentTimeMillis() }
        val activeCount = roleActivationCodes.count { it.effectiveStatus(nowMillis) == ActivationCodeStatus.ACTIVE }
        val usedCount = roleActivationCodes.count { it.effectiveStatus(nowMillis) == ActivationCodeStatus.USED }
        val unusedCount = roleActivationCodes.count { it.isDeletable }

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VpnKey,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        text = "Role Activation Control",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Admin-only screen • Unused codes can be deleted anytime; redeemed codes stay archived for audit.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CodeSummaryPill(
                                label = "Active",
                                value = activeCount.toString(),
                                color = SuccessGreen,
                                modifier = Modifier.weight(1f)
                            )
                            CodeSummaryPill(
                                label = "Deletable Unused",
                                value = unusedCount.toString(),
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f)
                            )
                            CodeSummaryPill(
                                label = "Redeemed",
                                value = usedCount.toString(),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            item {
                AdminActivationCodesSection(
                    codes = roleActivationCodes,
                    localPlaintextCodes = localPlaintextCodes,
                    lastGeneratedCode = lastGeneratedCodeResult,
                    isSubmitting = isSubmitting,
                    onGenerateCode = onGenerateActivationCode,
                    onRevokeCode = onRevokeActivationCode,
                    onRegenerateCode = onRegenerateActivationCode,
                    onUpdateCodeNote = onUpdateActivationCodeNote,
                    onDeleteCode = onDeleteActivationCode,
                    onClearGeneratedBanner = onClearGeneratedCodeBanner,
                    onCopyFeedback = onCopyFeedback,
                    onOpenArtisansModule = onOpenArtisansModule
                )
            }
        }
    }
}

@Composable
private fun CodeSummaryPill(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.3f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
