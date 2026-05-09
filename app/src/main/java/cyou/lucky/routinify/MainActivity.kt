package cyou.lucky.routinify

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cyou.lucky.routinify.domain.BatteryOptimizationCard
import cyou.lucky.routinify.domain.ItemStatus
import cyou.lucky.routinify.domain.RoutineDefinition
import cyou.lucky.routinify.domain.RoutineOccurrence
import cyou.lucky.routinify.domain.RoutinifyDatabase
import cyou.lucky.routinify.domain.RoutinifyEngine
import cyou.lucky.routinify.domain.StatisticsSummary
import cyou.lucky.routinify.domain.Subtask
import cyou.lucky.routinify.domain.SubtaskStatus
import cyou.lucky.routinify.domain.TaskDefinition
import cyou.lucky.routinify.ui.theme.RoutinifyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermission()
        setContent {
            RoutinifyTheme {
                RoutinifyApp()
            }
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 77)
        }
    }
}

private enum class AppDestination(
    val label: String,
    val icon: Int,
) {
    DASHBOARD("Dashboard", R.drawable.ic_home),
    TASKS("Tasks", R.drawable.ic_favorite),
    ROUTINES("Routines", R.drawable.ic_account_box),
    STATS("Statistics", R.drawable.ic_favorite),
    HELP("Help", R.drawable.ic_account_box),
    SETTINGS("Settings", R.drawable.ic_home),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutinifyApp() {
    val context = LocalContext.current
    val controller = remember { RoutinifyController(context.applicationContext) }
    val snackbarHostState = remember { SnackbarHostState() }
    var currentDestination by rememberSaveable { mutableStateOf(AppDestination.DASHBOARD) }
    var editor by remember { mutableStateOf<EditorTarget?>(null) }
    var showBatteryDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        controller.initialize()
    }

    LaunchedEffect(controller.message) {
        val current = controller.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(current)
        controller.clearMessage()
    }

    LaunchedEffect(controller.database.userSettings.batteryPromptSuppressed, controller.database.userSettings.onboardingCompleted) {
        showBatteryDialog = controller.database.userSettings.onboardingCompleted &&
            !controller.database.userSettings.batteryPromptSuppressed &&
            batteryOptimizationCard(context) != BatteryOptimizationCard.GREEN
    }

    if (!controller.database.userSettings.onboardingCompleted) {
        OnboardingScreen(onFinish = controller::completeOnboarding)
        return
    }

    NavigationSuiteScaffold(
        navigationSuiteItems = {
            AppDestination.entries.forEach { destination ->
                item(
                    icon = {
                        Icon(
                            painter = painterResource(destination.icon),
                            contentDescription = destination.label,
                        )
                    },
                    label = { Text(destination.label) },
                    selected = destination == currentDestination,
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
                    title = { Text(currentDestination.label) },
                    actions = {
                        if (currentDestination == AppDestination.ROUTINES) {
                            TextButton(onClick = controller::generateNextMonthOccurrences) {
                                Text("Generate")
                            }
                        }
                    },
                )
            },
            floatingActionButton = {
                when (currentDestination) {
                    AppDestination.DASHBOARD,
                    AppDestination.TASKS -> FloatingActionButton(onClick = { editor = EditorTarget.NewTask }) { Text("+") }
                    AppDestination.ROUTINES -> FloatingActionButton(onClick = { editor = EditorTarget.NewRoutine }) { Text("+") }
                    else -> Unit
                }
            },
        ) { paddingValues ->
            Box(modifier = Modifier.padding(paddingValues)) {
                when (currentDestination) {
                    AppDestination.DASHBOARD -> DashboardScreen(controller.database, onCreateTask = { editor = EditorTarget.NewTask }, onCreateRoutine = { editor = EditorTarget.NewRoutine }, onCompleteTask = controller::completeTask, onCompleteOccurrence = controller::completeOccurrence)
                    AppDestination.TASKS -> TasksScreen(controller.database, onEdit = { editor = EditorTarget.EditTask(it.id) }, onComplete = controller::completeTask, onReopen = controller::reopenTask, onDelete = controller::deleteTask, onSubtask = controller::markTaskSubtask)
                    AppDestination.ROUTINES -> RoutinesScreen(controller.database, onEdit = { editor = EditorTarget.EditRoutine(it.id) }, onCompleteOccurrence = controller::completeOccurrence, onSubtask = controller::markOccurrenceSubtask, onPause = controller::pauseRoutineForWeek, onResume = controller::resumeRoutine)
                    AppDestination.STATS -> StatisticsScreen(controller.database)
                    AppDestination.HELP -> HelpScreen()
                    AppDestination.SETTINGS -> SettingsScreen(controller, onOpenBatterySettings = { openBatteryOptimizationSettings(context) }, onOpenDndSettings = { openDndSettings(context) })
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
                controller.suppressBatteryPrompt()
            },
        )
    }

    when (val target = editor) {
        EditorTarget.NewTask -> TaskEditorDialog(
            title = "Create task",
            onDismiss = { editor = null },
            onSave = { name, desc, schedule, subtasks, deadline ->
                controller.createTask(name, desc, schedule, subtasks, deadline)
                editor = null
            },
        )
        is EditorTarget.EditTask -> {
            val task = controller.database.tasks.firstOrNull { it.id == target.id }
            if (task != null) {
                TaskEditorDialog(
                    title = "Edit task",
                    initialName = task.name,
                    initialDescription = task.description,
                    initialSchedule = RoutinifyEngine.formatDateTime(task.scheduledAtEpochMillis),
                    initialSubtasks = task.subtasks.joinToString("\n") { it.name },
                    initialDeadline = task.deadlinePolicy.relativeMinutes?.toString().orEmpty(),
                    onDismiss = { editor = null },
                    onSave = { name, desc, schedule, subtasks, deadline ->
                        controller.editTask(task.id, name, desc, schedule, subtasks, deadline)
                        editor = null
                    },
                )
            }
        }
        EditorTarget.NewRoutine -> RoutineEditorDialog(
            title = "Create routine",
            onDismiss = { editor = null },
            onSave = { name, desc, schedule, subtasks, frequency, deadline ->
                controller.createRoutine(name, desc, schedule, subtasks, frequency, deadline)
                editor = null
            },
        )
        is EditorTarget.EditRoutine -> {
            val routine = controller.database.routines.firstOrNull { it.id == target.id }
            if (routine != null) {
                RoutineEditorDialog(
                    title = "Edit routine",
                    initialName = routine.name,
                    initialDescription = routine.description,
                    initialSchedule = RoutinifyEngine.formatDateTime(routine.startAtEpochMillis),
                    initialSubtasks = routine.subtasks.joinToString("\n") { it.name },
                    initialFrequency = routine.recurrenceRule.frequency.name.lowercase(),
                    initialDeadline = routine.deadlinePolicy.relativeMinutes?.toString().orEmpty(),
                    onDismiss = { editor = null },
                    onSave = { name, desc, schedule, subtasks, frequency, deadline ->
                        controller.editRoutine(routine.id, name, desc, schedule, subtasks, frequency, deadline)
                        editor = null
                    },
                )
            }
        }
        null -> Unit
    }
}

private sealed interface EditorTarget {
    data object NewTask : EditorTarget
    data object NewRoutine : EditorTarget
    data class EditTask(val id: String) : EditorTarget
    data class EditRoutine(val id: String) : EditorTarget
}

@Composable
private fun OnboardingScreen(onFinish: () -> Unit) {
    var page by rememberSaveable { mutableStateOf(0) }
    val pages = listOf(
        "Plan tasks" to "Create one-time tasks with date, time, deadline, reminders, and nested subtasks.",
        "Track routines" to "Create recurring routines. Each occurrence is stored separately so history stays accurate after edits.",
        "Use deadlines safely" to "Missed items can still be completed later. Late completion is recorded as done late.",
        "Review statistics" to "Dashboard, journal, streaks, completion rates, late items, and paused days are calculated from history.",
        "Reliable reminders" to "Notifications are local and lightweight. Battery optimization can block reminders on some devices.",
    )
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text("Routinify", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(24.dp))
            ElevatedCard {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(pages[page].first, style = MaterialTheme.typography.headlineSmall)
                    Text(pages[page].second, style = MaterialTheme.typography.bodyLarge)
                    Text("${page + 1} / ${pages.size}", style = MaterialTheme.typography.labelMedium)
                }
            }
            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onFinish) { Text("Skip") }
                Button(onClick = { if (page == pages.lastIndex) onFinish() else page += 1 }) {
                    Text(if (page == pages.lastIndex) "Start" else "Next")
                }
            }
        }
    }
}

@Composable
private fun DashboardScreen(
    database: RoutinifyDatabase,
    onCreateTask: () -> Unit,
    onCreateRoutine: () -> Unit,
    onCompleteTask: (String) -> Unit,
    onCompleteOccurrence: (String) -> Unit,
) {
    val todayStart = RoutinifyEngine.todayStart()
    val todayEnd = RoutinifyEngine.endOfToday()
    val todayTasks = database.tasks.filter { it.scheduledAtEpochMillis in todayStart..todayEnd && it.status != ItemStatus.DELETED }
    val todayOccurrences = database.occurrences.filter { it.scheduledAtEpochMillis in todayStart..todayEnd }
    val overdue = database.tasks.filter { it.status == ItemStatus.MISSED } + emptyList<TaskDefinition>()
    val stats = RoutinifyEngine.statistics(database)

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            QuickActionsCard(onCreateTask, onCreateRoutine)
        }
        item {
            SummaryCards(stats)
        }
        item { SectionTitle("Today’s tasks") }
        if (todayTasks.isEmpty()) {
            item { EmptyCard("No tasks for today. Create one with the + button.") }
        } else {
            items(todayTasks, key = { it.id }) { task -> TaskCard(task, onEdit = null, onComplete = onCompleteTask, onReopen = {}, onDelete = {}, onSubtask = null) }
        }
        item { SectionTitle("Today’s routine occurrences") }
        if (todayOccurrences.isEmpty()) {
            item { EmptyCard("No generated routine occurrences for today.") }
        } else {
            items(todayOccurrences, key = { it.id }) { occurrence ->
                val routine = database.routines.firstOrNull { it.id == occurrence.routineId }
                OccurrenceCard(occurrence, routine?.name ?: "Routine", onCompleteOccurrence, onSubtask = null)
            }
        }
        item { SectionTitle("Overdue / missed") }
        if (overdue.isEmpty()) {
            item { EmptyCard("No overdue items.") }
        } else {
            items(overdue, key = { it.id }) { task -> TaskCard(task, onEdit = null, onComplete = onCompleteTask, onReopen = {}, onDelete = {}, onSubtask = null) }
        }
    }
}

@Composable
private fun QuickActionsCard(onCreateTask: () -> Unit, onCreateRoutine: () -> Unit) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Fast planning", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Create a one-time task or a recurring routine. Destructive changes are archived or journaled.")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onCreateTask) { Text("New task") }
                OutlinedButton(onClick = onCreateRoutine) { Text("New routine") }
            }
        }
    }
}

@Composable
private fun SummaryCards(stats: StatisticsSummary) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            MetricCard("Completed", stats.totalCompleted.toString(), Modifier.weight(1f))
            MetricCard("Missed", stats.totalMissed.toString(), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            MetricCard("Success", "${stats.successRate.toInt()}%", Modifier.weight(1f))
            MetricCard("Streak", stats.currentStreak.toString(), Modifier.weight(1f))
        }
    }
}

@Composable
private fun TasksScreen(
    database: RoutinifyDatabase,
    onEdit: (TaskDefinition) -> Unit,
    onComplete: (String) -> Unit,
    onReopen: (String) -> Unit,
    onDelete: (String) -> Unit,
    onSubtask: (String, String, SubtaskStatus) -> Unit,
) {
    val tasks = database.tasks.filter { it.status != ItemStatus.DELETED }.sortedBy { it.scheduledAtEpochMillis }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (tasks.isEmpty()) {
            item { EmptyCard("No tasks yet. Use + to create your first task.") }
        } else {
            items(tasks, key = { it.id }) { task ->
                TaskCard(task, onEdit, onComplete, onReopen, onDelete, onSubtask)
            }
        }
    }
}

@Composable
private fun TaskCard(
    task: TaskDefinition,
    onEdit: ((TaskDefinition) -> Unit)?,
    onComplete: (String) -> Unit,
    onReopen: (String) -> Unit,
    onDelete: (String) -> Unit,
    onSubtask: ((String, String, SubtaskStatus) -> Unit)?,
) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(task.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(RoutinifyEngine.formatDateTime(task.scheduledAtEpochMillis), style = MaterialTheme.typography.labelMedium)
                }
                StatusChip(task.status)
            }
            if (task.description.isNotBlank()) Text(task.description)
            SubtaskList(task.subtasks, ownerId = task.id, onSubtask = onSubtask)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (task.status == ItemStatus.PENDING || task.status == ItemStatus.MISSED) {
                    Button(onClick = { onComplete(task.id) }) { Text("Complete") }
                } else {
                    OutlinedButton(onClick = { onReopen(task.id) }) { Text("Reopen") }
                }
                if (onEdit != null) OutlinedButton(onClick = { onEdit(task) }) { Text("Edit") }
                if (onEdit != null) OutlinedButton(onClick = { onDelete(task.id) }) { Text("Archive") }
            }
        }
    }
}

@Composable
private fun RoutinesScreen(
    database: RoutinifyDatabase,
    onEdit: (RoutineDefinition) -> Unit,
    onCompleteOccurrence: (String) -> Unit,
    onSubtask: (String, String, SubtaskStatus) -> Unit,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { SectionTitle("Routine definitions") }
        if (database.routines.isEmpty()) {
            item { EmptyCard("No routines yet. Use + to create a recurring routine.") }
        } else {
            items(database.routines, key = { it.id }) { routine ->
                RoutineCard(routine, database.routineVersions.count { it.routineId == routine.id }, onEdit, onPause, onResume)
            }
        }
        item { SectionTitle("Generated occurrences") }
        val occurrences = database.occurrences.sortedBy { it.scheduledAtEpochMillis }
        if (occurrences.isEmpty()) {
            item { EmptyCard("No occurrences generated. Tap Generate or create a routine.") }
        } else {
            items(occurrences, key = { it.id }) { occurrence ->
                val routine = database.routines.firstOrNull { it.id == occurrence.routineId }
                OccurrenceCard(occurrence, routine?.name ?: "Routine", onCompleteOccurrence, onSubtask)
            }
        }
    }
}

@Composable
private fun RoutineCard(
    routine: RoutineDefinition,
    versionCount: Int,
    onEdit: (RoutineDefinition) -> Unit,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(routine.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${routine.recurrenceRule.frequency.name.lowercase()} · v$versionCount · starts ${RoutinifyEngine.formatDateTime(routine.startAtEpochMillis)}")
                }
                StatusChip(if (routine.paused) ItemStatus.PAUSED else routine.status)
            }
            if (routine.description.isNotBlank()) Text(routine.description)
            SubtaskList(routine.subtasks, ownerId = routine.id, onSubtask = null)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onEdit(routine) }) { Text("Edit") }
                if (routine.paused) {
                    Button(onClick = { onResume(routine.id) }) { Text("Resume") }
                } else {
                    OutlinedButton(onClick = { onPause(routine.id) }) { Text("Pause 7d") }
                }
            }
        }
    }
}

@Composable
private fun OccurrenceCard(
    occurrence: RoutineOccurrence,
    routineName: String,
    onComplete: (String) -> Unit,
    onSubtask: ((String, String, SubtaskStatus) -> Unit)?,
) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(routineName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(RoutinifyEngine.formatDateTime(occurrence.scheduledAtEpochMillis))
                    Text("version: ${occurrence.routineVersionId.take(8)}")
                }
                StatusChip(occurrence.status)
            }
            SubtaskList(occurrence.subtasks, ownerId = occurrence.id, onSubtask = onSubtask)
            if (occurrence.status == ItemStatus.PENDING || occurrence.status == ItemStatus.MISSED) {
                Button(onClick = { onComplete(occurrence.id) }) { Text("Complete occurrence") }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubtaskList(
    subtasks: List<Subtask>,
    ownerId: String,
    onSubtask: ((String, String, SubtaskStatus) -> Unit)?,
) {
    if (subtasks.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Subtasks", style = MaterialTheme.typography.labelLarge)
        subtasks.forEach { subtask ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("• ${subtask.name}", modifier = Modifier.weight(1f))
                    AssistChip(onClick = {}, label = { Text(subtask.status.name.lowercase()) })
                }
                if (onSubtask != null && subtask.status == SubtaskStatus.PENDING) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { onSubtask(ownerId, subtask.id, SubtaskStatus.DONE) }) { Text("Done") }
                        OutlinedButton(onClick = { onSubtask(ownerId, subtask.id, SubtaskStatus.SKIPPED) }) { Text("Skip") }
                        OutlinedButton(onClick = { onSubtask(ownerId, subtask.id, SubtaskStatus.DISMISSED) }) { Text("Dismiss") }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatisticsScreen(database: RoutinifyDatabase) {
    val stats = RoutinifyEngine.statistics(database)
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { SummaryCards(stats) }
        item { SectionTitle("Detailed statistics") }
        item {
            ElevatedCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Done on time: ${stats.doneOnTime}")
                    Text("Done late: ${stats.doneLate}")
                    Text("Skipped subtasks: ${stats.skipped}")
                    Text("Dismissed subtasks: ${stats.dismissed}")
                    Text("Failure rate: ${stats.failureRate.toInt()}%")
                    Text("Longest streak: ${stats.longestStreak}")
                    Text("Paused days: ${stats.pausedDaysCount}")
                    Text("Average delay: ${stats.averageCompletionDelayMinutes} min")
                }
            }
        }
        item { SectionTitle("Completion history") }
        if (stats.completionHistoryByDate.isEmpty()) {
            item { EmptyCard("No completed records yet.") }
        } else {
            items(stats.completionHistoryByDate.entries.toList(), key = { it.key }) { entry ->
                MetricCard(entry.key, "${entry.value} completed", Modifier.fillMaxWidth())
            }
        }
        item { SectionTitle("Journal / audit log") }
        if (database.journalRecords.isEmpty()) {
            item { EmptyCard("No journal events yet.") }
        } else {
            items(database.journalRecords.sortedByDescending { it.createdAtEpochMillis }, key = { it.id }) { entry ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(entry.eventType, fontWeight = FontWeight.Bold)
                        Text(entry.message)
                        Text(RoutinifyEngine.formatDateTime(entry.createdAtEpochMillis), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun HelpScreen() {
    val sections = listOf(
        "Tasks" to "One-time items with optional nested subtasks. Complete required subtasks before completing the parent task.",
        "Routines" to "Recurring definitions generate separate occurrences. Editing a routine creates a new version and does not rewrite old history.",
        "Deadlines" to "Deadlines may be disabled or relative after schedule. Missed items can still be completed as done late.",
        "Statistics" to "Statistics are calculated from completion records, occurrence records, pause periods, and journal history.",
        "Notifications" to "Reminders use local alarms with a scheduling window to reduce battery impact and avoid duplicate scheduling.",
        "Backup" to "Backups include tasks, versions, routines, occurrences, completion records, journal, settings, policies, and pause periods. Cache is excluded.",
    )
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items(sections, key = { it.first }) { section ->
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(section.first, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(section.second)
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    controller: RoutinifyController,
    onOpenBatterySettings: () -> Unit,
    onOpenDndSettings: () -> Unit,
) {
    val context = LocalContext.current
    val batteryCard = batteryOptimizationCard(context)
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            BatteryStatusCard(batteryCard, onOpenBatterySettings)
        }
        item {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Do Not Disturb", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Open system DND settings when configuration is needed. App quiet hours can suppress non-critical reminders.")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onOpenDndSettings) { Text("Open DND") }
                        OutlinedButton(onClick = { controller.updateQuietHours(!controller.database.userSettings.quietHoursEnabled) }) {
                            Text(if (controller.database.userSettings.quietHoursEnabled) "Disable quiet hours" else "Enable quiet hours")
                        }
                    }
                }
            }
        }
        item {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Backup and restore", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Backups include app data except cache and temporary files. Restore validates cross-references before saving.")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = controller::createBackup) { Text("Create backup") }
                        OutlinedButton(onClick = controller::restoreBackup) { Text("Restore latest") }
                    }
                }
            }
        }
        item {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Storage", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Tasks: ${controller.database.tasks.size}")
                    Text("Task versions: ${controller.database.taskVersions.size}")
                    Text("Routines: ${controller.database.routines.size}")
                    Text("Routine versions: ${controller.database.routineVersions.size}")
                    Text("Occurrences: ${controller.database.occurrences.size}")
                    Text("Journal records: ${controller.database.journalRecords.size}")
                }
            }
        }
    }
}

@Composable
private fun BatteryStatusCard(card: BatteryOptimizationCard, onOpenBatterySettings: () -> Unit) {
    val colors = when (card) {
        BatteryOptimizationCard.RED -> CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
        BatteryOptimizationCard.YELLOW -> CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        BatteryOptimizationCard.GREEN -> CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    }
    val message = when (card) {
        BatteryOptimizationCard.RED -> "Optimization appears enabled and power saving is active. Notifications may be blocked."
        BatteryOptimizationCard.YELLOW -> "Optimization status is enabled, balanced, restricted, optimized, or uncertain. Device OEM behavior may vary."
        BatteryOptimizationCard.GREEN -> "Battery optimization is disabled or unrestricted for this app."
    }
    ElevatedCard(modifier = Modifier.fillMaxWidth(), colors = colors) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Battery optimization", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(message)
            OutlinedButton(onClick = onOpenBatterySettings) { Text("Manage battery settings") }
        }
    }
}

@Composable
private fun TaskEditorDialog(
    title: String,
    initialName: String = "",
    initialDescription: String = "",
    initialSchedule: String = RoutinifyEngine.formatDateTime(System.currentTimeMillis() + 60L * 60L * 1000L),
    initialSubtasks: String = "",
    initialDeadline: String = "120",
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit,
) {
    BasicEditorDialog(
        title = title,
        initialName = initialName,
        initialDescription = initialDescription,
        initialSchedule = initialSchedule,
        initialSubtasks = initialSubtasks,
        initialDeadline = initialDeadline,
        showFrequency = false,
        onDismiss = onDismiss,
        onSave = { name, desc, schedule, subtasks, _, deadline -> onSave(name, desc, schedule, subtasks, deadline) },
    )
}

@Composable
private fun RoutineEditorDialog(
    title: String,
    initialName: String = "",
    initialDescription: String = "",
    initialSchedule: String = RoutinifyEngine.formatDateTime(System.currentTimeMillis() + 60L * 60L * 1000L),
    initialSubtasks: String = "load clothes\nenable washing machine\nhang clothes",
    initialFrequency: String = "daily",
    initialDeadline: String = "240",
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String) -> Unit,
) {
    BasicEditorDialog(
        title = title,
        initialName = initialName,
        initialDescription = initialDescription,
        initialSchedule = initialSchedule,
        initialSubtasks = initialSubtasks,
        initialFrequency = initialFrequency,
        initialDeadline = initialDeadline,
        showFrequency = true,
        onDismiss = onDismiss,
        onSave = onSave,
    )
}

@Composable
private fun BasicEditorDialog(
    title: String,
    initialName: String,
    initialDescription: String,
    initialSchedule: String,
    initialSubtasks: String,
    initialFrequency: String = "daily",
    initialDeadline: String,
    showFrequency: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    var description by rememberSaveable { mutableStateOf(initialDescription) }
    var schedule by rememberSaveable { mutableStateOf(initialSchedule) }
    var subtasks by rememberSaveable { mutableStateOf(initialSubtasks) }
    var frequency by rememberSaveable { mutableStateOf(initialFrequency) }
    var deadline by rememberSaveable { mutableStateOf(initialDeadline) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name *") }, singleLine = true)
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") })
                OutlinedTextField(value = schedule, onValueChange = { schedule = it }, label = { Text("Date and time: yyyy-MM-dd HH:mm *") }, singleLine = true)
                if (showFrequency) {
                    OutlinedTextField(value = frequency, onValueChange = { frequency = it }, label = { Text("Frequency: daily, weekly, monthly") }, singleLine = true)
                }
                OutlinedTextField(value = subtasks, onValueChange = { subtasks = it }, label = { Text(if (showFrequency) "Subtasks *" else "Subtasks") }, minLines = 3)
                OutlinedTextField(value = deadline, onValueChange = { deadline = it }, label = { Text("Deadline minutes after schedule. Empty = disabled") }, singleLine = true)
                Text("Every edit creates a new immutable version. Completion history keeps references to the old version.", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name, description, schedule, subtasks, frequency, deadline) }) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun BatteryOptimizationDialog(onAccept: () -> Unit, onDecline: () -> Unit, onDoNotShowAgain: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDecline,
        title = { Text("Battery optimization") },
        text = { Text("For reliable reminders, disable battery optimization for this app where supported. Some devices may still show an optimized or restricted state depending on OEM rules.") },
        confirmButton = { Button(onClick = onAccept) { Text("Accept") } },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onDecline) { Text("Decline") }
                TextButton(onClick = onDoNotShowAgain) { Text("Do not show again") }
            }
        },
    )
}

@Composable
private fun StatusChip(status: ItemStatus) {
    AssistChip(onClick = {}, label = { Text(status.name.lowercase().replace('_', ' ')) })
}

@Composable
private fun MetricCard(title: String, value: String, modifier: Modifier = Modifier) {
    ElevatedCard(modifier = modifier) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SectionTitle(value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        HorizontalDivider()
    }
}

@Composable
private fun EmptyCard(message: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Text(message, modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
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
    val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

@Preview(showBackground = true)
@Composable
private fun RoutinifyPreview() {
    RoutinifyTheme {
        HelpScreen()
    }
}
