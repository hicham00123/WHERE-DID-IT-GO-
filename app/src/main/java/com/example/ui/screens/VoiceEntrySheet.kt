package com.example.ui.screens

import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.example.R
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.ExpenseUiState
import com.example.util.CurrencyFormatter
import com.example.util.ParsedVoiceTransaction
import com.example.util.VoiceTransactionParser
import com.example.util.AssistantLanguage
import com.example.ui.components.CompanionAvatar
import com.example.ui.components.CompanionConfig
import com.example.ui.components.CompanionBackdrop
import kotlin.math.abs
import kotlin.math.sin

private data class VoiceLanguage(val label: String, val locale: String, val example: String)

private val voiceLanguages = listOf(
    VoiceLanguage("الدارجة · Darija", "ar-MA", "كليت طاجين ب 20 درهم وخلصت بالكاش"),
    VoiceLanguage("العربية", "ar-SA", "أكلت السمك مقابل 70 درهمًا نقدًا"),
    VoiceLanguage("Français", "fr-FR", "J’ai mangé un tajine pour 20 dirhams en espèces"),
    VoiceLanguage("English", "en-US", "I ate tagine for 20 dirhams from Cash")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceEntrySheet(
    state: ExpenseUiState,
    hasAudioPermission: Boolean,
    initialLanguage: AssistantLanguage = AssistantLanguage.ENGLISH,
    companion: CompanionConfig = CompanionConfig(),
    onDismiss: () -> Unit,
    onConfirmParsed: (ParsedVoiceTransaction) -> Unit,
    onFallbackManual: () -> Unit,
    onCommand: (String) -> Unit
) {
    val context = LocalContext.current
    val runCommand by rememberUpdatedState(onCommand)
    var transcript by remember { mutableStateOf("") }
    var listening by remember { mutableStateOf(false) }
    var reviewing by remember { mutableStateOf(false) }
    var reviewed by remember { mutableStateOf<ParsedVoiceTransaction?>(null) }
    var reviewTimeValid by remember { mutableStateOf(true) }
    var typing by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var commandPrefix by remember { mutableStateOf("") }
    var followup by remember { mutableIntStateOf(0) }
    val languageIndex = voiceLanguages.indexOfFirst { it.locale == initialLanguage.locale }.coerceAtLeast(0)
    val language = voiceLanguages[languageIndex]
    val recognizer = remember(context, hasAudioPermission) {
        if (hasAudioPermission && SpeechRecognizer.isRecognitionAvailable(context))
            runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull()
        else null
    }
    DisposableEffect(recognizer) {
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { listening = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { listening = false }
            override fun onError(error: Int) {
                listening = false
                message = "Speech recognition stopped. Try again or type your entry."
            }
            override fun onResults(results: Bundle?) {
                listening = false
                val finalText = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull() ?: transcript
                transcript = finalText
                val action = finalText.trim().trimEnd('.', '!', '?').lowercase()
                if (commandPrefix.isEmpty() && action in setOf("add", "remove", "transfer", "change", "extract", "subtract")) {
                    commandPrefix = action
                    followup++
                } else if (finalText.isNotBlank()) {
                    runCommand((commandPrefix + " " + finalText).trim())
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let { transcript = it }
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        onDispose { recognizer?.destroy() }
    }
    val isAssistantAction = remember(transcript) {
        Regex("""(?i)(?<![\p{L}])(?:delete|remove|erase|extract|subtract|withdraw|change|reassign|switch|move|supprime|supprimer|repay|settle|balance|solde|analytics|analytique|debts|حيد|مسح|احذف|سدد|الرصيد|التحليلات)(?![\p{L}])""")
            .containsMatchIn(transcript)
    }
    val parsed = remember(transcript, state.accounts, state.expenseCategories, state.incomeCategories, isAssistantAction) {
        if (isAssistantAction) null else VoiceTransactionParser.parse(
            transcript, state.accounts.map { it.account }, state.expenseCategories, state.incomeCategories)
    }
    fun startRecording() {
        message = ""
        transcript = ""
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.locale)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language.locale)
            .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        runCatching { recognizer?.startListening(intent); listening = recognizer != null }
            .onFailure { message = "Microphone unavailable. Type your entry instead." }
    }
    LaunchedEffect(recognizer) {
        if (recognizer != null) startRecording()
    }
    LaunchedEffect(followup) {
        if (followup > 0 && commandPrefix.isNotEmpty()) {
            message = "Tell me the amount and the account or category for ${commandPrefix}."
            if (recognizer != null) {
                kotlinx.coroutines.delay(450)
                startRecording()
                message = "Listening for details of ${commandPrefix}."
            } else {
                typing = true
                transcript = commandPrefix + " "
                commandPrefix = ""
            }
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = null
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(top = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (reviewing && reviewed != null) {
                VoiceReviewEditor(reviewed!!, state, { reviewed = it }, { reviewTimeValid = it })
            } else {
                Box(Modifier.fillMaxWidth().height(126.dp).clip(RoundedCornerShape(22.dp)), contentAlignment = Alignment.Center) {
                    CompanionBackdrop(companion.backdrop, Modifier.fillMaxSize())
                    CompanionAvatar(companion.species, companion.style, companion.power, Modifier.size(124.dp),
                        powered = companion.ultraMode && listening)
                }
                if (companion.ultraMode && listening) Text("Ultra mode active", color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge)
                VoiceWaveform(listening)
                Text(language.label, style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Describe the transaction", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("Add", "Remove", "Transfer", "Change", "Extract", "Balance")) { action ->
                        FilterChip(selected = commandPrefix.equals(action, ignoreCase = true), onClick = {
                            if (action == "Balance") {
                                recognizer?.cancel(); listening = false; runCommand("Balance")
                            } else {
                                recognizer?.cancel(); listening = false
                                commandPrefix = action.lowercase(); followup++
                            }
                        }, label = { Text(action) })
                    }
                }
                if (commandPrefix.isNotEmpty()) TextButton(onClick = {
                    commandPrefix = ""; message = ""; transcript = ""; if (recognizer != null) startRecording()
                }) { Text("Start over") }
                if (typing) {
                    OutlinedTextField(transcript, { transcript = it }, modifier = Modifier.fillMaxWidth(),
                        label = { Text("Transaction description") })
                } else {
                    Text(
                        if (transcript.isNotBlank()) transcript else language.example,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium
                    )
                }
                if (message.isNotEmpty()) Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        if (!typing && commandPrefix.isNotEmpty()) { transcript = commandPrefix + " "; commandPrefix = "" }
                        typing = !typing
                    }) { Text(if (typing) "Hide keyboard" else "Type instead") }
                    if (parsed != null && !listening) TextButton(onClick = { reviewed = parsed; reviewing = true }) { Text("Review") }
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    onClick = {
                        if (reviewing) reviewing = false else onDismiss()
                    }, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Box(Modifier.size(46.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, contentDescription = if (reviewing) "Back" else "Close")
                    }
                }
                val canAct = if (reviewing) reviewTimeValid && (reviewed?.amount ?: 0.0) > 0 && reviewed?.accountId != null &&
                    (reviewed?.type != "TRANSFER" || (reviewed?.toAccountId != null && reviewed?.toAccountId != reviewed?.accountId))
                    else listening || transcript.isNotBlank() || recognizer != null
                Surface(
                    onClick = {
                        when {
                            reviewing -> reviewed?.let(onConfirmParsed)
                            listening -> { recognizer?.stopListening(); listening = false }
                            parsed != null -> { reviewed = parsed; reviewing = true }
                            transcript.isNotBlank() -> onCommand(transcript)
                            else -> startRecording()
                        }
                    },
                    enabled = canAct, shape = CircleShape, color = Color.Transparent,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        Modifier.fillMaxWidth().height(46.dp).background(
                            Brush.verticalGradient(listOf(Color(0xFFE0E0E3), Color(0xFFA3A3A8))), CircleShape
                        ), contentAlignment = Alignment.Center
                    ) {
                        Text(when { reviewing -> "Create transaction"; listening -> "Stop"; parsed != null -> "Review transaction"; transcript.isNotBlank() -> "Run command"; else -> "Record" },
                            color = Color(0xFF202022), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            if (recognizer == null && !reviewing) TextButton(onClick = onFallbackManual) { Text("Enter manually") }
        }
    }
}

@Composable
private fun VoiceWaveform(listening: Boolean) {
    val phase = if (listening) {
        val transition = rememberInfiniteTransition(label = "voice")
        val animated by transition.animateFloat(0f, 6.28318f,
            infiniteRepeatable(tween(950, easing = LinearEasing), RepeatMode.Restart), label = "wave")
        animated
    } else 0f
    Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center) {
        WaveSide(listening, phase, Modifier.weight(1f))
        Box(Modifier.size(38.dp).background(Color(0xFF4050FF), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center) {
            if (listening) Icon(Icons.Rounded.Stop, contentDescription = null, tint = Color.White)
            else Image(painterResource(R.drawable.ic_app_logo_vector), contentDescription = null,
                modifier = Modifier.size(32.dp))
        }
        WaveSide(listening, phase + 1f, Modifier.weight(1f))
    }
}

@Composable
private fun WaveSide(listening: Boolean, phase: Float, modifier: Modifier) {
    val color = MaterialTheme.colorScheme.onSurface
    Canvas(modifier.height(36.dp)) {
        val count = 19
        val slot = size.width / count
        for (i in 0 until count) {
            val wave = abs(sin(i * 1.73f + if (listening) phase else 0f))
            val amplitude = (2.dp.toPx() + wave * (if (listening) 15.dp.toPx() else 5.dp.toPx()))
            val x = (i + .5f) * slot
            drawLine(color, Offset(x, center.y - amplitude / 2), Offset(x, center.y + amplitude / 2), 2.dp.toPx())
        }
    }
}
