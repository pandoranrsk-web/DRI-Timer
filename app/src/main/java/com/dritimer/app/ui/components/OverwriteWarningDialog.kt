package com.dritimer.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AltRoute
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dritimer.app.R
import com.dritimer.app.data.SavedPreset
import com.dritimer.app.model.EndMode
import com.dritimer.app.model.SignalMode

@Composable
fun OverwriteWarningDialog(
    isOpen: Boolean,
    conflictingPreset: SavedPreset?,
    currentTotalSeconds: Int,
    currentIntervalSeconds: Int,
    currentSignalMode: SignalMode,
    currentEndMode: EndMode,
    onOverwrite: () -> Unit,
    onSaveAsCopy: () -> Unit,
    onChangeName: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!isOpen || conflictingPreset == null) return

    val newDisplayParams = com.dritimer.app.ui.TimerInputFormatter.formatPresetParams(currentTotalSeconds, currentIntervalSeconds)

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = stringResource(R.string.overwrite_warning_title),
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.overwrite_warning_message, conflictingPreset.name),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val existingSignalMode = conflictingPreset.getParsedSignalMode()
                        val existingEndMode = conflictingPreset.getParsedEndMode()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.existing_timer_label),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = conflictingPreset.getDisplayParams(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Icon(
                                    imageVector = if (existingSignalMode == SignalMode.SOUND) Icons.AutoMirrored.Filled.VolumeUp else Icons.Filled.Vibration,
                                    contentDescription = if (existingSignalMode == SignalMode.SOUND) stringResource(R.string.desc_sound) else stringResource(R.string.desc_vibration),
                                    tint = if (existingSignalMode == SignalMode.SOUND) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(16.dp)
                                )
                                if (conflictingPreset.intervalSeconds > 0) {
                                    Icon(
                                        imageVector = if (existingEndMode == EndMode.INDEPENDENT) Icons.AutoMirrored.Filled.AltRoute else Icons.Filled.VerticalAlignTop,
                                        contentDescription = if (existingEndMode == EndMode.INDEPENDENT) stringResource(R.string.desc_independent) else stringResource(R.string.desc_alignment),
                                        tint = if (existingEndMode == EndMode.INDEPENDENT) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.new_timer_label),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = newDisplayParams,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Icon(
                                    imageVector = if (currentSignalMode == SignalMode.SOUND) Icons.AutoMirrored.Filled.VolumeUp else Icons.Filled.Vibration,
                                    contentDescription = if (currentSignalMode == SignalMode.SOUND) stringResource(R.string.desc_sound) else stringResource(R.string.desc_vibration),
                                    tint = if (currentSignalMode == SignalMode.SOUND) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(16.dp)
                                )
                                if (currentIntervalSeconds > 0) {
                                    Icon(
                                        imageVector = if (currentEndMode == EndMode.INDEPENDENT) Icons.AutoMirrored.Filled.AltRoute else Icons.Filled.VerticalAlignTop,
                                        contentDescription = if (currentEndMode == EndMode.INDEPENDENT) stringResource(R.string.desc_independent) else stringResource(R.string.desc_alignment),
                                        tint = if (currentEndMode == EndMode.INDEPENDENT) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onSaveAsCopy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("conflict_save_as_copy_button")
                ) {
                    Text(
                        text = stringResource(R.string.save_as_copy_button),
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onOverwrite,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("conflict_overwrite_button")
                ) {
                    Text(
                        text = stringResource(R.string.overwrite_button),
                        fontWeight = FontWeight.SemiBold
                    )
                }

                TextButton(
                    onClick = onChangeName,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("conflict_change_name_button")
                ) {
                    Text(
                        text = stringResource(R.string.change_name_button),
                        fontWeight = FontWeight.Normal
                    )
                }

                TextButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("conflict_cancel_button")
                ) {
                    Text(
                        text = stringResource(R.string.cancel),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        dismissButton = null,
        modifier = modifier.testTag("overwrite_warning_dialog")
    )
}
