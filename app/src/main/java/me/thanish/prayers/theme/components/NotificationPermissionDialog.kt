package me.thanish.prayers.theme.components

import android.Manifest
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import me.thanish.prayers.R
import me.thanish.prayers.device.RequestPermission
import me.thanish.prayers.device.isPermissionGranted
import me.thanish.prayers.domain.FirstLaunch
import me.thanish.prayers.domain.NotificationOffset
import me.thanish.prayers.worker.scheduleAlarmsNow

@Composable
fun NotificationPermissionDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var showDialog by remember { mutableStateOf(true) }
    var requestPermission by remember { mutableStateOf(false) }

    // Check if we need to show this dialog
    LaunchedEffect(Unit) {
        // Only show on Android 13+ (API 33+) where POST_NOTIFICATIONS permission is needed
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            // On older Android versions, just enable notifications by default
            NotificationOffset.set(context, true)
            FirstLaunch.markAsLaunched(context)
            // Initialise channel + schedule alarms now that the user preference is on.
            scheduleAlarmsNow(context)
            onDismiss()
            showDialog = false
        } else if (isPermissionGranted(context, Manifest.permission.POST_NOTIFICATIONS)) {
            // Permission already granted, enable notifications
            NotificationOffset.set(context, true)
            FirstLaunch.markAsLaunched(context)
            scheduleAlarmsNow(context)
            onDismiss()
            showDialog = false
        }
    }

    if (showDialog) {
        Dialog(onDismissRequest = { /* Prevent dismissal by clicking outside */ }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(
                    defaultElevation = 8.dp
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Notifications,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .height(64.dp)
                            .padding(bottom = 8.dp)
                    )

                    Text(
                        text = stringResource(R.string.notification_permission_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = stringResource(R.string.notification_permission_message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = { requestPermission = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.notification_permission_enable),
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }

                    TextButton(
                        onClick = {
                            // User chose not to enable notifications
                            FirstLaunch.markAsLaunched(context)
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = stringResource(R.string.notification_permission_later))
                    }
                }
            }
        }
    }

    // Request permissions when user clicks "Enable Notifications"
    if (requestPermission) {
        val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(
                Manifest.permission.POST_NOTIFICATIONS,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        } else {
            arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION)
        }

        RequestPermission(
            requestedPermissions = permissions,
            handleSuccess = {
                // Permission granted, enable notifications with default settings
                NotificationOffset.set(context, true)
                FirstLaunch.markAsLaunched(context)
                // Critical: now that POST_NOTIFICATIONS is actually granted, create
                // the channel and arm the alarm schedule. MainActivity's auto-init
                // runs before this dialog can show, so without this call alarms
                // would never be scheduled on a user's first install.
                scheduleAlarmsNow(context)
                onDismiss()
            },
            handleFailure = {
                // Permission denied, just mark as launched. The user can enable
                // notifications later from settings, which already re-schedules.
                FirstLaunch.markAsLaunched(context)
                onDismiss()
            }
        )
    }
}

