package app.lumen.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import app.lumen.data.Category
import app.lumen.data.Currency

/**
 * The semantic colors of the app, one set per theme. Screens read these, never a hex value or ink-at-some-alpha.
 * The same names and values live in src/styles.css; design-tokens.test.ts keeps the two in step.
 */
internal class Palette(
    val bg: Color,
    val ink: Color,
    /** Secondary text and inactive icons. */
    val muted: Color,
    val accent: Color,
    /** Ends of the accent gradient: budget ring, progress bars, Add button. */
    val accentFrom: Color,
    val accentTo: Color,
    val onAccent: Color,
    val good: Color,
    val danger: Color,
    /** Level 1: cards. */
    val surface: Color,
    /** Level 2: menus and anything floating one step above a card. */
    val raised: Color,
    /** Level 2: a tappable value (date, currency menu, unselected chip). */
    val interactive: Color,
    /** The selected destination or option. */
    val selected: Color,
    /** A hairline between groups. Decorative: never the only boundary of a control. */
    val divider: Color,
    /** The edge of an input: at least 3:1 against the background. */
    val controlOutline: Color,
    /** The empty part of a ring or progress bar. */
    val track: Color,
    val disabledSurface: Color,
    val disabledContent: Color,
    /** The orange of saving: the Savings category and the saved ring of a project. */
    val savings: Color,
)

internal val DarkPalette = Palette(
    bg = Color(0xFF080D14),
    ink = Color(0xFFF2F5F8),
    muted = Color(0xFFA8B3C1),
    accent = Color(0xFF50D2F5),
    accentFrom = Color(0xFF7AF0FF),
    accentTo = Color(0xFF1AA4FF),
    onAccent = Color(0xFF08212B),
    good = Color(0xFF48C99A),
    danger = Color(0xFFFF788A),
    surface = Color(0xFF101720),
    raised = Color(0xFF171F2B),
    interactive = Color(0xFF1C2735),
    selected = Color(0xFF153345),
    divider = Color(0xFF25303D),
    controlOutline = Color(0xFF7C8BA0),
    track = Color(0xFF25303D),
    disabledSurface = Color(0xFF1C2735),
    disabledContent = Color(0xFF6F7C8E),
    savings = Color(0xFFF4A261),
)

/** Light uses Cloud Dancer, never pure white. */
internal val LightPalette = Palette(
    bg = Color(0xFFF0EEE9),
    ink = Color(0xFF191E26),
    muted = Color(0xFF505C6B),
    accent = Color(0xFF087493),
    accentFrom = Color(0xFF0E8AAE),
    accentTo = Color(0xFF087493),
    onAccent = Color(0xFFF7F5F0),
    good = Color(0xFF08734F),
    danger = Color(0xFFB8293F),
    surface = Color(0xFFF7F5F0),
    raised = Color(0xFFFCFAF6),
    interactive = Color(0xFFE9E7E1),
    selected = Color(0xFFDCECF0),
    divider = Color(0xFFE0DDD5),
    controlOutline = Color(0xFF7A8392),
    track = Color(0xFFDFDDD6),
    disabledSurface = Color(0xFFE9E7E1),
    disabledContent = Color(0xFF8A929E),
    savings = Color(0xFFA84D13),
)

private val LocalPalette = staticCompositionLocalOf { DarkPalette }

/** The currency of the amounts being shown; the app's main currency until a screen says otherwise. Never converts values. */
internal val LocalCurrency = staticCompositionLocalOf { Currency.EUR }

/** The categories the person created. Built-in ones need no entry here. */
internal val LocalCategories = staticCompositionLocalOf<List<Category>> { emptyList() }

internal val palette: Palette
    @Composable @ReadOnlyComposable get() = LocalPalette.current

/** Amounts inside [content] are shown in [currency]. */
@Composable
internal fun WithCurrency(currency: Currency, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalCurrency provides currency, content = content)
}

@Composable
internal fun LumenTheme(dark: Boolean, currency: Currency, categories: List<Category>, content: @Composable () -> Unit) {
    val p = if (dark) DarkPalette else LightPalette
    val scheme = if (dark) {
        darkColorScheme(primary = p.accent, onPrimary = p.onAccent, background = p.bg, onBackground = p.ink, surface = p.bg, onSurface = p.ink, onSurfaceVariant = p.muted)
    } else {
        lightColorScheme(primary = p.accent, onPrimary = p.onAccent, background = p.bg, onBackground = p.ink, surface = p.bg, onSurface = p.ink, onSurfaceVariant = p.muted)
    }
    CompositionLocalProvider(LocalPalette provides p, LocalCurrency provides currency, LocalCategories provides categories) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

@Composable
internal fun categoryColor(category: String): Color {
    // A color the person picked wins; 0 marks a built-in that was only renamed or deleted.
    val picked = LocalCategories.current.firstOrNull { it.id == category }?.color ?: 0L
    return if (picked != 0L) Color(picked) else builtInColor(category)
}

@Composable
private fun builtInColor(category: String): Color = when (category) {
    "Housing" -> Color(0xFF2EE6C7)
    "Savings" -> palette.savings
    "Transportation" -> Color(0xFF4C8DFF)
    "Food & Drink" -> Color(0xFFE15CF0)
    "Entertainment" -> Color(0xFFF6C445)
    "Health" -> Color(0xFF34D399)
    "Shopping" -> Color(0xFF8B7CFF)
    else -> Color(0xFF8B7CFF)
}
