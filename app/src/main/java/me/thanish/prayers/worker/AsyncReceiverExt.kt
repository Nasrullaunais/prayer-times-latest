package me.thanish.prayers.worker

import android.content.BroadcastReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Run [block] with a BroadcastReceiver held open via goAsync().
 * The process will not be killed until block returns or [timeoutMs] elapses.
 */
inline fun BroadcastReceiver.goAsync(
    timeoutMs: Long = 15_000L,
    crossinline block: suspend CoroutineScope.() -> Unit
) {
    val pending = goAsync()
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    scope.launch {
        try {
            withTimeoutOrNull(timeoutMs) { block() }
        } finally {
            pending.finish()
        }
    }
}
