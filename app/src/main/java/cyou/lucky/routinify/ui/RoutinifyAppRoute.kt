package cyou.lucky.routinify.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cyou.lucky.routinify.R
import cyou.lucky.routinify.domain.BatteryOptimizationCard
import cyou.lucky.routinify.domain.RoutinifyEngine

private sealed interface ConfirmationAction {
    data class ArchiveTask(val taskId: String) : ConfirmationAction
    data object RestoreBackup : ConfirmationAction
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutinifyAppRoute(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val viewModel: RoutinifyAppViewModel = viewModel(
        factory = RoutinifyAppViewModel.factory(context.applicationContext),
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var currentDestination by rememberSaveable { mutableStateOf(AppDestination.DASHBOARD) }
    var editorTarget by remember { mutableStateOf<EditorTarget?>(null) }
    var confirmationAction by remember { mutableStateOf<ConfirmationAction?>(null) }
    var showBatteryDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message.resolve(context))
        }
    }

    when (val state = uiState) {
        RoutinifyUiState.Loading -> LoadingScreen(modifier = modifier)
        is RoutinifyUiState.Content -> {
            val database = state.database
            val batteryCard = batteryOptimizationCard(context)

            LaunchedEffect(
                database.userSettings.batteryPromptSuppressed,
                database.userSettings.onboardingCompleted,
                batteryCard,
            ) {
                showBatteryDialog = database.userSettings.onboardingCompleted &&
                    !database.userSettings.batteryPromptSuppressed &&
                    batteryCard != BatteryOptimizationCard.GREEN
            }

            if (!database.userSettings.onboardingCompleted) {
                OnboardingScreen(
                    onFinish = viewModel::completeOnboarding,
                    modifier = modifier,
                )
            } else {
                NavigationSuiteScaffold(
                    navigationSuiteItems = {
                        AppDestination.entries.forEach { destination ->
                            item(
                                icon = {
                                    Icon(
                                        painter = painterResource(destination.iconResId),
                                        contentDescription = stringResource(destination.labelResId),
                                    )
                                },
                                label = { Text(stringResource(destination.labelResId)) },
                                selected = currentDestination == destination,
                                onClick = { currentDestination = destination },
                            )
                        }
                    },
                ) {
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        topBar = {
                            TopAppBar(
                                title = { Text(stringResource(currentDestination.labelResId)) },
                                actions = {
                                    if (currentDestination == AppDestination.ROUTINES) {
                                        TextButton(onClick = viewModel::generateNextMonthOccurrences) {
                                            Text(stringResource(R.string.action_generate))
                                        }
                                    }
                                },
                            )
                        },
                        floatingActionButton = {
                            when (currentDestination) {
                                AppDestination.DASHBOARD,
                                AppDestination.TASKS -> FloatingActionButton(onClick = { editorTarget = EditorTarget.NewTask }) {
                                    Text("+")
                                }
                                AppDestination.ROUTINES -> FloatingActionButton(onClick = { editorTarget = EditorTarget.NewRoutine }) {
                                    Text("+")
                                }
                                AppDestination.STATS,
                                AppDestination.HELP,
                                AppDestination.SETTINGS -> Unit
                            }
                        },
                        bottomBar = {
                            NavigationBar {
                                AppDestination.entries.forEach { destination ->
                                    NavigationBarItem(
                                        selected = currentDestination == destination,
                                        onClick = { currentDestination = destination },
                                        icon = {
                                            Icon(
                                                painter = painterResource(destination.iconResId),
                                                contentDescription = stringResource(destination.labelResId),
                                            )
                                        },
                                        label = { Text(stringResource(destination.labelResId)) },
                                    )
                                }
                            }
                        },
                    ) { paddingValues ->
                        Box(
                            modifier = modifier
                                .fillMaxSize()
                                .padding(paddingValues),
                        ) {
                            when (currentDestination) {
                                AppDestination.DASHBOARD -> DashboardScreen(
                                    database = database,
                                    onCreateTask = { editorTarget = EditorTarget.NewTask },
                                    onCreateRoutine = { editorTarget = EditorTarget.NewRoutine },
                                    onCompleteTask = viewModel::completeTask,
                                    onCompleteOccurrence = viewModel::completeOccurrence,
                                )
                                AppDestination.TASKS -> TasksScreen(
                                    database = database,
                                    onEdit = { editorTarget = EditorTarget.EditTask(it.id) },
                                    onComplete = viewModel::completeTask,
                                    onReopen = viewModel::reopenTask,
                                    onDelete = { confirmationAction = ConfirmationAction.ArchiveTask(it) },
                                    onSubtask = viewModel::markTaskSubtask,
                                )
                                AppDestination.ROUTINES -> RoutinesScreen(
                                    database = database,
                                    onEdit = { editorTarget = EditorTarget.EditRoutine(it.id) },
                                    onCompleteOccurrence = viewModel::completeOccurrence,
                                    onSubtask = viewModel::markOccurrenceSubtask,
                                    onPause = viewModel::pauseRoutineForWeek,
                                    onResume = viewModel::resumeRoutine,
                                )
                                AppDestination.STATS -> StatisticsScreen(database = database)
                                AppDestination.HELP -> HelpScreen()
                                AppDestination.SETTINGS -> SettingsScreen(
                                    database = database,
                                    batteryCard = batteryCard,
                                    onOpenBatterySettings = { openBatteryOptimizationSettings(context) },
                                    onOpenDndSettings = { openDndSettings(context) },
                                    onQuietHoursToggle = {
                                        viewModel.updateQuietHours(!database.userSettings.quietHoursEnabled)
                                    },
                                    onCreateBackup = viewModel::createBackup,
                                    onRestoreBackup = { confirmationAction = ConfirmationAction.RestoreBackup },
                                )
                            }
                        }
                    }
                }
            }

            if (showBatteryDialog) {
                BatteryOptimizationDialog(
                    onAccept = {
                        showBatteryDialog = false
                        requestIgnoreBatteryOptimization(context)
                    },
                    onDecline = { showBatteryDialog = false },
                    onDoNotShowAgain = {
                        showBatteryDialog = false
                        viewModel.suppressBatteryPrompt()
                    },
                )
            }

            when (val action = confirmationAction) {
                is ConfirmationAction.ArchiveTask -> ConfirmActionDialog(
                    title = stringResource(R.string.dialog_confirm_archive_title),
                    body = stringResource(R.string.dialog_confirm_archive_body),
                    confirmLabel = stringResource(R.string.action_archive),
                    dismissLabel = stringResource(R.string.action_cancel),
                    onConfirm = {
                        confirmationAction = null
                        viewModel.deleteTask(action.taskId)
                    },
                    onDismiss = { confirmationAction = null },
                )
                ConfirmationAction.RestoreBackup -> ConfirmActionDialog(
                    title = stringResource(R.string.dialog_confirm_restore_title),
                    body = stringResource(R.string.dialog_confirm_restore_body),
                    confirmLabel = stringResource(R.string.action_restore_latest),
                    dismissLabel = stringResource(R.string.action_cancel),
                    onConfirm = {
                        confirmationAction = null
                        viewModel.restoreBackup()
                    },
                    onDismiss = { confirmationAction = null },
                )
                null -> Unit
            }

            EditorDialogHost(
                editorTarget = editorTarget,
                database = database,
                onDismiss = { editorTarget = null },
                onCreateTask = { name, desc, schedule, subtasks, deadline ->
                    viewModel.createTask(name, desc, schedule, subtasks, deadline)
                    editorTarget = null
                },
                onEditTask = { id, name, desc, schedule, subtasks, deadline ->
                    viewModel.editTask(id, name, desc, schedule, subtasks, deadline)
                    editorTarget = null
                },
                onCreateRoutine = { name, desc, schedule, subtasks, frequency, deadline ->
                    viewModel.createRoutine(name, desc, schedule, subtasks, frequency, deadline)
                    editorTarget = null
                },
                onEditRoutine = { id, name, desc, schedule, subtasks, frequency, deadline ->
                    viewModel.editRoutine(id, name, desc, schedule, subtasks, frequency, deadline)
                    editorTarget = null
                },
            )
        }
    }
}

private fun batteryOptimizationCard(context: Context): BatteryOptimizationCard {
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    val ignoring = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        powerManager.isIgnoringBatteryOptimizations(context.packageName)
    } else {
        true
    }
    return RoutinifyEngine.mapBatteryOptimization(ignoring, powerManager.isPowerSaveMode)
}

private fun requestIgnoreBatteryOptimization(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
    val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
        data = Uri.parse("package:${context.packageName}")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}

private fun openBatteryOptimizationSettings(context: Context) {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
    } else {
        Intent(Settings.ACTION_SETTINGS)
    }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

private fun openDndSettings(context: Context) {
    val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}
