package me.thanish.prayers.domain

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey

/**
 * FirstLaunch manages the first launch state of the app.
 */
object FirstLaunch {
    /**
     * STORE_KEY is the key for storing whether the app has been launched before.
     */
    private val STORE_KEY = booleanPreferencesKey("HasLaunchedBefore")

    /**
     * isFirstLaunch returns true if this is the first launch of the app.
     */
    fun isFirstLaunch(context: Context): Boolean {
        return !getBooleanSync(context, STORE_KEY, false)
    }

    /**
     * markAsLaunched marks the app as having been launched.
     */
    fun markAsLaunched(context: Context) {
        setBooleanSync(context, STORE_KEY, true)
    }
}

