package com.dritimer.app.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dritimer.app.R

@Composable
fun BatteryOptimizationDialog(
    isOpen: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!isOpen) return
    val context = LocalContext.current
    val isIgnored = isBatteryOptimizationIgnored(context)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(if (isIgnored) R.string.battery_bg_title else R.string.battery_opt_title),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = stringResource(if (isIgnored) R.string.battery_bg_active_msg else R.string.battery_bg_inactive_msg)
            )
        },
        confirmButton = {
            if (isIgnored) {
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("battery_opt_confirm_button")
                ) {
                    Text(stringResource(R.string.ok))
                }
            } else {
                Button(
                    onClick = {
                        onDismiss()
                        requestBatteryOptimizationExemption(context)
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("battery_opt_confirm_button")
                ) {
                    Text(stringResource(R.string.configure))
                }
            }
        },
        dismissButton = {
            if (!isIgnored) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("battery_opt_dismiss_button")
                ) {
                    Text(stringResource(R.string.later))
                }
            } else {
                TextButton(
                    onClick = {
                        onDismiss()
                        openBatterySettings(context)
                    },
                    modifier = Modifier.testTag("battery_opt_settings_button")
                ) {
                    Text(stringResource(R.string.settings))
                }
            }
        },
        modifier = modifier
    )
}

fun isBatteryOptimizationIgnored(context: Context): Boolean {
    return try {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: false
    } catch (e: Exception) {
        false
    }
}

fun openBatterySettings(context: Context) {
    try {
        val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    } catch (ignored: Exception) {
    }
}

fun requestBatteryOptimizationExemption(context: Context) {
    try {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val packageName = context.packageName
        if (powerManager != null && !powerManager.isIgnoringBatteryOptimizations(packageName)) {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:$packageName")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } else {
            openBatterySettings(context)
        }
    } catch (e: Exception) {
        openBatterySettings(context)
    }
}
