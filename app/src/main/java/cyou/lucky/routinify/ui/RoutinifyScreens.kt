package cyou.lucky.routinify.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.AddTask
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cyou.lucky.routinify.R
import cyou.lucky.routinify.domain.BatteryOptimizationCard
import cyou.lucky.routinify.domain.DashboardCard
import cyou.lucky.routinify.domain.ItemKind
import cyou.lucky.routinify.domain.ItemStatus
import cyou.lucky.routinify.domain.JournalEntry
import cyou.lucky.routinify.domain.RecurrenceFrequency
import cyou.lucky.routinify.domain.RecurrenceRule
import cyou.lucky.routinify.domain.RoutineDefinition
import cyou.lucky.routinify.domain.RoutineOccurrence
import cyou.lucky.routinify.domain.RoutineVersion
import cyou.lucky.routinify.domain.RoutinifyDatabase
import cyou.lucky.routinify.domain.RoutinifyEngine
import cyou.lucky.routinify.domain.StatisticsSection
import cyou.lucky.routinify.domain.StatisticsSummary
import cyou.lucky.routinify.domain.Subtask
import cyou.lucky.routinify.domain.SubtaskStatus
import cyou.lucky.routinify.domain.TaskDefinition
import cyou.lucky.routinify.domain.TaskVersion
import cyou.lucky.routinify.domain.ThemeMode
import cyou.lucky.routinify.ui.theme.RoutinifyTheme
import java.time.format.DateTimeFormatter
import kotlin.math.max
import kotlin.math.min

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
                .statusBarsPadding()
                .navigationBarsPadding()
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
    val visibleCards = database.userSettings.dashboardVisibleCards.toSet()
    val todayTasks = database.tasks.filter {
        it.scheduledAtEpochMillis in todayStart..todayEnd && it.status != ItemStatus.DELETED
    }
    val todayOccurrences =
        database.occurrences.filter { it.scheduledAtEpochMillis in todayStart..todayEnd }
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
        if (visibleCards.isEmpty()) {
            item {
                EmptyCard(
                    icon = Icons.Rounded.Info,
                    message = stringResource(R.string.empty_dashboard_customized),
                )
            }
        } else {
            if (DashboardCard.QUICK_ACTIONS in visibleCards) {
                item {
                    QuickActionsCard(
                        onCreateTask = onCreateTask,
                        onCreateRoutine = onCreateRoutine,
                    )
                }
            }
            if (DashboardCard.SUMMARY in visibleCards) {
                item { SummaryCards(stats = stats) }
            }
            if (DashboardCard.TODAY_TASKS in visibleCards) {
                item { SectionTitle(value = stringResource(R.string.section_today_tasks)) }
                if (todayTasks.isEmpty()) {
                    item {
                        EmptyCard(
                            icon = Icons.Rounded.Schedule,
                            message = stringResource(R.string.empty_today_tasks),
                        )
                    }
                } else {
                    items(todayTasks, key = { it.id }) { task ->
                        TaskCard(
                            task = task,
                            canPermanentlyDelete = false,
                            onEdit = null,
                            onComplete = { id, force -> onCompleteTask(id) },
                            onDismiss = null,
                            onReopen = onReopenTask,
                            onDelete = null,
                            onSubtask = null,
                            onShowHistory = null,
                            onShowProperties = null,
                            onShowVersions = null,
                        )
                    }
                }
            }
            if (DashboardCard.TODAY_OCCURRENCES in visibleCards) {
                item { SectionTitle(value = stringResource(R.string.section_today_occurrences)) }
                if (todayOccurrences.isEmpty()) {
                    item {
                        EmptyCard(
                            icon = Icons.Rounded.History,
                            message = stringResource(R.string.empty_today_occurrences),
                        )
                    }
                } else {
                    items(todayOccurrences, key = { it.id }) { occurrence ->
                        val routine =
                            database.routines.firstOrNull { it.id == occurrence.routineId }
                        OccurrenceCard(
                            occurrence = occurrence,
                            routineName = routine?.name ?: stringResource(R.string.label_routine),
                            onComplete = { id, _ -> onCompleteOccurrence(id) },
                            onDismiss = { _, _ -> },
                            onSubtask = null,
                        )
                    }
                }
            }
            if (DashboardCard.UPCOMING in visibleCards) {
                item { SectionTitle(value = stringResource(R.string.section_upcoming)) }
                if (upcomingTasks.isEmpty()) {
                    item {
                        EmptyCard(
                            icon = Icons.Rounded.Schedule,
                            message = stringResource(R.string.empty_upcoming),
                        )
                    }
                } else {
                    items(upcomingTasks, key = { it.id }) { task ->
                        TaskCard(
                            task = task,
                            canPermanentlyDelete = false,
                            onEdit = null,
                            onComplete = { id, _ -> onCompleteTask(id) },
                            onDismiss = null,
                            onReopen = onReopenTask,
                            onDelete = null,
                            onSubtask = null,
                            onShowHistory = null,
                            onShowProperties = null,
                            onShowVersions = null,
                        )
                    }
                }
            }
            if (DashboardCard.OVERDUE in visibleCards) {
                item { SectionTitle(value = stringResource(R.string.section_overdue)) }
                if (overdue.isEmpty()) {
                    item {
                        EmptyCard(
                            icon = Icons.Rounded.WarningAmber,
                            message = stringResource(R.string.empty_overdue),
                        )
                    }
                } else {
                    items(overdue, key = { it.id }) { task ->
                        TaskCard(
                            task = task,
                            canPermanentlyDelete = false,
                            onEdit = null,
                            onComplete = { id, _ -> onCompleteTask(id) },
                            onDismiss = null,
                            onReopen = onReopenTask,
                            onDelete = null,
                            onSubtask = null,
                            onShowHistory = null,
                            onShowProperties = null,
                            onShowVersions = null,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TasksScreen(
    database: RoutinifyDatabase,
    onEdit: (TaskDefinition) -> Unit,
    onComplete: (String, Boolean) -> Unit,
    onDismiss: (String, Boolean) -> Unit,
    onReopen: (String) -> Unit,
    onDelete: (String, Boolean) -> Unit,
    onSubtask: (String, String, SubtaskStatus) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTaskHistoryId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedTaskPropertiesId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedTaskVersionsId by rememberSaveable { mutableStateOf<String?>(null) }
    val sections = remember(database.tasks) {
        splitTasksForDefaultView(database.tasks)
    }
    val selectedTaskForHistory = database.tasks.firstOrNull { it.id == selectedTaskHistoryId }
    val selectedTaskForProperties = database.tasks.firstOrNull { it.id == selectedTaskPropertiesId }
    val selectedTaskForVersions = database.tasks.firstOrNull { it.id == selectedTaskVersionsId }
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (
            sections.today.isEmpty() &&
            sections.upcoming.isEmpty() &&
            sections.completed.isEmpty() &&
            sections.dismissed.isEmpty() &&
            sections.archived.isEmpty()
        ) {
            item {
                EmptyCard(
                    icon = Icons.Rounded.TaskAlt,
                    message = stringResource(R.string.empty_tasks),
                )
            }
        } else {
            item { SectionTitle(value = stringResource(R.string.section_today_tasks)) }
            if (sections.today.isEmpty()) {
                item {
                    EmptyCard(
                        icon = Icons.Rounded.Schedule,
                        message = stringResource(R.string.empty_today_tasks),
                    )
                }
            } else {
                items(sections.today, key = { it.id }) { task ->
                    TaskCard(
                        task = task,
                        canPermanentlyDelete = RoutinifyEngine.canPermanentlyDeleteTask(
                            database,
                            task.id
                        ),
                        onEdit = onEdit,
                        onComplete = onComplete,
                        onDismiss = onDismiss,
                        onReopen = onReopen,
                        onDelete = onDelete,
                        onSubtask = onSubtask,
                        onShowHistory = { selectedTaskHistoryId = task.id },
                        onShowProperties = { selectedTaskPropertiesId = task.id },
                        onShowVersions = { selectedTaskVersionsId = task.id },
                    )
                }
            }
            if (sections.upcoming.isNotEmpty()) {
                item { SectionTitle(value = stringResource(R.string.section_upcoming_tasks)) }
                items(sections.upcoming, key = { it.id }) { task ->
                    TaskCard(
                        task = task,
                        canPermanentlyDelete = RoutinifyEngine.canPermanentlyDeleteTask(
                            database,
                            task.id
                        ),
                        onEdit = onEdit,
                        onComplete = onComplete,
                        onDismiss = onDismiss,
                        onReopen = onReopen,
                        onDelete = onDelete,
                        onSubtask = onSubtask,
                        onShowHistory = { selectedTaskHistoryId = task.id },
                        onShowProperties = { selectedTaskPropertiesId = task.id },
                        onShowVersions = { selectedTaskVersionsId = task.id },
                    )
                }
            }
            if (sections.completed.isNotEmpty()) {
                item { SectionTitle(value = stringResource(R.string.section_completed_tasks)) }
                items(sections.completed, key = { it.id }) { task ->
                    TaskCard(
                        task = task,
                        canPermanentlyDelete = false,
                        onEdit = onEdit,
                        onComplete = onComplete,
                        onDismiss = onDismiss,
                        onReopen = onReopen,
                        onDelete = onDelete,
                        onSubtask = onSubtask,
                        onShowHistory = { selectedTaskHistoryId = task.id },
                        onShowProperties = { selectedTaskPropertiesId = task.id },
                        onShowVersions = { selectedTaskVersionsId = task.id },
                    )
                }
            }
            if (sections.dismissed.isNotEmpty()) {
                item { SectionTitle(value = stringResource(R.string.section_dismissed_tasks)) }
                items(sections.dismissed, key = { it.id }) { task ->
                    TaskCard(
                        task = task,
                        canPermanentlyDelete = false,
                        onEdit = onEdit,
                        onComplete = onComplete,
                        onDismiss = onDismiss,
                        onReopen = onReopen,
                        onDelete = onDelete,
                        onSubtask = onSubtask,
                        onShowHistory = { selectedTaskHistoryId = task.id },
                        onShowProperties = { selectedTaskPropertiesId = task.id },
                        onShowVersions = { selectedTaskVersionsId = task.id },
                    )
                }
            }
            if (sections.archived.isNotEmpty()) {
                item { SectionTitle(value = stringResource(R.string.section_archived_tasks)) }
                items(sections.archived, key = { it.id }) { task ->
                    TaskCard(
                        task = task,
                        canPermanentlyDelete = false,
                        onEdit = onEdit,
                        onComplete = onComplete,
                        onDismiss = onDismiss,
                        onReopen = onReopen,
                        onDelete = onDelete,
                        onSubtask = onSubtask,
                        onShowHistory = { selectedTaskHistoryId = task.id },
                        onShowProperties = { selectedTaskPropertiesId = task.id },
                        onShowVersions = { selectedTaskVersionsId = task.id },
                    )
                }
            }
        }
    }

    if (selectedTaskForHistory != null) {
        TaskHistoryDialog(
            task = selectedTaskForHistory,
            history = database.journalRecords.filter {
                it.entityId == selectedTaskForHistory.id && it.kind == ItemKind.TASK
            }.sortedByDescending { it.createdAtEpochMillis },
            onDismiss = { selectedTaskHistoryId = null },
        )
    }

    if (selectedTaskForProperties != null) {
        TaskPropertiesDialog(
            task = selectedTaskForProperties,
            versionCount = database.taskVersions.count { it.taskId == selectedTaskForProperties.id },
            onDismiss = { selectedTaskPropertiesId = null },
        )
    }

    if (selectedTaskForVersions != null) {
        TaskVersionsDialog(
            task = selectedTaskForVersions,
            versions = database.taskVersions
                .filter { it.taskId == selectedTaskForVersions.id }
                .sortedByDescending { it.createdAtEpochMillis },
            onDismiss = { selectedTaskVersionsId = null },
        )
    }
}

@Composable
fun RoutinesScreen(
    database: RoutinifyDatabase,
    onEdit: (RoutineDefinition) -> Unit,
    onCompleteOccurrence: (String, Boolean) -> Unit,
    onDismissOccurrence: (String, Boolean) -> Unit,
    onSubtask: (String, String, SubtaskStatus) -> Unit,
    onFreeze: (String, Long, Long, String) -> Unit,
    onResume: (String) -> Unit,
    onDeleteRoutine: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedRoutineId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedRoutineHistoryId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedRoutinePropertiesId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedRoutineVersionsId by rememberSaveable { mutableStateOf<String?>(null) }
    var frozenRoutineId by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedRoutine = database.routines.firstOrNull { it.id == selectedRoutineId }
    val historyRoutine = database.routines.firstOrNull { it.id == selectedRoutineHistoryId }
    val propertiesRoutine = database.routines.firstOrNull { it.id == selectedRoutinePropertiesId }
    val versionsRoutine = database.routines.firstOrNull { it.id == selectedRoutineVersionsId }
    val frozenRoutine = database.routines.firstOrNull { it.id == frozenRoutineId }
    val occurrencesByRoutineId = remember(database.occurrences) {
        database.occurrences.groupBy { it.routineId }
    }
    val sections = remember(database.routines, occurrencesByRoutineId) {
        splitRoutinesForDefaultView(database.routines, occurrencesByRoutineId)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (database.routines.isEmpty()) {
            item {
                EmptyCard(
                    icon = Icons.Rounded.EventRepeat,
                    message = stringResource(R.string.empty_routines),
                )
            }
        } else {
            item { SectionTitle(value = stringResource(R.string.section_today_routines)) }
            if (sections.today.isEmpty()) {
                item {
                    EmptyCard(
                        icon = Icons.Rounded.Schedule,
                        message = stringResource(R.string.empty_today_routines),
                    )
                }
            } else {
                items(sections.today, key = { it.routine.id }) { entry ->
                    val routineOccurrences = occurrencesByRoutineId[entry.routine.id].orEmpty()
                    RoutineCard(
                        routine = entry.routine,
                        canPermanentlyDelete = RoutinifyEngine.canPermanentlyDeleteRoutine(
                            database,
                            entry.routine.id
                        ),
                        versionCount = database.routineVersions.count { it.routineId == entry.routine.id },
                        occurrenceCount = routineOccurrences.size,
                        currentOccurrence = entry.currentOccurrence,
                        onEdit = onEdit,
                        onCompleteOccurrence = onCompleteOccurrence,
                        onDismissOccurrence = onDismissOccurrence,
                        onSubtask = onSubtask,
                        onFreeze = { frozenRoutineId = entry.routine.id },
                        onResume = onResume,
                        onDeleteRoutine = onDeleteRoutine,
                        onOccurrences = { selectedRoutineId = entry.routine.id },
                        onShowHistory = { selectedRoutineHistoryId = entry.routine.id },
                        onShowProperties = { selectedRoutinePropertiesId = entry.routine.id },
                        onShowVersions = { selectedRoutineVersionsId = entry.routine.id },
                    )
                }
            }
            if (sections.upcoming.isNotEmpty()) {
                item { SectionTitle(value = stringResource(R.string.section_upcoming_routines)) }
                items(sections.upcoming, key = { it.routine.id }) { entry ->
                    val routineOccurrences = occurrencesByRoutineId[entry.routine.id].orEmpty()
                    RoutineCard(
                        routine = entry.routine,
                        canPermanentlyDelete = RoutinifyEngine.canPermanentlyDeleteRoutine(
                            database,
                            entry.routine.id
                        ),
                        versionCount = database.routineVersions.count { it.routineId == entry.routine.id },
                        occurrenceCount = routineOccurrences.size,
                        currentOccurrence = entry.currentOccurrence,
                        onEdit = onEdit,
                        onCompleteOccurrence = onCompleteOccurrence,
                        onDismissOccurrence = onDismissOccurrence,
                        onSubtask = onSubtask,
                        onFreeze = { frozenRoutineId = entry.routine.id },
                        onResume = onResume,
                        onDeleteRoutine = onDeleteRoutine,
                        onOccurrences = { selectedRoutineId = entry.routine.id },
                        onShowHistory = { selectedRoutineHistoryId = entry.routine.id },
                        onShowProperties = { selectedRoutinePropertiesId = entry.routine.id },
                        onShowVersions = { selectedRoutineVersionsId = entry.routine.id },
                    )
                }
            }
            if (sections.completed.isNotEmpty()) {
                item { SectionTitle(value = stringResource(R.string.section_completed_routines)) }
                items(sections.completed, key = { it.routine.id }) { entry ->
                    val routineOccurrences = occurrencesByRoutineId[entry.routine.id].orEmpty()
                    RoutineCard(
                        routine = entry.routine,
                        canPermanentlyDelete = false,
                        versionCount = database.routineVersions.count { it.routineId == entry.routine.id },
                        occurrenceCount = routineOccurrences.size,
                        currentOccurrence = entry.currentOccurrence,
                        onEdit = onEdit,
                        onCompleteOccurrence = onCompleteOccurrence,
                        onDismissOccurrence = onDismissOccurrence,
                        onSubtask = onSubtask,
                        onFreeze = { frozenRoutineId = entry.routine.id },
                        onResume = onResume,
                        onDeleteRoutine = onDeleteRoutine,
                        onOccurrences = { selectedRoutineId = entry.routine.id },
                        onShowHistory = { selectedRoutineHistoryId = entry.routine.id },
                        onShowProperties = { selectedRoutinePropertiesId = entry.routine.id },
                        onShowVersions = { selectedRoutineVersionsId = entry.routine.id },
                    )
                }
            }
            if (sections.dismissed.isNotEmpty()) {
                item { SectionTitle(value = stringResource(R.string.section_dismissed_routines)) }
                items(sections.dismissed, key = { it.routine.id }) { entry ->
                    val routineOccurrences = occurrencesByRoutineId[entry.routine.id].orEmpty()
                    RoutineCard(
                        routine = entry.routine,
                        canPermanentlyDelete = false,
                        versionCount = database.routineVersions.count { it.routineId == entry.routine.id },
                        occurrenceCount = routineOccurrences.size,
                        currentOccurrence = entry.currentOccurrence,
                        onEdit = onEdit,
                        onCompleteOccurrence = onCompleteOccurrence,
                        onDismissOccurrence = onDismissOccurrence,
                        onSubtask = onSubtask,
                        onFreeze = { frozenRoutineId = entry.routine.id },
                        onResume = onResume,
                        onDeleteRoutine = onDeleteRoutine,
                        onOccurrences = { selectedRoutineId = entry.routine.id },
                        onShowHistory = { selectedRoutineHistoryId = entry.routine.id },
                        onShowProperties = { selectedRoutinePropertiesId = entry.routine.id },
                        onShowVersions = { selectedRoutineVersionsId = entry.routine.id },
                    )
                }
            }
            if (sections.frozen.isNotEmpty()) {
                item { SectionTitle(value = stringResource(R.string.section_frozen_routines)) }
                items(sections.frozen, key = { it.routine.id }) { entry ->
                    val routineOccurrences = occurrencesByRoutineId[entry.routine.id].orEmpty()
                    RoutineCard(
                        routine = entry.routine,
                        canPermanentlyDelete = RoutinifyEngine.canPermanentlyDeleteRoutine(
                            database,
                            entry.routine.id
                        ),
                        versionCount = database.routineVersions.count { it.routineId == entry.routine.id },
                        occurrenceCount = routineOccurrences.size,
                        currentOccurrence = entry.currentOccurrence,
                        onEdit = onEdit,
                        onCompleteOccurrence = onCompleteOccurrence,
                        onDismissOccurrence = onDismissOccurrence,
                        onSubtask = onSubtask,
                        onFreeze = { frozenRoutineId = entry.routine.id },
                        onResume = onResume,
                        onDeleteRoutine = onDeleteRoutine,
                        onOccurrences = { selectedRoutineId = entry.routine.id },
                        onShowHistory = { selectedRoutineHistoryId = entry.routine.id },
                        onShowProperties = { selectedRoutinePropertiesId = entry.routine.id },
                        onShowVersions = { selectedRoutineVersionsId = entry.routine.id },
                    )
                }
            }
            if (sections.archived.isNotEmpty()) {
                item { SectionTitle(value = stringResource(R.string.section_archived_routines)) }
                items(sections.archived, key = { it.routine.id }) { entry ->
                    val routineOccurrences = occurrencesByRoutineId[entry.routine.id].orEmpty()
                    RoutineCard(
                        routine = entry.routine,
                        canPermanentlyDelete = false,
                        versionCount = database.routineVersions.count { it.routineId == entry.routine.id },
                        occurrenceCount = routineOccurrences.size,
                        currentOccurrence = entry.currentOccurrence,
                        onEdit = onEdit,
                        onCompleteOccurrence = onCompleteOccurrence,
                        onDismissOccurrence = onDismissOccurrence,
                        onSubtask = onSubtask,
                        onFreeze = { frozenRoutineId = entry.routine.id },
                        onResume = onResume,
                        onDeleteRoutine = onDeleteRoutine,
                        onOccurrences = { selectedRoutineId = entry.routine.id },
                        onShowHistory = { selectedRoutineHistoryId = entry.routine.id },
                        onShowProperties = { selectedRoutinePropertiesId = entry.routine.id },
                        onShowVersions = { selectedRoutineVersionsId = entry.routine.id },
                    )
                }
            }
        }
    }

    if (selectedRoutine != null) {
        RoutineOccurrencesDialog(
            routine = selectedRoutine,
            occurrences = occurrencesByRoutineId[selectedRoutine.id].orEmpty(),
            onDismiss = { selectedRoutineId = null },
            onCompleteOccurrence = onCompleteOccurrence,
            onDismissOccurrence = onDismissOccurrence,
            onSubtask = onSubtask,
        )
    }

    if (historyRoutine != null) {
        RoutineHistoryDialog(
            routine = historyRoutine,
            history = database.journalRecords.filter {
                it.entityId == historyRoutine.id &&
                        (it.kind == ItemKind.ROUTINE || it.kind == ItemKind.ROUTINE_OCCURRENCE)
            }.sortedByDescending { it.createdAtEpochMillis },
            onDismiss = { selectedRoutineHistoryId = null },
        )
    }

    if (propertiesRoutine != null) {
        RoutinePropertiesDialog(
            routine = propertiesRoutine,
            versionCount = database.routineVersions.count { it.routineId == propertiesRoutine.id },
            occurrenceCount = occurrencesByRoutineId[propertiesRoutine.id].orEmpty().size,
            onDismiss = { selectedRoutinePropertiesId = null },
        )
    }

    if (versionsRoutine != null) {
        RoutineVersionsDialog(
            routine = versionsRoutine,
            versions = database.routineVersions
                .filter { it.routineId == versionsRoutine.id }
                .sortedByDescending { it.createdAtEpochMillis },
            onDismiss = { selectedRoutineVersionsId = null },
        )
    }

    if (frozenRoutine != null) {
        FreezeRoutineDialog(
            routineName = frozenRoutine.name,
            initialStartAtEpochMillis = RoutinifyEngine.todayStart(),
            initialEndAtEpochMillis = RoutinifyEngine.endOfToday(),
            onDismiss = { frozenRoutineId = null },
            onConfirm = { startAt, endAt, reason ->
                frozenRoutineId = null
                onFreeze(frozenRoutine.id, startAt, endAt, reason)
            },
        )
    }
}

@Composable
fun StatisticsScreen(
    database: RoutinifyDatabase,
    onUpdateExpandedSections: (List<StatisticsSection>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val stats = RoutinifyEngine.statistics(database)
    val completionPoints = remember(stats.completionHistoryByDate) {
        mapCompletionHistoryPoints(stats.completionHistoryByDate)
    }
    val expandedSections = remember(database.userSettings.expandedStatisticsSections) {
        database.userSettings.expandedStatisticsSections.toSet()
    }
    var journalQuery by rememberSaveable { mutableStateOf("") }
    var taskVersionQuery by rememberSaveable { mutableStateOf("") }
    var routineVersionQuery by rememberSaveable { mutableStateOf("") }
    val sortedTaskVersions = remember(database.taskVersions) {
        database.taskVersions.sortedByDescending { it.createdAtEpochMillis }
    }
    val sortedRoutineVersions = remember(database.routineVersions) {
        database.routineVersions.sortedByDescending { it.createdAtEpochMillis }
    }
    val sortedJournalRecords = remember(database.journalRecords) {
        database.journalRecords.sortedByDescending { it.createdAtEpochMillis }
    }
    val visibleTaskVersions = remember(sortedTaskVersions, taskVersionQuery) {
        filterTaskVersions(sortedTaskVersions, taskVersionQuery)
    }
    val visibleRoutineVersions = remember(sortedRoutineVersions, routineVersionQuery) {
        filterRoutineVersions(sortedRoutineVersions, routineVersionQuery)
    }
    val visibleJournalRecords = remember(sortedJournalRecords, journalQuery) {
        filterJournalEntries(sortedJournalRecords, journalQuery)
    }
    val toggleSection: (StatisticsSection) -> Unit = { section ->
        val updated = if (section in expandedSections) {
            expandedSections - section
        } else {
            expandedSections + section
        }
        onUpdateExpandedSections(updated.sortedBy(StatisticsSection::ordinal))
    }
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            StatisticsAccordionHeaderCard(
                title = stringResource(R.string.section_visual_statistics),
                expanded = StatisticsSection.VISUAL_STATISTICS in expandedSections,
                onToggle = { toggleSection(StatisticsSection.VISUAL_STATISTICS) },
            )
        }
        if (StatisticsSection.VISUAL_STATISTICS in expandedSections) {
            item { StatisticsHighlights(stats = stats) }
            item {
                StatusDistributionCard(
                    stats = stats,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                CompletionActivityCard(
                    points = completionPoints,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                CompletionHeatmapCard(
                    points = completionPoints,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        item {
            StatisticsAccordionHeaderCard(
                title = stringResource(R.string.section_detailed_statistics),
                expanded = StatisticsSection.DETAILED_STATISTICS in expandedSections,
                onToggle = { toggleSection(StatisticsSection.DETAILED_STATISTICS) },
            )
        }
        if (StatisticsSection.DETAILED_STATISTICS in expandedSections) {
            item {
                DetailedStatisticsCard(
                    stats = stats,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        item {
            StatisticsAccordionHeaderCard(
                title = stringResource(R.string.section_completion_history),
                expanded = StatisticsSection.COMPLETION_HISTORY in expandedSections,
                onToggle = { toggleSection(StatisticsSection.COMPLETION_HISTORY) },
            )
        }
        if (StatisticsSection.COMPLETION_HISTORY in expandedSections) {
            if (stats.completionHistoryByDate.isEmpty()) {
                item {
                    EmptyCard(
                        icon = Icons.Rounded.BarChart,
                        message = stringResource(R.string.empty_completion_history),
                    )
                }
            } else {
                items(completionPoints, key = { it.date.toString() }) { point ->
                    MetricCard(
                        title = point.date.format(historyDateFormatter),
                        value = pluralStringResource(
                            R.plurals.metric_completion_history,
                            point.count,
                            point.count
                        ),
                        icon = Icons.Rounded.BarChart,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        item {
            StatisticsAccordionHeaderCard(
                title = stringResource(R.string.section_task_versions),
                expanded = StatisticsSection.TASK_VERSIONS in expandedSections,
                onToggle = { toggleSection(StatisticsSection.TASK_VERSIONS) },
            )
        }
        if (StatisticsSection.TASK_VERSIONS in expandedSections) {
            item {
                StatisticsSearchField(
                    label = stringResource(R.string.label_search_task_versions),
                    value = taskVersionQuery,
                    onValueChange = { taskVersionQuery = it },
                )
            }
            if (visibleTaskVersions.isEmpty()) {
                item {
                    EmptyCard(
                        icon = Icons.Rounded.History,
                        message = if (taskVersionQuery.isBlank()) {
                            stringResource(R.string.empty_task_versions)
                        } else {
                            stringResource(R.string.empty_task_version_results)
                        },
                    )
                }
            } else {
                items(visibleTaskVersions, key = { it.id }) { version ->
                    VersionCard(
                        title = version.snapshot.name,
                        versionLabel = stringResource(
                            R.string.version_history_entry,
                            version.versionNumber,
                            formatDisplayDateTime(version.createdAtEpochMillis),
                            version.changeReason ?: stringResource(R.string.version_reason_unknown),
                        ),
                    )
                }
            }
        }
        item {
            StatisticsAccordionHeaderCard(
                title = stringResource(R.string.section_routine_versions),
                expanded = StatisticsSection.ROUTINE_VERSIONS in expandedSections,
                onToggle = { toggleSection(StatisticsSection.ROUTINE_VERSIONS) },
            )
        }
        if (StatisticsSection.ROUTINE_VERSIONS in expandedSections) {
            item {
                StatisticsSearchField(
                    label = stringResource(R.string.label_search_routine_versions),
                    value = routineVersionQuery,
                    onValueChange = { routineVersionQuery = it },
                )
            }
            if (visibleRoutineVersions.isEmpty()) {
                item {
                    EmptyCard(
                        icon = Icons.Rounded.History,
                        message = if (routineVersionQuery.isBlank()) {
                            stringResource(R.string.empty_routine_versions)
                        } else {
                            stringResource(R.string.empty_routine_version_results)
                        },
                    )
                }
            } else {
                items(visibleRoutineVersions, key = { it.id }) { version ->
                    VersionCard(
                        title = version.snapshot.name,
                        versionLabel = stringResource(
                            R.string.version_history_entry,
                            version.versionNumber,
                            formatDisplayDateTime(version.createdAtEpochMillis),
                            version.changeReason ?: stringResource(R.string.version_reason_unknown),
                        ),
                    )
                }
            }
        }
        item {
            StatisticsAccordionHeaderCard(
                title = stringResource(R.string.section_journal_log),
                expanded = StatisticsSection.JOURNAL_LOG in expandedSections,
                onToggle = { toggleSection(StatisticsSection.JOURNAL_LOG) },
            )
        }
        if (StatisticsSection.JOURNAL_LOG in expandedSections) {
            item {
                StatisticsSearchField(
                    label = stringResource(R.string.label_search_journal),
                    value = journalQuery,
                    onValueChange = { journalQuery = it },
                )
            }
            if (visibleJournalRecords.isEmpty()) {
                item {
                    EmptyCard(
                        icon = Icons.Rounded.History,
                        message = if (journalQuery.isBlank()) {
                            stringResource(R.string.empty_journal)
                        } else {
                            stringResource(R.string.empty_journal_results)
                        },
                    )
                }
            } else {
                items(visibleJournalRecords, key = { it.id }) { entry ->
                    JournalEntryCard(entry = entry)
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
        HelpSection(R.string.help_tasks_title, R.string.help_tasks_body, Icons.Rounded.AddTask),
        HelpSection(
            R.string.help_routines_title,
            R.string.help_routines_body,
            Icons.Rounded.EventRepeat
        ),
        HelpSection(
            R.string.help_deadlines_title,
            R.string.help_deadlines_body,
            Icons.Rounded.HourglassTop
        ),
        HelpSection(
            R.string.help_statistics_title,
            R.string.help_statistics_body,
            Icons.Rounded.BarChart
        ),
        HelpSection(
            R.string.help_notifications_title,
            R.string.help_notifications_body,
            Icons.Rounded.Alarm
        ),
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
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            section.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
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
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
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
            SettingsSectionCard(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                SettingsSectionHeader(
                    icon = Icons.Rounded.Info,
                    title = stringResource(R.string.settings_help_title),
                )
                Text(stringResource(R.string.settings_help_body))
                SettingsActionRow {
                    Button(onClick = onOpenHelp) {
                        Text(stringResource(R.string.action_open_help))
                    }
                }
            }
        }
        item {
            SettingsSectionCard {
                SettingsSectionHeader(
                    icon = Icons.Rounded.Palette,
                    title = stringResource(R.string.settings_theme_title),
                )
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
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                        )
                    },
                    label = { Text(stringResource(R.string.settings_dynamic_color)) },
                )
            }
        }
        item {
            BatteryStatusCard(
                card = batteryCard,
                onOpenBatterySettings = onOpenBatterySettings,
            )
        }
        item {
            SettingsSectionCard {
                SettingsSectionHeader(
                    icon = Icons.Rounded.Alarm,
                    title = stringResource(R.string.settings_dnd_title),
                )
                Text(stringResource(R.string.settings_dnd_body))
                SettingsActionRow {
                    Button(onClick = onOpenDndSettings) {
                        Text(stringResource(R.string.action_open_dnd))
                    }
                }
            }
        }
        item {
            SettingsSectionCard {
                SettingsSectionHeader(
                    icon = Icons.Rounded.Backup,
                    title = stringResource(R.string.settings_backup_title),
                )
                Text(stringResource(R.string.settings_backup_body))
                SettingsActionRow {
                    Button(onClick = onExportBackup) {
                        Text(stringResource(R.string.action_export_backup))
                    }
                    OutlinedButton(onClick = onImportBackup) {
                        Text(stringResource(R.string.action_import_backup))
                    }
                }
            }
        }
        item {
            SettingsSectionCard {
                SettingsSectionHeader(
                    icon = Icons.Rounded.History,
                    title = stringResource(R.string.settings_storage_title),
                )
                StorageMetricRow(
                    icon = Icons.Rounded.TaskAlt,
                    value = stringResource(R.string.settings_storage_tasks, database.tasks.size),
                )
                StorageMetricRow(
                    icon = Icons.Rounded.History,
                    value = stringResource(
                        R.string.settings_storage_task_versions,
                        database.taskVersions.size,
                    ),
                )
                StorageMetricRow(
                    icon = Icons.Rounded.EventRepeat,
                    value = stringResource(
                        R.string.settings_storage_routines,
                        database.routines.size,
                    ),
                )
                StorageMetricRow(
                    icon = Icons.Rounded.History,
                    value = stringResource(
                        R.string.settings_storage_routine_versions,
                        database.routineVersions.size,
                    ),
                )
                StorageMetricRow(
                    icon = Icons.Rounded.Schedule,
                    value = stringResource(
                        R.string.settings_storage_occurrences,
                        database.occurrences.size,
                    ),
                )
                StorageMetricRow(
                    icon = Icons.Rounded.Backup,
                    value = stringResource(
                        R.string.settings_storage_journal_records,
                        database.journalRecords.size,
                    ),
                )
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
        modifier = Modifier.fillMaxWidth(),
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
            verticalAlignment = Alignment.Top,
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
            verticalAlignment = Alignment.Top,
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
private fun StatisticsHighlights(
    stats: StatisticsSummary,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            HighlightedMetricCard(
                title = stringResource(R.string.summary_success),
                value = "${stats.successRate.toInt()}%",
                supporting = stringResource(R.string.stats_done_on_time, stats.doneOnTime),
                icon = Icons.AutoMirrored.Rounded.TrendingUp,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.weight(1f),
            )
            HighlightedMetricCard(
                title = stringResource(R.string.summary_missed),
                value = stats.totalMissed.toString(),
                supporting = stringResource(R.string.stats_done_late, stats.doneLate),
                icon = Icons.Rounded.WarningAmber,
                containerColor = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            HighlightedMetricCard(
                title = stringResource(R.string.summary_streak),
                value = stats.currentStreak.toString(),
                supporting = stringResource(R.string.stats_longest_streak, stats.longestStreak),
                icon = Icons.Rounded.Bolt,
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                modifier = Modifier.weight(1f),
            )
            HighlightedMetricCard(
                title = stringResource(R.string.stats_average_delay_short),
                value = stringResource(
                    R.string.stats_average_delay_value,
                    stats.averageCompletionDelayMinutes
                ),
                supporting = stringResource(R.string.stats_failure_rate, stats.failureRate.toInt()),
                icon = Icons.Rounded.Schedule,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun HighlightedMetricCard(
    title: String,
    value: String,
    supporting: String,
    icon: ImageVector,
    containerColor: Color,
    modifier: Modifier = Modifier,
) {
    ElevatedCard(
        modifier = modifier,
        colors = CardDefaults.elevatedCardColors(
            containerColor = containerColor,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = supporting,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun StatusDistributionCard(
    stats: StatisticsSummary,
    modifier: Modifier = Modifier,
) {
    val segments = remember(stats.statusDistribution) {
        mapStatusDistributionSegments(stats.statusDistribution)
    }
    val coloredSegments = segments.map { segment ->
        segment to itemStatusColor(segment.status)
    }
    ElevatedCard(
        modifier = modifier,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.chart_status_distribution),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            if (coloredSegments.isEmpty()) {
                Text(
                    text = stringResource(R.string.empty_completion_history),
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(
                        modifier = Modifier
                            .size(180.dp)
                            .aspectRatio(1f),
                    ) {
                        var startAngle = -90f
                        val strokeWidth = 26.dp.toPx()
                        coloredSegments.forEach { (segment, color) ->
                            val sweepAngle = segment.fraction * 360f
                            drawArc(
                                color = color,
                                startAngle = startAngle,
                                sweepAngle = sweepAngle,
                                useCenter = false,
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokeWidth),
                            )
                            startAngle += sweepAngle
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stats.totalCompleted.toString(),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = stringResource(R.string.chart_status_distribution_center),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    coloredSegments.forEach { (segment, color) ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Canvas(modifier = Modifier.size(12.dp)) {
                                drawRoundRect(
                                    color = color,
                                    cornerRadius = CornerRadius(4.dp.toPx()),
                                )
                            }
                            Text(
                                text = stringResource(
                                    R.string.chart_status_distribution_row,
                                    stringResource(segment.status.labelResId()),
                                    segment.count,
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompletionActivityCard(
    points: List<CompletionHistoryPoint>,
    modifier: Modifier = Modifier,
) {
    val recentPoints = remember(points) { points.takeLast(7) }
    val maxCount = remember(recentPoints) { max(1, recentPoints.maxOfOrNull { it.count } ?: 1) }
    val barColor = MaterialTheme.colorScheme.primary
    ElevatedCard(
        modifier = modifier,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.chart_recent_completion),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            if (recentPoints.isEmpty()) {
                Text(
                    text = stringResource(R.string.empty_completion_history),
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                ) {
                    val barCount = recentPoints.size
                    val spacing = 12.dp.toPx()
                    val totalSpacing = spacing * (barCount - 1).coerceAtLeast(0)
                    val barWidth = (size.width - totalSpacing) / barCount.toFloat()
                    recentPoints.forEachIndexed { index, point ->
                        val left = index * (barWidth + spacing)
                        val barHeight = (point.count / maxCount.toFloat()) * size.height
                        drawRoundRect(
                            color = barColor,
                            topLeft = androidx.compose.ui.geometry.Offset(
                                left,
                                size.height - barHeight
                            ),
                            size = androidx.compose.ui.geometry.Size(barWidth, barHeight),
                            cornerRadius = CornerRadius(12.dp.toPx()),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    recentPoints.forEach { point ->
                        Text(
                            text = point.date.format(recentHistoryLabelFormatter),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompletionHeatmapCard(
    points: List<CompletionHistoryPoint>,
    modifier: Modifier = Modifier,
) {
    val month = remember(points) { resolveHeatmapMonth(points) }
    val cells = remember(points, month) { buildMonthlyHeatmapCells(points, month) }
    val maxCount = remember(cells) { max(1, cells.maxOfOrNull { it.count } ?: 1) }
    ElevatedCard(
        modifier = modifier,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(
                    R.string.chart_monthly_heatmap,
                    month.format(heatmapMonthFormatter)
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                cells.forEach { cell ->
                    val intensity = cell.count / maxCount.toFloat()
                    val containerColor = if (cell.count == 0) {
                        MaterialTheme.colorScheme.surfaceVariant
                    } else {
                        MaterialTheme.colorScheme.primary.copy(
                            alpha = min(
                                0.35f + intensity * 0.55f,
                                1f
                            )
                        )
                    }
                    val cellDescription = stringResource(
                        R.string.chart_heatmap_cell,
                        cell.date,
                        cell.count,
                    )
                    Surface(
                        modifier = Modifier
                            .size(38.dp)
                            .semantics {
                                contentDescription = cellDescription
                            },
                        shape = MaterialTheme.shapes.small,
                        color = containerColor,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = cell.date.dayOfMonth.toString(),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskCard(
    task: TaskDefinition,
    canPermanentlyDelete: Boolean,
    onEdit: ((TaskDefinition) -> Unit)?,
    onComplete: ((String, Boolean) -> Unit)?,
    onDismiss: ((String, Boolean) -> Unit)?,
    onReopen: ((String) -> Unit)?,
    onDelete: ((String, Boolean) -> Unit)?,
    onSubtask: ((String, String, SubtaskStatus) -> Unit)?,
    onShowHistory: (() -> Unit)?,
    onShowProperties: (() -> Unit)?,
    onShowVersions: (() -> Unit)?,
) {
    val context = LocalContext.current
    var actionsExpanded by rememberSaveable(task.id) { mutableStateOf(false) }
    var confirmIncompleteAction by rememberSaveable(task.id) {
        mutableStateOf<TaskActionRequest?>(
            null
        )
    }
    var confirmDelete by rememberSaveable(task.id) { mutableStateOf(false) }
    val hasIncompleteRequiredSubtasks = hasIncompleteRequiredSubtasks(task.subtasks)
    val taskIsActionable = task.status == ItemStatus.PENDING || task.status == ItemStatus.MISSED
    val taskCanReopen = task.status in listOf(
        ItemStatus.DONE,
        ItemStatus.DONE_LATE,
        ItemStatus.DONE_PARTIALLY,
    )
    val deleteLabel = stringResource(
        if (canPermanentlyDelete) {
            R.string.action_delete_permanently
        } else {
            R.string.action_archive
        },
    )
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
                StatusIndicator(status = task.status)
            }
            if (task.description.isNotBlank()) {
                Text(task.description, style = MaterialTheme.typography.bodyMedium)
            }
            CompactSubtaskCloud(
                subtasks = task.subtasks,
                ownerId = task.id,
                onSubtask = onSubtask,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (taskIsActionable && onComplete != null) {
                    CaptionedIconButton(
                        icon = Icons.Rounded.CheckCircle,
                        label = stringResource(R.string.action_complete),
                        onClick = {
                            if (hasIncompleteRequiredSubtasks) {
                                confirmIncompleteAction = TaskActionRequest.COMPLETE
                            } else {
                                onComplete(task.id, false)
                            }
                        },
                    )
                }
                if (taskCanReopen && onReopen != null) {
                    CaptionedIconButton(
                        icon = Icons.Rounded.Autorenew,
                        label = stringResource(R.string.action_reopen),
                        onClick = { onReopen(task.id) },
                    )
                }
                if (taskIsActionable && onDismiss != null) {
                    CaptionedIconButton(
                        icon = Icons.Rounded.Close,
                        label = stringResource(R.string.action_dismiss),
                        onClick = {
                            if (hasIncompleteRequiredSubtasks) {
                                confirmIncompleteAction = TaskActionRequest.DISMISS
                            } else {
                                onDismiss(task.id, false)
                            }
                        },
                    )
                }
                if (onEdit != null && task.status != ItemStatus.DELETED) {
                    CaptionedIconButton(
                        icon = Icons.Rounded.Edit,
                        label = stringResource(R.string.action_edit),
                        onClick = { onEdit(task) },
                    )
                }
                if (onDelete != null) {
                    CaptionedIconButton(
                        icon = if (canPermanentlyDelete) Icons.Rounded.Delete else Icons.Rounded.Archive,
                        label = deleteLabel,
                        onClick = { confirmDelete = true },
                    )
                }
                if (onShowHistory != null || onShowProperties != null || onShowVersions != null) {
                    Box {
                        CaptionedIconButton(
                            icon = Icons.Rounded.MoreVert,
                            label = stringResource(R.string.action_more),
                            onClick = { actionsExpanded = true },
                        )
                        DropdownMenu(
                            expanded = actionsExpanded,
                            onDismissRequest = { actionsExpanded = false },
                        ) {
                            if (onShowHistory != null) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_history)) },
                                    onClick = {
                                        actionsExpanded = false
                                        onShowHistory()
                                    },
                                )
                            }
                            if (onShowProperties != null) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_properties)) },
                                    onClick = {
                                        actionsExpanded = false
                                        onShowProperties()
                                    },
                                )
                            }
                            if (onShowVersions != null) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_version_history)) },
                                    onClick = {
                                        actionsExpanded = false
                                        onShowVersions()
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    when (confirmIncompleteAction) {
        TaskActionRequest.COMPLETE -> ConfirmActionDialog(
            title = stringResource(R.string.dialog_confirm_incomplete_title),
            body = stringResource(R.string.dialog_confirm_complete_incomplete_body),
            confirmLabel = stringResource(R.string.action_complete),
            dismissLabel = stringResource(R.string.action_cancel),
            onConfirm = {
                confirmIncompleteAction = null
                onComplete?.invoke(task.id, true)
            },
            onDismiss = { confirmIncompleteAction = null },
        )

        TaskActionRequest.DISMISS -> ConfirmActionDialog(
            title = stringResource(R.string.dialog_confirm_incomplete_title),
            body = stringResource(R.string.dialog_confirm_dismiss_incomplete_body),
            confirmLabel = stringResource(R.string.action_dismiss),
            dismissLabel = stringResource(R.string.action_cancel),
            onConfirm = {
                confirmIncompleteAction = null
                onDismiss?.invoke(task.id, true)
            },
            onDismiss = { confirmIncompleteAction = null },
        )

        null -> Unit
    }

    if (confirmDelete) {
        ConfirmActionDialog(
            title = stringResource(
                if (canPermanentlyDelete) {
                    R.string.dialog_confirm_delete_task_title
                } else {
                    R.string.dialog_confirm_archive_title
                },
            ),
            body = stringResource(
                if (canPermanentlyDelete) {
                    R.string.dialog_confirm_delete_task_body
                } else {
                    R.string.dialog_confirm_archive_body
                },
            ),
            confirmLabel = deleteLabel,
            dismissLabel = stringResource(R.string.action_cancel),
            onConfirm = {
                confirmDelete = false
                onDelete?.invoke(task.id, canPermanentlyDelete)
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun RoutineCard(
    routine: RoutineDefinition,
    canPermanentlyDelete: Boolean,
    versionCount: Int,
    occurrenceCount: Int,
    currentOccurrence: RoutineOccurrence?,
    onEdit: (RoutineDefinition) -> Unit,
    onCompleteOccurrence: (String, Boolean) -> Unit,
    onDismissOccurrence: (String, Boolean) -> Unit,
    onSubtask: (String, String, SubtaskStatus) -> Unit,
    onFreeze: () -> Unit,
    onResume: (String) -> Unit,
    onDeleteRoutine: (String, Boolean) -> Unit,
    onOccurrences: () -> Unit,
    onShowHistory: () -> Unit,
    onShowProperties: () -> Unit,
    onShowVersions: () -> Unit,
) {
    var actionsExpanded by rememberSaveable(routine.id) { mutableStateOf(false) }
    var confirmDelete by rememberSaveable(routine.id) { mutableStateOf(false) }
    var confirmIncompleteAction by rememberSaveable(routine.id) {
        mutableStateOf<TaskActionRequest?>(
            null
        )
    }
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
                                recurrenceLabel(routine.recurrenceRule),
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
                StatusIndicator(status = if (routine.paused) ItemStatus.PAUSED else routine.status)
            }
            if (routine.description.isNotBlank()) {
                Text(routine.description)
            }
            if (currentOccurrence != null) {
                CurrentOccurrenceCard(
                    occurrence = currentOccurrence,
                    onSubtask = onSubtask,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (currentOccurrence != null &&
                    currentOccurrence.status in listOf(ItemStatus.PENDING, ItemStatus.MISSED)
                ) {
                    val hasIncompleteSubtasks =
                        hasIncompleteRequiredSubtasks(currentOccurrence.subtasks)
                    CaptionedIconButton(
                        icon = Icons.Rounded.CheckCircle,
                        label = stringResource(R.string.action_complete_occurrence),
                        onClick = {
                            if (hasIncompleteSubtasks) {
                                confirmIncompleteAction = TaskActionRequest.COMPLETE
                            } else {
                                onCompleteOccurrence(currentOccurrence.id, false)
                            }
                        },
                    )
                    CaptionedIconButton(
                        icon = Icons.Rounded.Close,
                        label = stringResource(R.string.action_dismiss),
                        onClick = {
                            if (hasIncompleteSubtasks) {
                                confirmIncompleteAction = TaskActionRequest.DISMISS
                            } else {
                                onDismissOccurrence(currentOccurrence.id, false)
                            }
                        },
                    )
                }
                CaptionedIconButton(
                    icon = Icons.Rounded.Edit,
                    label = stringResource(R.string.action_edit),
                    onClick = { onEdit(routine) },
                )
                CaptionedIconButton(
                    icon = Icons.Rounded.History,
                    label = stringResource(R.string.action_occurrences),
                    onClick = onOccurrences,
                )
                if (routine.paused) {
                    CaptionedIconButton(
                        icon = Icons.Rounded.Autorenew,
                        label = stringResource(R.string.action_resume),
                        onClick = { onResume(routine.id) },
                    )
                } else {
                    CaptionedIconButton(
                        icon = Icons.Rounded.Schedule,
                        label = stringResource(R.string.action_freeze),
                        onClick = onFreeze,
                    )
                }
                CaptionedIconButton(
                    icon = if (canPermanentlyDelete) Icons.Rounded.Delete else Icons.Rounded.Archive,
                    label = stringResource(
                        if (canPermanentlyDelete) R.string.action_delete_permanently else R.string.action_archive,
                    ),
                    onClick = { confirmDelete = true },
                )
                Box {
                    CaptionedIconButton(
                        icon = Icons.Rounded.MoreVert,
                        label = stringResource(R.string.action_more),
                        onClick = { actionsExpanded = true },
                    )
                    DropdownMenu(
                        expanded = actionsExpanded,
                        onDismissRequest = { actionsExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_history)) },
                            onClick = {
                                actionsExpanded = false
                                onShowHistory()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_properties)) },
                            onClick = {
                                actionsExpanded = false
                                onShowProperties()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_version_history)) },
                            onClick = {
                                actionsExpanded = false
                                onShowVersions()
                            },
                        )
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        ConfirmActionDialog(
            title = stringResource(
                if (canPermanentlyDelete) {
                    R.string.dialog_confirm_delete_routine_title
                } else {
                    R.string.dialog_confirm_archive_routine_title
                },
            ),
            body = stringResource(
                if (canPermanentlyDelete) {
                    R.string.dialog_confirm_delete_routine_body
                } else {
                    R.string.dialog_confirm_archive_routine_body
                },
            ),
            confirmLabel = stringResource(
                if (canPermanentlyDelete) R.string.action_delete_permanently else R.string.action_archive,
            ),
            dismissLabel = stringResource(R.string.action_cancel),
            onConfirm = {
                confirmDelete = false
                onDeleteRoutine(routine.id, canPermanentlyDelete)
            },
            onDismiss = { confirmDelete = false },
        )
    }

    if (currentOccurrence != null) {
        when (confirmIncompleteAction) {
            TaskActionRequest.COMPLETE -> ConfirmActionDialog(
                title = stringResource(R.string.dialog_confirm_incomplete_title),
                body = stringResource(R.string.dialog_confirm_complete_incomplete_body),
                confirmLabel = stringResource(R.string.action_complete),
                dismissLabel = stringResource(R.string.action_cancel),
                onConfirm = {
                    confirmIncompleteAction = null
                    onCompleteOccurrence(currentOccurrence.id, true)
                },
                onDismiss = { confirmIncompleteAction = null },
            )

            TaskActionRequest.DISMISS -> ConfirmActionDialog(
                title = stringResource(R.string.dialog_confirm_incomplete_title),
                body = stringResource(R.string.dialog_confirm_dismiss_incomplete_body),
                confirmLabel = stringResource(R.string.action_dismiss),
                dismissLabel = stringResource(R.string.action_cancel),
                onConfirm = {
                    confirmIncompleteAction = null
                    onDismissOccurrence(currentOccurrence.id, true)
                },
                onDismiss = { confirmIncompleteAction = null },
            )

            null -> Unit
        }
    }
}

@Composable
private fun OccurrenceCard(
    occurrence: RoutineOccurrence,
    routineName: String,
    onComplete: (String, Boolean) -> Unit,
    onDismiss: (String, Boolean) -> Unit,
    onSubtask: ((String, String, SubtaskStatus) -> Unit)?,
) {
    val context = LocalContext.current
    var confirmIncompleteAction by rememberSaveable(occurrence.id) {
        mutableStateOf<TaskActionRequest?>(null)
    }
    val hasIncompleteSubtasks = hasIncompleteRequiredSubtasks(occurrence.subtasks)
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
                StatusIndicator(status = occurrence.status)
            }
            CompactSubtaskCloud(
                subtasks = occurrence.subtasks,
                ownerId = occurrence.id,
                onSubtask = onSubtask,
            )
            if (occurrence.status == ItemStatus.PENDING || occurrence.status == ItemStatus.MISSED) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CaptionedIconButton(
                        icon = Icons.Rounded.CheckCircle,
                        label = stringResource(R.string.action_complete_occurrence),
                        onClick = {
                            if (hasIncompleteSubtasks) {
                                confirmIncompleteAction = TaskActionRequest.COMPLETE
                            } else {
                                onComplete(occurrence.id, false)
                            }
                        },
                    )
                    CaptionedIconButton(
                        icon = Icons.Rounded.Close,
                        label = stringResource(R.string.action_dismiss),
                        onClick = {
                            if (hasIncompleteSubtasks) {
                                confirmIncompleteAction = TaskActionRequest.DISMISS
                            } else {
                                onDismiss(occurrence.id, false)
                            }
                        },
                    )
                }
            }
        }
    }

    when (confirmIncompleteAction) {
        TaskActionRequest.COMPLETE -> ConfirmActionDialog(
            title = stringResource(R.string.dialog_confirm_incomplete_title),
            body = stringResource(R.string.dialog_confirm_complete_incomplete_body),
            confirmLabel = stringResource(R.string.action_complete),
            dismissLabel = stringResource(R.string.action_cancel),
            onConfirm = {
                confirmIncompleteAction = null
                onComplete(occurrence.id, true)
            },
            onDismiss = { confirmIncompleteAction = null },
        )

        TaskActionRequest.DISMISS -> ConfirmActionDialog(
            title = stringResource(R.string.dialog_confirm_incomplete_title),
            body = stringResource(R.string.dialog_confirm_dismiss_incomplete_body),
            confirmLabel = stringResource(R.string.action_dismiss),
            dismissLabel = stringResource(R.string.action_cancel),
            onConfirm = {
                confirmIncompleteAction = null
                onDismiss(occurrence.id, true)
            },
            onDismiss = { confirmIncompleteAction = null },
        )

        null -> Unit
    }
}

@Composable
private fun CurrentOccurrenceCard(
    occurrence: RoutineOccurrence,
    onSubtask: (String, String, SubtaskStatus) -> Unit,
) {
    val context = LocalContext.current
    Card(
        colors = CardDefaults.cardColors(
            containerColor = statusChipColor(occurrence.status).copy(alpha = 0.5f),
        ),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.section_current_occurrence),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = formatRelativeDateTime(context, occurrence.scheduledAtEpochMillis),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = formatDisplayDateTime(occurrence.scheduledAtEpochMillis),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                StatusIndicator(status = occurrence.status)
            }
            CompactSubtaskCloud(
                subtasks = occurrence.subtasks,
                ownerId = occurrence.id,
                onSubtask = onSubtask,
            )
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
    var expandedSubtaskId by rememberSaveable(ownerId) { mutableStateOf<String?>(null) }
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
                SubtaskActionChip(
                    subtask = subtask,
                    expanded = expandedSubtaskId == subtask.id,
                    onExpand = { expandedSubtaskId = subtask.id },
                    onDismiss = { expandedSubtaskId = null },
                    onStatusChange = if (onSubtask == null) {
                        null
                    } else {
                        { status -> onSubtask(ownerId, subtask.id, status) }
                    },
                )
            }
        }
    }
}

@Composable
private fun SubtaskActionChip(
    subtask: Subtask,
    expanded: Boolean,
    onExpand: () -> Unit,
    onDismiss: () -> Unit,
    onStatusChange: ((SubtaskStatus) -> Unit)?,
) {
    val description = stringResource(
        R.string.subtask_chip_description,
        subtask.name,
        stringResource(subtask.status.labelResId()),
    )
    Box {
        Surface(
            modifier = Modifier
                .then(
                    if (onStatusChange == null) {
                        Modifier
                    } else {
                        Modifier.combinedClickable(
                            onClick = onExpand,
                            onLongClick = {
                                if (subtask.status != SubtaskStatus.PENDING) {
                                    onStatusChange(SubtaskStatus.PENDING)
                                    onDismiss()
                                }
                            },
                        )
                    },
                )
                .semantics {
                    contentDescription = description
                },
            shape = MaterialTheme.shapes.large,
            color = subtaskChipColor(subtask.status),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = subtask.status.icon(),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = subtask.name,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
        if (onStatusChange != null) {
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = onDismiss,
            ) {
                if (subtask.status == SubtaskStatus.PENDING) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_done)) },
                        onClick = {
                            onStatusChange(SubtaskStatus.DONE)
                            onDismiss()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_skip)) },
                        onClick = {
                            onStatusChange(SubtaskStatus.SKIPPED)
                            onDismiss()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_dismiss)) },
                        onClick = {
                            onStatusChange(SubtaskStatus.DISMISSED)
                            onDismiss()
                        },
                    )
                } else {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_mark_pending)) },
                        onClick = {
                            onStatusChange(SubtaskStatus.PENDING)
                            onDismiss()
                        },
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
    val iconTint = when (card) {
        BatteryOptimizationCard.RED -> MaterialTheme.colorScheme.error
        BatteryOptimizationCard.YELLOW -> MaterialTheme.colorScheme.secondary
        BatteryOptimizationCard.GREEN -> MaterialTheme.colorScheme.primary
    }
    val stateLabel = when (card) {
        BatteryOptimizationCard.RED -> stringResource(R.string.battery_state_restricted)
        BatteryOptimizationCard.YELLOW -> stringResource(R.string.battery_state_optimized)
        BatteryOptimizationCard.GREEN -> stringResource(R.string.battery_state_unrestricted)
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
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = iconTint,
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        stringResource(R.string.battery_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        stateLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = iconTint,
                    )
                }
            }
            Text(message)
            SettingsActionRow {
                OutlinedButton(onClick = onOpenBatterySettings) {
                    Text(stringResource(R.string.action_manage_battery_settings))
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(containerColor = containerColor),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

@Composable
private fun SettingsSectionHeader(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun SettingsActionRow(
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
private fun StorageMetricRow(
    icon: ImageVector,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun StatusIndicator(
    status: ItemStatus,
) {
    val label = stringResource(status.labelResId())
    Surface(
        modifier = Modifier.semantics {
            contentDescription = label
        },
        shape = MaterialTheme.shapes.large,
        color = statusChipColor(status),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = status.icon(),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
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
private fun StatisticsAccordionHeaderCard(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val actionLabel = if (expanded) {
        stringResource(R.string.action_collapse_section, title)
    } else {
        stringResource(R.string.action_expand_section, title)
    }
    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onToggle)
                .semantics { contentDescription = actionLabel }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = null,
                modifier = Modifier.rotate(if (expanded) 180f else 0f),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun StatisticsSearchField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = label },
        label = { Text(label) },
        singleLine = true,
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
            )
        },
    )
}

@Composable
private fun DetailedStatisticsCard(
    stats: StatisticsSummary,
    modifier: Modifier = Modifier,
) {
    val totalResolvedItems = (
            stats.doneOnTime +
                    stats.doneLate +
                    (stats.statusDistribution[ItemStatus.DONE_PARTIALLY] ?: 0) +
                    stats.dismissed
            ).coerceAtLeast(1)
    val totalTrackedSubtasks = (stats.skipped + stats.dismissed).coerceAtLeast(1)
    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DetailedStatRow(
                icon = Icons.Rounded.CheckCircle,
                label = stringResource(R.string.stats_done_on_time_label),
                value = stats.doneOnTime.toString(),
                progress = stats.doneOnTime / totalResolvedItems.toFloat(),
            )
            DetailedStatRow(
                icon = Icons.Rounded.WarningAmber,
                label = stringResource(R.string.stats_done_late_label),
                value = stats.doneLate.toString(),
                progress = stats.doneLate / totalResolvedItems.toFloat(),
            )
            DetailedStatRow(
                icon = Icons.Rounded.SkipNext,
                label = stringResource(R.string.stats_done_partially_label),
                value = (stats.statusDistribution[ItemStatus.DONE_PARTIALLY] ?: 0).toString(),
                progress = (stats.statusDistribution[ItemStatus.DONE_PARTIALLY] ?: 0) /
                        totalResolvedItems.toFloat(),
            )
            DetailedStatRow(
                icon = Icons.Rounded.SkipNext,
                label = stringResource(R.string.stats_skipped_subtasks_label),
                value = stats.skipped.toString(),
                progress = stats.skipped / totalTrackedSubtasks.toFloat(),
            )
            DetailedStatRow(
                icon = Icons.Rounded.Archive,
                label = stringResource(R.string.stats_dismissed_subtasks_label),
                value = stats.dismissed.toString(),
                progress = stats.dismissed / totalTrackedSubtasks.toFloat(),
            )
            DetailedStatRow(
                icon = Icons.AutoMirrored.Rounded.TrendingUp,
                label = stringResource(R.string.stats_failure_rate_label),
                value = stringResource(
                    R.string.stats_failure_rate_value,
                    stats.failureRate.toInt()
                ),
                progress = (stats.failureRate.toFloat() / 100f).coerceIn(0f, 1f),
            )
            DetailedStatRow(
                icon = Icons.Rounded.Bolt,
                label = stringResource(R.string.stats_longest_streak_label),
                value = stats.longestStreak.toString(),
                progress = if (stats.longestStreak == 0) 0f else 1f,
            )
            DetailedStatRow(
                icon = Icons.Rounded.EventRepeat,
                label = stringResource(R.string.stats_paused_days_label),
                value = stats.pausedDaysCount.toString(),
                progress = if (stats.pausedDaysCount == 0) 0f else 1f,
            )
            DetailedStatRow(
                icon = Icons.Rounded.Schedule,
                label = stringResource(R.string.stats_average_delay_label),
                value = stringResource(
                    R.string.stats_average_delay_value,
                    stats.averageCompletionDelayMinutes,
                ),
                progress = (stats.averageCompletionDelayMinutes / 240f).coerceIn(0f, 1f),
            )
        }
    }
}

@Composable
private fun EmptyCard(
    icon: ImageVector,
    message: String,
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CaptionedIconButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = {
            PlainTooltip {
                Text(label)
            }
        },
        state = rememberTooltipState(),
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.semantics {
                contentDescription = label
            },
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
            )
        }
    }
}

private enum class TaskActionRequest {
    COMPLETE,
    DISMISS,
}

private fun hasIncompleteRequiredSubtasks(subtasks: List<Subtask>): Boolean =
    subtasks.flattenSubtasks().any { it.required && it.status == SubtaskStatus.PENDING }

private fun List<Subtask>.flattenSubtasks(): List<Subtask> =
    flatMap { subtask -> listOf(subtask) + subtask.children.flattenSubtasks() }

private fun ItemStatus.icon(): ImageVector = when (this) {
    ItemStatus.PENDING -> Icons.Rounded.HourglassTop
    ItemStatus.DONE -> Icons.Rounded.CheckCircle
    ItemStatus.DONE_LATE -> Icons.Rounded.WarningAmber
    ItemStatus.DONE_PARTIALLY -> Icons.Rounded.SkipNext
    ItemStatus.MISSED -> Icons.Rounded.WarningAmber
    ItemStatus.SKIPPED -> Icons.Rounded.SkipNext
    ItemStatus.DISMISSED -> Icons.Rounded.Close
    ItemStatus.PAUSED -> Icons.Rounded.Schedule
    ItemStatus.ARCHIVED -> Icons.Rounded.Archive
    ItemStatus.DELETED -> Icons.Rounded.Delete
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
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null)
            Text(label)
        }
    }
}

@Composable
private fun DetailedStatRow(
    icon: ImageVector,
    label: String,
    value: String,
    progress: Float,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
            )
        }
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
private fun TaskHistoryDialog(
    task: TaskDefinition,
    history: List<JournalEntry>,
    onDismiss: () -> Unit,
) {
    AlertLikeDialog(
        title = stringResource(R.string.dialog_task_history_title, task.name),
        body = { modifier ->
            if (history.isEmpty()) {
                EmptyCard(
                    icon = Icons.Rounded.History,
                    message = stringResource(R.string.empty_item_history),
                )
            } else {
                LazyColumn(
                    modifier = modifier,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(history, key = { it.id }) { entry ->
                        JournalEntryCard(entry = entry)
                    }
                }
            }
        },
        onDismiss = onDismiss,
    )
}

@Composable
private fun TaskPropertiesDialog(
    task: TaskDefinition,
    versionCount: Int,
    onDismiss: () -> Unit,
) {
    AlertLikeDialog(
        title = stringResource(R.string.dialog_task_properties_title, task.name),
        body = {
            PropertyList(
                lines = listOf(
                    stringResource(R.string.properties_label_status) to stringResource(task.status.labelResId()),
                    stringResource(R.string.properties_label_scheduled) to formatDisplayDateTime(
                        task.scheduledAtEpochMillis
                    ),
                    stringResource(R.string.properties_label_deadline) to task.deadlinePolicy.relativeMinutes?.let {
                        "${it} min"
                    }.orEmpty().ifBlank { stringResource(R.string.value_none) },
                    stringResource(R.string.properties_label_created) to formatDisplayDateTime(task.createdAtEpochMillis),
                    stringResource(R.string.properties_label_updated) to formatDisplayDateTime(task.updatedAtEpochMillis),
                    stringResource(R.string.properties_label_completed) to task.completedAtEpochMillis?.let(
                        ::formatDisplayDateTime
                    ).orEmpty()
                        .ifBlank { stringResource(R.string.value_none) },
                    stringResource(R.string.properties_label_missed) to task.missedAtEpochMillis?.let(
                        ::formatDisplayDateTime
                    ).orEmpty()
                        .ifBlank { stringResource(R.string.value_none) },
                    stringResource(R.string.properties_label_versions) to versionCount.toString(),
                ),
            )
        },
        onDismiss = onDismiss,
    )
}

@Composable
private fun TaskVersionsDialog(
    task: TaskDefinition,
    versions: List<TaskVersion>,
    onDismiss: () -> Unit,
) {
    AlertLikeDialog(
        title = stringResource(R.string.dialog_task_versions_title, task.name),
        body = { modifier ->
            if (versions.isEmpty()) {
                EmptyCard(
                    icon = Icons.Rounded.History,
                    message = stringResource(R.string.empty_item_versions),
                )
            } else {
                LazyColumn(
                    modifier = modifier,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(versions, key = { it.id }) { version ->
                        VersionCard(
                            title = task.name,
                            versionLabel = stringResource(
                                R.string.version_history_entry,
                                version.versionNumber,
                                formatDisplayDateTime(version.createdAtEpochMillis),
                                version.changeReason
                                    ?: stringResource(R.string.version_reason_unknown),
                            ),
                        )
                    }
                }
            }
        },
        onDismiss = onDismiss,
    )
}

@Composable
private fun RoutineHistoryDialog(
    routine: RoutineDefinition,
    history: List<JournalEntry>,
    onDismiss: () -> Unit,
) {
    AlertLikeDialog(
        title = stringResource(R.string.dialog_routine_history_title, routine.name),
        body = { modifier ->
            if (history.isEmpty()) {
                EmptyCard(
                    icon = Icons.Rounded.History,
                    message = stringResource(R.string.empty_item_history),
                )
            } else {
                LazyColumn(
                    modifier = modifier,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(history, key = { it.id }) { entry ->
                        JournalEntryCard(entry = entry)
                    }
                }
            }
        },
        onDismiss = onDismiss,
    )
}

@Composable
private fun RoutinePropertiesDialog(
    routine: RoutineDefinition,
    versionCount: Int,
    occurrenceCount: Int,
    onDismiss: () -> Unit,
) {
    AlertLikeDialog(
        title = stringResource(R.string.dialog_routine_properties_title, routine.name),
        body = {
            PropertyList(
                lines = listOf(
                    stringResource(R.string.properties_label_status) to stringResource(
                        (if (routine.paused) ItemStatus.PAUSED else routine.status).labelResId(),
                    ),
                    stringResource(R.string.properties_label_recurrence) to recurrenceLabel(routine.recurrenceRule),
                    stringResource(R.string.properties_label_scheduled) to formatDisplayDateTime(
                        routine.startAtEpochMillis
                    ),
                    stringResource(R.string.properties_label_created) to formatDisplayDateTime(
                        routine.createdAtEpochMillis
                    ),
                    stringResource(R.string.properties_label_updated) to formatDisplayDateTime(
                        routine.updatedAtEpochMillis
                    ),
                    stringResource(R.string.properties_label_versions) to versionCount.toString(),
                    stringResource(R.string.properties_label_occurrences) to occurrenceCount.toString(),
                    stringResource(R.string.properties_label_pause_state) to stringResource(
                        if (routine.paused) R.string.status_paused else R.string.status_pending,
                    ),
                ),
            )
        },
        onDismiss = onDismiss,
    )
}

@Composable
private fun RoutineVersionsDialog(
    routine: RoutineDefinition,
    versions: List<RoutineVersion>,
    onDismiss: () -> Unit,
) {
    AlertLikeDialog(
        title = stringResource(R.string.dialog_routine_versions_title, routine.name),
        body = { modifier ->
            if (versions.isEmpty()) {
                EmptyCard(
                    icon = Icons.Rounded.History,
                    message = stringResource(R.string.empty_item_versions),
                )
            } else {
                LazyColumn(
                    modifier = modifier,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(versions, key = { it.id }) { version ->
                        VersionCard(
                            title = routine.name,
                            versionLabel = stringResource(
                                R.string.version_history_entry,
                                version.versionNumber,
                                formatDisplayDateTime(version.createdAtEpochMillis),
                                version.changeReason
                                    ?: stringResource(R.string.version_reason_unknown),
                            ),
                        )
                    }
                }
            }
        },
        onDismiss = onDismiss,
    )
}

@Composable
private fun PropertyList(
    lines: List<Pair<String, String>>,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        lines.forEach { (label, value) ->
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(label, style = MaterialTheme.typography.labelLarge)
                    Text(value, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun JournalEntryCard(
    entry: JournalEntry,
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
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

@Composable
private fun VersionCard(
    title: String,
    versionLabel: String,
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(title, fontWeight = FontWeight.Bold)
            Text(versionLabel)
        }
    }
}

@Composable
private fun RoutineOccurrencesDialog(
    routine: RoutineDefinition,
    occurrences: List<RoutineOccurrence>,
    onDismiss: () -> Unit,
    onCompleteOccurrence: (String, Boolean) -> Unit,
    onDismissOccurrence: (String, Boolean) -> Unit,
    onSubtask: (String, String, SubtaskStatus) -> Unit,
) {
    var sortOrder by rememberSaveable(routine.id) { mutableStateOf(HistorySortOrder.ASCENDING) }
    val orderedOccurrences = remember(occurrences, sortOrder) {
        sortOccurrences(occurrences, sortOrder)
    }
    val listState = rememberLazyListState()
    val anchorIndex = remember(orderedOccurrences) {
        resolveHistoryAnchorIndex(orderedOccurrences)
    }

    LaunchedEffect(orderedOccurrences, anchorIndex) {
        if (orderedOccurrences.isNotEmpty()) {
            listState.scrollToItem(anchorIndex)
        }
    }

    AlertLikeDialog(
        title = stringResource(R.string.dialog_routine_occurrences_title, routine.name),
        titleAction = {
            if (orderedOccurrences.isNotEmpty()) {
                IconButton(
                    onClick = {
                        sortOrder = if (sortOrder == HistorySortOrder.ASCENDING) {
                            HistorySortOrder.DESCENDING
                        } else {
                            HistorySortOrder.ASCENDING
                        }
                    },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapVert,
                        contentDescription = stringResource(
                            if (sortOrder == HistorySortOrder.ASCENDING) {
                                R.string.action_sort_newest_first
                            } else {
                                R.string.action_sort_oldest_first
                            },
                        ),
                    )
                }
            }
        },
        body = { modifier ->
            if (orderedOccurrences.isEmpty()) {
                EmptyCard(
                    icon = Icons.Rounded.History,
                    message = stringResource(R.string.empty_generated_occurrences),
                )
            } else {
                LazyColumn(
                    modifier = modifier,
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(
                        orderedOccurrences,
                        key = { _, occurrence -> occurrence.id }) { _, occurrence ->
                        OccurrenceCard(
                            occurrence = occurrence,
                            routineName = routine.name,
                            onComplete = onCompleteOccurrence,
                            onDismiss = onDismissOccurrence,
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
    titleAction: (@Composable () -> Unit)? = null,
    body: @Composable (Modifier) -> Unit,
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    titleAction?.invoke()
                }
                body(
                    Modifier
                        .fillMaxWidth()
                        .height(420.dp),
                )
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
    ItemStatus.DONE_PARTIALLY -> MaterialTheme.colorScheme.secondaryContainer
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
    ItemStatus.DONE_PARTIALLY -> MaterialTheme.colorScheme.secondaryContainer
    ItemStatus.MISSED -> MaterialTheme.colorScheme.errorContainer
    ItemStatus.SKIPPED -> MaterialTheme.colorScheme.secondaryContainer
    ItemStatus.DISMISSED -> MaterialTheme.colorScheme.secondaryContainer
    ItemStatus.PAUSED -> MaterialTheme.colorScheme.secondaryContainer
    ItemStatus.ARCHIVED -> MaterialTheme.colorScheme.surfaceVariant
    ItemStatus.DELETED -> MaterialTheme.colorScheme.surfaceVariant
}

@Composable
private fun itemStatusColor(status: ItemStatus): Color = statusChipColor(status)

@Composable
private fun subtaskChipColor(status: SubtaskStatus): Color = when (status) {
    SubtaskStatus.PENDING -> MaterialTheme.colorScheme.surfaceContainerHigh
    SubtaskStatus.DONE -> MaterialTheme.colorScheme.primaryContainer
    SubtaskStatus.SKIPPED -> MaterialTheme.colorScheme.secondaryContainer
    SubtaskStatus.MISSED -> MaterialTheme.colorScheme.errorContainer
    SubtaskStatus.DISMISSED -> MaterialTheme.colorScheme.surfaceVariant
}

private fun SubtaskStatus.icon(): ImageVector = when (this) {
    SubtaskStatus.PENDING -> Icons.Rounded.HourglassTop
    SubtaskStatus.DONE -> Icons.Rounded.CheckCircle
    SubtaskStatus.SKIPPED -> Icons.Rounded.SkipNext
    SubtaskStatus.MISSED -> Icons.Rounded.WarningAmber
    SubtaskStatus.DISMISSED -> Icons.Rounded.Archive
}

@StringRes
private fun SubtaskStatus.labelResId(): Int = when (this) {
    SubtaskStatus.PENDING -> R.string.status_pending
    SubtaskStatus.DONE -> R.string.status_done
    SubtaskStatus.SKIPPED -> R.string.status_skipped
    SubtaskStatus.MISSED -> R.string.status_missed
    SubtaskStatus.DISMISSED -> R.string.status_dismissed
}

@StringRes
private fun ItemStatus.labelResId(): Int = when (this) {
    ItemStatus.PENDING -> R.string.status_pending
    ItemStatus.DONE -> R.string.status_done
    ItemStatus.DONE_LATE -> R.string.status_done_late
    ItemStatus.DONE_PARTIALLY -> R.string.status_done_partially
    ItemStatus.MISSED -> R.string.status_missed
    ItemStatus.SKIPPED -> R.string.status_skipped
    ItemStatus.DISMISSED -> R.string.status_dismissed
    ItemStatus.PAUSED -> R.string.status_paused
    ItemStatus.ARCHIVED -> R.string.status_archived
    ItemStatus.DELETED -> R.string.status_deleted
}

@Composable
private fun recurrenceLabel(rule: RecurrenceRule): String = when (rule.frequency) {
    RecurrenceFrequency.DAILY -> stringResource(R.string.frequency_daily)
    RecurrenceFrequency.WEEKLY -> {
        val resources = LocalResources.current
        val selectedDays = rule.daysOfWeek.distinct().sorted()
        if (selectedDays.isEmpty()) {
            stringResource(R.string.frequency_weekly)
        } else {
            stringResource(
                R.string.frequency_weekly_selected,
                selectedDays.joinToString(", ") { resources.getString(dayOfWeekLabelResId(it)) },
            )
        }
    }

    RecurrenceFrequency.MONTHLY -> stringResource(
        R.string.frequency_monthly_selected,
        rule.dayOfMonth ?: 1,
    )
}

@Composable
internal fun DashboardCustomizationDialog(
    visibleCards: List<DashboardCard>,
    onDismiss: () -> Unit,
    onSave: (List<DashboardCard>) -> Unit,
) {
    var selectedCards by remember(visibleCards) {
        mutableStateOf(visibleCards.distinct().sortedBy(DashboardCard::ordinal))
    }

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
                Text(
                    text = stringResource(R.string.dialog_customize_dashboard_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.dialog_customize_dashboard_body),
                    style = MaterialTheme.typography.bodyMedium,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DashboardCard.entries.forEach { card ->
                        val selected = card in selectedCards
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedCards = if (selected) {
                                    selectedCards.filterNot { it == card }
                                } else {
                                    (selectedCards + card).distinct()
                                        .sortedBy(DashboardCard::ordinal)
                                }
                            },
                            label = { Text(dashboardCardLabel(card)) },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = { selectedCards = DashboardCard.entries }) {
                        Text(stringResource(R.string.action_reset_defaults))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onDismiss) {
                            Text(stringResource(R.string.action_cancel))
                        }
                        Button(onClick = { onSave(selectedCards) }) {
                            Text(stringResource(R.string.action_save))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun dashboardCardLabel(card: DashboardCard): String = stringResource(
    when (card) {
        DashboardCard.QUICK_ACTIONS -> R.string.quick_actions_title
        DashboardCard.SUMMARY -> R.string.dashboard_card_summary
        DashboardCard.TODAY_TASKS -> R.string.section_today_tasks
        DashboardCard.TODAY_OCCURRENCES -> R.string.section_today_occurrences
        DashboardCard.UPCOMING -> R.string.section_upcoming
        DashboardCard.OVERDUE -> R.string.section_overdue
    },
)

private val historyDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd MMMM yyyy")
private val recentHistoryLabelFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM")
private val heatmapMonthFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM yyyy")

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
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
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
