package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.Artisan
import com.example.model.BirthdayWishEngine
import com.example.model.MisriCalendarEngine
import com.example.model.formatDobDate
import com.example.ui.theme.CoralWarm
import com.example.ui.theme.JetBrainsMonoFontFamily

private fun formatStyledSalgirahWish(celebrantName: String): AnnotatedString {
    val wish = BirthdayWishEngine.buildSalgirahWish(celebrantName)
    return buildAnnotatedString {
        append(wish.prefix)
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
            append(wish.celebrantName)
        }
        append(wish.suffix)
    }
}

private fun formatStyledWarasWish(celebrantName: String): AnnotatedString {
    val wish = BirthdayWishEngine.buildWarasWish(celebrantName)
    return buildAnnotatedString {
        append(wish.prefix)
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
            append(wish.celebrantName)
        }
        append(wish.suffix)
    }
}

private fun formatStyledWishSignature(adminName: String): AnnotatedString = buildAnnotatedString {
    val safeAdmin = adminName.trim().ifBlank { "Admin" }
    append("Wished by ")
    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
        append(safeAdmin)
    }
    append(" and by ")
    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
        append(BirthdayWishEngine.HAPPY_THREADS_TEAM_SIGNATURE)
    }
}

@Composable
private fun SalgirahWishCard(
    celebrantName: String,
    accentColor: Color,
    textTag: String,
    modifier: Modifier = Modifier
) {
    val styledWish = remember(celebrantName) { formatStyledSalgirahWish(celebrantName) }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)),
        shadowElevation = 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = CoralWarm,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Salgirah Mubarak",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
            }
            Text(
                text = styledWish,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag(textTag)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BirthdayCelebrationBanner(
    birthdayArtisans: List<Artisan>,
    adminName: String,
    onOpenWishDialog: ((Artisan) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (birthdayArtisans.isEmpty()) return

    var selectedIndex by rememberSaveable(birthdayArtisans.map { it.id }) { mutableIntStateOf(0) }
    val safeIndex = selectedIndex.coerceIn(0, birthdayArtisans.lastIndex)
    val selectedArtisan = birthdayArtisans[safeIndex]
    val signatureLine = remember(adminName) { formatStyledWishSignature(adminName) }

    val bannerShape = RoundedCornerShape(20.dp)
    Card(
        shape = bannerShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, CoralWarm.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 7.dp,
                shape = bannerShape,
                clip = false,
                ambientColor = CoralWarm.copy(alpha = 0.22f),
                spotColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.16f)
            )
            .testTag("birthday_celebration_banner")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            CoralWarm.copy(alpha = 0.13f),
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.16f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(16.dp),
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
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(CoralWarm.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Cake,
                            contentDescription = "Birthday celebration",
                            tint = CoralWarm,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (birthdayArtisans.size == 1) {
                                "Birthday Celebration Today!"
                            } else {
                                "${birthdayArtisans.size} Artisan Birthdays Today!"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = CoralWarm
                        )
                        Text(
                            text = signatureLine,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = CoralWarm.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, CoralWarm.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Celebration,
                            contentDescription = null,
                            tint = CoralWarm,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = formatDobDate(selectedArtisan.dobMillis),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = CoralWarm
                        )
                    }
                }
            }

            if (birthdayArtisans.size > 1) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    birthdayArtisans.forEachIndexed { idx, artisan ->
                        val isSelected = idx == safeIndex
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedIndex = idx },
                            label = {
                                Text(
                                    text = artisan.artisanName,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Cake,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CoralWarm.copy(alpha = 0.18f),
                                selectedLabelColor = CoralWarm,
                                selectedLeadingIconColor = CoralWarm
                            ),
                            modifier = Modifier.testTag("birthday_celebrant_chip_${artisan.id}")
                        )
                    }
                }
            }

            SalgirahWishCard(
                celebrantName = selectedArtisan.artisanName,
                accentColor = CoralWarm,
                textTag = "birthday_slogan_text"
            )
        }
    }
}

@Composable
fun BirthdayWishDialog(
    artisan: Artisan,
    adminName: String,
    onDismiss: () -> Unit
) {
    val signatureLine = remember(adminName) { formatStyledWishSignature(adminName) }

    AppFormDialog(
        onDismissRequest = onDismiss,
        title = "Happy Birthday, ${artisan.artisanName}!",
        compact = true,
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = CoralWarm),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("dialog_close_birthday_wish")
            ) {
                Text("Close")
            }
        }
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = CoralWarm.copy(alpha = 0.1f),
            border = BorderStroke(1.dp, CoralWarm.copy(alpha = 0.32f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Cake,
                    contentDescription = null,
                    tint = CoralWarm,
                    modifier = Modifier.size(24.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Born ${formatDobDate(artisan.dobMillis)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = CoralWarm
                    )
                    Text(
                        text = signatureLine,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        SalgirahWishCard(
            celebrantName = artisan.artisanName,
            accentColor = CoralWarm,
            textTag = "dialog_birthday_wish_text"
        )
    }
}

@Composable
fun ChildBirthdayBanner(
    artisan: Artisan,
    adminName: String,
    modifier: Modifier = Modifier
) {
    val signatureLine = remember(adminName) { formatStyledWishSignature(adminName) }

    val childBannerShape = RoundedCornerShape(20.dp)
    Card(
        shape = childBannerShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, CoralWarm.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 7.dp,
                shape = childBannerShape,
                clip = false,
                ambientColor = CoralWarm.copy(alpha = 0.22f),
                spotColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.16f)
            )
            .testTag("child_birthday_banner")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            CoralWarm.copy(alpha = 0.14f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Cake,
                    contentDescription = "Birthday wish",
                    tint = CoralWarm,
                    modifier = Modifier.size(24.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Happy Birthday, ${artisan.artisanName}!",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = CoralWarm
                    )
                    Text(
                        text = signatureLine,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            SalgirahWishCard(
                celebrantName = artisan.artisanName,
                accentColor = CoralWarm,
                textTag = "child_birthday_wish_text"
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BirthdayCelebrationPopupDialog(
    birthdayArtisans: List<Artisan>,
    adminName: String,
    onContinueToApp: () -> Unit,
    onDismiss: () -> Unit
) {
    if (birthdayArtisans.isEmpty()) return

    var selectedIndex by rememberSaveable(birthdayArtisans.map { it.id }) { mutableIntStateOf(0) }
    val safeIndex = selectedIndex.coerceIn(0, birthdayArtisans.lastIndex)
    val selectedArtisan = birthdayArtisans[safeIndex]
    val signatureLine = remember(adminName) { formatStyledWishSignature(adminName) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.5.dp, CoralWarm.copy(alpha = 0.55f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 520.dp)
                .testTag("birthday_celebration_popup_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    CoralWarm.copy(alpha = 0.22f),
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.24f),
                                    MaterialTheme.colorScheme.surface
                                )
                            )
                        )
                        .padding(start = 18.dp, end = 10.dp, top = 16.dp, bottom = 12.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(CoralWarm.copy(alpha = 0.20f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Cake,
                                        contentDescription = "Birthday Celebration Kit",
                                        tint = CoralWarm,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = CoralWarm.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, CoralWarm.copy(alpha = 0.35f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Celebration,
                                                contentDescription = null,
                                                tint = CoralWarm,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = "Birthday Celebration Kit",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = CoralWarm
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (birthdayArtisans.size == 1) {
                                            "Happy Birthday, ${selectedArtisan.artisanName}!"
                                        } else {
                                            "${birthdayArtisans.size} Artisan Birthdays Today!"
                                        },
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.testTag("birthday_popup_headline")
                                    )
                                }
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("close_birthday_popup_icon_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close birthday popup",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = signatureLine,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.size(8.dp))
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = CoralWarm.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, CoralWarm.copy(alpha = 0.32f))
                            ) {
                                Text(
                                    text = formatDobDate(selectedArtisan.dobMillis),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CoralWarm,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (birthdayArtisans.size > 1) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Celebrating Today",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                birthdayArtisans.forEachIndexed { idx, artisan ->
                                    val isSelected = idx == safeIndex
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { selectedIndex = idx },
                                        label = {
                                            Text(
                                                text = artisan.artisanName,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Cake,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = CoralWarm.copy(alpha = 0.18f),
                                            selectedLabelColor = CoralWarm,
                                            selectedLeadingIconColor = CoralWarm
                                        ),
                                        modifier = Modifier.testTag("popup_celebrant_chip_${artisan.id}")
                                    )
                                }
                            }
                        }
                    }

                    SalgirahWishCard(
                        celebrantName = selectedArtisan.artisanName,
                        accentColor = CoralWarm,
                        textTag = "popup_birthday_slogan_text"
                    )

                    Spacer(Modifier.height(2.dp))

                    Button(
                        onClick = onContinueToApp,
                        colors = ButtonDefaults.buttonColors(containerColor = CoralWarm),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("dismiss_birthday_popup_button")
                    ) {
                        Text(
                            text = "Continue to App",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OtherUsersBirthdayBanner(
    birthdayArtisans: List<Artisan>,
    adminName: String,
    onOpenWishDialog: ((Artisan) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (birthdayArtisans.isEmpty()) return

    var selectedIndex by rememberSaveable(birthdayArtisans.map { it.id }) { mutableIntStateOf(0) }
    val safeIndex = selectedIndex.coerceIn(0, birthdayArtisans.lastIndex)
    val selectedArtisan = birthdayArtisans[safeIndex]
    val signatureLine = remember(adminName) { formatStyledWishSignature(adminName) }
    val accent = MaterialTheme.colorScheme.primary

    val otherBannerShape = RoundedCornerShape(20.dp)
    Card(
        shape = otherBannerShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.3.dp, accent.copy(alpha = 0.48f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 7.dp,
                shape = otherBannerShape,
                clip = false,
                ambientColor = accent.copy(alpha = 0.22f),
                spotColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.16f)
            )
            .testTag("other_users_birthday_banner")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            CoralWarm.copy(alpha = 0.12f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Groups,
                            contentDescription = "Fellow Happy Threads members birthday",
                            tint = accent,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = accent.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.30f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Celebration,
                                    contentDescription = null,
                                    tint = CoralWarm,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Other Users' Birthday Today",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                            }
                        }
                        Text(
                            text = if (birthdayArtisans.size == 1) {
                                "Celebrate ${selectedArtisan.artisanName}'s Birthday!"
                            } else {
                                "${birthdayArtisans.size} Happy Threads Members' Birthdays Today!"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = signatureLine,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.size(6.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = CoralWarm.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, CoralWarm.copy(alpha = 0.32f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Cake,
                            contentDescription = null,
                            tint = CoralWarm,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = formatDobDate(selectedArtisan.dobMillis),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = CoralWarm
                        )
                    }
                }
            }

            if (birthdayArtisans.size > 1) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    birthdayArtisans.forEachIndexed { idx, artisan ->
                        val isSelected = idx == safeIndex
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedIndex = idx },
                            label = {
                                Text(
                                    text = artisan.artisanName,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Cake,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accent.copy(alpha = 0.16f),
                                selectedLabelColor = accent,
                                selectedLeadingIconColor = accent
                            ),
                            modifier = Modifier.testTag("other_birthday_celebrant_chip_${artisan.id}")
                        )
                    }
                }
            }

            SalgirahWishCard(
                celebrantName = selectedArtisan.artisanName,
                accentColor = accent,
                textTag = "other_users_birthday_slogan_text"
            )
        }
    }
}

@Composable
private fun WarasWishCard(
    celebrantName: String,
    accentColor: Color,
    textTag: String,
    modifier: Modifier = Modifier
) {
    val styledWish = remember(celebrantName) { formatStyledWarasWish(celebrantName) }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)),
        shadowElevation = 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = CoralWarm,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Waras Mubarak",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
            }
            Text(
                text = styledWish,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag(textTag)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WarasCelebrationBanner(
    warasArtisans: List<Artisan>,
    adminName: String,
    onOpenWishDialog: ((Artisan) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (warasArtisans.isEmpty()) return

    var selectedIndex by rememberSaveable(warasArtisans.map { it.id }) { mutableIntStateOf(0) }
    val safeIndex = selectedIndex.coerceIn(0, warasArtisans.lastIndex)
    val selectedArtisan = warasArtisans[safeIndex]
    val signatureLine = remember(adminName) { formatStyledWishSignature(adminName) }
    val accent = MaterialTheme.colorScheme.primary

    val warasBannerShape = RoundedCornerShape(20.dp)
    Card(
        shape = warasBannerShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 7.dp,
                shape = warasBannerShape,
                clip = false,
                ambientColor = accent.copy(alpha = 0.22f),
                spotColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.16f)
            )
            .testTag("waras_celebration_banner")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            accent.copy(alpha = 0.13f),
                            CoralWarm.copy(alpha = 0.12f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(16.dp),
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
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Celebration,
                            contentDescription = "Waras celebration",
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (warasArtisans.size == 1) {
                                "Waras Celebration Today!"
                            } else {
                                "${warasArtisans.size} Artisan Waras Today!"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                        Text(
                            text = signatureLine,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                    shadowElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = MisriCalendarEngine.formatMisriDate(selectedArtisan.effectiveWarasMillis),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = accent
                        )
                    }
                }
            }

            if (warasArtisans.size > 1) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    warasArtisans.forEachIndexed { idx, artisan ->
                        val isSelected = idx == safeIndex
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedIndex = idx },
                            label = {
                                Text(
                                    text = artisan.artisanName,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Celebration,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accent.copy(alpha = 0.18f),
                                selectedLabelColor = accent,
                                selectedLeadingIconColor = accent
                            ),
                            modifier = Modifier.testTag("waras_celebrant_chip_${artisan.id}")
                        )
                    }
                }
            }

            WarasWishCard(
                celebrantName = selectedArtisan.artisanName,
                accentColor = accent,
                textTag = "waras_slogan_text"
            )
        }
    }
}

@Composable
fun WarasWishDialog(
    artisan: Artisan,
    adminName: String,
    onDismiss: () -> Unit
) {
    val signatureLine = remember(adminName) { formatStyledWishSignature(adminName) }
    val accent = MaterialTheme.colorScheme.primary

    AppFormDialog(
        onDismissRequest = onDismiss,
        title = "Waras Mubarak, ${artisan.artisanName}!",
        compact = true,
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("dialog_close_waras_wish")
            ) {
                Text("Close")
            }
        }
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = accent.copy(alpha = 0.10f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.32f)),
            shadowElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Celebration,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(24.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Waras Date: ${MisriCalendarEngine.formatMisriDate(artisan.effectiveWarasMillis)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = accent
                    )
                    Text(
                        text = signatureLine,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        WarasWishCard(
            celebrantName = artisan.artisanName,
            accentColor = accent,
            textTag = "dialog_waras_wish_text"
        )
    }
}

@Composable
fun ChildWarasBanner(
    artisan: Artisan,
    adminName: String,
    modifier: Modifier = Modifier
) {
    val signatureLine = remember(adminName) { formatStyledWishSignature(adminName) }
    val accent = MaterialTheme.colorScheme.primary

    val childWarasShape = RoundedCornerShape(20.dp)
    Card(
        shape = childWarasShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 7.dp,
                shape = childWarasShape,
                clip = false,
                ambientColor = accent.copy(alpha = 0.22f),
                spotColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.16f)
            )
            .testTag("child_waras_banner")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            accent.copy(alpha = 0.14f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Celebration,
                    contentDescription = "Waras wish",
                    tint = accent,
                    modifier = Modifier.size(24.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Waras Mubarak, ${artisan.artisanName}!",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                    Text(
                        text = signatureLine,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            WarasWishCard(
                celebrantName = artisan.artisanName,
                accentColor = accent,
                textTag = "child_waras_wish_text"
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WarasCelebrationPopupDialog(
    warasArtisans: List<Artisan>,
    adminName: String,
    onContinueToApp: () -> Unit,
    onDismiss: () -> Unit
) {
    if (warasArtisans.isEmpty()) return

    var selectedIndex by rememberSaveable(warasArtisans.map { it.id }) { mutableIntStateOf(0) }
    val safeIndex = selectedIndex.coerceIn(0, warasArtisans.lastIndex)
    val selectedArtisan = warasArtisans[safeIndex]
    val signatureLine = remember(adminName) { formatStyledWishSignature(adminName) }
    val accent = MaterialTheme.colorScheme.primary

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.5.dp, accent.copy(alpha = 0.55f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 520.dp)
                .testTag("waras_celebration_popup_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    accent.copy(alpha = 0.22f),
                                    CoralWarm.copy(alpha = 0.16f),
                                    MaterialTheme.colorScheme.surface
                                )
                            )
                        )
                        .padding(start = 18.dp, end = 10.dp, top = 16.dp, bottom = 12.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(accent.copy(alpha = 0.20f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Celebration,
                                        contentDescription = "Waras Celebration Kit",
                                        tint = accent,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = accent.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                                        shadowElevation = 0.dp
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AutoAwesome,
                                                contentDescription = null,
                                                tint = CoralWarm,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = "Waras Celebration Kit",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = accent
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (warasArtisans.size == 1) {
                                            "Waras Mubarak, ${selectedArtisan.artisanName}!"
                                        } else {
                                            "${warasArtisans.size} Artisan Waras Today!"
                                        },
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.testTag("waras_popup_headline")
                                    )
                                }
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("close_waras_popup_icon_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close waras popup",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = signatureLine,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.size(8.dp))
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = accent.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.32f)),
                                shadowElevation = 0.dp
                            ) {
                                Text(
                                    text = MisriCalendarEngine.formatMisriDate(selectedArtisan.effectiveWarasMillis),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (warasArtisans.size > 1) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Celebrating Today",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                warasArtisans.forEachIndexed { idx, artisan ->
                                    val isSelected = idx == safeIndex
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { selectedIndex = idx },
                                        label = {
                                            Text(
                                                text = artisan.artisanName,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Celebration,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = accent.copy(alpha = 0.18f),
                                            selectedLabelColor = accent,
                                            selectedLeadingIconColor = accent
                                        ),
                                        modifier = Modifier.testTag("popup_waras_celebrant_chip_${artisan.id}")
                                    )
                                }
                            }
                        }
                    }

                    WarasWishCard(
                        celebrantName = selectedArtisan.artisanName,
                        accentColor = accent,
                        textTag = "popup_waras_slogan_text"
                    )

                    Spacer(Modifier.height(2.dp))

                    Button(
                        onClick = onContinueToApp,
                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("dismiss_waras_popup_button")
                    ) {
                        Text(
                            text = "Continue to App",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OtherUsersWarasBanner(
    warasArtisans: List<Artisan>,
    adminName: String,
    onOpenWishDialog: ((Artisan) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (warasArtisans.isEmpty()) return

    var selectedIndex by rememberSaveable(warasArtisans.map { it.id }) { mutableIntStateOf(0) }
    val safeIndex = selectedIndex.coerceIn(0, warasArtisans.lastIndex)
    val selectedArtisan = warasArtisans[safeIndex]
    val signatureLine = remember(adminName) { formatStyledWishSignature(adminName) }
    val accent = MaterialTheme.colorScheme.primary

    val otherWarasShape = RoundedCornerShape(20.dp)
    Card(
        shape = otherWarasShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.3.dp, accent.copy(alpha = 0.48f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 7.dp,
                shape = otherWarasShape,
                clip = false,
                ambientColor = accent.copy(alpha = 0.22f),
                spotColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.16f)
            )
            .testTag("other_users_waras_banner")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            CoralWarm.copy(alpha = 0.12f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Groups,
                            contentDescription = "Fellow Happy Threads members waras",
                            tint = accent,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = accent.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.30f)),
                            shadowElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Celebration,
                                    contentDescription = null,
                                    tint = CoralWarm,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Other Users' Waras Today",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                            }
                        }
                        Text(
                            text = if (warasArtisans.size == 1) {
                                "Celebrate ${selectedArtisan.artisanName}'s Waras!"
                            } else {
                                "${warasArtisans.size} Happy Threads Members' Waras Today!"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = signatureLine,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.size(6.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = CoralWarm.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, CoralWarm.copy(alpha = 0.32f)),
                    shadowElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = CoralWarm,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = MisriCalendarEngine.formatMisriDate(selectedArtisan.effectiveWarasMillis),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = CoralWarm
                        )
                    }
                }
            }

            if (warasArtisans.size > 1) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    warasArtisans.forEachIndexed { idx, artisan ->
                        val isSelected = idx == safeIndex
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedIndex = idx },
                            label = {
                                Text(
                                    text = artisan.artisanName,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Celebration,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accent.copy(alpha = 0.16f),
                                selectedLabelColor = accent,
                                selectedLeadingIconColor = accent
                            ),
                            modifier = Modifier.testTag("other_waras_celebrant_chip_${artisan.id}")
                        )
                    }
                }
            }

            WarasWishCard(
                celebrantName = selectedArtisan.artisanName,
                accentColor = accent,
                textTag = "other_users_waras_slogan_text"
            )
        }
    }
}
