package app.meld.android.ui.screens

import androidx.compose.ui.res.stringResource
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import app.meld.android.R
import app.meld.android.ui.DockTab
import app.meld.android.ui.MeldAdaptiveLayout
import app.meld.android.ui.components.MeldOpeningDriver
import app.meld.android.ui.theme.MeldMotion
import app.meld.android.ui.theme.meldColors
import app.meld.android.ui.theme.rememberReduceMotion

private val MeldNavItems = listOf(
    Triple(DockTab.STUDIO, DockTab.STUDIO.labelRes, Icons.Default.GridView),
    Triple(DockTab.ALL_TOOLS, DockTab.ALL_TOOLS.labelRes, Icons.Default.Build),
    Triple(DockTab.SETTINGS, DockTab.SETTINGS.labelRes, Icons.Default.Tune)
)

@Composable
private fun MeldNavTabPill(
    tab: DockTab,
    label: String,
    icon: ImageVector,
    activeTab: DockTab,
    onSelectTab: (DockTab) -> Unit,
    minWidth: Dp,
    minHeight: Dp,
    horizontalPadding: Dp,
    cornerRadius: Dp,
    modifier: Modifier = Modifier
) {
    val colors = meldColors
    val haptic = LocalHapticFeedback.current
    val reduceMotion = rememberReduceMotion()
    val selected = tab == activeTab
    val pillBg by animateColorAsState(
        targetValue = if (selected) colors.dockSelectedBg else Color.Transparent,
        animationSpec = MeldMotion.snapSpring(),
        label = "dockPillBg"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (reduceMotion) 1f else if (selected) 1.06f else 1f,
        animationSpec = MeldMotion.popSpring(),
        label = "dockIconScale"
    )
    val shape = RoundedCornerShape(cornerRadius)

    Surface(
        modifier = modifier
            .clip(shape)
            .semantics {
                role = androidx.compose.ui.semantics.Role.Tab
                this.selected = selected
            }
            .clickable {
                if (tab != activeTab) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectTab(tab)
                }
            },
        shape = shape,
        color = pillBg
    ) {
        Column(
            modifier = Modifier
                .defaultMinSize(minWidth = minWidth, minHeight = minHeight)
                .padding(horizontal = horizontalPadding, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) colors.dockSelectedContent else colors.dockUnselectedContent,
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    }
            )
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = if (selected) colors.dockSelectedContent else colors.dockUnselectedContent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun MeldFloatingBottomDock(
    activeTab: DockTab,
    openingDriver: MeldOpeningDriver,
    onSelectTab: (DockTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = meldColors
    val density = LocalDensity.current
    val slide90Px = with(density) { 90.dp.toPx() }
    val dockT = if (!openingDriver.showOverlay) 1f else openingDriver.navDockAnim.value

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = dockT.coerceIn(0f, 1f)
                translationY = (1f - dockT) * slide90Px
            }
            .padding(horizontal = 20.dp, vertical = 14.dp),
        shape = CircleShape,
        color = colors.dockBg,
        border = BorderStroke(2.dp, colors.dockBorder),
        shadowElevation = 8.dp
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val narrowOrLarge = MeldAdaptiveLayout.isNarrowOrLargeFont(maxWidth.value, density.fontScale)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (narrowOrLarge) 6.dp else 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(if (narrowOrLarge) 4.dp else 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MeldNavItems.forEach { (tab, labelRes, icon) ->
                    MeldNavTabPill(
                        tab = tab,
                        label = stringResource(labelRes),
                        icon = icon,
                        activeTab = activeTab,
                        onSelectTab = onSelectTab,
                        minWidth = 0.dp,
                        minHeight = 52.dp,
                        horizontalPadding = if (narrowOrLarge) 6.dp else 12.dp,
                        cornerRadius = 999.dp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/**
 * Compact vertical navigation rail replacing [MeldFloatingBottomDock] on short landscape viewports
 * and medium/expanded tablet widths so content scrolls unobstructed without overlapping chrome.
 */
@Composable
fun MeldNavigationRail(
    activeTab: DockTab,
    openingDriver: MeldOpeningDriver,
    onSelectTab: (DockTab) -> Unit,
    compactHeight: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = meldColors
    val density = LocalDensity.current
    val slide90Px = with(density) { 90.dp.toPx() }
    val dockT = if (!openingDriver.showOverlay) 1f else openingDriver.navDockAnim.value

    Box(
        modifier = modifier
            .fillMaxHeight()
            .padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
        contentAlignment = if (compactHeight) Alignment.Center else Alignment.TopCenter
    ) {
        Surface(
            modifier = Modifier
                .graphicsLayer {
                    alpha = dockT.coerceIn(0f, 1f)
                    translationX = -(1f - dockT) * slide90Px
                },
            shape = RoundedCornerShape(28.dp),
            color = colors.dockBg,
            border = BorderStroke(2.dp, colors.dockBorder),
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MeldNavItems.forEach { (tab, labelRes, icon) ->
                    MeldNavTabPill(
                        tab = tab,
                        label = stringResource(labelRes),
                        icon = icon,
                        activeTab = activeTab,
                        onSelectTab = onSelectTab,
                        minWidth = 62.dp,
                        minHeight = 56.dp,
                        horizontalPadding = 10.dp,
                        cornerRadius = 20.dp
                    )
                }
            }
        }
    }
}

