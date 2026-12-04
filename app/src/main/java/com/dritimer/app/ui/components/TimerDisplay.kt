package com.dritimer.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dritimer.app.R
import kotlinx.coroutines.flow.StateFlow
import com.dritimer.app.model.EndMode
import com.dritimer.app.model.TimerSnapshot
import com.dritimer.app.model.TimerState

@Composable
fun TimerDisplay(
    snapshotFlow: StateFlow<TimerSnapshot>,
    modifier: Modifier = Modifier
) {
    val snapshot by snapshotFlow.collectAsStateWithLifecycle()
    TimerDisplay(snapshot = snapshot, modifier = modifier)
}

@Composable
fun TimerDisplay(
    snapshot: TimerSnapshot,
    modifier: Modifier = Modifier
) {
    val totalDurationMs = (snapshot.effectiveTotalSeconds * 1000L).coerceAtLeast(1L).toFloat()
    val totalProgress = if (snapshot.state == TimerState.STOPPED) {
        0f
    } else {
        (snapshot.elapsedMillis.toFloat() / totalDurationMs).coerceIn(0f, 1f)
    }

    val isIndependentTail = snapshot.endMode == EndMode.INDEPENDENT &&
        snapshot.intervalDurationSeconds > 0 &&
        (snapshot.completedSegments + 1) >= snapshot.totalSegments &&
        (snapshot.totalDurationSeconds % snapshot.intervalDurationSeconds) != 0

    val currentSegmentDurationSec = if (isIndependentTail) {
        snapshot.totalDurationSeconds % snapshot.intervalDurationSeconds
    } else {
        snapshot.intervalDurationSeconds
    }

    val intervalDurationMs = (currentSegmentDurationSec * 1000L).coerceAtLeast(1L).toFloat()
    val intervalElapsedMs = if (snapshot.intervalDurationSeconds > 0) {
        (snapshot.elapsedMillis % (snapshot.intervalDurationSeconds * 1000L)).toFloat()
    } else 0f
    val intervalProgress = if (snapshot.state == TimerState.STOPPED) {
        0f
    } else {
        (intervalElapsedMs / intervalDurationMs).coerceIn(0f, 1f)
    }

    val animatedTotalProgress by animateFloatAsState(
        targetValue = totalProgress,
        animationSpec = tween(150, easing = LinearEasing),
        label = "totalProgress"
    )

    val animatedIntervalProgress by animateFloatAsState(
        targetValue = intervalProgress,
        animationSpec = if (intervalProgress < 0.05f && snapshot.state == TimerState.RUNNING) {
            snap()
        } else {
            tween(150, easing = LinearEasing)
        },
        label = "intervalProgress"
    )

    val isRoundedUp = snapshot.isAlignedRoundedUp
    val mainTimeColor by animateColorAsState(
        targetValue = if (isRoundedUp) {
            MaterialTheme.colorScheme.tertiary
        } else {
            MaterialTheme.colorScheme.onBackground
        },
        label = "mainTimeColor"
    )

    val greenColor = MaterialTheme.colorScheme.primary
    val orangeColor = MaterialTheme.colorScheme.tertiary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        val canvasSize = minOf(maxWidth - 16.dp, 280.dp).coerceAtLeast(220.dp)
        Canvas(
            modifier = Modifier
                .size(canvasSize)
                .testTag("timer_canvas")
        ) {
            val strokeWidthOuter = 9.dp.toPx()
            val strokeWidthInner = 6.dp.toPx()
            val gap = 16.dp.toPx()

            val diameterOuter = size.minDimension - strokeWidthOuter
            val topLeftOuter = Offset(
                (size.width - diameterOuter) / 2f,
                (size.height - diameterOuter) / 2f
            )

            drawArc(
                color = trackColor.copy(alpha = 0.35f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeftOuter,
                size = Size(diameterOuter, diameterOuter),
                style = Stroke(width = strokeWidthOuter)
            )

            val outerProgressColor = orangeColor
            val outerSweep = (360f * (1f - animatedTotalProgress)).coerceIn(0f, 359.99f)
            if (outerSweep > 0.5f) {
                drawArc(
                    color = outerProgressColor,
                    startAngle = -90f,
                    sweepAngle = outerSweep,
                    useCenter = false,
                    topLeft = topLeftOuter,
                    size = Size(diameterOuter, diameterOuter),
                    style = Stroke(width = strokeWidthOuter, cap = StrokeCap.Round)
                )
            }

            if (snapshot.intervalsEnabled) {
                val diameterInner = diameterOuter - (gap * 2)
                val topLeftInner = Offset(
                    (size.width - diameterInner) / 2f,
                    (size.height - diameterInner) / 2f
                )

                drawArc(
                    color = trackColor.copy(alpha = 0.25f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeftInner,
                    size = Size(diameterInner, diameterInner),
                    style = Stroke(width = strokeWidthInner)
                )

                val innerSweep = (360f * (1f - animatedIntervalProgress)).coerceIn(0f, 359.99f)
                if (innerSweep > 0.5f) {
                    drawArc(
                        color = greenColor,
                        startAngle = -90f,
                        sweepAngle = innerSweep,
                        useCenter = false,
                        topLeft = topLeftInner,
                        size = Size(diameterInner, diameterInner),
                        style = Stroke(width = strokeWidthInner, cap = StrokeCap.Round)
                    )
                }
            }
        }

        CenterTimeContent(
            totalRemainingSeconds = snapshot.totalRemainingSeconds,
            intervalRemainingSeconds = snapshot.intervalRemainingSeconds,
            completedSegments = snapshot.completedSegments,
            totalSegments = snapshot.totalSegments,
            state = snapshot.state,
            isRoundedUp = isRoundedUp,
            intervalsEnabled = snapshot.intervalsEnabled,
            mainTimeColor = mainTimeColor,
            greenColor = greenColor,
            orangeColor = orangeColor,
            modifier = Modifier.padding(horizontal = 24.dp)
        )
    }
}

@Composable
private fun CenterTimeContent(
    totalRemainingSeconds: Long,
    intervalRemainingSeconds: Long,
    completedSegments: Int,
    totalSegments: Int,
    state: TimerState,
    isRoundedUp: Boolean,
    intervalsEnabled: Boolean,
    mainTimeColor: androidx.compose.ui.graphics.Color,
    greenColor: androidx.compose.ui.graphics.Color,
    orangeColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    val mins = totalRemainingSeconds / 60
    val secs = totalRemainingSeconds % 60
    val timeFormatted = "%02d:%02d".format(mins, secs)

    val intMins = intervalRemainingSeconds / 60
    val intSecs = intervalRemainingSeconds % 60
    val intervalFormatted = "%02d:%02d".format(intMins, intSecs)

    val currentSegment = if (state == TimerState.STOPPED) {
        0
    } else {
        (completedSegments + 1).coerceAtMost(totalSegments)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = timeFormatted,
                fontSize = 52.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = mainTimeColor,
                letterSpacing = (-1).sp,
                modifier = Modifier.testTag("total_time_text")
            )

            if (isRoundedUp) {
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = CircleShape,
                    color = orangeColor.copy(alpha = 0.18f),
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.ArrowUpward,
                            contentDescription = stringResource(R.string.desc_rounded_up),
                            tint = orangeColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        if (intervalsEnabled) {
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.testTag("sub_time_row")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(end = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Repeat,
                        contentDescription = stringResource(R.string.desc_interval),
                        tint = greenColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = intervalFormatted,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f),
                        modifier = Modifier.testTag("interval_time_text")
                    )
                }

                Text(
                    text = "•",
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.padding(end = 12.dp)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Layers,
                        contentDescription = stringResource(R.string.desc_segments),
                        tint = orangeColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "$currentSegment/$totalSegments",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                        modifier = Modifier.testTag("segment_counter_text")
                    )
                }
            }
        }
    }
}
