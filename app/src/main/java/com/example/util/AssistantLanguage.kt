package com.example.util

import java.util.Locale

enum class AssistantLanguage(val label: String, private val localeTag: String) {
    SYSTEM("System language · Auto detect", ""),
    ENGLISH("English", "en-US"),
    DARIJA("Moroccan Darija", "ar-MA"),
    ARABIC("Arabic", "ar-SA"),
    FRENCH("French", "fr-FR"),
    SPANISH("Spanish", "es-ES"),
    PORTUGUESE("Portuguese", "pt-BR"),
    GERMAN("German", "de-DE"),
    ITALIAN("Italian", "it-IT"),
    HINDI("Hindi", "hi-IN"),
    CHINESE("Chinese", "zh-CN"),
    JAPANESE("Japanese", "ja-JP"),
    KOREAN("Korean", "ko-KR"),
    RUSSIAN("Russian", "ru-RU"),
    TURKISH("Turkish", "tr-TR"),
    DUTCH("Dutch", "nl-NL");

    val locale: String
        get() = if (this == SYSTEM) Locale.getDefault().toLanguageTag()
            .takeIf { it.isNotBlank() && it != "und" } ?: "en-US" else localeTag

    companion object {
        val recognitionLanguageTags: List<String> = entries
            .filter { it != SYSTEM }
            .map { it.locale }
            .distinct()

        fun fromName(name: String?): AssistantLanguage = entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}
