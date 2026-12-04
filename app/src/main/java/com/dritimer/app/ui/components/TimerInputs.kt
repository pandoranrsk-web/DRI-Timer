package com.dritimer.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import com.dritimer.app.R
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun TimerInputs(
    minutes: String,
    seconds: String,
    intervalSeconds: String,
    isEnabled: Boolean,
    intervalsEnabled: Boolean,
    onIntervalsToggled: (Boolean) -> Unit,
    hasError: Boolean,
    errorMessage: String?,
    onMinutesChanged: (String) -> Unit,
    onSecondsChanged: (String) -> Unit,
    onIntervalChanged: (String) -> Unit,
    onIncrementMinutes: () -> Unit,
    onDecrementMinutes: () -> Unit,
    onIncrementSeconds: () -> Unit,
    onDecrementSeconds: () -> Unit,
    onIncrementInterval: () -> Unit,
    onDecrementInterval: () -> Unit,
    modifier: Modifier = Modifier
) {
    val errorColor = MaterialTheme.colorScheme.error
    val normalBorder = MaterialTheme.colorScheme.surfaceVariant

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(134.dp)
                    .background(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(22.dp)
                    )
                    .border(
                        width = if (hasError) 2.dp else 1.dp,
                        color = if (hasError) errorColor else normalBorder,
                        shape = RoundedCornerShape(22.dp)
                    )
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    SwipeableDigitColumn(
                        value = minutes,
                        onValueChange = onMinutesChanged,
                        onIncrement = onIncrementMinutes,
                        onDecrement = onDecrementMinutes,
                        enabled = isEnabled,
                        testTag = "minutes_input",
                        modifier = Modifier.width(48.dp)
                    )

                    Text(
                        text = ":",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )

                    SwipeableDigitColumn(
                        value = seconds,
                        onValueChange = onSecondsChanged,
                        onIncrement = onIncrementSeconds,
                        onDecrement = onDecrementSeconds,
                        enabled = isEnabled,
                        testTag = "seconds_input",
                        modifier = Modifier.width(48.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(134.dp)
                    .background(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(22.dp)
                    )
                    .border(
                        width = if (hasError) 2.dp else 1.dp,
                        color = if (hasError) errorColor else normalBorder,
                        shape = RoundedCornerShape(22.dp)
                    )
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    SwipeableDigitColumn(
                        value = intervalSeconds,
                        onValueChange = onIntervalChanged,
                        onIncrement = onIncrementInterval,
                        onDecrement = onDecrementInterval,
                        enabled = isEnabled && intervalsEnabled,
                        testTag = "interval_input",
                        modifier = Modifier.width(52.dp)
                    )

                    Text(
                        text = "s",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.padding(start = 2.dp)
                    )

                    val intervalDescription = stringResource(R.string.desc_interval)
                    Switch(
                        checked = intervalsEnabled,
                        onCheckedChange = onIntervalsToggled,
                        enabled = isEnabled,
                        modifier = Modifier
                            .padding(start = 6.dp)
                            .testTag("interval_enabled_switch")
                            .semantics { contentDescription = intervalDescription }
                    )
                }
            }
        }

        if (hasError && !errorMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("input_error_text")
            )
        }
    }
}

@Composable
private fun SwipeableDigitColumn(
    value: String,
    onValueChange: (String) -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    enabled: Boolean,
    testTag: String,
    modifier: Modifier = Modifier
) {
    var accumulatedDrag by remember { mutableFloatStateOf(0f) }
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val dragThresholdPx = remember(density) { with(density) { 20.dp.toPx() } }

    val currentIncrement by rememberUpdatedState(onIncrement)
    val currentDecrement by rememberUpdatedState(onDecrement)

    val swipeModifier = if (enabled) {
        Modifier.pointerInput(enabled) {
            detectVerticalDragGestures(
                onDragStart = { accumulatedDrag = 0f },
                onDragEnd = { accumulatedDrag = 0f },
                onDragCancel = { accumulatedDrag = 0f },
                onVerticalDrag = { change, dragAmount ->
                    change.consume()
                    accumulatedDrag += dragAmount
                    var stepped = false
                    var steps = 0
                    while (accumulatedDrag <= -dragThresholdPx && steps < 5) {
                        accumulatedDrag += dragThresholdPx
                        currentIncrement()
                        stepped = true
                        steps++
                    }
                    if (accumulatedDrag <= -dragThresholdPx) accumulatedDrag = 0f

                    steps = 0
                    while (accumulatedDrag >= dragThresholdPx && steps < 5) {
                        accumulatedDrag -= dragThresholdPx
                        currentDecrement()
                        stepped = true
                        steps++
                    }
                    if (accumulatedDrag >= dragThresholdPx) accumulatedDrag = 0f

                    if (stepped) {
                        try {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        } catch (ignored: Exception) {
                        }
                    }
                }
            )
        }
    } else {
        Modifier
    }

    val arrowColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 0.45f else 0.15f)
    val textColor = if (enabled) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
    }

    Column(
        modifier = modifier
            .then(swipeModifier)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .heightIn(min = 48.dp)
                .clickable(enabled = enabled, onClick = currentIncrement),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.KeyboardArrowUp,
                contentDescription = stringResource(R.string.desc_increase),
                tint = arrowColor,
                modifier = Modifier.size(24.dp)
            )
        }

        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = { focusManager.clearFocus() }
            ),
            textStyle = TextStyle(
                color = textColor,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                textAlign = TextAlign.Center
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            decorationBox = { innerTextField ->
                Box(contentAlignment = Alignment.Center) {
                    if (value.isEmpty()) {
                        Text(
                            text = "00",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
                            textAlign = TextAlign.Center
                        )
                    }
                    innerTextField()
                }
            }
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .heightIn(min = 48.dp)
                .clickable(enabled = enabled, onClick = currentDecrement),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = stringResource(R.string.desc_decrease),
                tint = arrowColor,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
