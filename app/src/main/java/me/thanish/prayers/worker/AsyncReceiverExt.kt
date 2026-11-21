package me.thanish.prayers.worker

import android.content.BroadcastReceiver
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Run [block] with a BroadcastReceiver held open via goAsync().
 * The process will not be killed until block returns or [timeoutMs] elapses.
 *
 * Anything thrown inside [block] is logged and swallowed. Without this, a throw would
 * reach the default uncaught-exception handler and kill the whole process — for example
 * a DataStore read during direct boot, when credential-encrypted storage is unavailable.
 */
fun BroadcastReceiver.goAsync(
    timeoutMs: Long = 15_000L,
    block: suspend CoroutineScope.() -> Unit
) {
    val pending = goAsync()
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    scope.launch {
        try {
            withTimeoutOrNull(timeoutMs) { block() }
        } catch (t: Throwable) {
            Log.e("AsyncReceiver", "Background work in ${this@goAsync.javaClass.simpleName} failed", t)
        } finally {
            pending?.finish()
        }
    }
}
