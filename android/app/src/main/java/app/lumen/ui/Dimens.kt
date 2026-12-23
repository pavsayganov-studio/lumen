package app.lumen.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.unit.dp

/** The 4-point spacing scale. Sizes below are built from it; new spacing picks a step instead of a literal. */
internal object Space {
    val xxs = 4.dp
    val xs = 8.dp
    val s = 12.dp
    val m = 16.dp
    val l = 20.dp
    val xl = 24.dp
    val xxl = 32.dp
    val xxxl = 40.dp
}

/** Shared sizes. One place, so screens, cards and controls stay in step. */
internal object Dimens {
    val screen = Space.l
    val card = 22.dp
    val control = 16.dp
    val touch = 48.dp

    /** The space between the fields of a form, and between a form's title and its first field. */
    val gap = Space.s

    /** The floating Add button. */
    val fab = 56.dp

    /** Room kept at the end of a scrolling section screen, so the Add button never covers the last row. */
    /** Room a scrolling screen leaves at its end for the floating bottom bar (80dp) and its margin. */
    val barSpace = 96.dp

    val fabClearance = fab + screen + screen + barSpace

    /** Padding of a section screen's list: the screen margin, and the Add button's room at the bottom. */
    val sectionPadding = PaddingValues(start = screen, top = screen, end = screen, bottom = fabClearance)
}
