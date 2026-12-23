package app.lumen.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lumen.R
import app.lumen.data.CATEGORY_SWATCHES

/** Spoken names of [CATEGORY_SWATCHES], in the same order. */
private val SWATCH_NAMES = listOf(
    R.string.color_red, R.string.color_orange, R.string.color_yellow, R.string.color_lime,
    R.string.color_green, R.string.color_teal, R.string.color_sky, R.string.color_blue,
    R.string.color_violet, R.string.color_magenta, R.string.color_pink, R.string.color_brown,
)

/** Twelve colors, four to a row. The chosen one is larger and ringed, so it does not depend on seeing the color. */
@Composable
internal fun ColorPicker(selected: Long, onSelect: (Long) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.color), color = palette.muted, fontSize = 13.sp)
        CATEGORY_SWATCHES.indices.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                row.forEach { index ->
                    val swatch = CATEGORY_SWATCHES[index]
                    val chosen = swatch == selected
                    val name = stringResource(SWATCH_NAMES[index])
                    val ring = if (chosen) Modifier.border(3.dp, palette.ink, CircleShape).padding(6.dp) else Modifier
                    Box(
                        Modifier
                            .size(Dimens.touch)
                            .clip(CircleShape)
                            .selectable(chosen, role = Role.RadioButton) { onSelect(swatch) }
                            .semantics { contentDescription = name },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(Modifier.size(if (chosen) 40.dp else 28.dp).then(ring).clip(CircleShape).background(Color(swatch)))
                    }
                }
            }
        }
    }
}
