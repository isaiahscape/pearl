package com.pearl.controller.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.UsbOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.pearl.controller.ui.components.BarDestination
import com.pearl.controller.ui.components.ConnectionStatus
import com.pearl.controller.ui.components.FloatingBar
import com.pearl.controller.ui.components.FloatingBarHeight
import com.pearl.controller.ui.components.FloatingBarScrimAlpha
import com.pearl.controller.ui.components.PearlTopBar
import com.pearl.controller.ui.components.ProfileSheet
import com.pearl.controller.ui.components.rememberFloatingBarState
import com.pearl.controller.ui.screens.DeviceScreen
import com.pearl.controller.ui.screens.EqScreen
import com.pearl.controller.ui.screens.PresetsScreen
import com.pearl.controller.ui.screens.SettingsScreen
import com.pearl.controller.ui.theme.PearlColors
import com.pearl.controller.ui.theme.Sp
import kotlinx.coroutines.launch

private val destinations = listOf(
    BarDestination(ROUTE_SETTINGS, "Settings", Icons.Filled.Settings),
    BarDestination(ROUTE_EQ, "PEQ", Icons.Filled.Equalizer),
    BarDestination(ROUTE_PRESETS, "Presets", Icons.Filled.LibraryMusic),
    BarDestination(ROUTE_DEVICE, "Device", Icons.Filled.Memory),
)

private const val SWITCH_MS = 340
private val SwitchEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
private const val MAX_HISTORY = 16

@Composable
fun MainScreen(state: AppUiState, actions: AppActions) {
    val isConnected by state.isConnected.collectAsState()
    val isConnecting by state.isConnecting.collectAsState()
    val profile by state.profile.collectAsState()
    var editingProfile by rememberSaveable { mutableStateOf(false) }

    var currentRoute by rememberSaveable { mutableStateOf(ROUTE_SETTINGS) }
    var previousRoute by remember { mutableStateOf<String?>(null) }
    var returning by remember { mutableStateOf(false) }
    val history = remember { mutableStateListOf<String>() }
    val switch = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val bar = rememberFloatingBarState()

    fun switchTo(route: String, back: Boolean) {
        bar.close()
        if (route == currentRoute) return
        previousRoute = currentRoute
        returning = back
        currentRoute = route
        scope.launch {
            switch.snapTo(0f)
            switch.animateTo(1f, tween(SWITCH_MS, easing = SwitchEasing))
            previousRoute = null
        }
    }

    val navigate: (String) -> Unit = { route ->
        if (route != currentRoute) {
            history.add(currentRoute)
            if (history.size > MAX_HISTORY) history.removeAt(0)
        }
        switchTo(route, back = false)
    }
    val goBack: () -> Unit = {
        history.removeLastOrNull()?.let { switchTo(it, back = true) }
    }

    val travelPx = with(LocalDensity.current) { 40.dp.toPx() }
    val bottomInset = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom).asPaddingValues().calculateBottomPadding()

    Box(modifier = Modifier.fillMaxSize().background(PearlColors.Background)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .padding(bottom = bottomInset + FloatingBarHeight + Sp.m),
        ) {
            PearlTopBar(
                status = when {
                    isConnected -> ConnectionStatus.Connected
                    isConnecting -> ConnectionStatus.Connecting
                    else -> ConnectionStatus.Disconnected
                },
                profile = profile,
                onProfileClick = { bar.close(); editingProfile = true },
            )
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                destinations.forEach { destination ->
                    val route = destination.route
                    val isCurrent = route == currentRoute
                    val isPrevious = route == previousRoute
                    val leaving = if (returning) isPrevious else isCurrent
                    Box(
                        modifier = Modifier
                            .tabLayer(visible = isCurrent || isPrevious)
                            .zIndex(if (leaving) 1f else 0f)
                            .graphicsLayer {
                                if (!isCurrent && !isPrevious) return@graphicsLayer
                                val p = switch.value
                                transformOrigin = TransformOrigin(0.5f, 1f)
                                val moving = if (returning) isPrevious else isCurrent
                                if (moving) {
                                    val t = if (returning) 1f - p else p
                                    alpha = t
                                    val scale = 0.92f + 0.08f * t
                                    scaleX = scale
                                    scaleY = scale
                                    translationY = (1f - t) * travelPx
                                } else {
                                    alpha = if (returning) 0.88f + 0.12f * p else 1f - 0.12f * p
                                }
                            }
                            .background(PearlColors.Background),
                    ) {
                        when (route) {
                            ROUTE_SETTINGS -> SettingsScreen(state = state, actions = actions)
                            ROUTE_EQ -> EqScreen(state = state, actions = actions)
                            ROUTE_PRESETS -> PresetsScreen(state = state, actions = actions)
                            ROUTE_DEVICE -> DeviceScreen(state = state, actions = actions)
                        }
                    }
                }
            }
        }

        val scrimVisible by remember { derivedStateOf { bar.expansion > 0f } }
        if (scrimVisible) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = bar.expansion * FloatingBarScrimAlpha }
                    .background(Color.Black)
                    .clickable(interactionSource = null, indication = null, onClick = bar::close),
            )
        }

        FloatingBar(
            state = bar,
            destinations = destinations,
            current = destinations.first { it.route == currentRoute },
            onSelect = { navigate(it.route) },
            canGoBack = history.isNotEmpty(),
            onBack = goBack,
            shortcutIcon = if (isConnected) Icons.Filled.Usb else Icons.Filled.UsbOff,
            shortcutDescription = if (isConnected) "Device connected" else "Device disconnected",
            shortcutTint = if (isConnected) PearlColors.Positive else PearlColors.Negative,
            shortcutEnabled = currentRoute != ROUTE_DEVICE,
            onShortcut = { navigate(ROUTE_DEVICE) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                .padding(start = Sp.l, end = Sp.l, bottom = Sp.s)
                .widthIn(max = 440.dp)
                .fillMaxWidth(),
        )

        if (editingProfile) {
            ProfileSheet(
                profile = profile,
                onSave = {
                    actions.onProfileChanged(it)
                    editingProfile = false
                },
                onDismiss = { editingProfile = false },
            )
        }
    }
}

private fun Modifier.tabLayer(visible: Boolean): Modifier {
    val semanticsModifier = if (visible) Modifier else Modifier.clearAndSetSemantics { }
    return this
        .fillMaxSize()
        .layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            if (visible) {
                layout(placeable.width, placeable.height) {
                    placeable.place(0, 0)
                }
            } else {
                // Keep content composed/measured for warm state, but do not place it in layout.
                layout(0, 0) {}
            }
        }
        .then(semanticsModifier)
}
