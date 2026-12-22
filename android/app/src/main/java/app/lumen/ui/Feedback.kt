package app.lumen.ui

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/**
 * "The person just saved or deleted something": the only thing that lets money on screen move. Presentation state only, never
 * stored or backed up. It expires quickly, so opening the app, restoring a backup, or switching period or currency never animates.
 * The web twin is src/lib/feedback.ts.
 */
internal object FinancialFeedback {
    private const val WINDOW_MS = 1500L
    private var entity: String? = null
    private var at = -WINDOW_MS
    private val amounts = HashMap<String, String>()
    private val rings = HashMap<String, Float>()

    /** Call right after the data changed; [entityId] is the entry the action created, if it created one. */
    fun changed(entityId: String? = null) {
        entity = entityId
        at = SystemClock.elapsedRealtime()
    }

    fun fresh(): Boolean = SystemClock.elapsedRealtime() - at < WINDOW_MS

    fun isNewRow(id: String): Boolean = id == entity && fresh()

    /** True when [slot] last showed something else than [value] and a change has just happened. */
    fun amountChanged(slot: String, value: String): Boolean = fresh() && amounts[slot].let { it != null && it != value }

    fun showAmount(slot: String, value: String) {
        amounts[slot] = value
    }

    /** Where a ring starts: at what it showed before if a change has just happened, otherwise already at [target]. */
    fun ringFrom(slot: String, target: Float): Float = if (fresh()) rings[slot] ?: target else target

    fun showRing(slot: String, value: Float) {
        rings[slot] = value
    }
}

/** A row the person just created rises 8dp and fades in, once. Every other row is drawn as it is. */
@Composable
internal fun Modifier.lumenEntry(id: String): Modifier {
    val progress = remember(id) { Animatable(if (FinancialFeedback.isNewRow(id)) 0f else 1f) }
    LaunchedEffect(progress) { progress.animateTo(1f, tween(LumenMotion.Insert, easing = LumenMotion.Enter)) }
    return graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * 8.dp.toPx()
    }
}

/**
 * A short fade and rise when the amount in [slot] changes because of what the person did. The final text is there from the
 * first frame: no counting up, no intermediate amounts.
 */
@Composable
internal fun Modifier.lumenAmountChange(slot: String, value: String): Modifier {
    val progress = remember(slot, value) { Animatable(if (FinancialFeedback.amountChanged(slot, value)) 0f else 1f) }
    LaunchedEffect(progress) {
        FinancialFeedback.showAmount(slot, value)
        progress.animateTo(1f, tween(LumenMotion.Amount, easing = LumenMotion.Enter))
    }
    return graphicsLayer {
        alpha = 0.35f + 0.65f * progress.value
        translationY = (1f - progress.value) * 4.dp.toPx()
    }
}
