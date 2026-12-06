package com.nh.videocompressor.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsRepository(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private inline fun <reified T : Enum<T>> enumOf(key: String, default: T): T =
        try {
            enumValueOf<T>(prefs.getString(key, default.name) ?: default.name)
        } catch (e: IllegalArgumentException) {
            default
        }

    private fun load() = AppSettings(
        preset = enumOf("preset", QualityPreset.BALANCED),
        resolution = enumOf("resolution", ResolutionOption.ORIGINAL),
        theme = enumOf("theme", ThemeMode.SYSTEM),
        customBitrateKbps = prefs.getInt("custom_kbps", 4000),
        removeAudio = prefs.getBoolean("remove_audio", false)
    )

    fun update(transform: (AppSettings) -> AppSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs.edit()
            .putString("preset", next.preset.name)
            .putString("resolution", next.resolution.name)
            .putString("theme", next.theme.name)
            .putInt("custom_kbps", next.customBitrateKbps)
            .putBoolean("remove_audio", next.removeAudio)
            .apply()
    }
}
