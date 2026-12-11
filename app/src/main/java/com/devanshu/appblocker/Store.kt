package com.devanshu.appblocker

import android.content.Context
import java.util.Calendar

/**
 * One block time, for example 22:00 to 07:00 on Mon-Fri.
 * Times are minutes after midnight (22:00 = 1320).
 * days[i] is true if the block starts on that day, i = 0 for Monday ... 6 for Sunday.
 */
data class Schedule(val start: Int, val end: Int, val days: BooleanArray) {

    /** True if this block is on at the given moment. */
    fun isActive(now: Calendar = Calendar.getInstance()): Boolean {
        val minute = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val today = dayIndex(now)
        val yesterday = (today + 6) % 7
        return when {
            start == end -> days[today]                                   // whole day
            start < end -> days[today] && minute >= start && minute < end // same day
            else -> (days[today] && minute >= start) ||                   // overnight, e.g. 22:00-07:00
                (days[yesterday] && minute < end)
        }
    }

    fun label(): String {
        val names = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        val dayText = when {
            days.all { it } -> "Every day"
            days.none { it } -> "No days"
            else -> names.filterIndexed { i, _ -> days[i] }.joinToString(", ")
        }
        val endText = if (start == end) "all day" else "${fmt(start)} to ${fmt(end)}"
        return if (start == end) "$dayText, all day" else "$endText  ($dayText)"
    }

    fun encode(): String = "$start;$end;" + days.joinToString("") { if (it) "1" else "0" }

    companion object {
        fun decode(s: String): Schedule? {
            val p = s.split(";")
            if (p.size != 3 || p[2].length != 7) return null
            val start = p[0].toIntOrNull() ?: return null
            val end = p[1].toIntOrNull() ?: return null
            return Schedule(start, end, BooleanArray(7) { p[2][it] == '1' })
        }

        /** Monday = 0 ... Sunday = 6 */
        fun dayIndex(c: Calendar): Int = (c.get(Calendar.DAY_OF_WEEK) + 5) % 7

        fun fmt(minutes: Int): String = String.format("%02d:%02d", minutes / 60, minutes % 60)
    }
}

/** Saves the user's choices on the phone (they survive restarts). */
class Store(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("blocker", Context.MODE_PRIVATE)

    var blockedApps: Set<String>
        get() = prefs.getStringSet("apps", emptySet())!!.toSet()
        set(value) = prefs.edit().putStringSet("apps", value).apply()

    var schedules: List<Schedule>
        get() = prefs.getStringSet("schedules", emptySet())!!
            .mapNotNull { Schedule.decode(it) }
            .sortedBy { it.start }
        set(value) = prefs.edit().putStringSet("schedules", value.map { it.encode() }.toSet()).apply()

    /** Strict mode: also block Settings and uninstalling while a block is on. */
    var strict: Boolean
        get() = prefs.getBoolean("strict", false)
        set(value) = prefs.edit().putBoolean("strict", value).apply()

    /** True if any block time is on right now. */
    fun isBlockingNow(): Boolean = schedules.any { it.isActive() }

    /** When the current block ends, like "07:00", or null if nothing is on. */
    fun currentBlockEnd(): String? {
        val active = schedules.filter { it.isActive() }
        if (active.isEmpty()) return null
        if (active.any { it.start == it.end }) return "midnight"
        // Pick the end time that comes last from now.
        val c = Calendar.getInstance()
        val now = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
        val ends = active.map { it.end }
        return Schedule.fmt(ends.maxByOrNull { (it - now + 1440) % 1440 }!!)
    }
}
