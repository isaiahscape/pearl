package com.pearl.controller.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pearl.controller.ui.theme.PearlColors
import com.pearl.controller.ui.theme.Sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class BarDestination(val route: String, val label: String, val icon: ImageVector)

val FloatingBarHeight = 52.dp
const val FloatingBarScrimAlpha = 0.36f

private val PanelSpring = spring<Float>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = 460f,
    visibilityThreshold = 0.001f,
)

@Stable
class FloatingBarState internal constructor(private val scope: CoroutineScope) {
    private val progress = Animatable(0f)
    internal var menuHeightPx = 0f

    val expansion: Float get() = progress.value
    val isOpen: Boolean get() = progress.targetValue > 0.5f

    fun open() = settle(1f)
    fun close() = settle(0f)
    fun toggle() = settle(if (isOpen) 0f else 1f)

    internal fun dragBy(deltaPx: Float) {
        if (menuHeightPx <= 0f) return
        val next = (progress.value - deltaPx / menuHeightPx).coerceIn(0f, 1f)
        scope.launch { progress.snapTo(next) }
    }

    internal fun release(velocityPx: Float, flingThresholdPx: Float) {
        val target = when {
            velocityPx < -flingThresholdPx -> 1f
            velocityPx > flingThresholdPx -> 0f
            progress.value > 0.5f -> 1f
            else -> 0f
        }
        settle(target, -velocityPx / menuHeightPx.coerceAtLeast(1f))
    }

    private fun settle(target: Float, velocity: Float = 0f) {
        scope.launch { progress.animateTo(target, PanelSpring, initialVelocity = velocity) }
    }
}

@Composable
fun rememberFloatingBarState(): FloatingBarState {
    val scope = rememberCoroutineScope()
    return remember { FloatingBarState(scope) }
}

@Composable
fun FloatingBar(
    state: FloatingBarState,
    destinations: List<BarDestination>,
    current: BarDestination,
    onSelect: (BarDestination) -> Unit,
    canGoBack: Boolean,
    onBack: () -> Unit,
    shortcutIcon: ImageVector,
    shortcutDescription: String,
    shortcutTint: Color,
    shortcutEnabled: Boolean,
    onShortcut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val flingThresholdPx = with(LocalDensity.current) { 125.dp.toPx() }
    val dragState = rememberDraggableState { delta -> state.dragBy(delta) }
    val drag = Modifier.draggable(
        state = dragState,
        orientation = Orientation.Vertical,
        onDragStopped = { velocity -> state.release(velocity, flingThresholdPx) },
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                shape = RoundedCornerShape((FloatingBarHeight / 2) - 8.dp * state.expansion)
                clip = true
            }
            .background(PearlColors.Control),
    ) {
        Layout(
            content = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = ((state.expansion - 0.08f) / 0.62f).coerceIn(0f, 1f) },
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(Sp.l).then(drag),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            Modifier
                                .size(width = 28.dp, height = 3.dp)
                                .background(PearlColors.TextMuted, RoundedCornerShape(50)),
                        )
                    }
                    DestinationGrid(
                        destinations = destinations,
                        currentRoute = current.route,
                        onSelect = onSelect,
                        modifier = Modifier.padding(start = Sp.s, end = Sp.s, bottom = Sp.xs),
                    )
                }
            },
            modifier = Modifier.clipToBounds(),
        ) { measurables, constraints ->
            val menu = measurables.single().measure(constraints.copy(minHeight = 0))
            state.menuHeightPx = menu.height.toFloat()
            val revealed = (menu.height * state.expansion).roundToInt()
            layout(menu.width, revealed) {
                if (revealed > 0) menu.placeRelative(0, 0)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().height(FloatingBarHeight).then(drag),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val backAvailable = state.isOpen || canGoBack
            val backProgress by animateFloatAsState(
                targetValue = if (backAvailable) 1f else 0f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            )
            DockButton(
                onClick = { if (state.isOpen) state.close() else onBack() },
                enabled = backAvailable,
                modifier = Modifier.width(56.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = if (state.isOpen) "Close menu" else "Back",
                    tint = PearlColors.Text,
                    modifier = Modifier.size(21.dp).graphicsLayer {
                        alpha = 0.38f + 0.62f * backProgress
                        val scale = 0.9f + 0.1f * backProgress
                        scaleX = scale
                        scaleY = scale
                    },
                )
            }
            DockButton(
                onClick = state::toggle,
                modifier = Modifier.weight(1f),
            ) {
                Icon(current.icon, contentDescription = null, tint = PearlColors.Text, modifier = Modifier.size(19.dp))
                Text(
                    text = current.label,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = PearlColors.Text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false).padding(horizontal = Sp.s),
                )
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowUp,
                    contentDescription = if (state.isOpen) "Close menu" else "Open menu",
                    tint = PearlColors.Text,
                    modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = state.expansion * 180f },
                )
            }
            DockButton(
                onClick = onShortcut,
                enabled = shortcutEnabled,
                modifier = Modifier.width(56.dp),
            ) {
                Icon(shortcutIcon, contentDescription = shortcutDescription, tint = shortcutTint, modifier = Modifier.size(21.dp))
            }
        }
    }
}

@Composable
private fun DestinationGrid(
    destinations: List<BarDestination>,
    currentRoute: String,
    onSelect: (BarDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Sp.xs)) {
        destinations.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(Sp.xs)) {
                row.forEach { destination ->
                    DestinationTile(
                        destination = destination,
                        selected = destination.route == currentRoute,
                        onClick = { onSelect(destination) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DestinationTile(
    destination: BarDestination,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
    )
    val content = if (selected) PearlColors.Background else PearlColors.Text
    val container = if (selected) PearlColors.Text else lerp(PearlColors.Control, PearlColors.Text, 0.06f)
    val resting = if (selected) 28f else 16f

    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .graphicsLayer {
                shape = RoundedCornerShape((resting + (12f - resting) * press).dp)
                clip = true
            }
            .background(lerp(container, content, 0.04f * press))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(start = Sp.m, end = Sp.xs, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Sp.s),
    ) {
        Icon(destination.icon, contentDescription = null, tint = content, modifier = Modifier.size(20.dp))
        Text(destination.label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = content)
    }
}

@Composable
private fun DockButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = if (pressed) tween(90) else tween(220),
    )
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.graphicsLayer {
                val scale = 1f - 0.05f * press
                scaleX = scale
                scaleY = scale
                alpha = 1f - 0.22f * press
            },
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}
