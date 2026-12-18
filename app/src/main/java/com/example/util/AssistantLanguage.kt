package com.example.util

enum class AssistantLanguage(val label: String, val locale: String) {
    ENGLISH("English", "en-US"),
    DARIJA("Moroccan Darija", "ar-MA"),
    ARABIC("Arabic", "ar-SA"),
    FRENCH("French", "fr-FR");

    companion object {
        fun fromName(name: String?): AssistantLanguage = entries.firstOrNull { it.name == name } ?: ENGLISH
    }
}
