package com.pearl.controller.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pearl.controller.shared.model.ProfileAvatar
import com.pearl.controller.shared.model.UserProfile
import com.pearl.controller.ui.theme.PearlColors
import com.pearl.controller.ui.theme.Sp
import kotlinx.coroutines.launch

val ProfileColors = listOf(
    Color(0xFFB9A6F5),
    Color(0xFFEDE9E3),
    Color(0xFF8BE0A8),
    Color(0xFF8EC9F5),
    Color(0xFFF5B38E),
    Color(0xFFF29BB8),
    Color(0xFFF2DE8B),
    Color(0xFF3A3A3A),
)

private fun ProfileAvatar.icon(): ImageVector? = when (this) {
    ProfileAvatar.Initials -> null
    ProfileAvatar.Person -> Icons.Filled.Person
    ProfileAvatar.Headphones -> Icons.Filled.Headphones
    ProfileAvatar.Music -> Icons.Filled.MusicNote
    ProfileAvatar.Waveform -> Icons.Filled.GraphicEq
    ProfileAvatar.Album -> Icons.Filled.Album
    ProfileAvatar.Mic -> Icons.Filled.Mic
    ProfileAvatar.Speaker -> Icons.Filled.Speaker
    ProfileAvatar.Star -> Icons.Filled.Star
}

private fun UserProfile.color(): Color = ProfileColors[colorIndex.coerceIn(ProfileColors.indices)]

@Composable
fun ProfileAvatarView(profile: UserProfile, size: Dp, modifier: Modifier = Modifier) {
    val background by animateColorAsState(profile.color())
    val content = if (background.luminance() > 0.4f) Color.Black else PearlColors.Text
    Box(
        modifier = modifier.size(size).clip(CircleShape).background(background),
        contentAlignment = Alignment.Center,
    ) {
        val icon = profile.avatar.icon()
        val initials = profile.initials
        if (icon == null && initials.isNotEmpty()) {
            Text(
                text = initials,
                color = content,
                fontSize = (size.value * 0.38f).sp,
                fontWeight = FontWeight.SemiBold,
            )
        } else {
            Icon(
                imageVector = icon ?: Icons.Filled.Person,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(size * 0.55f),
            )
        }
    }
}

enum class ConnectionStatus(val label: String) {
    Connecting("Connecting"),
    Connected("Connected"),
    Disconnected("Disconnected"),
}

@Composable
private fun ConnectionStatusLabel(status: ConnectionStatus, modifier: Modifier = Modifier) {
    val color by animateColorAsState(
        when (status) {
            ConnectionStatus.Connecting -> PearlColors.Pending
            ConnectionStatus.Connected -> PearlColors.Positive
            ConnectionStatus.Disconnected -> PearlColors.Negative
        },
    )
    val pulse by rememberInfiniteTransition().animateFloat(
        initialValue = 1f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
    )
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .graphicsLayer { alpha = if (status == ConnectionStatus.Connecting) pulse else 1f }
                .clip(CircleShape)
                .background(color),
        )
        Spacer(Modifier.width(Sp.s + 2.dp))
        AnimatedContent(
            targetState = status,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
        ) { current ->
            Text(
                text = current.label,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
fun PearlTopBar(
    status: ConnectionStatus,
    profile: UserProfile,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(start = Sp.l + Sp.xs, end = Sp.l),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ConnectionStatusLabel(status, Modifier.weight(1f))
        val interaction = remember { MutableInteractionSource() }
        val pressed by interaction.collectIsPressedAsState()
        val press by animateFloatAsState(if (pressed) 1f else 0f)
        ProfileAvatarView(
            profile = profile,
            size = 36.dp,
            modifier = Modifier
                .graphicsLayer {
                    val scale = 1f - 0.08f * press
                    scaleX = scale
                    scaleY = scale
                }
                .clip(CircleShape)
                .clickable(interactionSource = interaction, indication = null, onClick = onProfileClick),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileSheet(profile: UserProfile, onSave: (UserProfile) -> Unit, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var draft by remember { mutableStateOf(profile) }

    fun close(then: () -> Unit) {
        scope.launch { sheetState.hide() }.invokeOnCompletion { then() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PearlColors.Card,
        scrimColor = Color.Black.copy(alpha = 0.5f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Sp.l)
                .padding(bottom = Sp.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ProfileAvatarView(draft, size = 88.dp)
            Spacer(Modifier.height(Sp.m))
            Text(
                text = draft.name.trim().ifEmpty { "Your profile" },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )

            SectionLabel("Name")
            OutlinedTextField(
                value = draft.name,
                onValueChange = { draft = draft.copy(name = it.take(UserProfile.MAX_NAME_LENGTH)) },
                placeholder = { Text("Your name") },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = PearlColors.Control,
                    unfocusedContainerColor = PearlColors.Control,
                    focusedBorderColor = PearlColors.Outline,
                    unfocusedBorderColor = Color.Transparent,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            SectionLabel("Avatar")
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Sp.m),
                verticalArrangement = Arrangement.spacedBy(Sp.m),
            ) {
                ProfileAvatar.entries.forEach { option ->
                    val selected = option == draft.avatar
                    ProfileAvatarView(
                        profile = draft.copy(avatar = option),
                        size = 48.dp,
                        modifier = Modifier
                            .border(2.dp, if (selected) PearlColors.Text else Color.Transparent, CircleShape)
                            .padding(4.dp)
                            .clip(CircleShape)
                            .clickable { draft = draft.copy(avatar = option) },
                    )
                }
            }

            SectionLabel("Color")
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Sp.m),
                verticalArrangement = Arrangement.spacedBy(Sp.m),
            ) {
                ProfileColors.forEachIndexed { index, color ->
                    val selected = index == draft.colorIndex
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(color)
                            .clickable { draft = draft.copy(colorIndex = index) },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Selected",
                                tint = if (color.luminance() > 0.4f) Color.Black else PearlColors.Text,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(Sp.xl))
            Button(
                onClick = { close { onSave(draft.copy(name = draft.name.trim())) } },
                colors = ButtonDefaults.buttonColors(
                    containerColor = PearlColors.Text,
                    contentColor = PearlColors.Background,
                ),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Text("Save", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
