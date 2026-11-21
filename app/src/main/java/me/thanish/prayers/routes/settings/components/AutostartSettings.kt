package me.thanish.prayers.routes.settings.components

import android.app.AppOpsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import me.thanish.prayers.R

/**
 * Xiaomi phones (including Redmi and POCO) block alarms from starting a closed app unless "Autostart"
 * is on, so notifications and widget updates stop. See PRAYER_GRID_WIDGET.md, rule 2.
 */
@Composable
fun AutostartSettings() {
    if (!XiaomiAutostart.applies()) return
    val context = LocalContext.current

    var isAllowed by remember { mutableStateOf(XiaomiAutostart.isAllowed(context)) }
    OnResume { isAllowed = XiaomiAutostart.isAllowed(context) }

    SettingStatusCard(
        title = context.getString(R.string.route_settings_autostart_title),
        message = context.getString(
            when (isAllowed) {
                true -> R.string.route_settings_autostart_on
                false -> R.string.route_settings_autostart_off
                null -> R.string.route_settings_autostart_unknown
            }
        ),
        isOk = isAllowed == true,
        buttonText = context.getString(R.string.route_settings_autostart_open),
        onButtonClick = { XiaomiAutostart.openSettings(context) },
    )
}

internal object XiaomiAutostart {
    private const val TAG = "XiaomiAutostart"

    // Xiaomi stores the Autostart switch as this private app-operation number.
    private const val OP_AUTO_START = 10008

    fun applies(): Boolean = Build.MANUFACTURER.equals("Xiaomi", ignoreCase = true)

    /** Null when the phone won't tell us. Xiaomi has no public way to read this setting. */
    fun isAllowed(context: Context): Boolean? = runCatching {
        val appOps = context.getSystemService(AppOpsManager::class.java)
        val checkOp = AppOpsManager::class.java.getMethod(
            "checkOpNoThrow", Int::class.javaPrimitiveType, Int::class.javaPrimitiveType, String::class.java
        )
        checkOp.invoke(appOps, OP_AUTO_START, Process.myUid(), context.packageName) == AppOpsManager.MODE_ALLOWED
    }.onFailure { Log.w(TAG, "Could not read the Autostart setting", it) }.getOrNull()

    fun openSettings(context: Context) {
        val autostartList = Intent().setComponent(
            ComponentName(
                "com.miui.securitycenter",
                "com.miui.permcenter.autostart.AutoStartManagementActivity"
            )
        )
        val appInfo = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            .setData(Uri.parse("package:${context.packageName}"))
        for (intent in listOf(autostartList, appInfo)) {
            try {
                context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (e: Exception) {
                Log.w(TAG, "Could not open ${intent.component ?: intent.action}", e)
            }
        }
    }
}
