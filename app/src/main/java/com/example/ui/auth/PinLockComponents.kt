package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily

internal enum class PinEmblemMode {
    LOCKED,
    SETUP,
    LOCKOUT,
    UNLOCKED
}

internal data class KeypadMetrics(
    val keySize: Dp,
    val horizontalSpacing: Dp,
    val verticalSpacing: Dp,
    val digitFontSize: androidx.compose.ui.unit.TextUnit,
    val iconSize: Dp
)

internal fun handlePinKeyEvent(
    event: KeyEvent,
    enabled: Boolean,
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit
): Boolean {
    if (!enabled || event.type != KeyEventType.KeyDown) return false
    val digit = when (event.key) {
        Key.Zero, Key.NumPad0 -> '0'
        Key.One, Key.NumPad1 -> '1'
        Key.Two, Key.NumPad2 -> '2'
        Key.Three, Key.NumPad3 -> '3'
        Key.Four, Key.NumPad4 -> '4'
        Key.Five, Key.NumPad5 -> '5'
        Key.Six, Key.NumPad6 -> '6'
        Key.Seven, Key.NumPad7 -> '7'
        Key.Eight, Key.NumPad8 -> '8'
        Key.Nine, Key.NumPad9 -> '9'
        else -> null
    }
    if (digit != null) {
        onDigit(digit)
        return true
    }
    return when (event.key) {
        Key.Backspace -> {
            onBackspace()
            true
        }
        Key.Delete, Key.Escape -> {
            onClear()
            true
        }
        else -> false
    }
}

@Composable
internal fun PinSecurityBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val background = MaterialTheme.colorScheme.background
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer

    val shadowColor = MaterialTheme.colorScheme.onBackground
    val isDark = background.luminance() < 0.5f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        background,
                        primaryContainer.copy(alpha = 0.16f),
                        background
                    )
                )
            )
            .drawBehind {
                val topCenter = Offset(size.width * 0.92f, size.height * 0.08f)
                val bottomCenter = Offset(size.width * 0.08f, size.height * 0.92f)
                val baseRadius = size.minDimension * 0.34f
                val shadowOffset = Offset(6.dp.toPx(), 10.dp.toPx())
                val shadowAlpha = if (isDark) 0.24f else 0.11f

                // Soft drop shadow behind top-right backdrop motif
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            shadowColor.copy(alpha = shadowAlpha),
                            shadowColor.copy(alpha = shadowAlpha * 0.35f),
                            Color.Transparent
                        ),
                        center = topCenter + shadowOffset,
                        radius = baseRadius * 1.18f
                    ),
                    radius = baseRadius * 1.18f,
                    center = topCenter + shadowOffset
                )
                drawCircle(
                    color = primary.copy(alpha = 0.065f),
                    radius = baseRadius,
                    center = topCenter
                )
                drawCircle(
                    color = primary.copy(alpha = 0.095f),
                    radius = baseRadius * 0.72f,
                    center = topCenter,
                    style = Stroke(width = 2.dp.toPx())
                )

                // Soft drop shadow behind bottom-left backdrop motif
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            shadowColor.copy(alpha = shadowAlpha * 0.9f),
                            shadowColor.copy(alpha = shadowAlpha * 0.3f),
                            Color.Transparent
                        ),
                        center = bottomCenter + shadowOffset,
                        radius = baseRadius * 1.02f
                    ),
                    radius = baseRadius * 1.02f,
                    center = bottomCenter + shadowOffset
                )
                drawCircle(
                    color = secondary.copy(alpha = 0.055f),
                    radius = baseRadius * 0.85f,
                    center = bottomCenter
                )
                drawCircle(
                    color = secondary.copy(alpha = 0.08f),
                    radius = baseRadius * 0.56f,
                    center = bottomCenter,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
    ) {
        content()
    }
}

@Composable
internal fun MorphingLockEmblem(
    mode: PinEmblemMode,
    size: Dp = 56.dp
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val successContainer = if (isDark) Color(0xFF14532D) else Color(0xFFDCFCE7)
    val successOnContainer = if (isDark) Color(0xFFBBF7D0) else Color(0xFF052E16)
    val successBorder = if (isDark) Color(0xFF4ADE80).copy(alpha = 0.45f) else Color(0xFF16A34A).copy(alpha = 0.35f)

    val containerColor by animateColorAsState(
        targetValue = when (mode) {
            PinEmblemMode.LOCKOUT -> MaterialTheme.colorScheme.errorContainer
            PinEmblemMode.UNLOCKED -> successContainer
            PinEmblemMode.SETUP, PinEmblemMode.LOCKED -> MaterialTheme.colorScheme.primaryContainer
        },
        animationSpec = tween(200),
        label = "lock_emblem_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = when (mode) {
            PinEmblemMode.LOCKOUT -> MaterialTheme.colorScheme.onErrorContainer
            PinEmblemMode.UNLOCKED -> successOnContainer
            PinEmblemMode.SETUP, PinEmblemMode.LOCKED -> MaterialTheme.colorScheme.onPrimaryContainer
        },
        animationSpec = tween(200),
        label = "lock_emblem_fg"
    )
    val borderColor by animateColorAsState(
        targetValue = when (mode) {
            PinEmblemMode.LOCKOUT -> MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
            PinEmblemMode.UNLOCKED -> successBorder
            PinEmblemMode.SETUP, PinEmblemMode.LOCKED -> MaterialTheme.colorScheme.primary.copy(alpha = 0.32f)
        },
        animationSpec = tween(200),
        label = "lock_emblem_border"
    )

    Surface(
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.5.dp, borderColor),
        modifier = Modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center) {
            AnimatedContent(
                targetState = mode,
                transitionSpec = {
                    (fadeIn(tween(180)) + scaleIn(initialScale = 0.78f, animationSpec = tween(180)))
                        .togetherWith(fadeOut(tween(120)) + scaleOut(targetScale = 0.8f, animationSpec = tween(120)))
                },
                label = "lock_emblem_icon"
            ) { activeMode ->
                Icon(
                    imageVector = when (activeMode) {
                        PinEmblemMode.LOCKOUT -> Icons.Default.LockClock
                        PinEmblemMode.SETUP -> Icons.Default.Key
                        PinEmblemMode.UNLOCKED -> Icons.Default.LockOpen
                        PinEmblemMode.LOCKED -> Icons.Default.Lock
                    },
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(size * 0.48f)
                )
            }
        }
    }
}

@Composable
internal fun PinStepProgressIndicator(
    currentStep: Int,
    totalSteps: Int,
    stepLabel: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                liveRegion = LiveRegionMode.Polite
                contentDescription = "Step $currentStep of $totalSteps: $stepLabel"
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(0.68f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(totalSteps) { index ->
                val isCompletedOrCurrent = index < currentStep
                val barColor by animateColorAsState(
                    targetValue = if (isCompletedOrCurrent) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.32f)
                    },
                    animationSpec = tween(220),
                    label = "step_bar_$index"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(barColor)
                )
            }
        }
        Text(
            text = "STEP $currentStep OF $totalSteps • ${stepLabel.uppercase()}",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.5.sp,
                letterSpacing = 0.8.sp
            ),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
internal fun PinDotsIndicator(
    filledCount: Int,
    isError: Boolean,
    isSuccess: Boolean,
    shakeTrigger: Int,
    modifier: Modifier = Modifier
) {
    val shakeOffset = remember { Animatable(0f) }
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val successAccent = if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D)

    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0) {
            val offsets = listOf(-20f, 20f, -14f, 14f, -8f, 8f, -3f, 0f)
            offsets.forEach { target ->
                shakeOffset.animateTo(target, animationSpec = tween(durationMillis = 32))
            }
        }
    }

    val stateDesc = when {
        isSuccess -> "PIN accepted"
        isError -> "PIN entry error, $filledCount of 4 digits entered"
        else -> "$filledCount of 4 PIN digits entered"
    }

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(
            width = 1.dp,
            color = when {
                isSuccess -> successAccent.copy(alpha = 0.65f)
                isError -> MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
            }
        ),
        modifier = modifier
            .graphicsLayer { translationX = shakeOffset.value }
            .semantics(mergeDescendants = true) {
                contentDescription = "PIN entry indicator"
                stateDescription = stateDesc
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(4) { index ->
                val filled = index < filledCount || isSuccess
                val scale by animateFloatAsState(
                    targetValue = when {
                        isSuccess -> 1.18f
                        filled -> 1.16f
                        else -> 1.0f
                    },
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "pin_dot_scale"
                )
                val fillColor by animateColorAsState(
                    targetValue = when {
                        isSuccess -> successAccent
                        isError -> MaterialTheme.colorScheme.error
                        filled -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.surface
                    },
                    animationSpec = tween(150),
                    label = "pin_dot_color"
                )
                val borderColor by animateColorAsState(
                    targetValue = when {
                        isSuccess -> successAccent
                        isError -> MaterialTheme.colorScheme.error
                        filled -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.outline
                    },
                    animationSpec = tween(150),
                    label = "pin_dot_border"
                )
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(CircleShape)
                        .background(fillColor)
                        .border(2.dp, borderColor, CircleShape)
                )
            }
        }
    }
}

@Composable
internal fun PinStatusFeedbackBanner(
    isLockedOut: Boolean,
    lockoutRemainingSeconds: Long,
    lockoutTotalSeconds: Long,
    errorMessage: String?,
    isSuccess: Boolean,
    failedAttempts: Int,
    maxAttemptsPerTier: Int,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val successContainer = if (isDark) Color(0xFF14532D) else Color(0xFFDCFCE7)
    val successOnContainer = if (isDark) Color(0xFFBBF7D0) else Color(0xFF052E16)

    val hasContent = isLockedOut || !errorMessage.isNullOrBlank() || isSuccess || failedAttempts > 0

    AnimatedVisibility(
        visible = hasContent,
        enter = expandVertically(tween(180)) + fadeIn(tween(180)),
        exit = shrinkVertically(tween(140)) + fadeOut(tween(140)),
        modifier = modifier.fillMaxWidth()
    ) {
        when {
            isSuccess -> {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = successContainer,
                    border = BorderStroke(1.dp, successOnContainer.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics(mergeDescendants = true) {
                            liveRegion = LiveRegionMode.Polite
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = successOnContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "PIN verified — unlocking workspace",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = successOnContainer
                        )
                    }
                }
            }

            isLockedOut -> {
                val progress by animateFloatAsState(
                    targetValue = (lockoutRemainingSeconds.toFloat() /
                        lockoutTotalSeconds.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f),
                    animationSpec = tween(250),
                    label = "lockout_progress"
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics(mergeDescendants = true) {
                            liveRegion = LiveRegionMode.Assertive
                        }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.LockClock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Try again in ${formatLockSeconds(lockoutRemainingSeconds)}",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.testTag("pin_lockout_countdown")
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            color = MaterialTheme.colorScheme.error,
                            trackColor = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.16f),
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                    }
                }
            }

            !errorMessage.isNullOrBlank() -> {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics(mergeDescendants = true) {
                            liveRegion = LiveRegionMode.Assertive
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("pin_error_text")
                        )
                    }
                }
            }

            failedAttempts > 0 -> {
                val left = (maxAttemptsPerTier - failedAttempts).coerceAtLeast(1)
                Text(
                    text = "$left ${if (left == 1) "attempt" else "attempts"} remaining before temporary lockout",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
internal fun PinNumericKeypad(
    enabled: Boolean,
    metrics: KeypadMetrics,
    onDigitClick: (Char) -> Unit,
    onClearClick: () -> Unit,
    onBackspaceClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rows = remember {
        listOf(
            listOf('1', '2', '3'),
            listOf('4', '5', '6'),
            listOf('7', '8', '9')
        )
    }
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(metrics.verticalSpacing),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        rows.forEach { rowDigits ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(metrics.horizontalSpacing),
                verticalAlignment = Alignment.CenterVertically
            ) {
                rowDigits.forEach { digit ->
                    PinDigitButton(
                        digit = digit,
                        enabled = enabled,
                        metrics = metrics,
                        onClick = { onDigitClick(digit) }
                    )
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(metrics.horizontalSpacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PinActionKeyButton(
                enabled = enabled,
                metrics = metrics,
                testTag = "pin_key_clear",
                contentDescription = "Clear entered PIN digits",
                icon = Icons.Default.Clear,
                onClick = onClearClick
            )

            PinDigitButton(
                digit = '0',
                enabled = enabled,
                metrics = metrics,
                onClick = { onDigitClick('0') }
            )

            PinActionKeyButton(
                enabled = enabled,
                metrics = metrics,
                testTag = "pin_key_backspace",
                contentDescription = "Delete last PIN digit",
                icon = Icons.AutoMirrored.Filled.Backspace,
                onClick = onBackspaceClick
            )
        }
    }
}

@Composable
private fun PinDigitButton(
    digit: Char,
    enabled: Boolean,
    metrics: KeypadMetrics,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.92f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "digit_press_scale"
    )

    val containerColor = if (enabled) {
        MaterialTheme.colorScheme.surfaceVariant
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    }
    val contentColor = if (enabled) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        tonalElevation = if (enabled) 1.dp else 0.dp,
        border = BorderStroke(
            width = 1.dp,
            color = if (enabled) {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
            }
        ),
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .size(metrics.keySize)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .testTag("pin_key_$digit")
            .semantics {
                role = Role.Button
                contentDescription = "PIN digit $digit"
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = digit.toString(),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = metrics.digitFontSize,
                    fontFeatureSettings = "tnum"
                ),
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun PinActionKeyButton(
    enabled: Boolean,
    metrics: KeypadMetrics,
    testTag: String,
    contentDescription: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.92f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "action_press_scale"
    )

    val containerColor = if (enabled) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    }
    val contentColor = if (enabled) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(
            width = 1.dp,
            color = if (enabled) {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
            }
        ),
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .size(metrics.keySize)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .testTag(testTag)
            .semantics {
                role = Role.Button
                this.contentDescription = contentDescription
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(metrics.iconSize)
            )
        }
    }
}

@Composable
internal fun SecureWindowEffect() {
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
