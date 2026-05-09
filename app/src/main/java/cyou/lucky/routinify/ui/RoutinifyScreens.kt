package cyou.lucky.routinify.ui

import androidx.annotation.StringRes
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cyou.lucky.routinify.R
import cyou.lucky.routinify.domain.BatteryOptimizationCard
import cyou.lucky.routinify.domain.ItemStatus
import cyou.lucky.routinify.domain.RecurrenceFrequency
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
            Text(
                stringResource(R.string.label_loading),
                style = MaterialTheme.typography.titleLarge
            )
        }
    }
}

@Composable
fun OnboardingScreen(
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    val pages = listOf(
        R.string.onboarding_plan_title to R.string.onboarding_plan_body,
        R.string.onboarding_track_title to R.string.onboarding_track_body,
        R.string.onboarding_deadlines_title to R.string.onboarding_deadlines_body,
        R.string.onboarding_statistics_title to R.string.onboarding_statistics_body,
        R.string.onboarding_notifications_title to R.string.onboarding_notifications_body,
    )
    Surface(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(24.dp))
            ElevatedCard {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        stringResource(pages[page].first),
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        stringResource(pages[page].second),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        stringResource(R.string.onboarding_page_counter, page + 1, pages.size),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onFinish) { Text(stringResource(R.string.action_skip)) }
                Button(onClick = { if (page == pages.lastIndex) onFinish() else page += 1 }) {
                    Text(
                        stringResource(
                            if (page == pages.lastIndex) {
                                R.string.action_start
                            } else {
                                R.string.action_next
                            },
                        ),
                    )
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
    val todayOccurrences =
        database.occurrences.filter { it.scheduledAtEpochMillis in todayStart..todayEnd }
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
        item { SectionTitle(value = stringResource(R.string.section_today_tasks)) }
        if (todayTasks.isEmpty()) {
            item { EmptyCard(message = stringResource(R.string.empty_today_tasks)) }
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
        item { SectionTitle(value = stringResource(R.string.section_today_occurrences)) }
        if (todayOccurrences.isEmpty()) {
            item { EmptyCard(message = stringResource(R.string.empty_today_occurrences)) }
        } else {
            items(todayOccurrences, key = { it.id }) { occurrence ->
                val routine = database.routines.firstOrNull { it.id == occurrence.routineId }
                OccurrenceCard(
                    occurrence = occurrence,
                    routineName = routine?.name ?: stringResource(R.string.label_routine),
                    onComplete = onCompleteOccurrence,
                    onSubtask = null,
                )
            }
        }
        item { SectionTitle(value = stringResource(R.string.section_overdue)) }
        if (overdue.isEmpty()) {
            item { EmptyCard(message = stringResource(R.string.empty_overdue)) }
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
            item { EmptyCard(message = stringResource(R.string.empty_tasks)) }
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
        item { SectionTitle(value = stringResource(R.string.section_routine_definitions)) }
        if (database.routines.isEmpty()) {
            item { EmptyCard(message = stringResource(R.string.empty_routines)) }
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
        item { SectionTitle(value = stringResource(R.string.section_generated_occurrences)) }
        val occurrences = database.occurrences.sortedBy { it.scheduledAtEpochMillis }
        if (occurrences.isEmpty()) {
            item { EmptyCard(message = stringResource(R.string.empty_generated_occurrences)) }
        } else {
            items(occurrences, key = { it.id }) { occurrence ->
                val routine = database.routines.firstOrNull { it.id == occurrence.routineId }
                OccurrenceCard(
                    occurrence = occurrence,
                    routineName = routine?.name ?: stringResource(R.string.label_routine),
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
        item { SectionTitle(value = stringResource(R.string.section_detailed_statistics)) }
        item {
            ElevatedCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(stringResource(R.string.stats_done_on_time, stats.doneOnTime))
                    Text(stringResource(R.string.stats_done_late, stats.doneLate))
                    Text(stringResource(R.string.stats_skipped_subtasks, stats.skipped))
                    Text(stringResource(R.string.stats_dismissed_subtasks, stats.dismissed))
                    Text(stringResource(R.string.stats_failure_rate, stats.failureRate.toInt()))
                    Text(stringResource(R.string.stats_longest_streak, stats.longestStreak))
                    Text(stringResource(R.string.stats_paused_days, stats.pausedDaysCount))
                    Text(
                        stringResource(
                            R.string.stats_average_delay,
                            stats.averageCompletionDelayMinutes
                        )
                    )
                }
            }
        }
        item { SectionTitle(value = stringResource(R.string.section_completion_history)) }
        if (stats.completionHistoryByDate.isEmpty()) {
            item { EmptyCard(message = stringResource(R.string.empty_completion_history)) }
        } else {
            items(stats.completionHistoryByDate.entries.toList(), key = { it.key }) { entry ->
                MetricCard(
                    title = entry.key,
                    value = pluralStringResource(
                        R.plurals.metric_completion_history,
                        entry.value,
                        entry.value
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        item { SectionTitle(value = stringResource(R.string.section_journal_log)) }
        if (database.journalRecords.isEmpty()) {
            item { EmptyCard(message = stringResource(R.string.empty_journal)) }
        } else {
            items(
                database.journalRecords.sortedByDescending { it.createdAtEpochMillis },
                key = { it.id }) { entry ->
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
        item { SectionTitle(value = stringResource(R.string.section_task_versions)) }
        if (database.taskVersions.isEmpty()) {
            item { EmptyCard(message = stringResource(R.string.empty_task_versions)) }
        } else {
            items(
                database.taskVersions.sortedByDescending { it.createdAtEpochMillis }.take(10),
                key = { it.id }) { version ->
                MetricCard(
                    title = version.taskId.take(8),
                    value = stringResource(
                        R.string.version_history_entry,
                        version.versionNumber,
                        RoutinifyEngine.formatDateTime(version.createdAtEpochMillis),
                        version.changeReason ?: stringResource(R.string.version_reason_unknown),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        item { SectionTitle(value = stringResource(R.string.section_routine_versions)) }
        if (database.routineVersions.isEmpty()) {
            item { EmptyCard(message = stringResource(R.string.empty_routine_versions)) }
        } else {
            items(
                database.routineVersions.sortedByDescending { it.createdAtEpochMillis }.take(10),
                key = { it.id }) { version ->
                MetricCard(
                    title = version.routineId.take(8),
                    value = stringResource(
                        R.string.version_history_entry,
                        version.versionNumber,
                        RoutinifyEngine.formatDateTime(version.createdAtEpochMillis),
                        version.changeReason ?: stringResource(R.string.version_reason_unknown),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
fun HelpScreen(
    modifier: Modifier = Modifier,
) {
    val sections = listOf(
        R.string.help_tasks_title to R.string.help_tasks_body,
        R.string.help_routines_title to R.string.help_routines_body,
        R.string.help_deadlines_title to R.string.help_deadlines_body,
        R.string.help_statistics_title to R.string.help_statistics_body,
        R.string.help_notifications_title to R.string.help_notifications_body,
        R.string.help_backup_title to R.string.help_backup_body,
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
                    Text(
                        stringResource(section.first),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(stringResource(section.second))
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
                    Text(
                        stringResource(R.string.settings_dnd_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(stringResource(R.string.settings_dnd_body))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onOpenDndSettings) { Text(stringResource(R.string.action_open_dnd)) }
                        OutlinedButton(onClick = onQuietHoursToggle) {
                            Text(
                                stringResource(
                                    if (database.userSettings.quietHoursEnabled) {
                                        R.string.action_disable_quiet_hours
                                    } else {
                                        R.string.action_enable_quiet_hours
                                    },
                                ),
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
                    Text(
                        stringResource(R.string.settings_backup_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(stringResource(R.string.settings_backup_body))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onCreateBackup) { Text(stringResource(R.string.action_create_backup)) }
                        OutlinedButton(onClick = onRestoreBackup) { Text(stringResource(R.string.action_restore_latest)) }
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
                    Text(
                        stringResource(R.string.settings_storage_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(stringResource(R.string.settings_storage_tasks, database.tasks.size))
                    Text(
                        stringResource(
                            R.string.settings_storage_task_versions,
                            database.taskVersions.size
                        )
                    )
                    Text(stringResource(R.string.settings_storage_routines, database.routines.size))
                    Text(
                        stringResource(
                            R.string.settings_storage_routine_versions,
                            database.routineVersions.size
                        )
                    )
                    Text(
                        stringResource(
                            R.string.settings_storage_occurrences,
                            database.occurrences.size
                        )
                    )
                    Text(
                        stringResource(
                            R.string.settings_storage_journal_records,
                            database.journalRecords.size
                        )
                    )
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
            Text(
                stringResource(R.string.quick_actions_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(stringResource(R.string.quick_actions_body))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onCreateTask) { Text(stringResource(R.string.action_new_task)) }
                OutlinedButton(onClick = onCreateRoutine) { Text(stringResource(R.string.action_new_routine)) }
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
            MetricCard(
                stringResource(R.string.summary_completed),
                stats.totalCompleted.toString(),
                Modifier.weight(1f)
            )
            MetricCard(
                stringResource(R.string.summary_missed),
                stats.totalMissed.toString(),
                Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MetricCard(
                stringResource(R.string.summary_success),
                "${stats.successRate.toInt()}%",
                Modifier.weight(1f)
            )
            MetricCard(
                stringResource(R.string.summary_streak),
                stats.currentStreak.toString(),
                Modifier.weight(1f)
            )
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
                    Button(onClick = { onComplete(task.id) }) { Text(stringResource(R.string.action_complete)) }
                } else {
                    OutlinedButton(onClick = { onReopen(task.id) }) { Text(stringResource(R.string.action_reopen)) }
                }
                if (onEdit != null) {
                    OutlinedButton(onClick = { onEdit(task) }) { Text(stringResource(R.string.action_edit)) }
                    OutlinedButton(onClick = { onDelete(task.id) }) { Text(stringResource(R.string.action_archive)) }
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
                    Text(
                        stringResource(
                            R.string.routine_header,
                            recurrenceLabel(routine.recurrenceRule.frequency),
                            versionCount,
                            RoutinifyEngine.formatDateTime(routine.startAtEpochMillis),
                        ),
                    )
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
                OutlinedButton(onClick = { onEdit(routine) }) { Text(stringResource(R.string.action_edit)) }
                if (routine.paused) {
                    Button(onClick = { onResume(routine.id) }) { Text(stringResource(R.string.action_resume)) }
                } else {
                    OutlinedButton(onClick = { onPause(routine.id) }) { Text(stringResource(R.string.action_pause_week)) }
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
                    Text(
                        routineName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(RoutinifyEngine.formatDateTime(occurrence.scheduledAtEpochMillis))
                    Text(
                        stringResource(
                            R.string.occurrence_version,
                            occurrence.routineVersionId.take(8)
                        )
                    )
                }
                StatusChip(status = occurrence.status)
            }
            SubtaskList(
                subtasks = occurrence.subtasks,
                ownerId = occurrence.id,
                onSubtask = onSubtask,
            )
            if (occurrence.status == ItemStatus.PENDING || occurrence.status == ItemStatus.MISSED) {
                Button(onClick = { onComplete(occurrence.id) }) { Text(stringResource(R.string.action_complete_occurrence)) }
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
        Text(stringResource(R.string.section_subtasks), style = MaterialTheme.typography.labelLarge)
        subtasks.forEach { subtask ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.subtask_bullet, subtask.name),
                        modifier = Modifier.weight(1f),
                    )
                    AssistChip(
                        onClick = {},
                        label = { Text(stringResource(subtask.status.labelResId())) },
                    )
                }
                if (onSubtask != null && subtask.status == SubtaskStatus.PENDING) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        OutlinedButton(onClick = {
                            onSubtask(
                                ownerId,
                                subtask.id,
                                SubtaskStatus.DONE
                            )
                        }) { Text(stringResource(R.string.action_done)) }
                        OutlinedButton(onClick = {
                            onSubtask(
                                ownerId,
                                subtask.id,
                                SubtaskStatus.SKIPPED
                            )
                        }) { Text(stringResource(R.string.action_skip)) }
                        OutlinedButton(onClick = {
                            onSubtask(
                                ownerId,
                                subtask.id,
                                SubtaskStatus.DISMISSED
                            )
                        }) { Text(stringResource(R.string.action_dismiss)) }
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
        BatteryOptimizationCard.RED -> stringResource(R.string.battery_red_body)
        BatteryOptimizationCard.YELLOW -> stringResource(R.string.battery_yellow_body)
        BatteryOptimizationCard.GREEN -> stringResource(R.string.battery_green_body)
    }
    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        colors = colors,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                stringResource(R.string.battery_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(message)
            OutlinedButton(onClick = onOpenBatterySettings) { Text(stringResource(R.string.action_manage_battery_settings)) }
        }
    }
}

@Composable
private fun StatusChip(
    status: ItemStatus,
) {
    AssistChip(
        onClick = {},
        label = { Text(stringResource(status.labelResId())) },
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

@StringRes
private fun ItemStatus.labelResId(): Int = when (this) {
    ItemStatus.PENDING -> R.string.status_pending
    ItemStatus.DONE -> R.string.status_done
    ItemStatus.DONE_LATE -> R.string.status_done_late
    ItemStatus.MISSED -> R.string.status_missed
    ItemStatus.SKIPPED -> R.string.status_skipped
    ItemStatus.DISMISSED -> R.string.status_dismissed
    ItemStatus.PAUSED -> R.string.status_paused
    ItemStatus.ARCHIVED -> R.string.status_archived
    ItemStatus.DELETED -> R.string.status_deleted
}

@StringRes
private fun SubtaskStatus.labelResId(): Int = when (this) {
    SubtaskStatus.PENDING -> R.string.status_pending
    SubtaskStatus.DONE -> R.string.status_done
    SubtaskStatus.SKIPPED -> R.string.status_skipped
    SubtaskStatus.MISSED -> R.string.status_missed
    SubtaskStatus.DISMISSED -> R.string.status_dismissed
}

@Composable
private fun recurrenceLabel(frequency: RecurrenceFrequency): String = when (frequency) {
    RecurrenceFrequency.DAILY -> stringResource(R.string.frequency_daily)
    RecurrenceFrequency.WEEKLY -> stringResource(R.string.frequency_weekly)
    RecurrenceFrequency.MONTHLY -> stringResource(R.string.frequency_monthly)
}
