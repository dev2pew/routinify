package cyou.lucky.routinify.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.AddTask
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlaylistAddCheckCircle
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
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
import cyou.lucky.routinify.domain.ThemeMode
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
            Icon(
                imageVector = Icons.Rounded.TaskAlt,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                stringResource(R.string.label_loading),
                style = MaterialTheme.typography.titleLarge,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pages = remember {
        listOf(
            OnboardingPage(
                titleResId = R.string.onboarding_plan_title,
                bodyResId = R.string.onboarding_plan_body,
                icon = Icons.Rounded.AddTask,
            ),
            OnboardingPage(
                titleResId = R.string.onboarding_track_title,
                bodyResId = R.string.onboarding_track_body,
                icon = Icons.Rounded.EventRepeat,
            ),
            OnboardingPage(
                titleResId = R.string.onboarding_deadlines_title,
                bodyResId = R.string.onboarding_deadlines_body,
                icon = Icons.Rounded.AccessTime,
            ),
            OnboardingPage(
                titleResId = R.string.onboarding_statistics_title,
                bodyResId = R.string.onboarding_statistics_body,
                icon = Icons.Rounded.BarChart,
            ),
            OnboardingPage(
                titleResId = R.string.onboarding_notifications_title,
                bodyResId = R.string.onboarding_notifications_body,
                icon = Icons.Rounded.Alarm,
            ),
        )
    }
    val pagerState = rememberPagerState(pageCount = { pages.size })
    var pageIndex by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(pagerState.currentPage) {
        pageIndex = pagerState.currentPage
    }

    Surface(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                OutlinedButton(onClick = onFinish) {
                    Text(stringResource(R.string.action_skip))
                }
            }
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f),
            ) { page ->
                ElevatedCard(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 4.dp),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = pages[page].icon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp),
                                )
                            }
                            Text(
                                text = stringResource(pages[page].titleResId),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = stringResource(pages[page].bodyResId),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                        PagerDots(
                            pageCount = pages.size,
                            selectedIndex = pageIndex,
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        if (pageIndex > 0) {
                            pageIndex -= 1
                        }
                    },
                    enabled = pageIndex > 0,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.action_back))
                }
                Button(
                    onClick = {
                        if (pageIndex == pages.lastIndex) {
                            onFinish()
                        } else {
                            pageIndex += 1
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        stringResource(
                            if (pageIndex == pages.lastIndex) {
                                R.string.action_start
                            } else {
                                R.string.action_next
                            },
                        ),
                    )
                }
            }
            LaunchedEffect(pageIndex) {
                pagerState.animateScrollToPage(pageIndex)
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
    onReopenTask: (String) -> Unit,
    onCompleteOccurrence: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val todayStart = RoutinifyEngine.todayStart()
    val todayEnd = RoutinifyEngine.endOfToday()
    val todayTasks = database.tasks.filter {
        it.scheduledAtEpochMillis in todayStart..todayEnd && it.status != ItemStatus.DELETED
    }
    val todayOccurrences = database.occurrences.filter { it.scheduledAtEpochMillis in todayStart..todayEnd }
    val upcomingTasks = database.tasks.filter {
        it.scheduledAtEpochMillis > todayEnd && it.status == ItemStatus.PENDING
    }.sortedBy { it.scheduledAtEpochMillis }.take(4)
    val overdue = database.tasks.filter { it.status == ItemStatus.MISSED }
    val stats = RoutinifyEngine.statistics(database)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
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
                    onReopen = onReopenTask,
                    onDelete = null,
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
        item { SectionTitle(value = stringResource(R.string.section_upcoming)) }
        if (upcomingTasks.isEmpty()) {
            item { EmptyCard(message = stringResource(R.string.empty_upcoming)) }
        } else {
            items(upcomingTasks, key = { it.id }) { task ->
                TaskCard(
                    task = task,
                    onEdit = null,
                    onComplete = onCompleteTask,
                    onReopen = onReopenTask,
                    onDelete = null,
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
                    onReopen = onReopenTask,
                    onDelete = null,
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
    var selectedRoutineId by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedRoutine = database.routines.firstOrNull { it.id == selectedRoutineId }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (database.routines.isEmpty()) {
            item { EmptyCard(message = stringResource(R.string.empty_routines)) }
        } else {
            items(database.routines, key = { it.id }) { routine ->
                RoutineCard(
                    routine = routine,
                    versionCount = database.routineVersions.count { it.routineId == routine.id },
                    occurrenceCount = database.occurrences.count { it.routineId == routine.id },
                    onEdit = onEdit,
                    onPause = onPause,
                    onResume = onResume,
                    onHistory = { selectedRoutineId = routine.id },
                )
            }
        }
    }

    if (selectedRoutine != null) {
        RoutineHistoryDialog(
            routine = selectedRoutine,
            occurrences = database.occurrences
                .filter { it.routineId == selectedRoutine.id }
                .sortedByDescending { it.scheduledAtEpochMillis },
            onDismiss = { selectedRoutineId = null },
            onCompleteOccurrence = onCompleteOccurrence,
            onSubtask = onSubtask,
        )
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
            ElevatedCard(
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatLine(Icons.Rounded.CheckCircle, stringResource(R.string.stats_done_on_time, stats.doneOnTime))
                    StatLine(Icons.Rounded.WarningAmber, stringResource(R.string.stats_done_late, stats.doneLate))
                    StatLine(Icons.Rounded.SkipNext, stringResource(R.string.stats_skipped_subtasks, stats.skipped))
                    StatLine(Icons.Rounded.Archive, stringResource(R.string.stats_dismissed_subtasks, stats.dismissed))
                    StatLine(Icons.AutoMirrored.Rounded.TrendingUp, stringResource(R.string.stats_failure_rate, stats.failureRate.toInt()))
                    StatLine(Icons.Rounded.Bolt, stringResource(R.string.stats_longest_streak, stats.longestStreak))
                    StatLine(Icons.Rounded.EventRepeat, stringResource(R.string.stats_paused_days, stats.pausedDaysCount))
                    StatLine(Icons.Rounded.Schedule, stringResource(R.string.stats_average_delay, stats.averageCompletionDelayMinutes))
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
                    value = pluralStringResource(R.plurals.metric_completion_history, entry.value, entry.value),
                    icon = Icons.Rounded.BarChart,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        item { SectionTitle(value = stringResource(R.string.section_journal_log)) }
        if (database.journalRecords.isEmpty()) {
            item { EmptyCard(message = stringResource(R.string.empty_journal)) }
        } else {
            items(database.journalRecords.sortedByDescending { it.createdAtEpochMillis }, key = { it.id }) { entry ->
                ElevatedCard(
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(entry.eventType, fontWeight = FontWeight.Bold)
                        Text(entry.message)
                        SupportingTimestamp(entry.createdAtEpochMillis)
                    }
                }
            }
        }
        item { SectionTitle(value = stringResource(R.string.section_task_versions)) }
        if (database.taskVersions.isEmpty()) {
            item { EmptyCard(message = stringResource(R.string.empty_task_versions)) }
        } else {
            items(database.taskVersions.sortedByDescending { it.createdAtEpochMillis }.take(10), key = { it.id }) { version ->
                MetricCard(
                    title = version.taskId.take(8),
                    value = stringResource(
                        R.string.version_history_entry,
                        version.versionNumber,
                        formatDisplayDateTime(version.createdAtEpochMillis),
                        version.changeReason ?: stringResource(R.string.version_reason_unknown),
                    ),
                    icon = Icons.Rounded.History,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        item { SectionTitle(value = stringResource(R.string.section_routine_versions)) }
        if (database.routineVersions.isEmpty()) {
            item { EmptyCard(message = stringResource(R.string.empty_routine_versions)) }
        } else {
            items(database.routineVersions.sortedByDescending { it.createdAtEpochMillis }.take(10), key = { it.id }) { version ->
                MetricCard(
                    title = version.routineId.take(8),
                    value = stringResource(
                        R.string.version_history_entry,
                        version.versionNumber,
                        formatDisplayDateTime(version.createdAtEpochMillis),
                        version.changeReason ?: stringResource(R.string.version_reason_unknown),
                    ),
                    icon = Icons.Rounded.EventRepeat,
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
        HelpSection(R.string.help_tasks_title, R.string.help_tasks_body, Icons.Rounded.AddTask),
        HelpSection(R.string.help_routines_title, R.string.help_routines_body, Icons.Rounded.EventRepeat),
        HelpSection(R.string.help_deadlines_title, R.string.help_deadlines_body, Icons.Rounded.HourglassTop),
        HelpSection(R.string.help_statistics_title, R.string.help_statistics_body, Icons.Rounded.BarChart),
        HelpSection(R.string.help_notifications_title, R.string.help_notifications_body, Icons.Rounded.Alarm),
        HelpSection(R.string.help_backup_title, R.string.help_backup_body, Icons.Rounded.Backup),
    )
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(sections, key = { it.titleResId }) { section ->
            ElevatedCard(
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(section.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            stringResource(section.titleResId),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(stringResource(section.bodyResId))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    database: RoutinifyDatabase,
    batteryCard: BatteryOptimizationCard,
    onOpenHelp: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenDndSettings: () -> Unit,
    onQuietHoursToggle: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onCreateBackup: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ElevatedCard(
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            stringResource(R.string.settings_help_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(stringResource(R.string.settings_help_body))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onOpenHelp) { Text(stringResource(R.string.action_open_help)) }
                        OutlinedButton(onClick = onCreateBackup) { Text(stringResource(R.string.action_save_internal_backup)) }
                    }
                }
            }
        }
        item {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            stringResource(R.string.settings_theme_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ThemeMode.entries.forEach { themeMode ->
                            FilterChip(
                                selected = database.userSettings.themeMode == themeMode,
                                onClick = { onThemeModeChange(themeMode) },
                                label = {
                                    Text(
                                        stringResource(
                                            when (themeMode) {
                                                ThemeMode.SYSTEM -> R.string.theme_system
                                                ThemeMode.LIGHT -> R.string.theme_light
                                                ThemeMode.DARK -> R.string.theme_dark
                                            },
                                        ),
                                    )
                                },
                            )
                        }
                    }
                    FilterChip(
                        selected = database.userSettings.dynamicColor,
                        onClick = { onDynamicColorChange(!database.userSettings.dynamicColor) },
                        label = { Text(stringResource(R.string.settings_dynamic_color)) },
                    )
                }
            }
        }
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
                        fontWeight = FontWeight.Bold,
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
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            stringResource(R.string.settings_backup_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(stringResource(R.string.settings_backup_body))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(onClick = onExportBackup) { Text(stringResource(R.string.action_export_backup)) }
                        OutlinedButton(onClick = onImportBackup) { Text(stringResource(R.string.action_import_backup)) }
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
                        fontWeight = FontWeight.Bold,
                    )
                    Text(stringResource(R.string.settings_storage_tasks, database.tasks.size))
                    Text(stringResource(R.string.settings_storage_task_versions, database.taskVersions.size))
                    Text(stringResource(R.string.settings_storage_routines, database.routines.size))
                    Text(stringResource(R.string.settings_storage_routine_versions, database.routineVersions.size))
                    Text(stringResource(R.string.settings_storage_occurrences, database.occurrences.size))
                    Text(stringResource(R.string.settings_storage_journal_records, database.journalRecords.size))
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
    ElevatedCard(
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                stringResource(R.string.quick_actions_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FilledActionButton(
                    icon = Icons.Rounded.AddTask,
                    label = stringResource(R.string.action_new_task),
                    onClick = onCreateTask,
                )
                FilledActionButton(
                    icon = Icons.Rounded.EventRepeat,
                    label = stringResource(R.string.action_new_routine),
                    onClick = onCreateRoutine,
                )
            }
        }
    }
}

@Composable
private fun SummaryCards(
    stats: StatisticsSummary,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MetricCard(
                title = stringResource(R.string.summary_completed),
                value = stats.totalCompleted.toString(),
                icon = Icons.Rounded.CheckCircle,
                modifier = Modifier.weight(1f),
            )
            MetricCard(
                title = stringResource(R.string.summary_missed),
                value = stats.totalMissed.toString(),
                icon = Icons.Rounded.WarningAmber,
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MetricCard(
                title = stringResource(R.string.summary_success),
                value = "${stats.successRate.toInt()}%",
                icon = Icons.AutoMirrored.Rounded.TrendingUp,
                modifier = Modifier.weight(1f),
            )
            MetricCard(
                title = stringResource(R.string.summary_streak),
                value = stats.currentStreak.toString(),
                icon = Icons.Rounded.Bolt,
                modifier = Modifier.weight(1f),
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
    onDelete: ((String) -> Unit)?,
    onSubtask: ((String, String, SubtaskStatus) -> Unit)?,
) {
    val context = LocalContext.current
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = statusContainerColor(task.status),
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TaskAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = task.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = formatRelativeDateTime(context, task.scheduledAtEpochMillis),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = formatDisplayDateTime(task.scheduledAtEpochMillis),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                StatusChip(status = task.status)
            }
            if (task.description.isNotBlank()) {
                Text(task.description, style = MaterialTheme.typography.bodyMedium)
            }
            CompactSubtaskCloud(
                subtasks = task.subtasks,
                ownerId = task.id,
                onSubtask = onSubtask,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (task.status == ItemStatus.PENDING || task.status == ItemStatus.MISSED) {
                    Button(onClick = { onComplete(task.id) }) { Text(stringResource(R.string.action_complete)) }
                } else {
                    OutlinedButton(onClick = { onReopen(task.id) }) { Text(stringResource(R.string.action_reopen)) }
                }
                if (onEdit != null) {
                    OutlinedButton(onClick = { onEdit(task) }) { Text(stringResource(R.string.action_edit)) }
                }
                if (onDelete != null) {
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
    occurrenceCount: Int,
    onEdit: (RoutineDefinition) -> Unit,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onHistory: () -> Unit,
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (routine.paused) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EventRepeat,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                                formatDisplayDateTime(routine.startAtEpochMillis),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            stringResource(R.string.routine_history_count, occurrenceCount),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                StatusChip(status = if (routine.paused) ItemStatus.PAUSED else routine.status)
            }
            if (routine.description.isNotBlank()) {
                Text(routine.description)
            }
            CompactSubtaskCloud(
                subtasks = routine.subtasks,
                ownerId = routine.id,
                onSubtask = null,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(onClick = { onEdit(routine) }) {
                    Text(stringResource(R.string.action_edit))
                }
                OutlinedButton(onClick = onHistory) {
                    Text(stringResource(R.string.action_history))
                }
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
    val context = LocalContext.current
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = statusContainerColor(occurrence.status),
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Autorenew,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            routineName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            formatRelativeDateTime(context, occurrence.scheduledAtEpochMillis),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            formatDisplayDateTime(occurrence.scheduledAtEpochMillis),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                StatusChip(status = occurrence.status)
            }
            CompactSubtaskCloud(
                subtasks = occurrence.subtasks,
                ownerId = occurrence.id,
                onSubtask = onSubtask,
            )
            if (occurrence.status == ItemStatus.PENDING || occurrence.status == ItemStatus.MISSED) {
                Button(onClick = { onComplete(occurrence.id) }) {
                    Text(stringResource(R.string.action_complete_occurrence))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompactSubtaskCloud(
    subtasks: List<Subtask>,
    ownerId: String,
    onSubtask: ((String, String, SubtaskStatus) -> Unit)?,
) {
    if (subtasks.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.section_subtasks),
            style = MaterialTheme.typography.labelLarge,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            subtasks.forEach { subtask ->
                AssistChip(
                    onClick = {},
                    label = { Text(stringResource(R.string.subtask_bullet, subtask.name)) },
                    leadingIcon = {
                        Icon(
                            imageVector = subtask.status.icon(),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                )
                if (onSubtask != null && subtask.status == SubtaskStatus.PENDING) {
                    AssistChip(
                        onClick = { onSubtask(ownerId, subtask.id, SubtaskStatus.DONE) },
                        label = { Text(stringResource(R.string.action_done)) },
                    )
                    AssistChip(
                        onClick = { onSubtask(ownerId, subtask.id, SubtaskStatus.SKIPPED) },
                        label = { Text(stringResource(R.string.action_skip)) },
                    )
                    AssistChip(
                        onClick = { onSubtask(ownerId, subtask.id, SubtaskStatus.DISMISSED) },
                        label = { Text(stringResource(R.string.action_dismiss)) },
                    )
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
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    stringResource(R.string.battery_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(message)
            OutlinedButton(onClick = onOpenBatterySettings) {
                Text(stringResource(R.string.action_manage_battery_settings))
            }
        }
    }
}

@Composable
private fun StatusChip(
    status: ItemStatus,
) {
    AssistChip(
        onClick = {},
        colors = AssistChipDefaults.assistChipColors(
            containerColor = statusChipColor(status),
            labelColor = MaterialTheme.colorScheme.onSurface,
        ),
        label = { Text(stringResource(status.labelResId())) },
    )
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    ElevatedCard(
        modifier = modifier,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.labelLarge)
            Text(
                value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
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
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Text(
            text = message,
            modifier = Modifier.padding(16.dp),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun FilledActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null)
            Text(label)
        }
    }
}

@Composable
private fun StatLine(
    icon: ImageVector,
    label: String,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(label)
    }
}

@Composable
private fun SupportingTimestamp(epochMillis: Long) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = formatRelativeDateTime(context, epochMillis),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = formatDisplayDateTime(epochMillis),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun RoutineHistoryDialog(
    routine: RoutineDefinition,
    occurrences: List<RoutineOccurrence>,
    onDismiss: () -> Unit,
    onCompleteOccurrence: (String) -> Unit,
    onSubtask: (String, String, SubtaskStatus) -> Unit,
) {
    AlertLikeDialog(
        title = routine.name,
        body = {
            if (occurrences.isEmpty()) {
                EmptyCard(message = stringResource(R.string.empty_generated_occurrences))
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    occurrences.forEach { occurrence ->
                        OccurrenceCard(
                            occurrence = occurrence,
                            routineName = routine.name,
                            onComplete = onCompleteOccurrence,
                            onSubtask = onSubtask,
                        )
                    }
                }
            }
        },
        onDismiss = onDismiss,
    )
}

@Composable
private fun AlertLikeDialog(
    title: String,
    body: @Composable () -> Unit,
    onDismiss: () -> Unit,
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    body()
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.action_close))
                    }
                }
            }
        }
    }
}

@Composable
private fun statusContainerColor(status: ItemStatus): Color = when (status) {
    ItemStatus.PENDING -> MaterialTheme.colorScheme.surfaceContainer
    ItemStatus.DONE -> MaterialTheme.colorScheme.primaryContainer
    ItemStatus.DONE_LATE -> MaterialTheme.colorScheme.tertiaryContainer
    ItemStatus.MISSED -> MaterialTheme.colorScheme.errorContainer
    ItemStatus.SKIPPED -> MaterialTheme.colorScheme.secondaryContainer
    ItemStatus.DISMISSED -> MaterialTheme.colorScheme.secondaryContainer
    ItemStatus.PAUSED -> MaterialTheme.colorScheme.secondaryContainer
    ItemStatus.ARCHIVED -> MaterialTheme.colorScheme.surfaceVariant
    ItemStatus.DELETED -> MaterialTheme.colorScheme.surfaceVariant
}

@Composable
private fun statusChipColor(status: ItemStatus): Color = when (status) {
    ItemStatus.PENDING -> MaterialTheme.colorScheme.surfaceContainerHigh
    ItemStatus.DONE -> MaterialTheme.colorScheme.primaryContainer
    ItemStatus.DONE_LATE -> MaterialTheme.colorScheme.tertiaryContainer
    ItemStatus.MISSED -> MaterialTheme.colorScheme.errorContainer
    ItemStatus.SKIPPED -> MaterialTheme.colorScheme.secondaryContainer
    ItemStatus.DISMISSED -> MaterialTheme.colorScheme.secondaryContainer
    ItemStatus.PAUSED -> MaterialTheme.colorScheme.secondaryContainer
    ItemStatus.ARCHIVED -> MaterialTheme.colorScheme.surfaceVariant
    ItemStatus.DELETED -> MaterialTheme.colorScheme.surfaceVariant
}

private fun SubtaskStatus.icon(): ImageVector = when (this) {
    SubtaskStatus.PENDING -> Icons.Rounded.HourglassTop
    SubtaskStatus.DONE -> Icons.Rounded.CheckCircle
    SubtaskStatus.SKIPPED -> Icons.Rounded.SkipNext
    SubtaskStatus.MISSED -> Icons.Rounded.WarningAmber
    SubtaskStatus.DISMISSED -> Icons.Rounded.Archive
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

@Composable
private fun recurrenceLabel(frequency: RecurrenceFrequency): String = when (frequency) {
    RecurrenceFrequency.DAILY -> stringResource(R.string.frequency_daily)
    RecurrenceFrequency.WEEKLY -> stringResource(R.string.frequency_weekly)
    RecurrenceFrequency.MONTHLY -> stringResource(R.string.frequency_monthly)
}

private data class OnboardingPage(
    @param:StringRes val titleResId: Int,
    @param:StringRes val bodyResId: Int,
    val icon: ImageVector,
)

private data class HelpSection(
    @param:StringRes val titleResId: Int,
    @param:StringRes val bodyResId: Int,
    val icon: ImageVector,
)

@Composable
private fun PagerDots(
    pageCount: Int,
    selectedIndex: Int,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(pageCount) { index ->
            Box(
                modifier = Modifier
                    .size(if (index == selectedIndex) 20.dp else 8.dp)
                    .padding(2.dp),
            ) {
                Card(
                    modifier = Modifier.fillMaxSize(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (index == selectedIndex) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                    ),
                ) {}
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RoutinifyPreview() {
    RoutinifyTheme {
        HelpScreen()
    }
}
