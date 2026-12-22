package app.lumen.ui

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Money is set in tabular, lining numerals (`tnum, lnum`): every digit is as wide as the next, so amounts line up in a list
 * and do not shift as they change. Use these for amounts instead of a plain Text.
 */
internal val FinancialAmountStyle = TextStyle(
    fontSize = 17.sp,
    fontWeight = FontWeight.Medium,
    letterSpacing = (-0.15).sp,
    fontFeatureSettings = "tnum, lnum",
)

/** The one big figure of a screen (Home ring, balance, asset total). */
internal val FinancialHeroStyle = TextStyle(
    fontSize = 40.sp,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = (-0.8).sp,
    fontFeatureSettings = "tnum, lnum",
)
