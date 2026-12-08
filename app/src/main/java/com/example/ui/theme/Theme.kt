package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.model.AppColorPalette
import com.example.model.ThemeMode

data class PalettePreviewColors(
    val primary: Color,
    val secondary: Color,
    val lightBackground: Color,
    val darkBackground: Color
)

private data class PaletteSpec(
    val preview: PalettePreviewColors,
    val lightScheme: ColorScheme,
    val darkScheme: ColorScheme
)

private val CrochetLightColorScheme = lightColorScheme(
    primary = TealDeep,
    onPrimary = Color.White,
    primaryContainer = TealContainerLight,
    onPrimaryContainer = OnTealContainerLight,
    secondary = CoralWarm,
    onSecondary = Color.White,
    secondaryContainer = CoralContainerLight,
    onSecondaryContainer = OnCoralContainerLight,
    tertiary = TealDark,
    onTertiary = Color.White,
    background = CreamSoft,
    onBackground = CharcoalText,
    surface = CreamSurface,
    onSurface = CharcoalText,
    surfaceVariant = CreamSurfaceVariant,
    onSurfaceVariant = CharcoalMuted,
    outline = CreamOutline,
    error = ErrorRed,
    onError = Color.White,
    errorContainer = ErrorRedContainer,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val CrochetDarkColorScheme = darkColorScheme(
    primary = TealBright,
    onPrimary = Color(0xFF042F2E),
    primaryContainer = TealContainerDark,
    onPrimaryContainer = OnTealContainerDark,
    secondary = CoralLight,
    onSecondary = Color(0xFF431407),
    secondaryContainer = CoralContainerDark,
    onSecondaryContainer = OnCoralContainerDark,
    tertiary = TealBright,
    onTertiary = Color(0xFF042F2E),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceMuted,
    outline = DarkOutline,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFECACA)
)

private fun buildWcagLightScheme(
    primary: Color,
    primaryContainer: Color,
    onPrimaryContainer: Color,
    secondary: Color,
    secondaryContainer: Color,
    onSecondaryContainer: Color,
    tertiary: Color,
    background: Color,
    surface: Color,
    surfaceVariant: Color,
    onBackground: Color,
    onSurfaceVariant: Color,
    outline: Color
): ColorScheme = lightColorScheme(
    primary = primary,
    onPrimary = Color.White,
    primaryContainer = primaryContainer,
    onPrimaryContainer = onPrimaryContainer,
    secondary = secondary,
    onSecondary = Color.White,
    secondaryContainer = secondaryContainer,
    onSecondaryContainer = onSecondaryContainer,
    tertiary = tertiary,
    onTertiary = Color.White,
    background = background,
    onBackground = onBackground,
    surface = surface,
    onSurface = onBackground,
    surfaceVariant = surfaceVariant,
    onSurfaceVariant = onSurfaceVariant,
    outline = outline,
    error = ErrorRed,
    onError = Color.White,
    errorContainer = ErrorRedContainer,
    onErrorContainer = Color(0xFF7F1D1D)
)

private fun buildWcagDarkScheme(
    primary: Color,
    onPrimary: Color,
    primaryContainer: Color,
    onPrimaryContainer: Color,
    secondary: Color,
    onSecondary: Color,
    secondaryContainer: Color,
    onSecondaryContainer: Color,
    background: Color,
    surface: Color,
    surfaceVariant: Color,
    onSurface: Color,
    onSurfaceVariant: Color,
    outline: Color
): ColorScheme = darkColorScheme(
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = primaryContainer,
    onPrimaryContainer = onPrimaryContainer,
    secondary = secondary,
    onSecondary = onSecondary,
    secondaryContainer = secondaryContainer,
    onSecondaryContainer = onSecondaryContainer,
    tertiary = primary,
    onTertiary = onPrimary,
    background = background,
    onBackground = onSurface,
    surface = surface,
    onSurface = onSurface,
    surfaceVariant = surfaceVariant,
    onSurfaceVariant = onSurfaceVariant,
    outline = outline,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFECACA)
)

/**
 * Registry of all 12 built-in WCAG AA compliant color palettes.
 * To add a new palette, add an enum constant in [AppColorPalette] and register its [PaletteSpec] here.
 */
private val PaletteRegistry: Map<AppColorPalette, PaletteSpec> = mapOf(
    AppColorPalette.ARTISAN_TEAL to PaletteSpec(
        preview = PalettePreviewColors(TealDeep, CoralWarm, CreamSoft, DarkBackground),
        lightScheme = CrochetLightColorScheme,
        darkScheme = CrochetDarkColorScheme
    ),
    AppColorPalette.INDIGO_LOOM to PaletteSpec(
        preview = PalettePreviewColors(Color(0xFF3730A3), Color(0xFF0E7490), Color(0xFFF5F7FF), Color(0xFF0F111E)),
        lightScheme = buildWcagLightScheme(
            primary = Color(0xFF3730A3),
            primaryContainer = Color(0xFFE0E7FF),
            onPrimaryContainer = Color(0xFF1E1B4B),
            secondary = Color(0xFF0E7490),
            secondaryContainer = Color(0xFFCFFAFE),
            onSecondaryContainer = Color(0xFF083344),
            tertiary = Color(0xFF312E81),
            background = Color(0xFFF5F7FF),
            surface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFFE8ECF9),
            onBackground = Color(0xFF1E1B4B),
            onSurfaceVariant = Color(0xFF434866),
            outline = Color(0xFFC1C9E2)
        ),
        darkScheme = buildWcagDarkScheme(
            primary = Color(0xFFA5B4FC),
            onPrimary = Color(0xFF1E1B4B),
            primaryContainer = Color(0xFF312E81),
            onPrimaryContainer = Color(0xFFE0E7FF),
            secondary = Color(0xFF67E8F9),
            onSecondary = Color(0xFF083344),
            secondaryContainer = Color(0xFF155E75),
            onSecondaryContainer = Color(0xFFCFFAFE),
            background = Color(0xFF0F111E),
            surface = Color(0xFF171A2B),
            surfaceVariant = Color(0xFF23283F),
            onSurface = Color(0xFFEEF2FF),
            onSurfaceVariant = Color(0xFFA9B2D1),
            outline = Color(0xFF3D4463)
        )
    ),
    AppColorPalette.TERRACOTTA_CLAY to PaletteSpec(
        preview = PalettePreviewColors(Color(0xFF9A3412), Color(0xFF155E75), Color(0xFFFFF6F0), Color(0xFF1A120E)),
        lightScheme = buildWcagLightScheme(
            primary = Color(0xFF9A3412),
            primaryContainer = Color(0xFFFFEDD5),
            onPrimaryContainer = Color(0xFF431407),
            secondary = Color(0xFF155E75),
            secondaryContainer = Color(0xFFCFFAFE),
            onSecondaryContainer = Color(0xFF083344),
            tertiary = Color(0xFF7C2D12),
            background = Color(0xFFFFF6F0),
            surface = Color(0xFFFFFCFA),
            surfaceVariant = Color(0xFFF6E6DB),
            onBackground = Color(0xFF291711),
            onSurfaceVariant = Color(0xFF5C4338),
            outline = Color(0xFFD9C2B4)
        ),
        darkScheme = buildWcagDarkScheme(
            primary = Color(0xFFFDBA74),
            onPrimary = Color(0xFF431407),
            primaryContainer = Color(0xFF7C2D12),
            onPrimaryContainer = Color(0xFFFFEDD5),
            secondary = Color(0xFF67E8F9),
            onSecondary = Color(0xFF083344),
            secondaryContainer = Color(0xFF164E63),
            onSecondaryContainer = Color(0xFFCFFAFE),
            background = Color(0xFF1A120E),
            surface = Color(0xFF241914),
            surfaceVariant = Color(0xFF33241D),
            onSurface = Color(0xFFFDEEE7),
            onSurfaceVariant = Color(0xFFCBB2A6),
            outline = Color(0xFF533D33)
        )
    ),
    AppColorPalette.FOREST_MOSS to PaletteSpec(
        preview = PalettePreviewColors(Color(0xFF166534), Color(0xFF92400E), Color(0xFFF4FAF5), Color(0xFF0E1711)),
        lightScheme = buildWcagLightScheme(
            primary = Color(0xFF166534),
            primaryContainer = Color(0xFFDCFCE7),
            onPrimaryContainer = Color(0xFF052E16),
            secondary = Color(0xFF92400E),
            secondaryContainer = Color(0xFFFEF3C7),
            onSecondaryContainer = Color(0xFF451A03),
            tertiary = Color(0xFF14532D),
            background = Color(0xFFF4FAF5),
            surface = Color(0xFFFCFEFC),
            surfaceVariant = Color(0xFFE3F0E6),
            onBackground = Color(0xFF14261A),
            onSurfaceVariant = Color(0xFF3F5746),
            outline = Color(0xFFBBD1C0)
        ),
        darkScheme = buildWcagDarkScheme(
            primary = Color(0xFF86EFAC),
            onPrimary = Color(0xFF052E16),
            primaryContainer = Color(0xFF14532D),
            onPrimaryContainer = Color(0xFFDCFCE7),
            secondary = Color(0xFFFCD34D),
            onSecondary = Color(0xFF451A03),
            secondaryContainer = Color(0xFF78350F),
            onSecondaryContainer = Color(0xFFFEF3C7),
            background = Color(0xFF0E1711),
            surface = Color(0xFF15221A),
            surfaceVariant = Color(0xFF213328),
            onSurface = Color(0xFFECFDF3),
            onSurfaceVariant = Color(0xFFA4BFA9),
            outline = Color(0xFF385241)
        )
    ),
    AppColorPalette.CRIMSON_THREAD to PaletteSpec(
        preview = PalettePreviewColors(Color(0xFF9F1239), Color(0xFF0F766E), Color(0xFFFFF5F7), Color(0xFF1B1014)),
        lightScheme = buildWcagLightScheme(
            primary = Color(0xFF9F1239),
            primaryContainer = Color(0xFFFFE4E6),
            onPrimaryContainer = Color(0xFF4C0519),
            secondary = Color(0xFF0F766E),
            secondaryContainer = Color(0xFFCCFBF1),
            onSecondaryContainer = Color(0xFF042F2E),
            tertiary = Color(0xFF881337),
            background = Color(0xFFFFF5F7),
            surface = Color(0xFFFFFBFC),
            surfaceVariant = Color(0xFFF8E3E8),
            onBackground = Color(0xFF2D1219),
            onSurfaceVariant = Color(0xFF5F3E47),
            outline = Color(0xFFDDBAC3)
        ),
        darkScheme = buildWcagDarkScheme(
            primary = Color(0xFFFDA4AF),
            onPrimary = Color(0xFF4C0519),
            primaryContainer = Color(0xFF881337),
            onPrimaryContainer = Color(0xFFFFE4E6),
            secondary = Color(0xFF5EEAD4),
            onSecondary = Color(0xFF042F2E),
            secondaryContainer = Color(0xFF115E59),
            onSecondaryContainer = Color(0xFFCCFBF1),
            background = Color(0xFF1B1014),
            surface = Color(0xFF26161C),
            surfaceVariant = Color(0xFF38212A),
            onSurface = Color(0xFFFFF1F2),
            onSurfaceVariant = Color(0xFFCBAAB3),
            outline = Color(0xFF593844)
        )
    ),
    AppColorPalette.ROYAL_PLUM to PaletteSpec(
        preview = PalettePreviewColors(Color(0xFF6B21A8), Color(0xFFBE185D), Color(0xFFFAF5FF), Color(0xFF150F1D)),
        lightScheme = buildWcagLightScheme(
            primary = Color(0xFF6B21A8),
            primaryContainer = Color(0xFFF3E8FF),
            onPrimaryContainer = Color(0xFF3B0764),
            secondary = Color(0xFFBE185D),
            secondaryContainer = Color(0xFFFCE7F3),
            onSecondaryContainer = Color(0xFF500724),
            tertiary = Color(0xFF581C87),
            background = Color(0xFFFAF5FF),
            surface = Color(0xFFFEFCFF),
            surfaceVariant = Color(0xFFEDE2FA),
            onBackground = Color(0xFF26133B),
            onSurfaceVariant = Color(0xFF533F69),
            outline = Color(0xFFCDB9E5)
        ),
        darkScheme = buildWcagDarkScheme(
            primary = Color(0xFFD8B4FE),
            onPrimary = Color(0xFF3B0764),
            primaryContainer = Color(0xFF581C87),
            onPrimaryContainer = Color(0xFFF3E8FF),
            secondary = Color(0xFFF9A8D4),
            onSecondary = Color(0xFF500724),
            secondaryContainer = Color(0xFF831843),
            onSecondaryContainer = Color(0xFFFCE7F3),
            background = Color(0xFF150F1D),
            surface = Color(0xFF1F172B),
            surfaceVariant = Color(0xFF2E233F),
            onSurface = Color(0xFFF5EEFF),
            onSurfaceVariant = Color(0xFFBBA9D3),
            outline = Color(0xFF4B3B63)
        )
    ),
    AppColorPalette.COBALT_CRAFT to PaletteSpec(
        preview = PalettePreviewColors(Color(0xFF1D4ED8), Color(0xFFB45309), Color(0xFFF3F7FF), Color(0xFF0E1420)),
        lightScheme = buildWcagLightScheme(
            primary = Color(0xFF1D4ED8),
            primaryContainer = Color(0xFFDBEAFE),
            onPrimaryContainer = Color(0xFF172554),
            secondary = Color(0xFFB45309),
            secondaryContainer = Color(0xFFFEF3C7),
            onSecondaryContainer = Color(0xFF451A03),
            tertiary = Color(0xFF1E40AF),
            background = Color(0xFFF3F7FF),
            surface = Color(0xFFFBFDFF),
            surfaceVariant = Color(0xFFE3ECFC),
            onBackground = Color(0xFF111C3A),
            onSurfaceVariant = Color(0xFF3D4B6E),
            outline = Color(0xFFBAC8E6)
        ),
        darkScheme = buildWcagDarkScheme(
            primary = Color(0xFF93C5FD),
            onPrimary = Color(0xFF172554),
            primaryContainer = Color(0xFF1E3A8A),
            onPrimaryContainer = Color(0xFFDBEAFE),
            secondary = Color(0xFFFBBF24),
            onSecondary = Color(0xFF451A03),
            secondaryContainer = Color(0xFF78350F),
            onSecondaryContainer = Color(0xFFFEF3C7),
            background = Color(0xFF0E1420),
            surface = Color(0xFF151E30),
            surfaceVariant = Color(0xFF202D46),
            onSurface = Color(0xFFEFF6FF),
            onSurfaceVariant = Color(0xFFA7B8D6),
            outline = Color(0xFF384A6B)
        )
    ),
    AppColorPalette.OCHRE_HARVEST to PaletteSpec(
        preview = PalettePreviewColors(Color(0xFF92400E), Color(0xFF115E59), Color(0xFFFFFBEB), Color(0xFF19140B)),
        lightScheme = buildWcagLightScheme(
            primary = Color(0xFF92400E),
            primaryContainer = Color(0xFFFEF3C7),
            onPrimaryContainer = Color(0xFF451A03),
            secondary = Color(0xFF115E59),
            secondaryContainer = Color(0xFFCCFBF1),
            onSecondaryContainer = Color(0xFF042F2E),
            tertiary = Color(0xFF78350F),
            background = Color(0xFFFFFBEB),
            surface = Color(0xFFFFFEFA),
            surfaceVariant = Color(0xFFF5EAD0),
            onBackground = Color(0xFF291C0B),
            onSurfaceVariant = Color(0xFF5B4930),
            outline = Color(0xFFD8C6A0)
        ),
        darkScheme = buildWcagDarkScheme(
            primary = Color(0xFFFCD34D),
            onPrimary = Color(0xFF451A03),
            primaryContainer = Color(0xFF78350F),
            onPrimaryContainer = Color(0xFFFEF3C7),
            secondary = Color(0xFF5EEAD4),
            onSecondary = Color(0xFF042F2E),
            secondaryContainer = Color(0xFF134E4A),
            onSecondaryContainer = Color(0xFFCCFBF1),
            background = Color(0xFF19140B),
            surface = Color(0xFF231C10),
            surfaceVariant = Color(0xFF332919),
            onSurface = Color(0xFFFEF9E7),
            onSurfaceVariant = Color(0xFFCBBBA0),
            outline = Color(0xFF54462F)
        )
    ),
    AppColorPalette.EMERALD_NEEDLE to PaletteSpec(
        preview = PalettePreviewColors(Color(0xFF047857), Color(0xFF6D28D9), Color(0xFFF2FBF7), Color(0xFF0D1814)),
        lightScheme = buildWcagLightScheme(
            primary = Color(0xFF047857),
            primaryContainer = Color(0xFFD1FAE5),
            onPrimaryContainer = Color(0xFF022C22),
            secondary = Color(0xFF6D28D9),
            secondaryContainer = Color(0xFFEDE9FE),
            onSecondaryContainer = Color(0xFF2E1065),
            tertiary = Color(0xFF065F46),
            background = Color(0xFFF2FBF7),
            surface = Color(0xFFFBFEFD),
            surfaceVariant = Color(0xFFE0F2EB),
            onBackground = Color(0xFF0D261E),
            onSurfaceVariant = Color(0xFF39574D),
            outline = Color(0xFFB4D4C7)
        ),
        darkScheme = buildWcagDarkScheme(
            primary = Color(0xFF6EE7B7),
            onPrimary = Color(0xFF022C22),
            primaryContainer = Color(0xFF065F46),
            onPrimaryContainer = Color(0xFFD1FAE5),
            secondary = Color(0xFFC4B5FD),
            onSecondary = Color(0xFF2E1065),
            secondaryContainer = Color(0xFF4C1D95),
            onSecondaryContainer = Color(0xFFEDE9FE),
            background = Color(0xFF0D1814),
            surface = Color(0xFF14231E),
            surfaceVariant = Color(0xFF1F352E),
            onSurface = Color(0xFFECFDF5),
            onSurfaceVariant = Color(0xFFA0C2B6),
            outline = Color(0xFF355449)
        )
    ),
    AppColorPalette.SLATE_CHARCOAL to PaletteSpec(
        preview = PalettePreviewColors(Color(0xFF334155), Color(0xFF0369A1), Color(0xFFF8FAFC), Color(0xFF0F172A)),
        lightScheme = buildWcagLightScheme(
            primary = Color(0xFF334155),
            primaryContainer = Color(0xFFE2E8F0),
            onPrimaryContainer = Color(0xFF0F172A),
            secondary = Color(0xFF0369A1),
            secondaryContainer = Color(0xFFE0F2FE),
            onSecondaryContainer = Color(0xFF0C4A6E),
            tertiary = Color(0xFF1E293B),
            background = Color(0xFFF8FAFC),
            surface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFFEAEFF5),
            onBackground = Color(0xFF0F172A),
            onSurfaceVariant = Color(0xFF475569),
            outline = Color(0xFFCBD5E1)
        ),
        darkScheme = buildWcagDarkScheme(
            primary = Color(0xFFCBD5E1),
            onPrimary = Color(0xFF0F172A),
            primaryContainer = Color(0xFF334155),
            onPrimaryContainer = Color(0xFFF1F5F9),
            secondary = Color(0xFF7DD3FC),
            onSecondary = Color(0xFF082F49),
            secondaryContainer = Color(0xFF075985),
            onSecondaryContainer = Color(0xFFE0F2FE),
            background = Color(0xFF0F172A),
            surface = Color(0xFF1E293B),
            surfaceVariant = Color(0xFF2A384D),
            onSurface = Color(0xFFF1F5F9),
            onSurfaceVariant = Color(0xFFAEB9C8),
            outline = Color(0xFF475569)
        )
    ),
    AppColorPalette.ROSEWOOD_YARN to PaletteSpec(
        preview = PalettePreviewColors(Color(0xFF881337), Color(0xFF1E40AF), Color(0xFFFFF5F6), Color(0xFF1A1014)),
        lightScheme = buildWcagLightScheme(
            primary = Color(0xFF881337),
            primaryContainer = Color(0xFFFCE7F3),
            onPrimaryContainer = Color(0xFF500724),
            secondary = Color(0xFF1E40AF),
            secondaryContainer = Color(0xFFDBEAFE),
            onSecondaryContainer = Color(0xFF172554),
            tertiary = Color(0xFF701A3C),
            background = Color(0xFFFFF5F6),
            surface = Color(0xFFFFFCFC),
            surfaceVariant = Color(0xFFF7E2E7),
            onBackground = Color(0xFF2E1019),
            onSurfaceVariant = Color(0xFF5E3B46),
            outline = Color(0xFFDAB6C0)
        ),
        darkScheme = buildWcagDarkScheme(
            primary = Color(0xFFF9A8D4),
            onPrimary = Color(0xFF500724),
            primaryContainer = Color(0xFF831843),
            onPrimaryContainer = Color(0xFFFCE7F3),
            secondary = Color(0xFF93C5FD),
            onSecondary = Color(0xFF172554),
            secondaryContainer = Color(0xFF1E3A8A),
            onSecondaryContainer = Color(0xFFDBEAFE),
            background = Color(0xFF1A1014),
            surface = Color(0xFF25161C),
            surfaceVariant = Color(0xFF36212A),
            onSurface = Color(0xFFFDF2F8),
            onSurfaceVariant = Color(0xFFCBA6B4),
            outline = Color(0xFF573644)
        )
    ),
    AppColorPalette.MIDNIGHT_ESPRESSO to PaletteSpec(
        preview = PalettePreviewColors(Color(0xFF5C3A21), Color(0xFF0F766E), Color(0xFFFBF7F4), Color(0xFF17120E)),
        lightScheme = buildWcagLightScheme(
            primary = Color(0xFF5C3A21),
            primaryContainer = Color(0xFFF2E2D4),
            onPrimaryContainer = Color(0xFF2E1A0B),
            secondary = Color(0xFF0F766E),
            secondaryContainer = Color(0xFFCCFBF1),
            onSecondaryContainer = Color(0xFF042F2E),
            tertiary = Color(0xFF472C18),
            background = Color(0xFFFBF7F4),
            surface = Color(0xFFFFFCFA),
            surfaceVariant = Color(0xFFEFE4DA),
            onBackground = Color(0xFF23170F),
            onSurfaceVariant = Color(0xFF574436),
            outline = Color(0xFFD1BFAE)
        ),
        darkScheme = buildWcagDarkScheme(
            primary = Color(0xFFE6BE9A),
            onPrimary = Color(0xFF2E1A0B),
            primaryContainer = Color(0xFF5C3A21),
            onPrimaryContainer = Color(0xFFF7E9DC),
            secondary = Color(0xFF5EEAD4),
            onSecondary = Color(0xFF042F2E),
            secondaryContainer = Color(0xFF134E4A),
            onSecondaryContainer = Color(0xFFCCFBF1),
            background = Color(0xFF17120E),
            surface = Color(0xFF221A14),
            surfaceVariant = Color(0xFF32271F),
            onSurface = Color(0xFFF7EFE9),
            onSurfaceVariant = Color(0xFFC7B5A6),
            outline = Color(0xFF524134)
        )
    )
)

fun AppColorPalette.previewColors(): PalettePreviewColors =
    (PaletteRegistry[this] ?: PaletteRegistry.getValue(AppColorPalette.ARTISAN_TEAL)).preview

fun resolveColorScheme(palette: AppColorPalette, useDark: Boolean): ColorScheme {
    val spec = PaletteRegistry[palette] ?: PaletteRegistry.getValue(AppColorPalette.ARTISAN_TEAL)
    return if (useDark) spec.darkScheme else spec.lightScheme
}

val CrochetShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun CrochetCraftTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    colorPalette: AppColorPalette = AppColorPalette.ARTISAN_TEAL,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = resolveColorScheme(colorPalette, useDark)
    val view = LocalView.current

    if (!view.isInEditMode) {
        LaunchedEffect(useDark, view) {
            val activity = view.context.findActivity()
            if (activity is ComponentActivity) {
                val barStyle = if (useDark) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                }
                activity.enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
            }
        }
        SideEffect {
            val activity = view.context.findActivity() ?: return@SideEffect
            WindowCompat.getInsetsController(activity.window, view).apply {
                isAppearanceLightStatusBars = !useDark
                isAppearanceLightNavigationBars = !useDark
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = CrochetTypography,
        shapes = CrochetShapes,
        content = content
    )
}
