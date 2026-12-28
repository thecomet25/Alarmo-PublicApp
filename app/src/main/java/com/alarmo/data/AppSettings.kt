package com.alarmo.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
enum class ThemeMode(val label: String) { DARK("Dark"), LIGHT("Light"), SYSTEM("Match phone") }

/** Fill color for switches, buttons and selections. MONO is white in dark mode, black in light. */
@Serializable
enum class AccentColor(val label: String) { MONO("Black & white"), ORANGE("Orange"), PINK("Pink"), UNICORN("Rainbow unicorn"), CUSTOM("Custom") }

@Serializable
data class Settings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accent: AccentColor = AccentColor.MONO,
    /** The Custom accent, as ARGB. */
    val customAccent: Int = 0xFF4DABF7.toInt(),
    val showNextAlarmNotification: Boolean = false,
    /** 0 = never. */
    val autoDismissMinutes: Int = 20,
    val muteDuringMission: Boolean = true,
    /** How many times one ring may be muted by starting the mission. 0 = unlimited. */
    val muteLimit: Int = 3,
    /** Seconds without input before the mission gives up and the alarm sounds again. */
    val missionTimeoutSeconds: Int = 30,
    /** Template used for new alarms. */
    val defaults: Alarm = Alarm(),
    /** The last quick alarm's sound, volume and vibrate, so the sheet opens that way. Null until the first one. */
    val lastQuickSound: Alarm? = null,
    /** Advanced: link alarms so moving one moves the ones after it. */
    val linkedAlarms: Boolean = false,
    /** Newest build seen on GitHub, and when it was last checked (epoch millis). */
    val latestBuild: Int = 0,
    val updateCheckedAt: Long = 0,
    /** A build whose "update available" card was put off with Later. */
    val updateDismissed: Int = 0,
    /** Newest "What's new" entry already shown. */
    val changelogSeen: Int = 0,
)

object AppSettings {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private lateinit var prefs: SharedPreferences
    private val _state = MutableStateFlow(Settings())
    val state: StateFlow<Settings> = _state.asStateFlow()
    val current: Settings get() = _state.value

    @Synchronized
    fun init(context: Context) {
        if (::prefs.isInitialized) return
        // Same as alarms: readable before first unlock, moved over from older versions.
        val storage = Storage.of(context)
        if (Storage.unlocked(context)) storage.moveSharedPreferencesFrom(context, "settings")
        prefs = storage.getSharedPreferences("settings", Context.MODE_PRIVATE)
        _state.value = prefs.getString("settings", null)
            ?.let { runCatching { json.decodeFromString<Settings>(it) }.getOrNull() }
            ?: Settings()
    }

    @Synchronized
    fun update(change: (Settings) -> Settings) {
        val next = change(_state.value)
        if (::prefs.isInitialized) prefs.edit().putString("settings", json.encodeToString(next)).apply()
        _state.value = next
    }

    /** Shows [settings] without touching storage. Only for screenshot tests. */
    fun showForPreview(settings: Settings) { _state.value = settings }
}
