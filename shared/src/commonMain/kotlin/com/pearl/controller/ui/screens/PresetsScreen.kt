package com.pearl.controller.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pearl.controller.shared.preset.CURRENT_PRESET_NAME
import com.pearl.controller.shared.preset.PresetMatcher
import com.pearl.controller.ui.AppActions
import com.pearl.controller.ui.AppUiState
import com.pearl.controller.ui.components.CardGroup
import com.pearl.controller.ui.components.GroupGap
import com.pearl.controller.ui.components.GroupRow
import com.pearl.controller.ui.components.IconTile
import com.pearl.controller.ui.components.PresetRow
import com.pearl.controller.ui.components.RoundIconButton
import com.pearl.controller.ui.components.ScreenTitle
import com.pearl.controller.ui.components.SectionLabel
import com.pearl.controller.ui.components.groupItemShape
import com.pearl.controller.ui.theme.PearlColors
import com.pearl.controller.ui.theme.Sp

@Composable
fun PresetsScreen(state: AppUiState, actions: AppActions) {
    val presets by state.presets.collectAsState()
    val eqBands by state.eqBands.collectAsState()
    val isSyncing by state.isSyncing.collectAsState()
    val isMassPushing by state.isMassPushing.collectAsState()
    val isRefreshingCurrent by state.isRefreshingCurrent.collectAsState()

    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }

    var renameIndex by remember { mutableStateOf(-1) }
    var renameText by remember { mutableStateOf("") }
    var deleteIndex by remember { mutableStateOf(-1) }

    // Which row is "active" tracks the hardware, not the tap order — a hardware read or a hand
    // edit on PEQ can move it out from under whatever was tapped last.
    val activeIndex by remember(presets, eqBands) {
        derivedStateOf { PresetMatcher.identifyPreset(presets, eqBands) }
    }

    val filtered = remember(presets, query) {
        presets.withIndex().filter { (_, p) -> query.isBlank() || p.name.contains(query, ignoreCase = true) }
    }

    Column(modifier = Modifier.fillMaxSize().alpha(if (isSyncing) 0.38f else 1f)) {
        ScreenTitle(
            title = "EQ Presets",
            subtitle = "${presets.size} presets · stored on device",
            modifier = Modifier.padding(horizontal = Sp.l),
            trailing = {
                RoundIconButton(
                    icon = if (searchOpen) Icons.Filled.Close else Icons.Filled.Search,
                    contentDescription = if (searchOpen) "Close search" else "Search presets",
                    onClick = { searchOpen = !searchOpen; if (!searchOpen) query = "" },
                    enabled = !isSyncing,
                )
            },
        )

        if (isMassPushing) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(2.dp))
        }

        AnimatedVisibility(visible = searchOpen) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search presets") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                enabled = !isSyncing,
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = PearlColors.Card,
                    unfocusedContainerColor = PearlColors.Card,
                    disabledContainerColor = PearlColors.Card,
                    focusedBorderColor = PearlColors.Outline,
                    unfocusedBorderColor = Color.Transparent,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Sp.l)
                    .padding(bottom = Sp.s),
            )
        }

        CardGroup(
            color = PearlColors.CardRaised,
            modifier = Modifier.padding(horizontal = Sp.l),
        ) {
            item {
                GroupRow(
                    title = "Import from file",
                    subtitle = "Add a parametric EQ text file",
                    onClick = actions.onImport,
                    enabled = !isSyncing,
                    leading = { IconTile(Icons.Filled.FileOpen) },
                    trailing = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                )
            }
        }

        SectionLabel("Library", modifier = Modifier.padding(horizontal = Sp.l))

        if (filtered.isEmpty() && query.isNotBlank()) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(top = 48.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                Text(
                    text = "No presets match \"$query\"",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = Sp.l, end = Sp.l, bottom = Sp.m),
                verticalArrangement = Arrangement.spacedBy(GroupGap),
            ) {
                itemsIndexed(filtered, key = { _, entry -> entry.index }) { position, (index, preset) ->
                    // "Current" is kept genuinely fresh by a background hardware poll (see
                    // MainActivity/DesktopController), so its own .bands are already live —
                    // no substitution needed here. While a push is in flight, though, that read
                    // is deliberately stale (it can't safely race the write), so show a loading
                    // state rather than the misleadingly-unchanged old sparkline.
                    PresetRow(
                        preset = preset,
                        active = if (activeIndex == -1) preset.name == CURRENT_PRESET_NAME else index == activeIndex,
                        enabled = !isSyncing,
                        loading = (isMassPushing || isRefreshingCurrent) && preset.name == CURRENT_PRESET_NAME,
                        onLoad = { actions.onPresetLoaded(index) },
                        onRename = { renameIndex = index; renameText = preset.name },
                        onDuplicate = { actions.onPresetDuplicated(index) },
                        onDelete = { deleteIndex = index },
                        modifier = Modifier
                            .clip(groupItemShape(position, filtered.size))
                            .background(PearlColors.Card),
                    )
                }
            }
        }
    }

    if (renameIndex >= 0) {
        val target = presets.getOrNull(renameIndex)
        if (target == null) {
            renameIndex = -1
        } else {
            val collides = presets.withIndex().any { (i, p) -> i != renameIndex && p.name == renameText }
            AlertDialog(
                onDismissRequest = { renameIndex = -1 },
                title = { Text("Rename preset") },
                text = {
                    OutlinedTextField(
                        value = renameText,
                        onValueChange = { renameText = it },
                        singleLine = true,
                        isError = renameText.isBlank() || collides,
                        label = { Text("Name") },
                        supportingText = {
                            when {
                                renameText.isBlank() -> Text("Name cannot be blank")
                                collides -> Text("A preset with this name already exists")
                            }
                        },
                    )
                },
                confirmButton = {
                    TextButton(
                        enabled = renameText.isNotBlank() && !collides,
                        onClick = {
                            actions.onPresetRenamed(renameIndex, renameText)
                            renameIndex = -1
                        },
                    ) { Text("Save") }
                },
                dismissButton = {
                    TextButton(onClick = { renameIndex = -1 }) { Text("Cancel") }
                },
            )
        }
    }

    if (deleteIndex >= 0) {
        val target = presets.getOrNull(deleteIndex)
        if (target == null) {
            deleteIndex = -1
        } else {
            AlertDialog(
                onDismissRequest = { deleteIndex = -1 },
                title = { Text("Delete \"${target.name}\"?") },
                text = { Text("This cannot be undone.") },
                confirmButton = {
                    TextButton(onClick = {
                        actions.onPresetDeleted(target.name)
                        deleteIndex = -1
                    }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                },
                dismissButton = {
                    TextButton(onClick = { deleteIndex = -1 }) { Text("Cancel") }
                },
            )
        }
    }
}
