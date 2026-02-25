package me.thanish.prayers.domain

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking


/**
 * Context.dataStore is the datastore instance that can be used across the app.
 */
val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")


/**
 * setIntegerSync stores the integer value on device for the given key.
 */
fun setIntegerSync(context: Context, key: Preferences.Key<Int>, value: Int) {
    runBlocking {
        context.dataStore.edit { it[key] = value }
    }
}

/**
 * getIntegerSync returns the integer value stored on device for the given key.
 */
fun getIntegerSync(context: Context, key: Preferences.Key<Int>, default: Int): Int {
    return runBlocking {
        val flow = context.dataStore.data.map { it[key] ?: default }
        flow.firstOrNull() ?: default
    }
}

/**
 * setBooleanSync stores the boolean value on device for the given key.
 */
fun setBooleanSync(context: Context, key: Preferences.Key<Boolean>, value: Boolean) {
    runBlocking {
        context.dataStore.edit { it[key] = value }
    }
}

/**
 * getBooleanSync returns the boolean value stored on device for the given key.
 */
fun getBooleanSync(context: Context, key: Preferences.Key<Boolean>, default: Boolean): Boolean {
    return runBlocking {
        val flow = context.dataStore.data.map { it[key] ?: default }
        flow.firstOrNull() ?: default
    }
}

/**
 * setLongSync stores the long value on device for the given key.
 */
fun setLongSync(context: Context, key: Preferences.Key<Long>, value: Long) {
    runBlocking {
        context.dataStore.edit { it[key] = value }
    }
}

/**
 * getLongSync returns the long value stored on device for the given key.
 */
fun getLongSync(context: Context, key: Preferences.Key<Long>, default: Long): Long {
    return runBlocking {
        val flow = context.dataStore.data.map { it[key] ?: default }
        flow.firstOrNull() ?: default
    }
}

/**
 * setStringSync stores the string value on device for the given key.
 */
fun setStringSync(context: Context, key: Preferences.Key<String>, value: String) {
    runBlocking {
        context.dataStore.edit { it[key] = value }
    }
}

/**
 * getStringSync returns the string value stored on device for the given key.
 */
fun getStringSync(context: Context, key: Preferences.Key<String>, default: String): String {
    return runBlocking {
        val flow = context.dataStore.data.map { it[key] ?: default }
        flow.firstOrNull() ?: default
    }
}

