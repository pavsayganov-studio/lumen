package app.lumen.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.unit.dp

/** Shared sizes. One place, so screens, cards and controls stay in step. */
internal object Dimens {
    val screen = 20.dp
    val card = 22.dp
    val control = 16.dp
    val touch = 48.dp

    /** The space between the fields of a form, and between a form's title and its first field. */
    val gap = 12.dp

    /** The floating Add button. */
    val fab = 56.dp

    /** Room kept at the end of a scrolling section screen, so the Add button never covers the last row. */
    val fabClearance = fab + screen + screen

    /** Padding of a section screen's list: the screen margin, and the Add button's room at the bottom. */
    val sectionPadding = PaddingValues(start = screen, top = screen, end = screen, bottom = fabClearance)
}
