package com.pearl.controller.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pearl.controller.shared.audio.BALANCE_DB_LIMIT
import com.pearl.controller.shared.audio.snapVolDb
import com.pearl.controller.shared.audio.volDbToPct
import com.pearl.controller.shared.audio.volPctToDb
import com.pearl.controller.ui.AppActions
import com.pearl.controller.ui.AppUiState
import com.pearl.controller.ui.components.BipolarSlider
import com.pearl.controller.ui.components.CardGroup
import com.pearl.controller.ui.components.GroupRow
import com.pearl.controller.ui.components.ScreenTitle
import com.pearl.controller.ui.components.SectionLabel
import com.pearl.controller.ui.components.doubleTapToReset
import com.pearl.controller.ui.theme.Sp
import kotlin.math.roundToInt

// Display strings only. The index is the wire value, so the order must not change.
private val filterOptions = arrayOf(
    "Fast roll-off, linear phase",
    "Fast roll-off, phase compensated",
    "Slow roll-off, linear phase",
    "Slow roll-off, phase compensated",
    "Non-oversampling (NOS)",
)
private val gainOptions = arrayOf("Low", "High")
private val ampOptions = arrayOf("Class H", "Class AB")

private const val MIC_GAIN_DB_LIMIT = 15f

/** Negative favours the left channel — verified by ear against the device. */
private fun balanceLabel(value: Float): String = when {
    value == 0f -> "Centered"
    value < 0f -> "L %.1f dB".format(-value)
    else -> "R %.1f dB".format(value)
}

@Composable
fun SettingsScreen(state: AppUiState, actions: AppActions) {
    val volumePercent by state.volumePercent.collectAsState()
    val balanceValue by state.balanceValue.collectAsState()
    val filterIndex by state.filterIndex.collectAsState()
    val gainModeIndex by state.gainModeIndex.collectAsState()
    val ampTopoIndex by state.ampTopoIndex.collectAsState()
    val micGainDb by state.micGainDb.collectAsState()
    val isSyncing by state.isSyncing.collectAsState()

    // Local drag state prevents polling-driven slider snaps while user is interacting
    var volDragging by remember { mutableStateOf(false) }
    var localVol by remember(volumePercent) { mutableStateOf(volumePercent) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Sp.l)
            .padding(bottom = Sp.l),
    ) {
        ScreenTitle("Settings")

        SectionLabel("Output")
        CardGroup {
            item {
                val shownVol = if (volDragging) localVol else volumePercent
                SliderBlock(
                    label = "Master volume",
                    value = "%+.1f dB".format(volPctToDb(shownVol)),
                ) {
                    Slider(
                        value = shownVol,
                        onValueChange = { v ->
                            if (!isSyncing) {
                                if (!volDragging) {
                                    volDragging = true
                                    actions.onVolumeStartDragging()
                                }
                                // Snap on the dB scale, where the step is meaningful, rather than on
                                // the percentage. Not via `steps`, which would draw 25 tick dots.
                                val snapped = volDbToPct(snapVolDb(volPctToDb(v))).coerceIn(0f, 100f)
                                localVol = snapped
                                actions.onVolumeChange(snapped)
                            }
                        },
                        onValueChangeFinished = {
                            volDragging = false
                            actions.onVolumeStopDragging()
                        },
                        valueRange = 0f..100f,
                        enabled = !isSyncing,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            item {
                SliderBlock(
                    label = "Channel balance",
                    value = balanceLabel(balanceValue),
                    caption = "Double-tap to center",
                ) {
                    BipolarSlider(
                        value = balanceValue,
                        onValueChange = { raw ->
                            val snapped = raw.roundToInt()
                                .coerceIn(-BALANCE_DB_LIMIT, BALANCE_DB_LIMIT)
                                .toFloat()
                            actions.onBalanceChange(snapped)
                        },
                        valueRange = -BALANCE_DB_LIMIT.toFloat()..BALANCE_DB_LIMIT.toFloat(),
                        enabled = !isSyncing,
                        modifier = Modifier.doubleTapToReset(enabled = !isSyncing) {
                            actions.onBalanceChange(0f)
                        },
                    )
                }
            }
        }

        SectionLabel("DAC")
        CardGroup {
            item {
                ChoiceRow(
                    label = "Digital filter",
                    options = filterOptions,
                    selectedIndex = filterIndex,
                    enabled = !isSyncing,
                    onSelected = actions.onFilterSelected,
                )
            }
            item {
                ChoiceRow(
                    label = "Gain mode",
                    options = gainOptions,
                    selectedIndex = gainModeIndex,
                    enabled = !isSyncing,
                    onSelected = actions.onGainModeSelected,
                )
            }
            item {
                ChoiceRow(
                    label = "Amp class",
                    options = ampOptions,
                    selectedIndex = ampTopoIndex,
                    enabled = !isSyncing,
                    onSelected = actions.onAmpTopoSelected,
                )
            }
        }

        SectionLabel("Microphone")
        CardGroup {
            item {
                SliderBlock(label = "Gain", value = "%+.1f dB".format(micGainDb)) {
                    BipolarSlider(
                        value = micGainDb,
                        onValueChange = { actions.onMicGainChange(it) },
                        valueRange = -MIC_GAIN_DB_LIMIT..MIC_GAIN_DB_LIMIT,
                        enabled = !isSyncing,
                    )
                }
            }
        }
    }
}

@Composable
private fun SliderBlock(
    label: String,
    value: String,
    caption: String? = null,
    slider: @Composable () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(start = Sp.l, end = Sp.l, top = Sp.m, bottom = Sp.xs)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = label, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
            Text(
                text = value,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        if (caption != null) {
            Text(text = caption, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        slider()
    }
}

@Composable
private fun ChoiceRow(
    label: String,
    options: Array<String>,
    selectedIndex: Int,
    enabled: Boolean,
    onSelected: (Int) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        GroupRow(
            title = label,
            subtitle = options.getOrElse(selectedIndex) { "" },
            onClick = { expanded = true },
            enabled = enabled,
            trailing = {
                Icon(
                    imageVector = Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            },
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            options.forEachIndexed { index, option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    trailingIcon = if (index == selectedIndex) {
                        { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    } else {
                        null
                    },
                    onClick = {
                        expanded = false
                        onSelected(index)
                    },
                )
            }
        }
    }
}
