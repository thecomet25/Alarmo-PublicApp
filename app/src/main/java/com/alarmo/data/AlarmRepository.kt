package com.alarmo.data

import android.content.Context
import android.util.AtomicFile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import java.io.File

/** Alarms live in one small JSON file; there are only ever a handful of them. */
object AlarmRepository {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private lateinit var file: AtomicFile
    private val _alarms = MutableStateFlow<List<Alarm>>(emptyList())
    val alarms: StateFlow<List<Alarm>> = _alarms.asStateFlow()

    @Synchronized
    fun init(context: Context) {
        if (::file.isInitialized) return
        // Device-protected storage can be read before the phone is first unlocked after a
        // restart, so alarms can be set again on boot. Older versions kept the file in
        // normal (credential) storage: move it over the first time we run unlocked.
        val target = File(Storage.of(context).filesDir, "alarms.json")
        if (Storage.unlocked(context)) {
            val old = File(context.filesDir, "alarms.json")
            if (old.exists() && !target.exists()) {
                old.copyTo(target)
                old.delete()
            }
        }
        file = AtomicFile(target)
        _alarms.value = runCatching {
            json.decodeFromString<List<Alarm>>(file.readFully().decodeToString())
        }.getOrDefault(emptyList())
    }

    /** Shows [list] without touching storage. Only for screenshot tests. */
    fun showForPreview(list: List<Alarm>) { _alarms.value = list }

    fun get(id: Int): Alarm? = _alarms.value.firstOrNull { it.id == id }

    /** Inserts (id == 0) or replaces an alarm and returns the stored copy. */
    @Synchronized
    fun save(alarm: Alarm): Alarm {
        val current = _alarms.value
        val stored = if (alarm.id == 0) alarm.copy(id = (current.maxOfOrNull { it.id } ?: 0) + 1) else alarm
        write(current.filterNot { it.id == stored.id } + stored)
        return stored
    }

    /** Replaces several existing alarms at once (a linked group moving together). */
    @Synchronized
    fun saveAll(changed: List<Alarm>) {
        if (changed.isEmpty()) return
        val byId = changed.associateBy { it.id }
        write(_alarms.value.map { byId[it.id] ?: it })
    }

    @Synchronized
    fun update(id: Int, change: (Alarm) -> Alarm) {
        val current = _alarms.value
        if (current.none { it.id == id }) return
        write(current.map { if (it.id == id) change(it) else it })
    }

    @Synchronized
    fun delete(id: Int) = write(_alarms.value.filterNot { it.id == id })

    private fun write(list: List<Alarm>) {
        val sorted = list.sortedWith(compareBy({ it.hour }, { it.minute }, { it.id }))
        val out = file.startWrite()
        try {
            out.write(json.encodeToString(sorted).encodeToByteArray())
            file.finishWrite(out)
        } catch (e: Exception) {
            file.failWrite(out)
            throw e
        }
        _alarms.value = sorted
    }
}
