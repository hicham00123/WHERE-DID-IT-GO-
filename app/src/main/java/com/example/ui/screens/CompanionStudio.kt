package com.example.ui.screens

import androidx.compose.runtime.saveable.rememberSaveable
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.components.*
import com.example.util.AssistantLanguage

@Composable
fun CompanionStudio(
    initial: CompanionConfig, language: AssistantLanguage, voices: List<DeviceVoice>,
    onPreviewVoice: (CompanionConfig) -> Unit, onApply: (CompanionConfig) -> Unit, onDismiss: () -> Unit
) {
    var draft by rememberSaveable { mutableStateOf(initial.copy(backdrop = CompanionBackdropStyle.CLASSIC)) }
    var powered by rememberSaveable { mutableStateOf(initial.ultraMode) }
    var dashboardPreview by rememberSaveable { mutableStateOf(false) }
    var audioError by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val saved = runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }.isSuccess
            if (saved) { draft = draft.copy(audioUri = uri.toString()); audioError = "" }
            else audioError = "This audio file cannot be kept. Choose a file from device storage."
        }
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Companion studio", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(onClick = { onApply(draft) }) { Text("Apply") }
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(!dashboardPreview, { dashboardPreview = false }, label = { Text("Companion preview") })
                        FilterChip(dashboardPreview, { dashboardPreview = true }, label = { Text("Dashboard preview") })
                    }
                    Box(Modifier.fillMaxWidth().height(if (dashboardPreview) 300.dp else 220.dp).clip(RoundedCornerShape(24.dp)), contentAlignment = Alignment.Center) {
                        CompanionBackdrop(draft.backdrop, Modifier.fillMaxSize())
                        if (dashboardPreview) {
                            DashboardSample(draft)
                        } else {
                            CompanionAvatar(draft.species, draft.style, draft.power, Modifier.size(210.dp), powered = powered)
                            if (draft.power != CompanionPower.NONE) TextButton(onClick = { powered = !powered }, modifier = Modifier.align(Alignment.BottomEnd)) {
                                Text(if (powered) "Power off" else "Preview power", color = Color.White)
                            }
                        }
                    }
                    Text("Choose a 2D companion", style = MaterialTheme.typography.titleMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(CompanionSpecies.availableForSelection) { species ->
                            val selected = draft.species == species
                            Column(Modifier.width(100.dp).clip(RoundedCornerShape(16.dp))
                                .border(if (selected) 2.dp else 1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(16.dp))
                                .clickable { draft = draft.copy(species = species) }.padding(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally) {
                                CompanionAvatar(species, draft.style, draft.power, Modifier.size(82.dp), animated = false)
                                Text(species.label, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                    ChoiceRow("Outfit", PuppyStyle.availableForSelection, draft.style, { it.label }) { draft = draft.copy(style = it) }
                    ChoiceRow("Transformation style", CompanionPower.entries, draft.power, { it.label }) { draft = draft.copy(power = it) }
                    ChoiceRow("Voice style", CompanionVoicePreset.entries, draft.voice, { it.label }) { draft = draft.copy(voice = it) }
                    val available = voices.filter { it.locale.substringBefore('-') == language.locale.substringBefore('-') }
                    if (available.isNotEmpty()) {
                        ChoiceRow("Device voice", listOf("") + available.map { it.name }, draft.voiceName,
                            { if (it.isEmpty()) "System default" else it }) { draft = draft.copy(voiceName = it) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onPreviewVoice(draft) }) { Text("Preview voice") }
                        OutlinedButton(onClick = { picker.launch(arrayOf("audio/*")) }) { Text("Add audio clip") }
                    }
                    if (draft.audioUri.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Custom audio clip added", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                            TextButton(onClick = { draft = draft.copy(audioUri = "") }) { Text("Remove") }
                        }
                    }
                    Text("Audio clips play before spoken replies. Voice styles use your device’s speech engine.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (audioError.isNotEmpty()) Text(audioError, color = MaterialTheme.colorScheme.error)
                    StudioSwitch(
                        if (draft.species == CompanionSpecies.SAIYAN) "Super Saiyan then Ultra Instinct while listening" else "Character form while listening",
                        draft.ultraMode
                    ) { draft = draft.copy(ultraMode = it) }
                    StudioSwitch("Text financial news", draft.news) { draft = draft.copy(news = it) }
                    Spacer(Modifier.height(8.dp))
                }
                Button(onClick = { onApply(draft.copy(backdrop = CompanionBackdropStyle.CLASSIC)) }, modifier = Modifier.fillMaxWidth().padding(16.dp)) { Text("Apply customization") }
            }
        }
    }
}

@Composable
private fun DashboardSample(config: CompanionConfig) {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Dashboard preview", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Surface(shape = RoundedCornerShape(16.dp), color = Color(0xD9242634)) {
            Column(Modifier.fillMaxWidth().padding(12.dp)) {
                Text("Total balance", color = Color(0xffc5c8d6), style = MaterialTheme.typography.labelMedium)
                Text("4,250 MAD", color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Income" to "+ 6,000", "Expenses" to "− 1,750").forEach { (label, amount) ->
                Surface(Modifier.weight(1f), shape = RoundedCornerShape(14.dp), color = Color(0xD9242634)) {
                    Column(Modifier.padding(10.dp)) {
                        Text(label, color = Color(0xffc5c8d6), style = MaterialTheme.typography.labelMedium)
                        Text(amount, color = Color.White, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
        Surface(shape = RoundedCornerShape(14.dp), color = Color(0xD9242634)) {
            Text("Recent  ·  Food    −20 MAD", Modifier.fillMaxWidth().padding(12.dp), color = Color.White)
        }
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomEnd) {
        CompanionAvatar(config.species, config.style, config.power, Modifier.padding(8.dp).size(52.dp), powered = false)
    }
}

@Composable
private fun <T> ChoiceRow(title: String, choices: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(choices) { item ->
                FilterChip(selected = item == selected, onClick = { onSelect(item) }, label = { Text(label(item)) })
            }
        }
    }
}

@Composable
private fun StudioSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked, onChange)
    }
}
