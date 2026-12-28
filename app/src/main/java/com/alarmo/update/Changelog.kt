package com.alarmo.update

/**
 * "What's new", shown once after an update. Add an entry (next id, newest first) with every
 * change people will notice. A fresh install skips it; an update shows every entry it hasn't
 * shown before.
 */
object Changelog {
    data class Entry(val id: Int, val title: String, val items: List<String>)

    val entries = listOf(
        Entry(
            1, "Linked alarms and update checks",
            listOf(
                "Linked alarms (Settings › Advanced): link alarms with ⋮ › Link to alarm above. Moving one moves the ones after it by the same amount, and whichever is earliest leads. Tap the link tag to fold them away.",
                "Alarmo now tells you when a new build is out, with a button to download it.",
                "This \"What's new\" note, once after each update. Settings › What's new shows it again.",
                "Rainbow unicorn's silhouettes now show on the alarm list and Settings too.",
            ),
        ),
    )

    val latest: Int get() = entries.maxOf { it.id }

    fun unseen(seen: Int): List<Entry> = entries.filter { it.id > seen }.sortedByDescending { it.id }
}
