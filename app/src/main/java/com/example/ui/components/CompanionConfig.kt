package com.example.ui.components

import android.content.SharedPreferences

enum class CompanionVoicePreset(val label: String, val pitch: Float, val rate: Float) {
    ANIME_GIRL("Anime girl", 1.42f, 1.06f), SOFT("Soft", 1.12f, .92f),
    BRIGHT("Bright", 1.25f, 1.12f), DEEP("Deep", .78f, .94f), NATURAL("Natural", 1f, 1f)
}

data class CompanionConfig(
    val species: CompanionSpecies = CompanionSpecies.SAIYAN,
    val style: PuppyStyle = PuppyStyle.HONEY,
    val power: CompanionPower = CompanionPower.AUTO,
    val backdrop: CompanionBackdropStyle = CompanionBackdropStyle.CLASSIC,
    val voice: CompanionVoicePreset = CompanionVoicePreset.ANIME_GIRL,
    val voiceName: String = "",
    val audioUri: String = "",
    val ultraMode: Boolean = true,
    val news: Boolean = true,
    val tapPower: Boolean = true
) : java.io.Serializable {
    companion object {
        fun load(prefs: SharedPreferences): CompanionConfig {
            fun <T> read(key: String, fallback: T, parse: (String) -> T): T = runCatching {
                parse(prefs.getString(key, "") ?: "")
            }.getOrDefault(fallback)
            return CompanionConfig(
                species = read("companion_species", CompanionSpecies.SAIYAN, CompanionSpecies::valueOf)
                    .takeIf { it in CompanionSpecies.availableForSelection } ?: CompanionSpecies.SAIYAN,
                style = read("puppy_style", PuppyStyle.HONEY, PuppyStyle::valueOf)
                    .takeIf { it in PuppyStyle.availableForSelection } ?: PuppyStyle.HONEY,
                power = read("companion_power", CompanionPower.AUTO, CompanionPower::valueOf),
                backdrop = CompanionBackdropStyle.CLASSIC,
                voice = read("companion_voice", CompanionVoicePreset.ANIME_GIRL, CompanionVoicePreset::valueOf),
                voiceName = prefs.getString("companion_voice_name", "") ?: "",
                audioUri = prefs.getString("companion_audio", "") ?: "",
                ultraMode = prefs.getBoolean("companion_ultra", true), news = prefs.getBoolean("companion_news", true),
                tapPower = prefs.getBoolean("companion_tap_power", true)
            )
        }
    }
    fun save(prefs: SharedPreferences) {
        prefs.edit().putString("companion_species", species.name).putString("puppy_style", style.name)
            .putString("companion_power", power.name).putString("companion_backdrop", backdrop.name)
            .putString("companion_voice", voice.name).putString("companion_voice_name", voiceName)
            .putString("companion_audio", audioUri).putBoolean("companion_ultra", ultraMode)
            .putBoolean("companion_news", news).putBoolean("companion_tap_power", tapPower).apply()
    }
}

data class DeviceVoice(val name: String, val locale: String, val network: Boolean)
