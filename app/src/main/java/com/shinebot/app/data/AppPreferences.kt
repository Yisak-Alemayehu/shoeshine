package com.shinebot.app.data

import android.content.Context
import com.shinebot.app.protocol.ShineMode

enum class ThemePreference { SYSTEM, LIGHT, DARK }

data class UserSettings(
    val onboardingComplete: Boolean = false,
    val demoMode: Boolean = false,
    val defaultMode: ShineMode = ShineMode.NORMAL,
    val customSeconds: Int = 45,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val theme: ThemePreference = ThemePreference.DARK,
    val lastDeviceAddress: String? = null,
    val lastDeviceName: String? = null,
)

interface SettingsStore {
    fun load(): UserSettings
    fun save(settings: UserSettings)
}

class AppPreferences(context: Context) : SettingsStore {
    private val prefs = context.getSharedPreferences("shinebot", Context.MODE_PRIVATE)

    override fun load(): UserSettings = UserSettings(
        onboardingComplete = prefs.getBoolean("onboarding", false),
        demoMode = prefs.getBoolean("demo", false),
        defaultMode = runCatching { ShineMode.valueOf(prefs.getString("defaultMode", "NORMAL")!!) }
            .getOrDefault(ShineMode.NORMAL),
        customSeconds = prefs.getInt("customSeconds", 45).coerceIn(5, 90),
        soundEnabled = prefs.getBoolean("sound", true),
        vibrationEnabled = prefs.getBoolean("vibration", true),
        theme = runCatching { ThemePreference.valueOf(prefs.getString("theme", "DARK")!!) }
            .getOrDefault(ThemePreference.DARK),
        lastDeviceAddress = prefs.getString("deviceAddress", null),
        lastDeviceName = prefs.getString("deviceName", null),
    )

    override fun save(settings: UserSettings) {
        prefs.edit()
            .putBoolean("onboarding", settings.onboardingComplete)
            .putBoolean("demo", settings.demoMode)
            .putString("defaultMode", settings.defaultMode.name)
            .putInt("customSeconds", settings.customSeconds)
            .putBoolean("sound", settings.soundEnabled)
            .putBoolean("vibration", settings.vibrationEnabled)
            .putString("theme", settings.theme.name)
            .putString("deviceAddress", settings.lastDeviceAddress)
            .putString("deviceName", settings.lastDeviceName)
            .apply()
    }
}

class InMemorySettingsStore(initial: UserSettings = UserSettings()) : SettingsStore {
    private var current = initial
    override fun load(): UserSettings = current
    override fun save(settings: UserSettings) {
        current = settings
    }
}
