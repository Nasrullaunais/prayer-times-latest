package me.thanish.prayers.domain

import android.content.Context
import android.media.RingtoneManager
import android.net.Uri
import androidx.datastore.preferences.core.stringPreferencesKey
import me.thanish.prayers.R

/**
 * NotificationSound stores and manages the user-selected notification sound URI.
 * A null URI means silent (no sound). An empty stored value means use the system default.
 */
class NotificationSound(val uri: Uri?) {

    /**
     * getLabel returns a human-readable name for the current sound selection.
     */
    fun getLabel(context: Context): String {
        return when {
            uri == null -> context.getString(R.string.notification_sound_silent)
            else -> try {
                RingtoneManager.getRingtone(context, uri)?.getTitle(context)
                    ?: context.getString(R.string.notification_sound_default)
            } catch (_: Exception) {
                context.getString(R.string.notification_sound_default)
            }
        }
    }

    /**
     * ✄ - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -
     */

    companion object {
        /**
         * STORE_KEY is the DataStore key for storing the notification sound URI.
         */
        private val STORE_KEY = stringPreferencesKey("NotificationSound")

        /**
         * SILENT_SENTINEL is a sentinel string to represent "no sound / silent".
         */
        private const val SILENT_SENTINEL = "__silent__"

        /**
         * set persists the selected notification sound URI.
         */
        fun set(context: Context, sound: NotificationSound) {
            val uriString = sound.uri?.toString() ?: SILENT_SENTINEL
            setStringSync(context, STORE_KEY, uriString)
        }

        /**
         * get retrieves the stored notification sound.
         * Returns the system default notification sound if nothing has been stored yet.
         */
        fun get(context: Context): NotificationSound {
            val uriString = getStringSync(context, STORE_KEY, "")
            return when (uriString) {
                "" -> NotificationSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
                SILENT_SENTINEL -> NotificationSound(null)
                else -> NotificationSound(Uri.parse(uriString))
            }
        }
    }
}
