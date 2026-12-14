package com.pearl.controller.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.UsbOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.pearl.controller.transport.protocol.BlackPearlProtocol
import com.pearl.controller.ui.AppActions
import com.pearl.controller.ui.AppUiState
import com.pearl.controller.ui.components.CardGroup
import com.pearl.controller.ui.components.GroupRow
import com.pearl.controller.ui.components.IconTile
import com.pearl.controller.ui.components.RoundIconButton
import com.pearl.controller.ui.components.ScreenTitle
import com.pearl.controller.ui.components.SectionLabel
import com.pearl.controller.ui.theme.PearlColors
import com.pearl.controller.ui.theme.Sp
import kotlinx.coroutines.delay
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

@Composable
fun DeviceScreen(state: AppUiState, actions: AppActions) {
    val isConnected by state.isConnected.collectAsState()
    val isSyncing by state.isSyncing.collectAsState()
    val firmwareVersion by state.firmwareVersion.collectAsState()
    val activeSlot by state.activeSlot.collectAsState()
    val lastSyncedAt by state.lastSyncedAt.collectAsState()

    var showFactoryResetDialog by remember { mutableStateOf(false) }

    // Only ticks while connected — this screen stays composed even when another tab is showing
    // (see Modifier.tabLayer), so an unconditional ticker would run forever for nothing.
    var now by remember { mutableStateOf(Clock.System.now().toEpochMilliseconds()) }
    LaunchedEffect(isConnected) {
        while (isConnected) {
            now = Clock.System.now().toEpochMilliseconds()
            delay(1000L)
        }
    }

    val firmwareUnknown = firmwareVersion == "unknown"
    val canAct = !isSyncing && isConnected

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Sp.l)
            .padding(bottom = Sp.l),
    ) {
        ScreenTitle("Device")

        CardGroup {
            item {
                GroupRow(
                    title = "Black Pearl",
                    subtitle = connectionStatusLine(isConnected, isSyncing, lastSyncedAt, now),
                    leading = {
                        IconTile(
                            icon = if (isConnected) Icons.Filled.Usb else Icons.Filled.UsbOff,
                            tint = if (isConnected) PearlColors.Positive else PearlColors.Negative,
                        )
                    },
                )
            }
        }

        SectionLabel("Details")
        CardGroup {
            item {
                Column(modifier = Modifier.padding(horizontal = Sp.l, vertical = Sp.xs)) {
                    InfoRow("Firmware", firmwareVersion, valueColor = if (firmwareUnknown) MaterialTheme.colorScheme.error else null)
                    InfoDivider()
                    InfoRow("Protocol profile", "CB")
                    InfoDivider()
                    InfoRow(
                        "Vendor / product ID",
                        "0x${BlackPearlProtocol.Device.VID.toString(16).uppercase()} / 0x${BlackPearlProtocol.Device.PID.toString(16).uppercase()}",
                    )
                    InfoDivider()
                    InfoRow("HID report ID", "0x${(BlackPearlProtocol.Device.REPORT_ID.toInt() and 0xFF).toString(16).uppercase()}")
                    InfoDivider()
                    InfoRow("Active slot", "0x${(activeSlot.toInt() and 0xFF).toString(16).uppercase()}")
                    InfoDivider()
                    InfoRow("EQ bands", BlackPearlProtocol.Frame.BAND_COUNT.toString())
                }
            }
            if (firmwareUnknown) {
                item {
                    Text(
                        text = "Version probe failed — balance channel mapping may be wrong.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = Sp.l, vertical = Sp.m),
                    )
                }
            }
        }

        SectionLabel("Diagnostics")
        CardGroup {
            item {
                GroupRow(
                    title = "Re-sync",
                    subtitle = "Re-read all settings from hardware",
                    onClick = actions.onResync,
                    enabled = canAct,
                    trailing = {
                        RoundIconButton(Icons.Filled.Refresh, contentDescription = "Re-sync", onClick = actions.onResync, enabled = canAct)
                    },
                )
            }
            item {
                GroupRow(
                    title = "Copy protocol log",
                    subtitle = "For a bug report",
                    onClick = actions.onCopyLog,
                    trailing = {
                        RoundIconButton(Icons.Filled.ContentCopy, contentDescription = "Copy log", onClick = actions.onCopyLog)
                    },
                )
            }
        }

        SectionLabel("Reset")
        CardGroup {
            item {
                GroupRow(
                    title = "Factory reset all settings",
                    subtitle = "Restores hardware defaults and the Flat EQ",
                    titleColor = MaterialTheme.colorScheme.error,
                    onClick = { showFactoryResetDialog = true },
                    enabled = isConnected,
                )
            }
        }
    }

    if (showFactoryResetDialog) {
        AlertDialog(
            onDismissRequest = { showFactoryResetDialog = false },
            title = { Text("Factory Reset") },
            text = { Text("Restore all hardware settings and load the Flat EQ profile?") },
            confirmButton = {
                TextButton(onClick = {
                    showFactoryResetDialog = false
                    actions.onFactoryReset()
                }) { Text("Reset", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showFactoryResetDialog = false }) { Text("Cancel") }
            },
        )
    }
}

private fun connectionStatusLine(isConnected: Boolean, isSyncing: Boolean, lastSyncedAt: Long?, now: Long): String = when {
    !isConnected -> "Disconnected"
    isSyncing -> "Syncing…"
    else -> "Connected · synced ${formatRelative(lastSyncedAt, now)}"
}

private fun formatRelative(lastSyncedAt: Long?, now: Long): String {
    if (lastSyncedAt == null) return "never"
    val deltaSeconds = ((now - lastSyncedAt).coerceAtLeast(0)) / 1000
    return when {
        deltaSeconds < 60 -> "$deltaSeconds s ago"
        deltaSeconds < 3600 -> "${deltaSeconds / 60} min ago"
        else -> {
            val dt = Instant.fromEpochMilliseconds(lastSyncedAt).toLocalDateTime(TimeZone.currentSystemDefault())
            "${dt.hour.toString().padStart(2, '0')}:${dt.minute.toString().padStart(2, '0')}"
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String, valueColor: Color? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Sp.m),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = valueColor ?: MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun InfoDivider() {
    HorizontalDivider(color = PearlColors.Divider)
}
