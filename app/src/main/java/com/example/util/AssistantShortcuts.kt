package com.example.util

import android.content.SharedPreferences
import org.json.JSONObject

object AssistantShortcuts {
    fun load(preferences: SharedPreferences): Map<String, String> = runCatching {
        val json = JSONObject(preferences.getString("shortcuts", "{}") ?: "{}")
        json.keys().asSequence().associateWith { json.getString(it) }
    }.getOrDefault(emptyMap())

    fun save(preferences: SharedPreferences, shortcuts: Map<String, String>) {
        val json = JSONObject()
        shortcuts.forEach { (phrase, command) -> json.put(phrase, command) }
        preferences.edit().putString("shortcuts", json.toString()).apply()
    }
}
