package com.example.ui.components

import android.content.Context
import android.media.MediaPlayer
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.util.AssistantLanguage
import com.example.util.FinanceUiText
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import java.util.Locale

data class PuppyMessage(val id: Long, val text: String, val reportAction: Boolean = false, val newsAction: Boolean = false,
                        val quickActions: Boolean = false)

class PuppySpeaker(private val context: Context) {
    private data class PendingSpeech(
        val text: String,
        val language: AssistantLanguage,
        val config: CompanionConfig,
        val preview: Boolean,
        val onFinished: (() -> Unit)?
    )
    private var engine: TextToSpeech? = null
    private var ready = false
    private var pending: PendingSpeech? = null
    private var player: MediaPlayer? = null
    var voices by mutableStateOf<List<DeviceVoice>>(emptyList())
        private set
    var enabled = true

    fun start() {
        if (engine != null) return
        engine = TextToSpeech(context.applicationContext) { status ->
            Handler(Looper.getMainLooper()).post {
                ready = status == TextToSpeech.SUCCESS
                if (ready) voices = engine?.voices.orEmpty().map {
                    DeviceVoice(it.name, it.locale.toLanguageTag(), it.isNetworkConnectionRequired)
                }.sortedWith(compareBy<DeviceVoice> { it.network }.thenBy { it.locale }.thenBy { it.name })
                if (ready && enabled) pending?.let { speak(it.text, it.language, it.config, it.preview, it.onFinished) }
                pending = null
            }
        }
    }

    fun speak(
        text: String, language: AssistantLanguage, config: CompanionConfig, preview: Boolean = false,
        onFinished: (() -> Unit)? = null
    ) {
        if ((!enabled && !preview) || text.isBlank()) return
        val tts = engine ?: return
        if (!ready) { pending = PendingSpeech(text, language, config, preview, onFinished); return }
        player?.release(); player = null; tts.stop()
        fun speakText() {
            val locale = Locale.forLanguageTag(language.locale)
            val result = tts.setLanguage(locale)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) tts.setLanguage(Locale.US)
            tts.voices?.firstOrNull { it.name == config.voiceName }?.let { tts.setVoice(it) }
            tts.setPitch(config.voice.pitch); tts.setSpeechRate(config.voice.rate)
            val utteranceId = "puppy-message-${System.nanoTime()}"
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                private fun complete(id: String?) {
                    if (id == utteranceId) Handler(Looper.getMainLooper()).post { onFinished?.invoke() }
                }
                override fun onStart(utteranceId: String?) = Unit
                override fun onDone(utteranceId: String?) = complete(utteranceId)
                override fun onError(utteranceId: String?) = complete(utteranceId)
                override fun onError(utteranceId: String?, errorCode: Int) = complete(utteranceId)
            })
            val resultCode = tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
            if (resultCode == TextToSpeech.ERROR) Handler(Looper.getMainLooper()).post { onFinished?.invoke() }
        }
        if (config.audioUri.isNotBlank()) {
            val clip = runCatching { MediaPlayer.create(context, Uri.parse(config.audioUri)) }.getOrNull()
            if (clip != null) {
                player = clip
                clip.setOnCompletionListener { if (player === clip) { player = null; clip.release(); speakText() } }
                clip.setOnErrorListener { _, _, _ -> if (player === clip) { player = null; clip.release(); speakText() }; true }
                clip.start()
                Handler(Looper.getMainLooper()).postDelayed({ if (player === clip) {
                    player = null; clip.release(); speakText()
                } }, 4000)
                return
            }
        }
        speakText()
    }

    fun stop() { pending = null; player?.release(); player = null; engine?.stop() }
    fun close() { stop(); engine?.shutdown(); engine = null; ready = false }
}

@Composable
fun rememberPuppySpeaker(context: Context, enabled: Boolean): PuppySpeaker {
    val speaker = remember(context) { PuppySpeaker(context.applicationContext) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    SideEffect { val wasEnabled = speaker.enabled; speaker.enabled = enabled; if (wasEnabled && !enabled) speaker.stop() }
    DisposableEffect(speaker, lifecycle) {
        speaker.start()
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP) speaker.stop() }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer); speaker.close() }
    }
    return speaker
}

@Composable
fun RoamingPuppy(
    config: CompanionConfig, roaming: Boolean, bottomNavigation: Boolean,
    paused: Boolean, message: PuppyMessage?, onDismissMessage: () -> Unit, onReport: () -> Unit, onNews: () -> Unit,
    onQuickAction: (String) -> Unit,
    onOpenVoice: () -> Unit, onTextInput: () -> Unit, onShowMessage: () -> Unit,
    language: AssistantLanguage = AssistantLanguage.ENGLISH,
    mood: CompanionMood = CompanionMood.IDLE,
    travelTargetInRoot: Offset? = null, onTravelComplete: () -> Unit = {},
    listening: Boolean = false, voiceStatus: String = ""
) {
    val density = LocalDensity.current
    var overlayBounds by remember { mutableStateOf(Rect.Zero) }
    BoxWithConstraints(Modifier.fillMaxSize().onGloballyPositioned { overlayBounds = it.boundsInRoot() }) {
        val width = constraints.maxWidth.toFloat()
        val height = constraints.maxHeight.toFloat()
        val size = with(density) { 64.dp.toPx() }
        val margin = with(density) { 12.dp.toPx() }
        val bottom = with(density) { (if (bottomNavigation) 84.dp else 12.dp).toPx() }
        val bubbleWidth = (maxWidth - 24.dp).coerceIn(120.dp, 244.dp)
        val bubbleWidthPx = with(density) { bubbleWidth.toPx() }
        val bubbleHeight = with(density) { (if (message?.quickActions == true) 235.dp else 150.dp).toPx() }
        var origin by remember { mutableStateOf(Offset(1f, 1f)) }
        var target by remember { mutableStateOf(Offset(1f, 1f)) }
        var draggedPosition by remember { mutableStateOf<Offset?>(null) }
        var recentlyDragged by remember { mutableStateOf(false) }
        val dragging by remember { derivedStateOf { draggedPosition != null } }
        val progress = remember { Animatable(0f) }
        val stops = remember { listOf(Offset(0f, 1f), Offset(0f, .57f), Offset(1f, .33f), Offset(1f, .78f), Offset(0f, .76f), Offset(1f, 1f)) }
        fun currentPosition(): Offset = draggedPosition ?: (origin + (target - origin) * progress.value)
        LaunchedEffect(roaming, paused, message?.id, dragging, travelTargetInRoot, overlayBounds) {
            origin = currentPosition()
            target = origin
            progress.snapTo(0f)
            if (!roaming || paused || dragging) return@LaunchedEffect
            if (travelTargetInRoot != null && overlayBounds.width > 0f && overlayBounds.height > 0f) {
                val desired = travelTargetInRoot - overlayBounds.topLeft
                val travelOffset = with(density) { 36.dp.toPx() } * if (desired.x > width * .5f) -1f else 1f
                val x = (desired.x + travelOffset - size * .5f - margin) / (width - size - margin * 2).coerceAtLeast(1f)
                val y = (desired.y - size * .5f - margin) / (height - size - margin - bottom).coerceAtLeast(1f)
                target = Offset(x.coerceIn(0f, 1f), y.coerceIn(0f, 1f))
                progress.animateTo(1f, tween(1250, easing = FastOutSlowInEasing))
                origin = target
                progress.snapTo(0f)
                onTravelComplete()
                delay(2800)
            }
            if (message != null) return@LaunchedEffect
            var index = 0
            delay(if (recentlyDragged) 20000 else 6000)
            recentlyDragged = false
            while (true) {
                target = stops[index % stops.size]
                progress.animateTo(1f, tween(2400, easing = FastOutSlowInEasing))
                origin = target
                progress.snapTo(0f)
                index++
                delay(9000)
            }
        }
        LaunchedEffect(message?.id) {
            if (message != null) { delay(if (message.reportAction || message.newsAction || message.quickActions) 16000 else 8500); onDismissMessage() }
        }
        fun puppyX(): Float {
            val x = currentPosition().x
            return margin + x * (width - size - margin * 2).coerceAtLeast(0f)
        }
        fun puppyY(): Float {
            val y = currentPosition().y
            return margin + y * (height - size - margin - bottom).coerceAtLeast(0f)
        }
        PuppyVoice(config = config, powered = config.ultraMode && message != null && !message.reportAction && !message.newsAction && !message.quickActions,
            onMessage = onShowMessage, onTextInput = onTextInput, onOpenVoice = onOpenVoice,
            mood = mood, animateAvatar = roaming && !paused, listening = listening, statusText = voiceStatus,
            modifier = Modifier.align(Alignment.TopStart).graphicsLayer {
                val frame = config.style.motionFrame(if (draggedPosition == null) progress.value else 0f)
                translationX = puppyX() + with(density) { frame.x.dp.toPx() }
                val flight = if (config.species in listOf(CompanionSpecies.BIRD, CompanionSpecies.DRAGON) && !dragging)
                    -kotlin.math.sin(Math.PI * progress.value).toFloat() * 14f else 0f
                translationY = puppyY() + with(density) { (frame.y + flight).dp.toPx() }
                rotationZ = frame.rotation
                scaleX = if (draggedPosition != null) 1.08f else frame.scale
                scaleY = if (draggedPosition != null) 1.08f else frame.scale
            }.pointerInput(width, height, size, margin, bottom) {
                fun finishDrag() {
                    draggedPosition?.let { origin = it; target = it }
                    draggedPosition = null
                    recentlyDragged = true
                }
                detectDragGestures(
                    onDragStart = { draggedPosition = currentPosition() },
                    onDragEnd = ::finishDrag,
                    onDragCancel = ::finishDrag,
                    onDrag = { change, amount ->
                        change.consume()
                        val p = draggedPosition ?: currentPosition()
                        val availableX = (width - size - margin * 2).coerceAtLeast(1f)
                        val availableY = (height - size - margin - bottom).coerceAtLeast(1f)
                        draggedPosition = Offset((p.x + amount.x / availableX).coerceIn(0f, 1f),
                            (p.y + amount.y / availableY).coerceIn(0f, 1f))
                    }
                )
            })
        if (message != null) {
            Surface(
                modifier = Modifier.align(Alignment.TopStart).width(bubbleWidth).graphicsLayer {
                    translationX = (puppyX() + size / 2 - bubbleWidthPx / 2)
                        .coerceIn(margin, (width - bubbleWidthPx - margin).coerceAtLeast(margin))
                    val above = puppyY() - bubbleHeight
                    translationY = (if (above >= margin) above else puppyY() + size)
                        .coerceIn(margin, (height - bubbleHeight - bottom).coerceAtLeast(margin))
                }, shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer, tonalElevation = 7.dp, shadowElevation = 8.dp
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (FinanceUiText.isArabic(language)) "المرافق" else config.species.label, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer)
                        IconButton(onClick = onDismissMessage, modifier = Modifier.size(26.dp)) {
                            Icon(Icons.Rounded.Close, "Dismiss message", Modifier.size(16.dp))
                        }
                    }
                    Text(message.text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = if (message.newsAction) 3 else 5, overflow = TextOverflow.Ellipsis)
                    if (message.reportAction) TextButton(onClick = onReport, contentPadding = PaddingValues(0.dp)) {
                        Text(if (FinanceUiText.isArabic(language)) "عرض التقرير الشهري" else "View monthly report")
                    }
                    if (message.newsAction) TextButton(onClick = onNews, contentPadding = PaddingValues(0.dp)) {
                        Text(if (FinanceUiText.isArabic(language)) "اقرأ الأخبار المالية" else "Read finance news")
                    }
                    if (message.quickActions) {
                        val actions = listOf(
                            ("Add" to "إضافة") to "Add",
                            ("Remove" to "حذف") to "Remove",
                            ("Transfer" to "تحويل") to "Transfer",
                            ("Change" to "تعديل") to "Change"
                        )
                        for (row in actions.chunked(2)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                row.forEach { (labels, command) ->
                                    FilledTonalButton(onClick = { onQuickAction(command) }, modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)) {
                                        Text(if (FinanceUiText.isArabic(language)) labels.second else labels.first,
                                            style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
