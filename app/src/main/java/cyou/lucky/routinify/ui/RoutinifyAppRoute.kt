package cyou.lucky.routinify.ui

import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import cyou.lucky.routinify.R
import cyou.lucky.routinify.domain.BatteryOptimizationCard
import cyou.lucky.routinify.domain.RoutinifyDatabase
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

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message.resolve(context))
        }
    }

    when (val state = uiState) {
        RoutinifyUiState.Loading -> LoadingScreen(modifier = modifier)
        is RoutinifyUiState.Content -> RoutinifyAppContent(
            database = state.database,
            batteryCard = batteryOptimizationCard(context),
            snackbarHostState = snackbarHostState,
            onCompleteOnboarding = viewModel::completeOnboarding,
            onSuppressBatteryPrompt = viewModel::suppressBatteryPrompt,
            onOpenBatterySettings = { openBatteryOptimizationSettings(context) },
            onRequestIgnoreBatteryOptimization = { requestIgnoreBatteryOptimization(context) },
            onOpenDndSettings = { openDndSettings(context) },
            onGenerateNextMonthOccurrences = viewModel::generateNextMonthOccurrences,
            onCompleteTask = viewModel::completeTask,
            onCompleteOccurrence = viewModel::completeOccurrence,
            onReopenTask = viewModel::reopenTask,
            onArchiveTask = viewModel::deleteTask,
            onMarkTaskSubtask = viewModel::markTaskSubtask,
            onEditTaskRequest = viewModel::editTask,
            onCreateTaskRequest = viewModel::createTask,
            onEditRoutineRequest = viewModel::editRoutine,
            onCreateRoutineRequest = viewModel::createRoutine,
            onMarkOccurrenceSubtask = viewModel::markOccurrenceSubtask,
            onPauseRoutine = viewModel::pauseRoutineForWeek,
            onResumeRoutine = viewModel::resumeRoutine,
            onQuietHoursToggle = {
                viewModel.updateQuietHours(!state.database.userSettings.quietHoursEnabled)
            },
            onCreateBackup = viewModel::createBackup,
            onRestoreBackup = viewModel::restoreBackup,
            modifier = modifier,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutinifyAppContent(
    database: RoutinifyDatabase,
    batteryCard: BatteryOptimizationCard,
    snackbarHostState: SnackbarHostState,
    onCompleteOnboarding: () -> Unit,
    onSuppressBatteryPrompt: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onRequestIgnoreBatteryOptimization: () -> Unit,
    onOpenDndSettings: () -> Unit,
    onGenerateNextMonthOccurrences: () -> Unit,
    onCompleteTask: (String) -> Unit,
    onCompleteOccurrence: (String) -> Unit,
    onReopenTask: (String) -> Unit,
    onArchiveTask: (String) -> Unit,
    onMarkTaskSubtask: (String, String, cyou.lucky.routinify.domain.SubtaskStatus) -> Unit,
    onEditTaskRequest: (String, String, String, String, String, String) -> Unit,
    onCreateTaskRequest: (String, String, String, String, String) -> Unit,
    onEditRoutineRequest: (String, String, String, String, String, String, String) -> Unit,
    onCreateRoutineRequest: (String, String, String, String, String, String) -> Unit,
    onMarkOccurrenceSubtask: (String, String, cyou.lucky.routinify.domain.SubtaskStatus) -> Unit,
    onPauseRoutine: (String) -> Unit,
    onResumeRoutine: (String) -> Unit,
    onQuietHoursToggle: () -> Unit,
    onCreateBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var editorTarget by remember { mutableStateOf<EditorTarget?>(null) }
    var confirmationAction by remember { mutableStateOf<ConfirmationAction?>(null) }
    var showBatteryDialog by rememberSaveable { mutableStateOf(false) }
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = AppDestination.fromDestination(navBackStackEntry?.destination)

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
            onFinish = onCompleteOnboarding,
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
                        onClick = { navController.navigateToTopLevel(destination) },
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
                                TextButton(onClick = onGenerateNextMonthOccurrences) {
                                    Text(stringResource(R.string.action_generate))
                                }
                            }
                        },
                    )
                },
                floatingActionButton = {
                    val fabAction = currentDestination.fabAction()
                    if (fabAction != null) {
                        val fabDescription = stringResource(fabAction.contentDescriptionResId)
                        FloatingActionButton(
                            modifier = Modifier.semantics {
                                contentDescription = fabDescription
                            },
                            onClick = {
                                editorTarget = when (currentDestination) {
                                    AppDestination.DASHBOARD,
                                    AppDestination.TASKS -> EditorTarget.NewTask

                                    AppDestination.ROUTINES -> EditorTarget.NewRoutine
                                    AppDestination.STATS,
                                    AppDestination.HELP,
                                    AppDestination.SETTINGS -> null
                                }
                            },
                        ) {
                            Text(stringResource(R.string.action_add))
                        }
                    }
                },
            ) { scaffoldPadding ->
                Box(
                    modifier = modifier
                        .fillMaxSize()
                        .padding(scaffoldPadding),
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = DashboardRoute,
                    ) {
                        composable<DashboardRoute> {
                            DashboardScreen(
                                database = database,
                                onCreateTask = { editorTarget = EditorTarget.NewTask },
                                onCreateRoutine = { editorTarget = EditorTarget.NewRoutine },
                                onCompleteTask = onCompleteTask,
                                onCompleteOccurrence = onCompleteOccurrence,
                            )
                        }
                        composable<TasksRoute> {
                            TasksScreen(
                                database = database,
                                onEdit = { editorTarget = EditorTarget.EditTask(it.id) },
                                onComplete = onCompleteTask,
                                onReopen = onReopenTask,
                                onDelete = {
                                    confirmationAction = ConfirmationAction.ArchiveTask(it)
                                },
                                onSubtask = onMarkTaskSubtask,
                            )
                        }
                        composable<RoutinesRoute> {
                            RoutinesScreen(
                                database = database,
                                onEdit = { editorTarget = EditorTarget.EditRoutine(it.id) },
                                onCompleteOccurrence = onCompleteOccurrence,
                                onSubtask = onMarkOccurrenceSubtask,
                                onPause = onPauseRoutine,
                                onResume = onResumeRoutine,
                            )
                        }
                        composable<StatisticsRoute> {
                            StatisticsScreen(database = database)
                        }
                        composable<HelpRoute> {
                            HelpScreen()
                        }
                        composable<SettingsRoute> {
                            SettingsScreen(
                                database = database,
                                batteryCard = batteryCard,
                                onOpenBatterySettings = onOpenBatterySettings,
                                onOpenDndSettings = onOpenDndSettings,
                                onQuietHoursToggle = onQuietHoursToggle,
                                onCreateBackup = onCreateBackup,
                                onRestoreBackup = {
                                    confirmationAction = ConfirmationAction.RestoreBackup
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showBatteryDialog) {
        BatteryOptimizationDialog(
            onAccept = {
                showBatteryDialog = false
                onRequestIgnoreBatteryOptimization()
            },
            onDecline = { showBatteryDialog = false },
            onDoNotShowAgain = {
                showBatteryDialog = false
                onSuppressBatteryPrompt()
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
                onArchiveTask(action.taskId)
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
                onRestoreBackup()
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
            onCreateTaskRequest(name, desc, schedule, subtasks, deadline)
            editorTarget = null
        },
        onEditTask = { id, name, desc, schedule, subtasks, deadline ->
            onEditTaskRequest(id, name, desc, schedule, subtasks, deadline)
            editorTarget = null
        },
        onCreateRoutine = { name, desc, schedule, subtasks, frequency, deadline ->
            onCreateRoutineRequest(name, desc, schedule, subtasks, frequency, deadline)
            editorTarget = null
        },
        onEditRoutine = { id, name, desc, schedule, subtasks, frequency, deadline ->
            onEditRoutineRequest(id, name, desc, schedule, subtasks, frequency, deadline)
            editorTarget = null
        },
    )
}

private data class FabAction(
    val contentDescriptionResId: Int,
)

private fun AppDestination.fabAction(): FabAction? = when (this) {
    AppDestination.DASHBOARD,
    AppDestination.TASKS -> FabAction(R.string.action_new_task)

    AppDestination.ROUTINES -> FabAction(R.string.action_new_routine)
    AppDestination.STATS,
    AppDestination.HELP,
    AppDestination.SETTINGS -> null
}

private fun NavHostController.navigateToTopLevel(destination: AppDestination) {
    navigate(destination.route) {
        launchSingleTop = true
        restoreState = true
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
    }
}

private fun batteryOptimizationCard(context: Context): BatteryOptimizationCard {
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    val ignoring = powerManager.isIgnoringBatteryOptimizations(context.packageName)
    return RoutinifyEngine.mapBatteryOptimization(ignoring, powerManager.isPowerSaveMode)
}

private fun requestIgnoreBatteryOptimization(context: Context) {
    val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
        data = "package:${context.packageName}".toUri()
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}

private fun openBatteryOptimizationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

private fun openDndSettings(context: Context) {
    val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}
