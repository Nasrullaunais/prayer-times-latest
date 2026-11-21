package me.thanish.prayers.domain

import android.content.Context
import androidx.datastore.preferences.core.stringPreferencesKey

/**
 * ScheduledAlarms remembers the PendingIntent request codes of the prayer alarms that are
 * currently armed.
 *
 * Cancellation has to use the ids that were actually armed rather than ids recomputed from
 * the current settings. The settings screen persists a new city/method *before* it triggers
 * a reschedule, so a recomputed list describes the new configuration and never matches the
 * alarms belonging to the old one — those alarms would leak and keep waking the device.
 */
object ScheduledAlarms {
    /**
     * STORE_KEY holds the armed request codes as a comma-separated list.
     */
    private val STORE_KEY = stringPreferencesKey("ScheduledAlarmIds")

    /**
     * set replaces the record of armed alarm ids.
     */
    fun set(context: Context, ids: List<Int>) {
        setStringSync(context, STORE_KEY, ids.joinToString(","))
    }

    /**
     * get returns the ids recorded by the last call to [set].
     */
    fun get(context: Context): List<Int> {
        val raw = getStringSync(context, STORE_KEY, "")
        if (raw.isEmpty()) {
            return emptyList()
        }
        return raw.split(",").mapNotNull { it.toIntOrNull() }
    }

    /**
     * clear forgets all recorded ids.
     */
    fun clear(context: Context) {
        setStringSync(context, STORE_KEY, "")
    }
}
