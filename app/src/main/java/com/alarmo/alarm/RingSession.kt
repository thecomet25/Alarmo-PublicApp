package com.alarmo.alarm

import com.alarmo.data.Alarm
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** The alarm that is ringing right now, shared between the service and the ring screen. */
object RingSession {
    data class State(val alarm: Alarm, val mutesUsed: Int = 0, val muted: Boolean = false)

    private val _state = MutableStateFlow<State?>(null)
    val state: StateFlow<State?> = _state.asStateFlow()

    fun start(alarm: Alarm) { _state.value = State(alarm) }
    fun end() { _state.value = null }
    fun setMuted(muted: Boolean, countIt: Boolean) = _state.update { s ->
        s?.copy(muted = muted, mutesUsed = if (countIt) s.mutesUsed + 1 else s.mutesUsed)
    }
}
