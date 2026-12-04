package com.dritimer.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.dritimer.app.BuildConfig
import com.dritimer.app.R
import com.dritimer.app.data.PreferencesManager
import com.dritimer.app.model.TimerState
import com.dritimer.app.ui.components.BatteryOptimizationDialog
import com.dritimer.app.ui.components.ModeToggles
import com.dritimer.app.ui.components.OverwriteWarningDialog
import com.dritimer.app.ui.components.SavePresetDialog
import com.dritimer.app.ui.components.SavedTimersSheet
import com.dritimer.app.ui.components.TimerControls
import com.dritimer.app.ui.components.TimerDisplay
import com.dritimer.app.ui.components.TimerInputs
import com.dritimer.app.ui.components.isBatteryOptimizationIgnored

@Composable
fun MainScreen(
    viewModel: TimerViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val uriHandler = LocalUriHandler.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val timerState by viewModel.timerState.collectAsStateWithLifecycle()
    val isFinishing by viewModel.isFinishing.collectAsStateWithLifecycle()
    val savedPresets by viewModel.savedPresets.collectAsStateWithLifecycle()

    LaunchedEffect(timerState) {
        if (timerState == TimerState.RUNNING) {
            focusManager.clearFocus()
        }
    }

    var showLicenseDialog by remember { mutableStateOf(false) }
    var showBatteryManualDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (!isGranted) {
            viewModel.onNotificationPermissionDenied()
        }
    }

    val undoLabel = stringResource(R.string.undo)

    LaunchedEffect(Unit) {
        viewModel.updateBatteryStatus(isBatteryOptimizationIgnored(context))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val isGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!isGranted && !viewModel.isNotificationPermissionRequested) {
                viewModel.setNotificationPermissionRequested(true)
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(showBatteryManualDialog) {
        if (!showBatteryManualDialog) {
            viewModel.updateBatteryStatus(isBatteryOptimizationIgnored(context))
        }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (!msg.isNullOrBlank()) {
            val result = if (uiState.lastDeletedPreset != null) {
                snackbarHostState.showSnackbar(
                    message = msg,
                    actionLabel = undoLabel,
                    duration = SnackbarDuration.Short
                )
            } else {
                snackbarHostState.showSnackbar(
                    message = msg,
                    duration = SnackbarDuration.Short
                )
            }
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.undoDeletePreset()
            }
            viewModel.dismissSnackbar()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = stringResource(R.string.app_name).uppercase(),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 2.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isBatteryIgnored = uiState.isBatteryIgnored
                    IconButton(
                        onClick = { showBatteryManualDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("battery_info_button")
                    ) {
                        Icon(
                            imageVector = if (isBatteryIgnored) Icons.Filled.BatteryStd else Icons.Filled.BatteryAlert,
                            contentDescription = stringResource(R.string.battery_info_desc),
                            tint = if (isBatteryIgnored) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.tertiary
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = { showLicenseDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("license_info_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = stringResource(R.string.license_desc),
                            tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    val (themeIcon, themeDesc) = when (uiState.themePreference) {
                        PreferencesManager.THEME_LIGHT -> Pair(Icons.Filled.LightMode, stringResource(R.string.theme_light_desc))
                        PreferencesManager.THEME_DARK -> Pair(Icons.Filled.DarkMode, stringResource(R.string.theme_dark_desc))
                        else -> Pair(Icons.Filled.BrightnessAuto, stringResource(R.string.theme_system_desc))
                    }

                    IconButton(
                        onClick = { viewModel.toggleTheme() },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("theme_toggle_button")
                    ) {
                        Icon(
                            imageVector = themeIcon,
                            contentDescription = themeDesc,
                            tint = when (uiState.themePreference) {
                                PreferencesManager.THEME_LIGHT -> MaterialTheme.colorScheme.tertiary
                                PreferencesManager.THEME_DARK -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f)
                            },
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            TimerDisplay(
                snapshotFlow = viewModel.timerSnapshot,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(6.dp))

            val isInputEnabled = timerState == TimerState.STOPPED
            TimerInputs(
                minutes = uiState.minutesInput,
                seconds = uiState.secondsInput,
                intervalSeconds = uiState.intervalInput,
                isEnabled = isInputEnabled,
                intervalsEnabled = uiState.intervalsEnabled,
                onIntervalsToggled = viewModel::onIntervalsToggled,
                hasError = uiState.isIntervalTooLarge || uiState.errorText != null,
                errorMessage = uiState.errorText ?: if (uiState.isIntervalTooLarge) {
                    stringResource(R.string.error_small_greater_or_equal)
                } else null,
                onMinutesChanged = viewModel::onMinutesChanged,
                onSecondsChanged = viewModel::onSecondsChanged,
                onIntervalChanged = viewModel::onIntervalChanged,
                onIncrementMinutes = viewModel::incrementMinutes,
                onDecrementMinutes = viewModel::decrementMinutes,
                onIncrementSeconds = viewModel::incrementSeconds,
                onDecrementSeconds = viewModel::decrementSeconds,
                onIncrementInterval = viewModel::incrementInterval,
                onDecrementInterval = viewModel::decrementInterval
            )

            Spacer(modifier = Modifier.height(14.dp))

            ModeToggles(
                signalMode = uiState.signalMode,
                endMode = uiState.endMode,
                isEndModeLocked = timerState != TimerState.STOPPED || !uiState.intervalsEnabled,
                onSignalToggle = viewModel::onSignalModeToggled,
                onEndModeToggle = viewModel::onEndModeToggled
            )

            Spacer(modifier = Modifier.height(18.dp))

            TimerControls(
                state = timerState,
                canStart = uiState.canStart,
                onStart = {
                    focusManager.clearFocus()
                    viewModel.onStartClicked()
                },
                onPause = viewModel::onPauseClicked,
                onResume = viewModel::onResumeClicked,
                onStop = viewModel::onStopClicked,
                isFinishing = isFinishing
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 2.dp,
                    modifier = Modifier.size(52.dp)
                ) {
                    IconButton(
                        onClick = viewModel::openSaveDialog,
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("save_preset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Save,
                            contentDescription = stringResource(R.string.desc_save_timer),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.size(24.dp))

                val isTimerStopped = timerState == TimerState.STOPPED
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 2.dp,
                    modifier = Modifier.size(52.dp)
                ) {
                    IconButton(
                        onClick = viewModel::openSavedSheet,
                        enabled = isTimerStopped,
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("open_saved_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Folder,
                            contentDescription = stringResource(R.string.desc_saved_timers),
                            tint = if (isTimerStopped) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                            },
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }

    SavedTimersSheet(
        isOpen = uiState.isSavedSheetOpen,
        presets = savedPresets,
        onDismiss = viewModel::dismissSavedSheet,
        onSelectPreset = viewModel::loadPreset,
        onDeletePreset = viewModel::deletePreset
    )

    SavePresetDialog(
        isOpen = uiState.isSaveDialogOpen,
        presetName = uiState.presetNameInput,
        onNameChanged = viewModel::onPresetNameChanged,
        onConfirm = viewModel::confirmSavePreset,
        onDismiss = viewModel::dismissSaveDialog,
        existingPresets = savedPresets
    )

    OverwriteWarningDialog(
        isOpen = uiState.conflictingPreset != null,
        conflictingPreset = uiState.conflictingPreset,
        currentTotalSeconds = uiState.totalDurationSeconds,
        currentIntervalSeconds = if (uiState.intervalsEnabled) uiState.intervalDurationSeconds else 0,
        currentSignalMode = uiState.signalMode,
        currentEndMode = uiState.endMode,
        onOverwrite = viewModel::confirmOverwritePreset,
        onSaveAsCopy = viewModel::savePresetAsCopy,
        onChangeName = viewModel::changePresetName,
        onDismiss = viewModel::dismissOverwriteWarning
    )

    BatteryOptimizationDialog(
        isOpen = uiState.showBatteryPrompt || showBatteryManualDialog,
        onDismiss = {
            showBatteryManualDialog = false
            viewModel.dismissBatteryPrompt()
        }
    )

    if (showLicenseDialog) {
        AlertDialog(
            onDismissRequest = { showLicenseDialog = false },
            title = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val isDarkTheme = when (uiState.themePreference) {
                        PreferencesManager.THEME_LIGHT -> false
                        PreferencesManager.THEME_DARK -> true
                        else -> isSystemInDarkTheme()
                    }
                    val dialogZnak = if (isDarkTheme) R.drawable.ic_pandora_znak_dark else R.drawable.ic_pandora_znak_light
                    val dialogSlovo = if (isDarkTheme) R.drawable.ic_pandora_slovo_dark else R.drawable.ic_pandora_slovo_light
                    Image(
                        painter = painterResource(id = dialogZnak),
                        contentDescription = stringResource(R.string.creator_logo_desc),
                        modifier = Modifier.size(width = 120.dp, height = 90.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Image(
                        painter = painterResource(id = dialogSlovo),
                        contentDescription = stringResource(R.string.creator_name_desc),
                        modifier = Modifier.size(width = 110.dp, height = 20.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.app_name),
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(R.string.about_license),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.about_desc),
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                    )
                    Text(
                        text = stringResource(R.string.about_source_gitlab),
                        modifier = Modifier.clickable {
                            uriHandler.openUri("https://gitlab.com/pandoranrsk-group/dri-timer")
                        },
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(R.string.about_source_github),
                        modifier = Modifier.clickable {
                            uriHandler.openUri("https://github.com/pandoranrsk-web/DRI-Timer")
                        },
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(R.string.about_copyright),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showLicenseDialog = false },
                    modifier = Modifier.testTag("close_license_dialog_button")
                ) {
                    Text(stringResource(R.string.close))
                }
            }
        )
    }
}
