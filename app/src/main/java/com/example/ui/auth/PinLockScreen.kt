package com.example.ui.auth

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.security.PinActionResult
import com.example.security.PinHasher
import com.example.security.PinSecurityState

private enum class SetupStep {
    CREATE,
    CONFIRM
}

private enum class ChangePinStep {
    CURRENT,
    NEW,
    CONFIRM
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PinLockScreen(
    pinState: PinSecurityState,
    userDisplayName: String,
    @Suppress("UNUSED_PARAMETER") userEmail: String,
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
    val keyboardFocusRequester = remember { FocusRequester() }

    var enteredPin by remember { mutableStateOf("") }
    var firstSetupPin by remember { mutableStateOf("") }
    var setupStep by remember { mutableStateOf(SetupStep.CREATE) }
    var localError by remember { mutableStateOf<String?>(null) }
    var localSuccess by remember { mutableStateOf(false) }
    var shakeTrigger by remember { mutableIntStateOf(0) }
    var showForgotDialog by remember { mutableStateOf(false) }
    var isReauthing by remember { mutableStateOf(false) }

    val isSetupMode = pinState is PinSecurityState.NeedsSetup
    val isUnlocked = pinState is PinSecurityState.Unlocked || localSuccess
    val lockedState = pinState as? PinSecurityState.Locked
    val lockoutRemainingSeconds = lockedState?.lockoutRemainingSeconds ?: 0L
    val isLockedOut = lockoutRemainingSeconds > 0L

    var lockoutBaselineSeconds by remember(isLockedOut) {
        mutableLongStateOf(lockoutRemainingSeconds.coerceAtLeast(1L))
    }
    LaunchedEffect(lockoutRemainingSeconds, isLockedOut) {
        if (isLockedOut && lockoutRemainingSeconds > lockoutBaselineSeconds) {
            lockoutBaselineSeconds = lockoutRemainingSeconds
        }
    }

    LaunchedEffect(pinState) {
        if (pinState is PinSecurityState.NeedsSetup) {
            enteredPin = ""
            firstSetupPin = ""
            localSuccess = false
            setupStep = SetupStep.CREATE
        } else if (pinState is PinSecurityState.Locked) {
            localSuccess = false
        }
    }

    LaunchedEffect(Unit) {
        runCatching { keyboardFocusRequester.requestFocus() }
    }

    val effectiveError = localError ?: lockedState?.errorMessage
    val keypadEnabled = pinState !is PinSecurityState.Loading &&
        !isProcessing &&
        !isReauthing &&
        !isLockedOut &&
        !isUnlocked

    fun handleDigit(digit: Char) {
        if (!keypadEnabled || enteredPin.length >= 4) return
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
                                localSuccess = true
                                enteredPin = "••••"
                                firstSetupPin = ""
                            }
                        }
                    }
                }
            } else {
                onVerifyPin(nextPin) { result ->
                    if (result is PinActionResult.Failure) {
                        enteredPin = ""
                        localError = result.message
                        shakeTrigger++
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    } else {
                        localSuccess = true
                    }
                }
            }
        }
    }

    fun handleBackspace() {
        if (!keypadEnabled || enteredPin.isEmpty()) return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        enteredPin = enteredPin.dropLast(1)
    }

    fun handleClear() {
        if (!keypadEnabled) return
        localError = null
        enteredPin = ""
    }

    val emblemMode = when {
        isUnlocked -> PinEmblemMode.UNLOCKED
        isLockedOut -> PinEmblemMode.LOCKOUT
        isSetupMode -> PinEmblemMode.SETUP
        else -> PinEmblemMode.LOCKED
    }

    val headlineText = when {
        pinState is PinSecurityState.Loading -> "Securing Workspace"
        isUnlocked -> "Workspace Unlocked"
        isSetupMode && setupStep == SetupStep.CREATE -> "Create Security PIN"
        isSetupMode && setupStep == SetupStep.CONFIRM -> "Confirm Security PIN"
        isLockedOut -> "PIN Entry Locked"
        else -> "Unlock Workspace"
    }

    val subtitleText = when {
        pinState is PinSecurityState.Loading ->
            "Preparing encrypted session protection..."
        isUnlocked ->
            "Identity verified. Opening your Crochet Craft workspace."
        isSetupMode && setupStep == SetupStep.CREATE ->
            "Choose a personal 4-digit PIN to protect launch and idle sessions."
        isSetupMode && setupStep == SetupStep.CONFIRM ->
            "Re-enter the same 4 digits to activate lock protection."
        isLockedOut ->
            "Temporarily paused after multiple incorrect attempts. Wait for the timer or verify with Google."
        else ->
            "Enter your 4-digit PIN to continue."
    }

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

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(keyboardFocusRequester)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                handlePinKeyEvent(
                    event = keyEvent,
                    enabled = keypadEnabled,
                    onDigit = ::handleDigit,
                    onBackspace = ::handleBackspace,
                    onClear = ::handleClear
                )
            }
            .testTag("pin_lock_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        PinSecurityBackdrop {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding(),
                contentAlignment = Alignment.Center
            ) {
                val isWideOrLandscape = maxWidth >= 680.dp || (maxWidth > maxHeight && maxWidth >= 540.dp)
                val isCompactHeight = maxHeight < 640.dp
                val isVeryNarrow = maxWidth < 340.dp

                val keypadMetrics = remember(maxWidth, maxHeight, isWideOrLandscape) {
                    when {
                        maxWidth >= 900.dp && maxHeight >= 680.dp -> KeypadMetrics(
                            keySize = 68.dp,
                            horizontalSpacing = 18.dp,
                            verticalSpacing = 14.dp,
                            digitFontSize = 23.sp,
                            iconSize = 24.dp
                        )
                        isWideOrLandscape && maxHeight < 520.dp -> KeypadMetrics(
                            keySize = 52.dp,
                            horizontalSpacing = 14.dp,
                            verticalSpacing = 8.dp,
                            digitFontSize = 19.sp,
                            iconSize = 20.dp
                        )
                        isCompactHeight || isVeryNarrow -> KeypadMetrics(
                            keySize = 54.dp,
                            horizontalSpacing = 14.dp,
                            verticalSpacing = 9.dp,
                            digitFontSize = 20.sp,
                            iconSize = 21.dp
                        )
                        else -> KeypadMetrics(
                            keySize = 62.dp,
                            horizontalSpacing = 18.dp,
                            verticalSpacing = 12.dp,
                            digitFontSize = 22.sp,
                            iconSize = 23.dp
                        )
                    }
                }

                if (isWideOrLandscape) {
                    Row(
                        modifier = Modifier
                            .widthIn(max = 920.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 28.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .widthIn(max = 400.dp)
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.Start,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            SecurityBrandPill()

                            PinIdentityCard(
                                displayName = cleanDisplayName,
                                avatarInitials = avatarInitials,
                                roleLabel = roleLabel,
                                compact = false
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                MorphingLockEmblem(mode = emblemMode, size = 54.dp)
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = headlineText,
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.semantics { heading() }
                                    )
                                    Text(
                                        text = subtitleText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            PinStatusFeedbackBanner(
                                isLockedOut = isLockedOut,
                                lockoutRemainingSeconds = lockoutRemainingSeconds,
                                lockoutTotalSeconds = lockoutBaselineSeconds,
                                errorMessage = effectiveError,
                                isSuccess = isUnlocked,
                                failedAttempts = lockedState?.failedAttempts ?: 0,
                                maxAttemptsPerTier = lockedState?.maxAttemptsPerTier ?: 5
                            )

                            PinUtilityActionsRow(
                                isSetupMode = isSetupMode,
                                setupStep = setupStep,
                                isLoading = pinState is PinSecurityState.Loading,
                                isBusy = isProcessing || isReauthing,
                                centered = false,
                                onStartOver = {
                                    firstSetupPin = ""
                                    enteredPin = ""
                                    localError = null
                                    setupStep = SetupStep.CREATE
                                },
                                onForgotPin = { showForgotDialog = true },
                                onSignOutRequested = onSignOutRequested
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 3.dp,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
                            modifier = Modifier
                                .weight(1f)
                                .widthIn(max = 390.dp)
                                .shadow(
                                    elevation = 14.dp,
                                    shape = RoundedCornerShape(28.dp),
                                    clip = false,
                                    ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                                    spotColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.24f)
                                )
                                .verticalScroll(rememberScrollState())
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                if (isSetupMode) {
                                    PinStepProgressIndicator(
                                        currentStep = if (setupStep == SetupStep.CREATE) 1 else 2,
                                        totalSteps = 2,
                                        stepLabel = if (setupStep == SetupStep.CREATE) "Create PIN" else "Confirm PIN"
                                    )
                                }

                                if (pinState is PinSecurityState.Loading || isProcessing || isReauthing) {
                                    Box(
                                        modifier = Modifier.height(48.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(32.dp),
                                            strokeWidth = 3.dp
                                        )
                                    }
                                } else {
                                    PinDotsIndicator(
                                        filledCount = enteredPin.length,
                                        isError = effectiveError != null || isLockedOut,
                                        isSuccess = isUnlocked,
                                        shakeTrigger = shakeTrigger
                                    )
                                }

                                PinNumericKeypad(
                                    enabled = keypadEnabled,
                                    metrics = keypadMetrics,
                                    onDigitClick = ::handleDigit,
                                    onClearClick = ::handleClear,
                                    onBackspaceClick = ::handleBackspace
                                )

                                Text(
                                    text = "Hardware keyboard & screen protection active",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 430.dp)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(
                                horizontal = if (isVeryNarrow) 14.dp else 20.dp,
                                vertical = if (isCompactHeight) 10.dp else 16.dp
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 10.dp else 14.dp)
                    ) {
                        SecurityBrandPill()

                        PinIdentityCard(
                            displayName = cleanDisplayName,
                            avatarInitials = avatarInitials,
                            roleLabel = roleLabel,
                            compact = isCompactHeight
                        )

                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(
                                    elevation = 12.dp,
                                    shape = RoundedCornerShape(28.dp),
                                    clip = false,
                                    ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                                    spotColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.24f)
                                )
                        ) {
                            Column(
                                modifier = Modifier.padding(
                                    horizontal = if (isVeryNarrow) 14.dp else 20.dp,
                                    vertical = if (isCompactHeight) 16.dp else 20.dp
                                ),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 10.dp else 14.dp)
                            ) {
                                MorphingLockEmblem(
                                    mode = emblemMode,
                                    size = if (isCompactHeight) 46.dp else 54.dp
                                )

                                AnimatedContent(
                                    targetState = Triple(headlineText, subtitleText, setupStep),
                                    transitionSpec = {
                                        (fadeIn(tween(180)) + slideInHorizontally(tween(180)) { it / 8 })
                                            .togetherWith(fadeOut(tween(120)) + slideOutHorizontally(tween(120)) { -it / 8 })
                                    },
                                    label = "lock_header_transition"
                                ) { (title, subtitle, _) ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = title,
                                            style = if (isCompactHeight) {
                                                MaterialTheme.typography.headlineSmall
                                            } else {
                                                MaterialTheme.typography.headlineMedium
                                            },
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.semantics { heading() }
                                        )
                                        Text(
                                            text = subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }

                                if (isSetupMode) {
                                    PinStepProgressIndicator(
                                        currentStep = if (setupStep == SetupStep.CREATE) 1 else 2,
                                        totalSteps = 2,
                                        stepLabel = if (setupStep == SetupStep.CREATE) "Create PIN" else "Confirm PIN"
                                    )
                                }

                                if (pinState is PinSecurityState.Loading || isProcessing || isReauthing) {
                                    Box(
                                        modifier = Modifier.height(46.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(30.dp),
                                            strokeWidth = 3.dp
                                        )
                                    }
                                } else {
                                    PinDotsIndicator(
                                        filledCount = enteredPin.length,
                                        isError = effectiveError != null || isLockedOut,
                                        isSuccess = isUnlocked,
                                        shakeTrigger = shakeTrigger
                                    )
                                }

                                PinStatusFeedbackBanner(
                                    isLockedOut = isLockedOut,
                                    lockoutRemainingSeconds = lockoutRemainingSeconds,
                                    lockoutTotalSeconds = lockoutBaselineSeconds,
                                    errorMessage = effectiveError,
                                    isSuccess = isUnlocked,
                                    failedAttempts = lockedState?.failedAttempts ?: 0,
                                    maxAttemptsPerTier = lockedState?.maxAttemptsPerTier ?: 5
                                )

                                PinNumericKeypad(
                                    enabled = keypadEnabled,
                                    metrics = keypadMetrics,
                                    onDigitClick = ::handleDigit,
                                    onClearClick = ::handleClear,
                                    onBackspaceClick = ::handleBackspace
                                )
                            }
                        }

                        PinUtilityActionsRow(
                            isSetupMode = isSetupMode,
                            setupStep = setupStep,
                            isLoading = pinState is PinSecurityState.Loading,
                            isBusy = isProcessing || isReauthing,
                            centered = true,
                            onStartOver = {
                                firstSetupPin = ""
                                enteredPin = ""
                                localError = null
                                setupStep = SetupStep.CREATE
                            },
                            onForgotPin = { showForgotDialog = true },
                            onSignOutRequested = onSignOutRequested
                        )
                    }
                }
            }
        }
    }

    if (showForgotDialog) {
        AlertDialog(
            onDismissRequest = { if (!isReauthing) showForgotDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.LockReset,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = "Reset Forgotten PIN",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Verify your identity by signing in again with your linked Google account. Once verified, you can create a new 4-digit PIN.",
                    style = MaterialTheme.typography.bodyMedium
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
                                localError = errorMsg ?: "Google verification failed. Please try again."
                            }
                        }
                    },
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("confirm_pin_reset_google_button")
                ) {
                    Text("Verify with Google")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isReauthing,
                    onClick = { showForgotDialog = false },
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SecurityBrandPill() {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "CROCHET CRAFT • SECURITY LOCK",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    letterSpacing = 0.7.sp
                ),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
private fun PinIdentityCard(
    displayName: String,
    avatarInitials: String,
    roleLabel: String,
    compact: Boolean
) {
    val identityGradient = Brush.horizontalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
            MaterialTheme.colorScheme.surface
        )
    )
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(18.dp),
                clip = false,
                ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                spotColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.22f)
            )
            .semantics(mergeDescendants = true) {
                contentDescription = "Signed in as $displayName, active role $roleLabel"
            }
            .testTag("pin_identity_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(identityGradient)
                .padding(
                    horizontal = 14.dp,
                    vertical = if (compact) 8.dp else 11.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = 3.dp,
                modifier = Modifier.size(if (compact) 38.dp else 44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = avatarInitials,
                        style = MaterialTheme.typography.titleSmall,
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
                    text = displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("pin_user_display_name")
                )

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primary,
                    shadowElevation = 2.dp,
                    modifier = Modifier.testTag("pin_highlighted_role_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = roleLabel.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PinUtilityActionsRow(
    isSetupMode: Boolean,
    setupStep: SetupStep,
    isLoading: Boolean,
    isBusy: Boolean,
    centered: Boolean,
    onStartOver: () -> Unit,
    onForgotPin: () -> Unit,
    onSignOutRequested: () -> Unit
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (centered) {
            Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
        } else {
            Arrangement.spacedBy(12.dp, Alignment.Start)
        },
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (isSetupMode && setupStep == SetupStep.CONFIRM) {
            TextButton(
                onClick = onStartOver,
                enabled = !isBusy,
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("pin_setup_start_over")
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Start Over")
            }
        } else if (!isSetupMode && !isLoading) {
            TextButton(
                onClick = onForgotPin,
                enabled = !isBusy,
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

        OutlinedButton(
            onClick = onSignOutRequested,
            enabled = !isBusy,
            shape = RoundedCornerShape(12.dp),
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

@Composable
fun ChangePinDialog(
    isSubmitting: Boolean,
    onChangePin: (currentPin: String, newPin: String, confirmPin: String, onResult: (PinActionResult) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    SecureWindowEffect()
    val haptic = LocalHapticFeedback.current
    val dialogFocusRequester = remember { FocusRequester() }

    var step by remember { mutableStateOf(ChangePinStep.CURRENT) }
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var entered by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isSuccess by remember { mutableStateOf(false) }
    var shakeTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        runCatching { dialogFocusRequester.requestFocus() }
    }

    val keypadEnabled = !isSubmitting && !isSuccess

    fun handleDigit(digit: Char) {
        if (!keypadEnabled || entered.length >= 4) return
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
                                is PinActionResult.Success -> {
                                    isSuccess = true
                                    onDismiss()
                                }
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

    fun handleBackspace() {
        if (!keypadEnabled || entered.isEmpty()) return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        entered = entered.dropLast(1)
    }

    fun handleClear() {
        if (!keypadEnabled) return
        entered = ""
        errorMsg = null
    }

    Dialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .focusRequester(dialogFocusRequester)
                .focusable()
                .onPreviewKeyEvent { keyEvent ->
                    handlePinKeyEvent(
                        event = keyEvent,
                        enabled = keypadEnabled,
                        onDigit = ::handleDigit,
                        onBackspace = ::handleBackspace,
                        onClear = ::handleClear
                    )
                }
                .testTag("change_pin_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                MorphingLockEmblem(
                    mode = if (isSuccess) PinEmblemMode.UNLOCKED else PinEmblemMode.SETUP,
                    size = 48.dp
                )

                Text(
                    text = when (step) {
                        ChangePinStep.CURRENT -> "Verify Current PIN"
                        ChangePinStep.NEW -> "Create New 4-Digit PIN"
                        ChangePinStep.CONFIRM -> "Confirm New 4-Digit PIN"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() }
                )

                Text(
                    text = when (step) {
                        ChangePinStep.CURRENT -> "Enter your existing 4-digit PIN to continue."
                        ChangePinStep.NEW -> "Choose a unique 4-digit PIN that is hard to guess."
                        ChangePinStep.CONFIRM -> "Re-enter the new 4 digits to update your security PIN."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                PinStepProgressIndicator(
                    currentStep = when (step) {
                        ChangePinStep.CURRENT -> 1
                        ChangePinStep.NEW -> 2
                        ChangePinStep.CONFIRM -> 3
                    },
                    totalSteps = 3,
                    stepLabel = when (step) {
                        ChangePinStep.CURRENT -> "Current"
                        ChangePinStep.NEW -> "New PIN"
                        ChangePinStep.CONFIRM -> "Confirm"
                    }
                )

                if (isSubmitting) {
                    Box(
                        modifier = Modifier.height(46.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
                    }
                } else {
                    PinDotsIndicator(
                        filledCount = entered.length,
                        isError = errorMsg != null,
                        isSuccess = isSuccess,
                        shakeTrigger = shakeTrigger
                    )
                }

                if (!errorMsg.isNullOrBlank()) {
                    PinStatusFeedbackBanner(
                        isLockedOut = false,
                        lockoutRemainingSeconds = 0L,
                        lockoutTotalSeconds = 1L,
                        errorMessage = errorMsg,
                        isSuccess = false,
                        failedAttempts = 0,
                        maxAttemptsPerTier = 5,
                        modifier = Modifier.testTag("change_pin_error")
                    )
                }

                PinNumericKeypad(
                    enabled = keypadEnabled,
                    metrics = KeypadMetrics(
                        keySize = 56.dp,
                        horizontalSpacing = 14.dp,
                        verticalSpacing = 10.dp,
                        digitFontSize = 20.sp,
                        iconSize = 21.dp
                    ),
                    onDigitClick = ::handleDigit,
                    onClearClick = ::handleClear,
                    onBackspaceClick = ::handleBackspace
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        enabled = !isSubmitting && step != ChangePinStep.CURRENT,
                        onClick = {
                            entered = ""
                            newPin = ""
                            currentPin = ""
                            errorMsg = null
                            step = ChangePinStep.CURRENT
                        },
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Text("Restart")
                    }
                    TextButton(
                        enabled = !isSubmitting,
                        onClick = onDismiss,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("cancel_change_pin_button")
                    ) {
                        Text("Cancel")
                    }
                }
            }
        }
    }
}
