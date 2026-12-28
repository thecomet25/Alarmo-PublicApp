package com.alarmo.data

import kotlinx.serialization.Serializable

@Serializable
enum class Difficulty(val label: String, val description: String) {
    EASY("Easy", "Single-digit numbers"),
    NORMAL("Normal", "Double-digit numbers"),
}

@Serializable
data class MathMission(
    val difficulty: Difficulty = Difficulty.EASY,
    val subtraction: Boolean = false,
    val count: Int = 3,
)

/**
 * One alarm. [days] holds java.time DayOfWeek values (1 = Monday ... 7 = Sunday);
 * an empty set means the alarm rings once.
 */
@Serializable
data class Alarm(
    val id: Int = 0,
    val hour: Int = 7,
    val minute: Int = 0,
    val days: Set<Int> = emptySet(),
    val enabled: Boolean = true,
    val label: String = "",
    val mission: MathMission? = MathMission(),
    val soundUri: String? = null,
    val soundTitle: String = "Default alarm sound",
    val volume: Float = 1f,
    val vibrate: Boolean = true,
    val gentleWakeSeconds: Int = 30,
    /** Whether the ring screen offers Snooze; never for quick alarms. */
    val snooze: Boolean = false,
    /** Snooze length, 1 to 30 minutes. */
    val snoozeMinutes: Int = 9,
    /** How many times in a row it may be snoozed, 1 to 5. */
    val snoozeLimit: Int = 3,
    /** Epoch millis a snoozed alarm rings again; null when not snoozed. */
    val snoozeAt: Long? = null,
    /** Snoozes used since it last rang on schedule; reset when it is dismissed. */
    val snoozesUsed: Int = 0,
    /** For a linked alarm: the id of its group's first alarm. Null for the first, or unlinked. */
    val linkedTo: Int? = null,
    /** On a group's first alarm: whether its linked alarms are shown (the dropdown is open). */
    val linkOpen: Boolean = true,
    /** Epoch millis of a single upcoming ring that should be skipped. */
    val skipAt: Long? = null,
    /**
     * Set only for quick alarms: the exact moment (epoch millis) to ring. Quick alarms
     * can't be edited, ring once with a plain Dismiss, and delete themselves afterwards.
     */
    val quickAt: Long? = null,
) {
    val repeats: Boolean get() = days.isNotEmpty()
    val isQuick: Boolean get() = quickAt != null
    /** Whether the ring screen should offer Snooze right now. */
    val canSnooze: Boolean get() = snooze && !isQuick && snoozesUsed < snoozeLimit
}
