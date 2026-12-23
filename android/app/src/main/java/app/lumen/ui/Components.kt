package app.lumen.ui

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lumen.R
import app.lumen.data.Currency
import app.lumen.data.displaySign
import app.lumen.data.formatMoney

private val glyphCheck = Paint()
private val signs = Currency.entries.associateWith { it.displaySign(glyphCheck::hasGlyph) }

/** The official sign, or the ISO code on a phone whose font lacks a glyph of it (the Kyrgyz som sign is new). Checked per character, see [displaySign]. */
internal fun Currency.sign(): String = signs.getValue(this)

/** Amount in the currency of the surrounding screen (see [WithCurrency]). */
@Composable
internal fun money(value: Double, digits: Int? = null): String = money(value, LocalCurrency.current, digits)

/** Amount in [currency]. */
internal fun money(value: Double, currency: Currency, digits: Int? = null): String =
    if (digits == null) formatMoney(value, currency, symbol = currency.sign()) else formatMoney(value, currency, digits, currency.sign())

@Composable
internal fun categoryName(id: String): String {
    val builtIn = when (id) {
        "Housing" -> R.string.cat_housing
        "Savings" -> R.string.cat_savings
        "Transportation" -> R.string.cat_transport
        "Food & Drink" -> R.string.cat_food
        "Shopping" -> R.string.cat_shopping
        "Entertainment" -> R.string.cat_fun
        "Health" -> R.string.cat_health
        else -> null
    }
    // A built-in category the person renamed has an entry with the new name; one never renamed has an empty name.
    val saved = LocalCategories.current.firstOrNull { it.id == id }?.name?.takeIf { it.isNotBlank() }
    return saved ?: if (builtIn != null) stringResource(builtIn) else id
}

@Composable
internal fun Heading(text: String, size: TextUnit, modifier: Modifier = Modifier) {
    Text(text, color = palette.ink, fontSize = size, fontWeight = FontWeight.SemiBold, modifier = modifier)
}

/** The one big figure of a screen: tabular numerals, so digits do not shift as the amount changes. */
@Composable
internal fun HeroAmount(text: String, modifier: Modifier = Modifier, size: TextUnit = FinancialHeroStyle.fontSize) {
    Text(text, color = palette.ink, style = FinancialHeroStyle.copy(fontSize = size), textAlign = TextAlign.Center, modifier = modifier)
}

/** "Close" with a full-size touch target. */
@Composable
internal fun CloseLink(onClose: () -> Unit) {
    Box(
        Modifier.heightIn(min = Dimens.touch).clickable(onClick = onClose),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(stringResource(R.string.close), color = palette.accent)
    }
}

/** One line item. The title takes the leftover width and truncates, so it never runs into the amount. */
@Composable
internal fun TxRow(
    title: String,
    amount: String,
    subtitle: String? = null,
    titleColor: Color = palette.ink,
    amountColor: Color = palette.ink,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = titleColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Text(subtitle, color = palette.muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(amount, style = FinancialAmountStyle, color = amountColor, maxLines = 1)
        trailing()
    }
}

/** A caption over a figure. [dot] puts a small colored dot before the caption: the key of a chart. A tap target is at least 48dp. */
@Composable
internal fun Stat(label: String, value: String, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, dot: Color? = null) {
    val tap = if (onClick != null) Modifier.heightIn(min = Dimens.touch).clickable(onClick = onClick) else Modifier
    Column(modifier.then(tap), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (dot != null) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(dot))
                Spacer(Modifier.width(6.dp))
            }
            Text(label, color = palette.muted, fontSize = 13.sp, maxLines = 1)
        }
        Text(value, style = FinancialAmountStyle.copy(fontWeight = FontWeight.SemiBold), color = palette.ink, maxLines = 1)
    }
}

/** A tappable card that asks for the next step. */
@Composable
internal fun PromptCard(title: String, hint: String, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .clip(RoundedCornerShape(Dimens.card))
            .background(palette.surface)
            .clickable(onClick = onClick)
            .padding(14.dp),
    ) {
        Text(title, color = palette.ink, fontWeight = FontWeight.SemiBold)
        Text(hint, color = palette.muted, fontSize = 13.sp)
    }
}

/** One option of an exclusive choice. */
@Composable
internal fun Choice(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val fade = tween<Color>(LumenMotion.Selection, easing = LumenMotion.Standard)
    val fill by animateColorAsState(if (selected) palette.accent else palette.interactive, fade, label = "ChoiceFill")
    val labelColor by animateColorAsState(if (selected) palette.onAccent else palette.ink, fade, label = "ChoiceLabel")
    Box(
        modifier
            .heightIn(min = Dimens.touch)
            .clip(RoundedCornerShape(Dimens.control))
            .background(fill)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = labelColor,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * The month at a glance: the used share of the budget as an arc from 12 o'clock and, inside it, the one figure that matters.
 * Over budget the arc is full in the danger color and the words say so, so color is never the only sign. The ring follows the
 * screen width, and the figure gets smaller instead of crossing it.
 */
@Composable
internal fun BudgetRing(
    fraction: Double,
    amount: String,
    slot: String,
    label: String = stringResource(R.string.left_to_spend),
    over: Boolean = false,
    note: String? = null,
) {
    val p = palette
    val target = fraction.coerceIn(0.0, 1.0).toFloat()
    // The arc moves only after something the person did; a period or currency switch shows the new value at once.
    val arcShare = remember(slot) { Animatable(FinancialFeedback.ringFrom(slot, target)) }
    LaunchedEffect(slot, target) {
        FinancialFeedback.showRing(slot, target)
        if (FinancialFeedback.fresh()) {
            arcShare.animateTo(target, tween(LumenMotion.Progress, easing = LumenMotion.Emphasized))
        } else {
            arcShare.snapTo(target)
        }
    }
    BoxWithConstraints(Modifier.fillMaxWidth().padding(vertical = Space.m), contentAlignment = Alignment.Center) {
        val diameter = (maxWidth * 0.76f).coerceIn(216.dp, 268.dp)
        val room = diameter - 64.dp
        // A digit of the hero style is about 0.6 of its size wide, and the person's font scale counts.
        val heroSize = (room.value / (amount.length * 0.6f * LocalDensity.current.fontScale)).coerceIn(22f, 40f).sp
        Canvas(Modifier.size(diameter)) {
            val stroke = 16.dp.toPx()
            val arc = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(stroke / 2, stroke / 2)
            drawArc(p.track, 0f, 360f, false, topLeft, arc, style = Stroke(stroke))
            // Nothing at all for an empty ring: a round cap would leave a dot.
            if (arcShare.value > 0.001f) {
                drawArc(
                    brush = if (over) SolidColor(p.danger) else Brush.verticalGradient(listOf(p.accentFrom, p.accentTo)),
                    startAngle = -90f,
                    sweepAngle = 360f * arcShare.value,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arc,
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
            }
        }
        Column(Modifier.width(room), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, color = if (over) p.danger else p.muted, fontSize = 14.sp, textAlign = TextAlign.Center)
            HeroAmount(amount, Modifier.lumenAmountChange(slot, amount), heroSize)
            if (note != null) Text(note, color = p.muted, fontSize = 13.sp, textAlign = TextAlign.Center)
        }
    }
}

/**
 * Three rings, one inside the other, on the scale of the price (the full circle): the price outside, what is saved in the middle, what is paid
 * inside. Both fractions are 0 to 1; the price sits in the middle.
 */
@Composable
internal fun ProjectRings(savedShare: Double, paidShare: Double, price: String, description: String) {
    val p = palette
    Box(Modifier.fillMaxWidth().height(260.dp).semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(260.dp)) {
            val stroke = 14.dp.toPx()
            val step = stroke + 8.dp.toPx()
            fun ring(level: Int, fraction: Double, color: Color) {
                val inset = stroke / 2 + level * step
                val topLeft = Offset(inset, inset)
                val arc = Size(size.width - inset * 2, size.height - inset * 2)
                drawArc(color.copy(alpha = 0.2f), 0f, 360f, false, topLeft, arc, style = Stroke(stroke))
                if (fraction > 0) {
                    drawArc(color, -90f, 360f * fraction.coerceIn(0.0, 1.0).toFloat(), false, topLeft, arc, style = Stroke(stroke, cap = StrokeCap.Round))
                }
            }
            ring(0, 1.0, p.ink.copy(alpha = 0.5f))
            ring(1, savedShare, p.savings)
            ring(2, paidShare, p.accent)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Heading(price, 22.sp)
            Text(stringResource(R.string.price), color = p.muted, fontSize = 13.sp)
        }
    }
}

/** Scrollable page with a title. Section screens pass no close action; the bottom bar leaves them. */
@Composable
internal fun Detail(title: String, subtitle: String? = null, onClose: (() -> Unit)? = null, body: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Dimens.screen).padding(bottom = Dimens.barSpace)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onClose != null) {
                CloseLink(onClose)
                Spacer(Modifier.width(16.dp))
            }
            Column {
                Heading(title, 22.sp)
                if (subtitle != null) Text(subtitle, color = palette.muted, fontSize = 13.sp)
            }
        }
        Spacer(Modifier.height(20.dp))
        body()
        // A section screen (no close action) keeps the floating Add button off its last row.
        if (onClose == null) Spacer(Modifier.height(Dimens.fabClearance))
    }
}

@Composable
internal fun fieldColors(): androidx.compose.material3.TextFieldColors {
    val p = palette
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = p.ink,
        unfocusedTextColor = p.ink,
        focusedBorderColor = p.accent,
        unfocusedBorderColor = p.controlOutline,
        focusedLabelColor = p.accent,
        unfocusedLabelColor = p.muted,
        cursorColor = p.accent,
    )
}
