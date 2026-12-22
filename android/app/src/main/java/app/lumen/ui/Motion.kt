package app.lumen.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

/**
 * The motion language of the app: durations in milliseconds and four curves. The same values are CSS variables in
 * src/styles.css (`--motion-*`, `--ease-*`); motion-tokens.test.ts keeps the two in step.
 *
 * Motion confirms an action or explains a change. It never delays saving or navigation and never changes a stored value.
 * Compose follows the system animation scale (Remove animations finishes every animation at once), so nothing here
 * multiplies durations itself.
 */
internal object LumenMotion {
    const val Press = 85
    const val Release = 130
    const val Selection = 160
    const val Color = 160
    const val Focus = 160
    const val Tab = 180
    const val Content = 200
    const val Screen = 220
    const val Insert = 240
    const val Amount = 220
    const val SheetEnter = 260
    const val SheetExit = 200
    const val Progress = 360

    /** How far the visual layer of a control shrinks while it is pressed. The touch target does not change. */
    const val PrimaryPressScale = 0.985f
    const val IconPressScale = 0.96f
    const val FabPressScale = 0.965f

    val Standard = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val Enter = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
    val Exit = CubicBezierEasing(0.4f, 0f, 1f, 1f)
    val Emphasized = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
}

/**
 * Press feedback: the visual layer scales down a little while the control is pressed and eases back on release.
 * [interactionSource] must be the one the clickable uses. A control that is not [enabled] does not move.
 */
@Composable
internal fun Modifier.lumenPressFeedback(
    interactionSource: InteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = LumenMotion.PrimaryPressScale,
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale = animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = tween(durationMillis = if (pressed) LumenMotion.Press else LumenMotion.Release, easing = LumenMotion.Standard),
        label = "LumenPressScale",
    )
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}
