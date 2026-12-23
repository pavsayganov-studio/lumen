package app.lumen.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.lumen.R
import app.lumen.data.Tab

internal fun Tab.screen(): Screen = when (this) {
    Tab.Home -> Screen.Home
    Tab.Projects -> Screen.Projects
    Tab.Assets -> Screen.Assets
    Tab.Settings -> Screen.Settings
}

private fun Tab.icon(): Int = when (this) {
    Tab.Home -> R.drawable.ic_nav_home
    Tab.Projects -> R.drawable.ic_nav_projects
    Tab.Assets -> R.drawable.ic_nav_assets
    Tab.Settings -> R.drawable.ic_nav_settings
}

internal fun Tab.label(): Int = when (this) {
    Tab.Home -> R.string.nav_home
    Tab.Projects -> R.string.nav_projects
    Tab.Assets -> R.string.nav_assets
    Tab.Settings -> R.string.nav_settings
}

/** The bottom bar: [tabs], already in order and without the ones switched off. It is on every screen, the editors included. [selected] is null while Add is open. */
@Composable
internal fun BottomBar(selected: Screen?, tabs: List<Tab>, backdrop: Backdrop, modifier: Modifier = Modifier, onSelect: (Screen) -> Unit) {
    val p = palette
    val colors = NavigationBarItemDefaults.colors(
        selectedIconColor = p.accent,
        selectedTextColor = p.accent,
        indicatorColor = p.selected,
        unselectedIconColor = p.muted,
        unselectedTextColor = p.muted,
    )
    val shape = RoundedCornerShape(28.dp)
    NavigationBar(
        modifier = modifier
            .padding(horizontal = Space.s, vertical = Space.xs)
            .frostedGlass(backdrop, shape, tint = p.surface.copy(alpha = 0.64f), fallback = p.surface.copy(alpha = 0.96f))
            .border(1.dp, p.divider, shape),
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
        windowInsets = WindowInsets(0, 0, 0, 0),
    ) {
        tabs.forEach { tab ->
            NavigationBarItem(
                selected = selected == tab.screen(),
                onClick = { onSelect(tab.screen()) },
                icon = { Icon(painterResource(tab.icon()), null) },
                label = { Text(stringResource(tab.label())) },
                colors = colors,
            )
        }
    }
}

/** The round accent Add button that floats in the lower-right corner of the section screens. */
@Composable
internal fun AddButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = palette
    val label = stringResource(R.string.nav_add)
    val source = remember { MutableInteractionSource() }
    Box(
        modifier
            .size(Dimens.fab)
            .lumenPressFeedback(source, pressedScale = LumenMotion.FabPressScale)
            .shadow(10.dp, CircleShape, ambientColor = p.accent, spotColor = p.accent)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(p.accentFrom, p.accentTo)))
            .clickable(interactionSource = source, indication = LocalIndication.current, onClickLabel = label, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(R.drawable.ic_nav_add), label, tint = p.onAccent, modifier = Modifier.size(28.dp))
    }
}
