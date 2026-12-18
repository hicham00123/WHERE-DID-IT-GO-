package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.*
import kotlinx.coroutines.delay
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PuppyVoice(
    config: CompanionConfig, powered: Boolean, onMessage: () -> Unit, onOpenVoice: () -> Unit, onTextInput: () -> Unit,
    modifier: Modifier = Modifier
) {
    var burst by remember { mutableIntStateOf(0) }
    var active by remember { mutableStateOf(false) }
    LaunchedEffect(burst) {
        if (burst > 0) { active = true; delay(1800); active = false }
    }
    Box(
        modifier.size(64.dp)
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { if (config.tapPower) burst++; onMessage() },
                onDoubleClick = onOpenVoice,
                onLongClick = onTextInput
            )
            .semantics {
                contentDescription = "${config.species.label} assistant. Tap for a message, double tap for voice, hold to type."
                customActions = listOf(
                    CustomAccessibilityAction("Open voice input") { onOpenVoice(); true },
                    CustomAccessibilityAction("Type a command") { onTextInput(); true }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        CompanionAvatar(config.species, config.style, if (active) CompanionPower.KAMEHAMEHA else config.power,
            Modifier.size(64.dp), powered = powered || active)
    }
}
