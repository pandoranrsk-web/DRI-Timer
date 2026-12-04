package com.dritimer.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AltRoute
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dritimer.app.R
import com.dritimer.app.model.EndMode
import com.dritimer.app.model.SignalMode

@Composable
fun ModeToggles(
    signalMode: SignalMode,
    endMode: EndMode,
    isEndModeLocked: Boolean,
    onSignalToggle: () -> Unit,
    onEndModeToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SegmentedTogglePill(
            leftIcon = Icons.AutoMirrored.Filled.VolumeUp,
            leftDesc = stringResource(R.string.desc_sound),
            isLeftActive = signalMode == SignalMode.SOUND,
            leftActiveColor = MaterialTheme.colorScheme.primary,
            rightIcon = Icons.Filled.Vibration,
            rightDesc = stringResource(R.string.desc_vibration),
            isRightActive = signalMode == SignalMode.VIBRATION,
            rightActiveColor = MaterialTheme.colorScheme.tertiary,
            onToggle = onSignalToggle,
            modifier = Modifier
                .weight(1f)
                .testTag("signal_mode_toggle")
        )

        SegmentedTogglePill(
            leftIcon = Icons.AutoMirrored.Filled.AltRoute,
            leftDesc = stringResource(R.string.desc_independent),
            isLeftActive = endMode == EndMode.INDEPENDENT,
            leftActiveColor = MaterialTheme.colorScheme.primary,
            rightIcon = Icons.Filled.VerticalAlignTop,
            rightDesc = stringResource(R.string.desc_alignment),
            isRightActive = endMode == EndMode.ALIGNMENT,
            rightActiveColor = MaterialTheme.colorScheme.tertiary,
            onToggle = onEndModeToggle,
            enabled = !isEndModeLocked,
            modifier = Modifier
                .weight(1f)
                .testTag("end_mode_toggle")
        )
    }
}

@Composable
private fun SegmentedTogglePill(
    leftIcon: ImageVector,
    leftDesc: String,
    isLeftActive: Boolean,
    leftActiveColor: Color,
    rightIcon: ImageVector,
    rightDesc: String,
    isRightActive: Boolean,
    rightActiveColor: Color,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val borderColor = MaterialTheme.colorScheme.surfaceVariant
    val inactiveTint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 0.55f else 0.25f)

    Box(
        modifier = modifier
            .height(52.dp)
            .background(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(26.dp)
            )
            .border(
                width = 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(26.dp)
            )
            .clip(RoundedCornerShape(26.dp))
            .clickable(enabled = enabled, onClick = onToggle)
            .padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val leftBg by animateColorAsState(
                targetValue = if (isLeftActive) leftActiveColor else MaterialTheme.colorScheme.surface,
                label = "leftBg"
            )
            val leftTint by animateColorAsState(
                targetValue = if (isLeftActive) Color.White else inactiveTint,
                label = "leftTint"
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .background(leftBg, shape = CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = leftIcon,
                    contentDescription = leftDesc,
                    tint = leftTint,
                    modifier = Modifier.size(20.dp)
                )
            }

            val rightBg by animateColorAsState(
                targetValue = if (isRightActive) rightActiveColor else MaterialTheme.colorScheme.surface,
                label = "rightBg"
            )
            val rightTint by animateColorAsState(
                targetValue = if (isRightActive) Color.White else inactiveTint,
                label = "rightTint"
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .background(rightBg, shape = CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = rightIcon,
                    contentDescription = rightDesc,
                    tint = rightTint,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
