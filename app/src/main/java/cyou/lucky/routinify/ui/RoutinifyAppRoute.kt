package cyou.lucky.routinify.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddTask
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import cyou.lucky.routinify.R
import cyou.lucky.routinify.domain.BatteryOptimizationCard
import cyou.lucky.routinify.domain.DashboardCard
import cyou.lucky.routinify.domain.RecurrenceRule
import cyou.lucky.routinify.domain.RoutinifyDatabase
import cyou.lucky.routinify.domain.RoutinifyEngine
import cyou.lucky.routinify.domain.ThemeMode
import cyou.lucky.routinify.ui.theme.RoutinifyTheme
import kotlinx.coroutines.launch

private sealed interface ConfirmationAction {
    data class ArchiveTask(val taskId: String) : ConfirmationAction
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
        RoutinifyUiState.Loading -> RoutinifyTheme {
            LoadingScreen(modifier = modifier)
        }

        is RoutinifyUiState.Content -> RoutinifyTheme(
            themeMode = state.database.userSettings.themeMode,
            dynamicColor = state.database.userSettings.dynamicColor,
        ) {
            RoutinifyAppContent(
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
                onUpdateDashboardVisibleCards = viewModel::updateDashboardVisibleCards,
                onResetDashboardVisibleCards = viewModel::resetDashboardVisibleCards,
                onThemeModeChange = viewModel::updateThemeMode,
                onDynamicColorChange = viewModel::updateDynamicColor,
                onCreateBackup = viewModel::createBackup,
                onExportBackup = viewModel::exportBackup,
                onImportBackup = viewModel::importBackup,
                modifier = modifier,
            )
        }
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
    onOpenDndSettings: () -> Boolean,
    onGenerateNextMonthOccurrences: () -> Unit,
    onCompleteTask: (String) -> Unit,
    onCompleteOccurrence: (String) -> Unit,
    onReopenTask: (String) -> Unit,
    onArchiveTask: (String) -> Unit,
    onMarkTaskSubtask: (String, String, cyou.lucky.routinify.domain.SubtaskStatus) -> Unit,
    onEditTaskRequest: (String, String, String, String, String, String) -> Unit,
    onCreateTaskRequest: (String, String, String, String, String) -> Unit,
    onEditRoutineRequest: (String, String, String, String, String, RecurrenceRule, String) -> Unit,
    onCreateRoutineRequest: (String, String, String, String, RecurrenceRule, String) -> Unit,
    onMarkOccurrenceSubtask: (String, String, cyou.lucky.routinify.domain.SubtaskStatus) -> Unit,
    onPauseRoutine: (String) -> Unit,
    onResumeRoutine: (String) -> Unit,
    onQuietHoursToggle: () -> Unit,
    onUpdateDashboardVisibleCards: (List<DashboardCard>) -> Unit,
    onResetDashboardVisibleCards: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onCreateBackup: () -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit,
    modifier: Modifier = Modifier,
) {
    var editorTarget by remember { mutableStateOf<EditorTarget?>(null) }
    var confirmationAction by remember { mutableStateOf<ConfirmationAction?>(null) }
    var showBatteryDialog by rememberSaveable { mutableStateOf(false) }
    var dashboardMenuExpanded by rememberSaveable { mutableStateOf(false) }
    var showDashboardCustomizationDialog by rememberSaveable { mutableStateOf(false) }
    val navController = rememberNavController()
    val coroutineScope = rememberCoroutineScope()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = AppDestination.fromDestination(navBackStackEntry?.destination)
    val helpRouteVisible = navBackStackEntry?.destination?.hasRoute<HelpRoute>() == true
    val dndUnavailableMessage = stringResource(R.string.message_dnd_settings_unavailable)
    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            onExportBackup(uri)
        }
    }
    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            onImportBackup(uri)
        }
    }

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
                    val selected = currentDestination == destination && !helpRouteVisible
                    item(
                        icon = {
                            Icon(
                                imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                contentDescription = stringResource(destination.labelResId),
                            )
                        },
                        label = { Text(stringResource(destination.labelResId)) },
                        selected = selected,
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
                        title = {
                            Text(
                                stringResource(
                                    if (helpRouteVisible) {
                                        R.string.nav_help
                                    } else {
                                        currentDestination.labelResId
                                    },
                                ),
                            )
                        },
                        navigationIcon = {
                            if (helpRouteVisible) {
                                IconButton(onClick = { navController.popBackStack() }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = stringResource(R.string.action_back),
                                    )
                                }
                            }
                        },
                        actions = {
                            if (!helpRouteVisible) {
                                when (currentDestination) {
                                    AppDestination.DASHBOARD -> {
                                        Box {
                                            IconButton(onClick = { dashboardMenuExpanded = true }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.MoreVert,
                                                    contentDescription = stringResource(R.string.action_dashboard_menu),
                                                )
                                            }
                                            DropdownMenu(
                                                expanded = dashboardMenuExpanded,
                                                onDismissRequest = {
                                                    dashboardMenuExpanded = false
                                                },
                                            ) {
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(stringResource(R.string.action_customize_dashboard))
                                                    },
                                                    onClick = {
                                                        dashboardMenuExpanded = false
                                                        showDashboardCustomizationDialog = true
                                                    },
                                                )
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(stringResource(R.string.action_reset_defaults))
                                                    },
                                                    onClick = {
                                                        dashboardMenuExpanded = false
                                                        onResetDashboardVisibleCards()
                                                    },
                                                )
                                            }
                                        }
                                    }

                                    AppDestination.ROUTINES -> {
                                        IconButton(onClick = onGenerateNextMonthOccurrences) {
                                            Icon(
                                                imageVector = Icons.Rounded.Autorenew,
                                                contentDescription = stringResource(R.string.action_generate),
                                            )
                                        }
                                    }

                                    AppDestination.TASKS,
                                    AppDestination.STATS,
                                    AppDestination.SETTINGS -> Unit
                                }
                            }
                        },
                    )
                },
                floatingActionButton = {
                    val fabAction = if (helpRouteVisible) null else currentDestination.fabAction()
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
                                    AppDestination.SETTINGS -> null
                                }
                            },
                        ) {
                            Icon(
                                imageVector = fabAction.icon,
                                contentDescription = null,
                            )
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
                                onReopenTask = onReopenTask,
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
                        composable<SettingsRoute> {
                            SettingsScreen(
                                database = database,
                                batteryCard = batteryCard,
                                onOpenHelp = { navController.navigate(HelpRoute) },
                                onOpenBatterySettings = onOpenBatterySettings,
                                onOpenDndSettings = {
                                    if (!onOpenDndSettings()) {
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar(dndUnavailableMessage)
                                        }
                                    }
                                },
                                onQuietHoursToggle = onQuietHoursToggle,
                                onThemeModeChange = onThemeModeChange,
                                onDynamicColorChange = onDynamicColorChange,
                                onCreateBackup = onCreateBackup,
                                onExportBackup = {
                                    createBackupLauncher.launch("routinify-backup-${System.currentTimeMillis()}.json")
                                },
                                onImportBackup = {
                                    importBackupLauncher.launch(arrayOf("application/json"))
                                },
                            )
                        }
                        composable<HelpRoute> {
                            HelpScreen()
                        }
                    }
                }
            }
        }
    }

    if (showDashboardCustomizationDialog) {
        DashboardCustomizationDialog(
            visibleCards = database.userSettings.dashboardVisibleCards,
            onDismiss = { showDashboardCustomizationDialog = false },
            onSave = { cards ->
                showDashboardCustomizationDialog = false
                onUpdateDashboardVisibleCards(cards)
            },
        )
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
        onCreateRoutine = { name, desc, schedule, subtasks, recurrenceRule, deadline ->
            onCreateRoutineRequest(name, desc, schedule, subtasks, recurrenceRule, deadline)
            editorTarget = null
        },
        onEditRoutine = { id, name, desc, schedule, subtasks, recurrenceRule, deadline ->
            onEditRoutineRequest(id, name, desc, schedule, subtasks, recurrenceRule, deadline)
            editorTarget = null
        },
    )
}

private data class FabAction(
    val contentDescriptionResId: Int,
    val icon: ImageVector,
)

private fun AppDestination.fabAction(): FabAction? = when (this) {
    AppDestination.DASHBOARD,
    AppDestination.TASKS -> FabAction(R.string.action_new_task, Icons.Rounded.AddTask)

    AppDestination.ROUTINES -> FabAction(R.string.action_new_routine, Icons.Rounded.EventRepeat)
    AppDestination.STATS,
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
