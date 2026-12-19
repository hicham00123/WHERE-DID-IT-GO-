package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.*
import kotlinx.coroutines.delay
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PuppyVoice(
    config: CompanionConfig, powered: Boolean, onMessage: () -> Unit, onOpenVoice: () -> Unit, onTextInput: () -> Unit,
    modifier: Modifier = Modifier, mood: CompanionMood = CompanionMood.IDLE,
    animateAvatar: Boolean = false,
    listening: Boolean = false, statusText: String = ""
) {
    val avatarScale by animateFloatAsState(
        targetValue = if (listening) 1.32f else 1f,
        animationSpec = spring(dampingRatio = .58f, stiffness = Spring.StiffnessMedium),
        label = "poppy_listening_size"
    )
    var ultraInstinctAwakened by remember { mutableStateOf(false) }
    LaunchedEffect(listening, config.species, config.ultraMode) {
        ultraInstinctAwakened = false
        if (listening && config.ultraMode && config.species == CompanionSpecies.SAIYAN) {
            delay(1800)
            ultraInstinctAwakened = true
        }
    }
    Box(
        modifier.size(64.dp).graphicsLayer {
            scaleX = avatarScale
            scaleY = avatarScale
        }
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onOpenVoice(); onMessage() },
                onDoubleClick = onTextInput,
                onLongClick = onTextInput
            )
            .semantics {
                contentDescription = if (listening) "${config.species.label} assistant is listening. Tap to stop."
                    else "${config.species.label} assistant. Tap once to speak, hold to type."
                customActions = listOf(
                    CustomAccessibilityAction(if (listening) "Stop listening" else "Start listening") { onOpenVoice(); true },
                    CustomAccessibilityAction("Type a command") { onTextInput(); true }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        val activePower = when {
            listening && config.ultraMode && config.species == CompanionSpecies.SAIYAN && ultraInstinctAwakened -> CompanionPower.ULTRA_INSTINCT
            listening && config.ultraMode && config.species == CompanionSpecies.SAIYAN -> CompanionPower.SUPER_SAIYAN
            else -> config.power
        }
        CompanionAvatar(config.species, config.style, activePower,
            Modifier.size(64.dp), powered = powered || (listening && config.ultraMode),
            animated = animateAvatar || listening || mood != CompanionMood.IDLE, mood = mood)
        if (listening || statusText.isNotBlank()) {
            Surface(
                modifier = Modifier.align(Alignment.BottomCenter).offset(y = 30.dp).widthIn(max = 190.dp)
                    .clickable(enabled = !listening && statusText.startsWith("I heard")) { onTextInput() },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Text(
                    text = when {
                        !listening -> statusText
                        statusText.startsWith("Listening:") -> statusText
                        config.species != CompanionSpecies.SAIYAN -> "Listening…"
                        ultraInstinctAwakened -> "Listening · Ultra Instinct"
                        else -> "Listening · Super Saiyan"
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 2
                )
            }
        }
    }
}
