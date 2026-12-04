package com.dritimer.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dritimer.app.R
import com.dritimer.app.model.TimerState

@Composable
fun TimerControls(
    state: TimerState,
    canStart: Boolean,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    isFinishing: Boolean = false,
    modifier: Modifier = Modifier
) {
    val pauseLabel = stringResource(R.string.action_pause)
    val resumeLabel = stringResource(R.string.action_resume)
    val stopLabel = stringResource(R.string.action_stop)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        when (state) {
            TimerState.STOPPED -> {
                BigActionButton(
                    icon = Icons.Filled.PlayArrow,
                    contentDesc = stringResource(R.string.start),
                    bgColor = if (canStart) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    iconTint = if (canStart) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    onClick = onStart,
                    testTag = "start_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }
            TimerState.RUNNING -> {
                BigActionButton(
                    icon = Icons.Filled.Pause,
                    contentDesc = pauseLabel,
                    bgColor = if (isFinishing) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.tertiary,
                    iconTint = if (isFinishing) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f) else Color.White,
                    onClick = onPause,
                    enabled = !isFinishing,
                    testTag = "pause_button",
                    modifier = Modifier.weight(1f)
                )

                BigActionButton(
                    icon = Icons.Filled.Stop,
                    contentDesc = stopLabel,
                    bgColor = MaterialTheme.colorScheme.error,
                    iconTint = Color.White,
                    onClick = onStop,
                    testTag = "stop_button",
                    modifier = Modifier.weight(1f)
                )
            }
            TimerState.PAUSED -> {
                BigActionButton(
                    icon = Icons.Filled.PlayArrow,
                    contentDesc = resumeLabel,
                    bgColor = MaterialTheme.colorScheme.primary,
                    iconTint = MaterialTheme.colorScheme.onPrimary,
                    onClick = onResume,
                    testTag = "resume_button",
                    modifier = Modifier.weight(1f)
                )

                BigActionButton(
                    icon = Icons.Filled.Stop,
                    contentDesc = stopLabel,
                    bgColor = MaterialTheme.colorScheme.error,
                    iconTint = Color.White,
                    onClick = onStop,
                    testTag = "stop_button",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BigActionButton(
    icon: ImageVector,
    contentDesc: String,
    bgColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Box(
        modifier = modifier
            .height(68.dp)
            .background(bgColor, shape = RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = iconTint,
            modifier = Modifier.size(36.dp)
        )
    }
}
