package cyou.lucky.routinify.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

@Composable
fun LoadingScreen(
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Loading…", style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
fun OnboardingScreen(
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var page by rememberSaveable { mutableStateOf(0) }
    val pages = listOf(
        "Plan tasks" to "Create one-time tasks with date, time, deadline, reminders, and nested subtasks.",
        "Track routines" to "Create recurring routines. Each occurrence is stored separately so history stays accurate after edits.",
        "Use deadlines safely" to "Missed items can still be completed later. Late completion is recorded as done late.",
        "Review statistics" to "Dashboard, journal, streaks, completion rates, late items, and paused days are calculated from history.",
        "Reliable reminders" to "Notifications are local and lightweight. Battery optimization can block reminders on some devices.",
    )
    Surface(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = "Routinify",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(24.dp))
            ElevatedCard {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(pages[page].first, style = MaterialTheme.typography.headlineSmall)
                    Text(pages[page].second, style = MaterialTheme.typography.bodyLarge)
                    Text("${page + 1} / ${pages.size}", style = MaterialTheme.typography.labelMedium)
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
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
fun DashboardScreen(
    database: RoutinifyDatabase,
    onCreateTask: () -> Unit,
    onCreateRoutine: () -> Unit,
    onCompleteTask: (String) -> Unit,
    onCompleteOccurrence: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val todayStart = RoutinifyEngine.todayStart()
    val todayEnd = RoutinifyEngine.endOfToday()
    val todayTasks = database.tasks.filter {
        it.scheduledAtEpochMillis in todayStart..todayEnd && it.status != ItemStatus.DELETED
    }
    val todayOccurrences = database.occurrences.filter { it.scheduledAtEpochMillis in todayStart..todayEnd }
    val overdue = database.tasks.filter { it.status == ItemStatus.MISSED }
    val stats = RoutinifyEngine.statistics(database)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            QuickActionsCard(
                onCreateTask = onCreateTask,
                onCreateRoutine = onCreateRoutine,
            )
        }
        item { SummaryCards(stats = stats) }
        item { SectionTitle(value = "Today’s tasks") }
        if (todayTasks.isEmpty()) {
            item { EmptyCard(message = "No tasks for today. Create one with the + button.") }
        } else {
            items(todayTasks, key = { it.id }) { task ->
                TaskCard(
                    task = task,
                    onEdit = null,
                    onComplete = onCompleteTask,
                    onReopen = {},
                    onDelete = {},
                    onSubtask = null,
                )
            }
        }
        item { SectionTitle(value = "Today’s routine occurrences") }
        if (todayOccurrences.isEmpty()) {
            item { EmptyCard(message = "No generated routine occurrences for today.") }
        } else {
            items(todayOccurrences, key = { it.id }) { occurrence ->
                val routine = database.routines.firstOrNull { it.id == occurrence.routineId }
                OccurrenceCard(
                    occurrence = occurrence,
                    routineName = routine?.name ?: "Routine",
                    onComplete = onCompleteOccurrence,
                    onSubtask = null,
                )
            }
        }
        item { SectionTitle(value = "Overdue / missed") }
        if (overdue.isEmpty()) {
            item { EmptyCard(message = "No overdue items.") }
        } else {
            items(overdue, key = { it.id }) { task ->
                TaskCard(
                    task = task,
                    onEdit = null,
                    onComplete = onCompleteTask,
                    onReopen = {},
                    onDelete = {},
                    onSubtask = null,
                )
            }
        }
    }
}

@Composable
fun TasksScreen(
    database: RoutinifyDatabase,
    onEdit: (TaskDefinition) -> Unit,
    onComplete: (String) -> Unit,
    onReopen: (String) -> Unit,
    onDelete: (String) -> Unit,
    onSubtask: (String, String, SubtaskStatus) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tasks = database.tasks
        .filter { it.status != ItemStatus.DELETED }
        .sortedBy { it.scheduledAtEpochMillis }
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (tasks.isEmpty()) {
            item { EmptyCard(message = "No tasks yet. Use + to create your first task.") }
        } else {
            items(tasks, key = { it.id }) { task ->
                TaskCard(
                    task = task,
                    onEdit = onEdit,
                    onComplete = onComplete,
                    onReopen = onReopen,
                    onDelete = onDelete,
                    onSubtask = onSubtask,
                )
            }
        }
    }
}

@Composable
fun RoutinesScreen(
    database: RoutinifyDatabase,
    onEdit: (RoutineDefinition) -> Unit,
    onCompleteOccurrence: (String) -> Unit,
    onSubtask: (String, String, SubtaskStatus) -> Unit,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { SectionTitle(value = "Routine definitions") }
        if (database.routines.isEmpty()) {
            item { EmptyCard(message = "No routines yet. Use + to create a recurring routine.") }
        } else {
            items(database.routines, key = { it.id }) { routine ->
                RoutineCard(
                    routine = routine,
                    versionCount = database.routineVersions.count { it.routineId == routine.id },
                    onEdit = onEdit,
                    onPause = onPause,
                    onResume = onResume,
                )
            }
        }
        item { SectionTitle(value = "Generated occurrences") }
        val occurrences = database.occurrences.sortedBy { it.scheduledAtEpochMillis }
        if (occurrences.isEmpty()) {
            item { EmptyCard(message = "No occurrences generated. Tap Generate or create a routine.") }
        } else {
            items(occurrences, key = { it.id }) { occurrence ->
                val routine = database.routines.firstOrNull { it.id == occurrence.routineId }
                OccurrenceCard(
                    occurrence = occurrence,
                    routineName = routine?.name ?: "Routine",
                    onComplete = onCompleteOccurrence,
                    onSubtask = onSubtask,
                )
            }
        }
    }
}

@Composable
fun StatisticsScreen(
    database: RoutinifyDatabase,
    modifier: Modifier = Modifier,
) {
    val stats = RoutinifyEngine.statistics(database)
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { SummaryCards(stats = stats) }
        item { SectionTitle(value = "Detailed statistics") }
        item {
            ElevatedCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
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
        item { SectionTitle(value = "Completion history") }
        if (stats.completionHistoryByDate.isEmpty()) {
            item { EmptyCard(message = "No completed records yet.") }
        } else {
            items(stats.completionHistoryByDate.entries.toList(), key = { it.key }) { entry ->
                MetricCard(
                    title = entry.key,
                    value = "${entry.value} completed",
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        item { SectionTitle(value = "Journal / audit log") }
        if (database.journalRecords.isEmpty()) {
            item { EmptyCard(message = "No journal events yet.") }
        } else {
            items(database.journalRecords.sortedByDescending { it.createdAtEpochMillis }, key = { it.id }) { entry ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(entry.eventType, fontWeight = FontWeight.Bold)
                        Text(entry.message)
                        Text(
                            text = RoutinifyEngine.formatDateTime(entry.createdAtEpochMillis),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HelpScreen(
    modifier: Modifier = Modifier,
) {
    val sections = listOf(
        "Tasks" to "One-time items with optional nested subtasks. Complete required subtasks before completing the parent task.",
        "Routines" to "Recurring definitions generate separate occurrences. Editing a routine creates a new version and does not rewrite old history.",
        "Deadlines" to "Deadlines may be disabled or relative after schedule. Missed items can still be completed as done late.",
        "Statistics" to "Statistics are calculated from completion records, occurrence records, pause periods, and journal history.",
        "Notifications" to "Reminders use local alarms with a scheduling window to reduce battery impact and avoid duplicate scheduling.",
        "Backup" to "Backups include tasks, versions, routines, occurrences, completion records, journal, settings, policies, and pause periods. Cache is excluded.",
    )
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(sections, key = { it.first }) { section ->
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(section.first, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(section.second)
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    database: RoutinifyDatabase,
    batteryCard: BatteryOptimizationCard,
    onOpenBatterySettings: () -> Unit,
    onOpenDndSettings: () -> Unit,
    onQuietHoursToggle: () -> Unit,
    onCreateBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            BatteryStatusCard(
                card = batteryCard,
                onOpenBatterySettings = onOpenBatterySettings,
            )
        }
        item {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Do Not Disturb", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Open system DND settings when configuration is needed. App quiet hours can suppress non-critical reminders.")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onOpenDndSettings) { Text("Open DND") }
                        OutlinedButton(onClick = onQuietHoursToggle) {
                            Text(
                                if (database.userSettings.quietHoursEnabled) {
                                    "Disable quiet hours"
                                } else {
                                    "Enable quiet hours"
                                },
                            )
                        }
                    }
                }
            }
        }
        item {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Backup and restore", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Backups include app data except cache and temporary files. Restore validates cross-references before saving.")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onCreateBackup) { Text("Create backup") }
                        OutlinedButton(onClick = onRestoreBackup) { Text("Restore latest") }
                    }
                }
            }
        }
        item {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Storage", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Tasks: ${database.tasks.size}")
                    Text("Task versions: ${database.taskVersions.size}")
                    Text("Routines: ${database.routines.size}")
                    Text("Routine versions: ${database.routineVersions.size}")
                    Text("Occurrences: ${database.occurrences.size}")
                    Text("Journal records: ${database.journalRecords.size}")
                }
            }
        }
    }
}

@Composable
private fun QuickActionsCard(
    onCreateTask: () -> Unit,
    onCreateRoutine: () -> Unit,
) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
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
private fun SummaryCards(
    stats: StatisticsSummary,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MetricCard("Completed", stats.totalCompleted.toString(), Modifier.weight(1f))
            MetricCard("Missed", stats.totalMissed.toString(), Modifier.weight(1f))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MetricCard("Success", "${stats.successRate.toInt()}%", Modifier.weight(1f))
            MetricCard("Streak", stats.currentStreak.toString(), Modifier.weight(1f))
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
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = RoutinifyEngine.formatDateTime(task.scheduledAtEpochMillis),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                StatusChip(status = task.status)
            }
            if (task.description.isNotBlank()) {
                Text(task.description)
            }
            SubtaskList(
                subtasks = task.subtasks,
                ownerId = task.id,
                onSubtask = onSubtask,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (task.status == ItemStatus.PENDING || task.status == ItemStatus.MISSED) {
                    Button(onClick = { onComplete(task.id) }) { Text("Complete") }
                } else {
                    OutlinedButton(onClick = { onReopen(task.id) }) { Text("Reopen") }
                }
                if (onEdit != null) {
                    OutlinedButton(onClick = { onEdit(task) }) { Text("Edit") }
                    OutlinedButton(onClick = { onDelete(task.id) }) { Text("Archive") }
                }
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
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = routine.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text("${routine.recurrenceRule.frequency.name.lowercase()} · v$versionCount · starts ${RoutinifyEngine.formatDateTime(routine.startAtEpochMillis)}")
                }
                StatusChip(status = if (routine.paused) ItemStatus.PAUSED else routine.status)
            }
            if (routine.description.isNotBlank()) {
                Text(routine.description)
            }
            SubtaskList(
                subtasks = routine.subtasks,
                ownerId = routine.id,
                onSubtask = null,
            )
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
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(routineName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(RoutinifyEngine.formatDateTime(occurrence.scheduledAtEpochMillis))
                    Text("version: ${occurrence.routineVersionId.take(8)}")
                }
                StatusChip(status = occurrence.status)
            }
            SubtaskList(
                subtasks = occurrence.subtasks,
                ownerId = occurrence.id,
                onSubtask = onSubtask,
            )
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("• ${subtask.name}", modifier = Modifier.weight(1f))
                    AssistChip(
                        onClick = {},
                        label = { Text(subtask.status.name.lowercase()) },
                    )
                }
                if (onSubtask != null && subtask.status == SubtaskStatus.PENDING) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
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
fun BatteryStatusCard(
    card: BatteryOptimizationCard,
    onOpenBatterySettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        colors = colors,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Battery optimization", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(message)
            OutlinedButton(onClick = onOpenBatterySettings) { Text("Manage battery settings") }
        }
    }
}

@Composable
private fun StatusChip(
    status: ItemStatus,
) {
    AssistChip(
        onClick = {},
        label = { Text(status.name.lowercase().replace('_', ' ')) },
    )
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    ElevatedCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(title, style = MaterialTheme.typography.labelLarge)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SectionTitle(
    value: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        HorizontalDivider()
    }
}

@Composable
private fun EmptyCard(
    message: String,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = message,
            modifier = Modifier.padding(16.dp),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RoutinifyPreview() {
    RoutinifyTheme {
        HelpScreen()
    }
}
