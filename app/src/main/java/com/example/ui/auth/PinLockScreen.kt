package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.security.PinActionResult
import com.example.security.PinHasher
import com.example.security.PinSecurityState
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.roundToInt

private enum class SetupStep {
    CREATE,
    CONFIRM
}

private enum class ChangePinStep {
    CURRENT,
    NEW,
    CONFIRM
}

@Composable
fun PinLockScreen(
    pinState: PinSecurityState,
    userDisplayName: String,
    userEmail: String,
    roleLabel: String,
    isProcessing: Boolean,
    onSetupPin: (pin: String, confirmPin: String, onResult: (PinActionResult) -> Unit) -> Unit,
    onVerifyPin: (pin: String, onResult: (PinActionResult) -> Unit) -> Unit,
    onForgotPinVerifyGoogle: (onComplete: (Boolean, String?) -> Unit) -> Unit,
    onSignOutRequested: () -> Unit
) {
    // Prevent system screenshots & recents thumbnails while PIN screen is visible
    SecureWindowEffect()
    // Block back navigation from bypassing the security gate
    BackHandler(enabled = true) {}

    val haptic = LocalHapticFeedback.current
    var enteredPin by remember { mutableStateOf("") }
    var firstSetupPin by remember { mutableStateOf("") }
    var setupStep by remember { mutableStateOf(SetupStep.CREATE) }
    var localError by remember { mutableStateOf<String?>(null) }
    var shakeTrigger by remember { mutableIntStateOf(0) }
    var showForgotDialog by remember { mutableStateOf(false) }
    var isReauthing by remember { mutableStateOf(false) }

    val isSetupMode = pinState is PinSecurityState.NeedsSetup
    val lockedState = pinState as? PinSecurityState.Locked
    val lockoutRemainingSeconds = lockedState?.lockoutRemainingSeconds ?: 0L
    val isLockedOut = lockoutRemainingSeconds > 0L

    LaunchedEffect(pinState) {
        if (pinState is PinSecurityState.NeedsSetup) {
            enteredPin = ""
            firstSetupPin = ""
            setupStep = SetupStep.CREATE
        }
    }

    val effectiveError = localError ?: lockedState?.errorMessage

    fun handleDigit(digit: Char) {
        if (isProcessing || isReauthing || isLockedOut || enteredPin.length >= 4) return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        localError = null
        val nextPin = enteredPin + digit
        enteredPin = nextPin

        if (nextPin.length == 4) {
            if (isSetupMode) {
                if (setupStep == SetupStep.CREATE) {
                    val strengthError = PinHasher.validatePinFormatAndStrength(nextPin)
                    if (strengthError != null) {
                        localError = strengthError
                        enteredPin = ""
                        shakeTrigger++
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    } else {
                        firstSetupPin = nextPin
                        enteredPin = ""
                        setupStep = SetupStep.CONFIRM
                    }
                } else {
                    if (nextPin != firstSetupPin) {
                        localError = "PINs do not match. Re-enter your 4 digits."
                        enteredPin = ""
                        shakeTrigger++
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    } else {
                        onSetupPin(firstSetupPin, nextPin) { result ->
                            if (result is PinActionResult.Failure) {
                                localError = result.message
                                enteredPin = ""
                                firstSetupPin = ""
                                setupStep = SetupStep.CREATE
                                shakeTrigger++
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            } else {
                                enteredPin = ""
                                firstSetupPin = ""
                            }
                        }
                    }
                }
            } else {
                onVerifyPin(nextPin) { result ->
                    enteredPin = ""
                    if (result is PinActionResult.Failure) {
                        localError = result.message
                        shakeTrigger++
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                }
            }
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("pin_lock_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f),
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
                .safeDrawingPadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header Security Pill
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = "System security protection",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Crochet Craft Security Lock",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                // Active Identity & Highlighted Role Card (email hidden for privacy & cleaner focus)
                val cleanDisplayName = userDisplayName.ifBlank { "Signed-In User" }
                val avatarInitials = remember(cleanDisplayName) {
                    cleanDisplayName
                        .trim()
                        .split(Regex("\\s+"))
                        .filter { it.isNotBlank() }
                        .take(2)
                        .joinToString("") { it.first().uppercaseChar().toString() }
                        .ifBlank { "U" }
                }
                val identityGradient = Brush.horizontalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        MaterialTheme.colorScheme.surface
                    )
                )
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pin_identity_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(identityGradient)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = avatarInitials,
                                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = cleanDisplayName,
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.5.sp),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("pin_user_display_name")
                            )

                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primary,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                                modifier = Modifier.testTag("pin_highlighted_role_badge")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AdminPanelSettings,
                                        contentDescription = "Active role",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = roleLabel.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.5.sp,
                                            letterSpacing = 0.7.sp
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Lock Icon & Title
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isLockedOut) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isLockedOut) {
                                MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
                            } else {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                            }
                        ),
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isLockedOut) Icons.Default.Timer else Icons.Default.Lock,
                                contentDescription = null,
                                tint = if (isLockedOut) {
                                    MaterialTheme.colorScheme.onErrorContainer
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                },
                                modifier = Modifier.size(25.dp)
                            )
                        }
                    }

                    Text(
                        text = when {
                            pinState is PinSecurityState.Loading -> "Securing Workspace..."
                            isSetupMode && setupStep == SetupStep.CREATE -> "Create 4-Digit PIN"
                            isSetupMode && setupStep == SetupStep.CONFIRM -> "Confirm 4-Digit PIN"
                            isLockedOut -> "PIN Entry Locked"
                            else -> "Enter 4-Digit PIN"
                        },
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = when {
                            isSetupMode && setupStep == SetupStep.CREATE ->
                                "Set a personal 4-digit PIN required on launch and after inactivity."
                            isSetupMode && setupStep == SetupStep.CONFIRM ->
                                "Re-enter the same 4 digits to enable lock protection."
                            isLockedOut ->
                                "Too many failed attempts. Wait for the cooldown or verify with Google."
                            else ->
                                "Enter your 4-digit security PIN to unlock Crochet Craft."
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                if (pinState is PinSecurityState.Loading || isProcessing || isReauthing) {
                    CircularProgressIndicator(modifier = Modifier.size(32.dp))
                } else {
                    PinDotsIndicator(
                        filledCount = enteredPin.length,
                        isError = effectiveError != null || isLockedOut,
                        shakeTrigger = shakeTrigger
                    )
                }

                // Error / Lockout / Attempts Info Banner
                if (isLockedOut) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Try again in ${formatLockSeconds(lockoutRemainingSeconds)}",
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .testTag("pin_lockout_countdown")
                        )
                    }
                } else if (!effectiveError.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = effectiveError,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("pin_error_text")
                        )
                    }
                } else if (lockedState != null && lockedState.failedAttempts > 0) {
                    val left = lockedState.maxAttemptsPerTier - lockedState.failedAttempts
                    Text(
                        text = "$left attempts remaining before temporary lockout",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Spacer(modifier = Modifier.height(4.dp))
                }

                // Numeric Keypad
                PinNumericKeypad(
                    enabled = pinState !is PinSecurityState.Loading && !isProcessing && !isReauthing && !isLockedOut,
                    onDigitClick = ::handleDigit,
                    onClearClick = {
                        localError = null
                        enteredPin = ""
                    },
                    onBackspaceClick = {
                        if (enteredPin.isNotEmpty()) {
                            enteredPin = enteredPin.dropLast(1)
                        }
                    }
                )

                // Footer Utility Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isSetupMode && setupStep == SetupStep.CONFIRM) {
                        TextButton(
                            onClick = {
                                firstSetupPin = ""
                                enteredPin = ""
                                localError = null
                                setupStep = SetupStep.CREATE
                            },
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("pin_setup_start_over")
                        ) {
                            Text("Start Over")
                        }
                    } else if (!isSetupMode && pinState !is PinSecurityState.Loading) {
                        TextButton(
                            onClick = { showForgotDialog = true },
                            enabled = !isReauthing && !isProcessing,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("pin_forgot_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.LockReset,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Forgot PIN?")
                        }
                    }

                    TextButton(
                        onClick = onSignOutRequested,
                        enabled = !isReauthing,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("pin_sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Sign Out")
                    }
                }
            }
        }
    }

    if (showForgotDialog) {
        AlertDialog(
            onDismissRequest = { if (!isReauthing) showForgotDialog = false },
            title = { Text("Reset Forgotten PIN") },
            text = {
                Text(
                    "Verify your identity by signing in again with your linked Google account. Once verified, you can create a new 4-digit PIN."
                )
            },
            confirmButton = {
                Button(
                    enabled = !isReauthing,
                    onClick = {
                        showForgotDialog = false
                        isReauthing = true
                        localError = null
                        onForgotPinVerifyGoogle { ok, errorMsg ->
                            isReauthing = false
                            if (!ok) {
                                localError = errorMsg ?: "Google verification failed. Try again."
                            }
                        }
                    },
                    modifier = Modifier.testTag("confirm_pin_reset_google_button")
                ) {
                    Text("Verify with Google")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isReauthing,
                    onClick = { showForgotDialog = false }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun ChangePinDialog(
    isSubmitting: Boolean,
    onChangePin: (currentPin: String, newPin: String, confirmPin: String, onResult: (PinActionResult) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    SecureWindowEffect()
    val haptic = LocalHapticFeedback.current

    var step by remember { mutableStateOf(ChangePinStep.CURRENT) }
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var entered by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var shakeTrigger by remember { mutableIntStateOf(0) }

    fun handleDigit(digit: Char) {
        if (isSubmitting || entered.length >= 4) return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        errorMsg = null
        val next = entered + digit
        entered = next
        if (next.length == 4) {
            when (step) {
                ChangePinStep.CURRENT -> {
                    currentPin = next
                    entered = ""
                    step = ChangePinStep.NEW
                }
                ChangePinStep.NEW -> {
                    val err = when {
                        next == currentPin -> "New PIN must differ from your current PIN."
                        else -> PinHasher.validatePinFormatAndStrength(next)
                    }
                    if (err != null) {
                        errorMsg = err
                        entered = ""
                        shakeTrigger++
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    } else {
                        newPin = next
                        entered = ""
                        step = ChangePinStep.CONFIRM
                    }
                }
                ChangePinStep.CONFIRM -> {
                    if (next != newPin) {
                        errorMsg = "New PINs do not match. Try again."
                        entered = ""
                        shakeTrigger++
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    } else {
                        onChangePin(currentPin, newPin, next) { result ->
                            when (result) {
                                is PinActionResult.Success -> onDismiss()
                                is PinActionResult.Failure -> {
                                    errorMsg = result.message
                                    entered = ""
                                    if (result.message.contains("Current PIN", ignoreCase = true) ||
                                        result.message.contains("Locked", ignoreCase = true)
                                    ) {
                                        currentPin = ""
                                        newPin = ""
                                        step = ChangePinStep.CURRENT
                                    }
                                    shakeTrigger++
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    Dialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .widthIn(max = 400.dp)
                .fillMaxWidth()
                .testTag("change_pin_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = when (step) {
                        ChangePinStep.CURRENT -> "Enter Current PIN"
                        ChangePinStep.NEW -> "Create New 4-Digit PIN"
                        ChangePinStep.CONFIRM -> "Confirm New 4-Digit PIN"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = when (step) {
                        ChangePinStep.CURRENT -> "Verify your existing 4-digit PIN first."
                        ChangePinStep.NEW -> "Choose a strong 4-digit PIN (avoid 1234 or repeated digits)."
                        ChangePinStep.CONFIRM -> "Re-enter the new 4 digits to update your PIN."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                } else {
                    PinDotsIndicator(
                        filledCount = entered.length,
                        isError = errorMsg != null,
                        shakeTrigger = shakeTrigger
                    )
                }

                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("change_pin_error")
                    )
                }

                PinNumericKeypad(
                    enabled = !isSubmitting,
                    onDigitClick = ::handleDigit,
                    onClearClick = {
                        entered = ""
                        errorMsg = null
                    },
                    onBackspaceClick = {
                        if (entered.isNotEmpty()) {
                            entered = entered.dropLast(1)
                        }
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        enabled = !isSubmitting && step != ChangePinStep.CURRENT,
                        onClick = {
                            entered = ""
                            newPin = ""
                            currentPin = ""
                            errorMsg = null
                            step = ChangePinStep.CURRENT
                        }
                    ) {
                        Text("Restart")
                    }
                    TextButton(
                        enabled = !isSubmitting,
                        onClick = onDismiss,
                        modifier = Modifier.testTag("cancel_change_pin_button")
                    ) {
                        Text("Cancel")
                    }
                }
            }
        }
    }
}

@Composable
private fun PinDotsIndicator(
    filledCount: Int,
    isError: Boolean,
    shakeTrigger: Int
) {
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0) {
            val offsets = listOf(-18f, 18f, -12f, 12f, -6f, 6f, 0f)
            offsets.forEach { target ->
                shakeOffset.animateTo(target, animationSpec = tween(durationMillis = 36))
            }
        }
    }

    Row(
        modifier = Modifier
            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
            .padding(vertical = 4.dp)
            .semantics { contentDescription = "$filledCount of 4 PIN digits entered" },
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(4) { index ->
            val filled = index < filledCount
            val scale by animateFloatAsState(
                targetValue = if (filled) 1.15f else 1.0f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "pin_dot_scale"
            )
            val fillColor by animateColorAsState(
                targetValue = when {
                    isError -> MaterialTheme.colorScheme.error
                    filled -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.surfaceVariant
                },
                label = "pin_dot_color"
            )
            val borderColor by animateColorAsState(
                targetValue = when {
                    isError -> MaterialTheme.colorScheme.error
                    filled -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                },
                label = "pin_dot_border"
            )
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .scale(scale)
                    .clip(CircleShape)
                    .background(fillColor)
                    .border(2.dp, borderColor, CircleShape)
            )
        }
    }
}

@Composable
private fun PinNumericKeypad(
    enabled: Boolean,
    onDigitClick: (Char) -> Unit,
    onClearClick: () -> Unit,
    onBackspaceClick: () -> Unit
) {
    val rows = listOf(
        listOf('1', '2', '3'),
        listOf('4', '5', '6'),
        listOf('7', '8', '9')
    )
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        rows.forEach { rowDigits ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                rowDigits.forEach { digit ->
                    PinDigitButton(
                        digit = digit,
                        enabled = enabled,
                        onClick = { onDigitClick(digit) }
                    )
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalIconButton(
                onClick = onClearClick,
                enabled = enabled,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier
                    .size(64.dp)
                    .testTag("pin_key_clear")
            ) {
                Icon(
                    imageVector = Icons.Default.Clear,
                    contentDescription = "Clear PIN digits"
                )
            }

            PinDigitButton(
                digit = '0',
                enabled = enabled,
                onClick = { onDigitClick('0') }
            )

            FilledTonalIconButton(
                onClick = onBackspaceClick,
                enabled = enabled,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier
                    .size(64.dp)
                    .testTag("pin_key_backspace")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = "Delete last PIN digit"
                )
            }
        }
    }
}

@Composable
private fun PinDigitButton(
    digit: Char,
    enabled: Boolean,
    onClick: () -> Unit
) {
    FilledTonalIconButton(
        onClick = onClick,
        enabled = enabled,
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        ),
        modifier = Modifier
            .size(64.dp)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                shape = CircleShape
            )
            .testTag("pin_key_$digit")
            .semantics { contentDescription = "PIN digit $digit" }
    ) {
        Text(
            text = digit.toString(),
            style = MaterialTheme.typography.headlineSmall,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun SecureWindowEffect() {
    val context = LocalContext.current
    DisposableEffect(context) {
        val window = context.findActivity()?.window
        val hadSecureFlag = window?.let {
            (it.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE) != 0
        } ?: false
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose {
            if (!hadSecureFlag) {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun formatLockSeconds(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val hrs = safe / 3600L
    val mins = (safe % 3600L) / 60L
    val secs = safe % 60L
    return if (hrs > 0L) {
        "${hrs}h ${mins.toString().padStart(2, '0')}m ${secs.toString().padStart(2, '0')}s"
    } else {
        "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
    }
}
