package com.example.ui.components

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

private data class EmojiItem(val emoji: String, val name: String, val group: String)
private data class EmojiCatalogData(val items: List<EmojiItem>, val modifierBases: Set<Int>)
private val emojiSkinTones = setOf(0x1F3FB, 0x1F3FC, 0x1F3FD, 0x1F3FE, 0x1F3FF)

private object EmojiCatalog {
    @Volatile private var cached: EmojiCatalogData? = null

    fun load(context: Context): EmojiCatalogData = cached ?: synchronized(this) {
        cached ?: context.assets.open("emoji-test.txt").bufferedReader().useLines { lines ->
            var group = "Smileys & Emotion"
            val items = ArrayList<EmojiItem>(4000)
            val modifierBases = mutableSetOf<Int>()
            lines.forEach { line ->
                when {
                    line.startsWith("# group: ") -> group = line.removePrefix("# group: ").trim()
                    line.isBlank() || line.startsWith("#") -> Unit
                    line.contains("; fully-qualified") -> {
                        val codePoints = line.substringBefore(';').trim().split(Regex("\\s+"))
                            .mapNotNull { it.toIntOrNull(16) }
                        val description = line.substringAfter('#', "").trim().split(Regex("\\s+"))
                            .drop(1).joinToString(" ")
                        if (codePoints.isNotEmpty() && description.isNotBlank()) {
                            val emoji = buildString {
                                codePoints.forEach { append(String(Character.toChars(it))) }
                            }
                            items += EmojiItem(emoji, description, group)
                            codePoints.forEachIndexed { index, codePoint ->
                                if (codePoint in emojiSkinTones && index > 0) modifierBases += codePoints[index - 1]
                            }
                        }
                    }
                }
            }
            EmojiCatalogData(items.distinctBy { it.emoji }, modifierBases.toSet()).also { cached = it }
        }
    }
}

private data class EmojiCategory(val label: String, val matches: (EmojiItem) -> Boolean)

private val emojiCategories = listOf(
    EmojiCategory("Faces") { it.group == "Smileys & Emotion" || it.group == "People & Body" },
    EmojiCategory("Animals") { it.group == "Animals & Nature" },
    EmojiCategory("Food") { it.group == "Food & Drink" },
    EmojiCategory("Vehicles") { it.group == "Travel & Places" && hasAny(it.name, "car", "bus", "train", "airplane", "ship", "bicycle", "truck", "motorcycle", "scooter") },
    EmojiCategory("Buildings") { it.group == "Travel & Places" && hasAny(it.name, "house", "building", "hotel", "hospital", "castle", "city", "school", "office", "bridge") },
    EmojiCategory("Money") { hasAny(it.name, "money", "bank", "coin", "dollar", "yen", "euro", "pound", "credit card", "receipt", "wallet", "cash") },
    EmojiCategory("Activities") { it.group == "Activities" },
    EmojiCategory("Objects") { it.group == "Objects" },
    EmojiCategory("Symbols") { it.group == "Symbols" },
    EmojiCategory("Flags") { it.group == "Flags" }
)

private fun hasAny(text: String, vararg values: String): Boolean = values.any(text::contains)

private fun recentEmojis(context: Context): List<String> = context
    .getSharedPreferences("emoji_picker", Context.MODE_PRIVATE)
    .getString("recent", "")
    .orEmpty().split('|').filter(String::isNotBlank).distinct().take(32)

private fun rememberRecentEmoji(context: Context, emoji: String): List<String> {
    val recent = (listOf(emoji) + recentEmojis(context).filterNot { it == emoji }).take(32)
    context.getSharedPreferences("emoji_picker", Context.MODE_PRIVATE).edit()
        .putString("recent", recent.joinToString("|")).apply()
    return recent
}

private fun applySkinTone(emoji: String, tone: Int?, modifierBases: Set<Int>): String {
    val codePoints = buildList {
        var index = 0
        while (index < emoji.length) {
            val codePoint = Character.codePointAt(emoji, index)
            if (codePoint !in emojiSkinTones) add(codePoint)
            index += Character.charCount(codePoint)
        }
    }
    if (tone == null) return buildString { codePoints.forEach { append(String(Character.toChars(it))) } }
    return buildString {
        codePoints.forEach { codePoint ->
            append(String(Character.toChars(codePoint)))
            if (codePoint in modifierBases) append(String(Character.toChars(tone)))
        }
    }
}

@Composable
fun EmojiPickerDialog(
    selectedEmoji: String?,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var catalog by remember { mutableStateOf<EmojiCatalogData?>(null) }
    var recent by remember { mutableStateOf(recentEmojis(context)) }
    var category by remember { mutableStateOf("Recent") }
    var search by remember { mutableStateOf("") }
    var skinTone by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(Unit) {
        catalog = withContext(Dispatchers.IO) { EmojiCatalog.load(context.applicationContext) }
    }

    val allEmojis = catalog?.items.orEmpty()
    val modifierBases = catalog?.modifierBases.orEmpty()
    val query = search.trim().lowercase(Locale.ROOT)
    val matching = remember(allEmojis, category, query, recent, skinTone, modifierBases) {
        val source = if (query.isNotBlank()) allEmojis else when (category) {
            "Recent" -> recent.mapNotNull { value -> allEmojis.firstOrNull { it.emoji == value } }
            else -> allEmojis.filter { emojiCategories.firstOrNull { it.label == category }?.matches?.invoke(it) == true }
        }
        source.filter { item ->
            query.isBlank() || item.name.lowercase(Locale.ROOT).contains(query) || item.group.lowercase(Locale.ROOT).contains(query) ||
                (query in setOf("argent", "monnaie", "liquide", "cash", "فلوس", "نقود") && emojiCategories.first { it.label == "Money" }.matches(item) ) ||
                (query in setOf("animaux", "حيوان", "حيوانات") && item.group == "Animals & Nature") ||
                (query in setOf("nourriture", "أكل", "اكل", "طعام") && item.group == "Food & Drink")
        }.map { it.copy(emoji = applySkinTone(it.emoji, skinTone, modifierBases)) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(.96f).fillMaxHeight(.88f),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Choose an emoji", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = onDismiss) { Text("Done") }
                }
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Search thousands of emojis") }
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(selected = category == "Recent", onClick = { category = "Recent" }, label = { Text("Recent") })
                    }
                    items(emojiCategories.size) { index ->
                        val item = emojiCategories[index]
                        FilterChip(selected = category == item.label, onClick = { category = item.label }, label = { Text(item.label) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Skin tone", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = { skinTone = null }) { Text("Default") }
                    listOf(0x1F3FB, 0x1F3FC, 0x1F3FD, 0x1F3FE, 0x1F3FF).forEachIndexed { index, tone ->
                        val chosen = skinTone == tone
                        AssistChip(
                            onClick = { skinTone = tone },
                            label = { Text(String(Character.toChars(tone)), fontSize = 19.sp) },
                            modifier = Modifier.size(38.dp),
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = if (chosen) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                            )
                        )
                    }
                }
                if (selectedEmoji != null) {
                    Text("Selected  $selectedEmoji", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
                if (catalog == null) {
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Text("Loading emoji catalog…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else if (matching.isEmpty()) {
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Text("No matching emojis", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(46.dp),
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        items(matching, key = { it.emoji }) { item ->
                            Surface(
                                modifier = Modifier.size(44.dp).clickable {
                                    recent = rememberRecentEmoji(context, item.emoji)
                                    onSelect(item.emoji)
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (item.emoji == selectedEmoji) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .45f)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(item.emoji, fontSize = 27.sp, textAlign = TextAlign.Center)
                                }
                            }
                        }
                    }
                }
                Text("Emoji artwork is rendered by the device’s licensed emoji font.",
                    modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
