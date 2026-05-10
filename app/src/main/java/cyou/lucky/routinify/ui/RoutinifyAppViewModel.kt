package cyou.lucky.routinify.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cyou.lucky.routinify.R
import cyou.lucky.routinify.data.RoutinifyRepository
import cyou.lucky.routinify.domain.DashboardCard
import cyou.lucky.routinify.domain.DeadlineMode
import cyou.lucky.routinify.domain.DeadlinePolicy
import cyou.lucky.routinify.domain.NotificationPolicy
import cyou.lucky.routinify.domain.RecurrenceRule
import cyou.lucky.routinify.domain.RoutineOccurrence
import cyou.lucky.routinify.domain.RoutinifyDatabase
import cyou.lucky.routinify.domain.RoutinifyEngine
import cyou.lucky.routinify.domain.StatisticsSection
import cyou.lucky.routinify.domain.SubtaskStatus
import cyou.lucky.routinify.domain.TaskDefinition
import cyou.lucky.routinify.domain.ThemeMode
import cyou.lucky.routinify.notifications.RoutinifyNotificationScheduler
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class RoutinifyAppViewModel(
    private val repository: RoutinifyRepository,
    private val notificationScheduler: NotificationScheduler,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val _uiState = MutableStateFlow<RoutinifyUiState>(RoutinifyUiState.Loading)
    val uiState: StateFlow<RoutinifyUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<UiMessage>()
    val messages: SharedFlow<UiMessage> = _messages.asSharedFlow()

    init {
        initialize()
    }

    fun completeOnboarding() {
        mutate { database ->
            database.copy(
                revision = database.revision + 1,
                userSettings = database.userSettings.copy(onboardingCompleted = true),
            )
        }
    }

    fun suppressBatteryPrompt() {
        mutate(UiMessage.Resource(R.string.message_battery_prompt_hidden)) { database ->
            database.copy(
                revision = database.revision + 1,
                userSettings = database.userSettings.copy(batteryPromptSuppressed = true),
            )
        }
    }

    fun createTask(
        name: String,
        description: String,
        scheduleText: String,
        subtaskText: String,
        deadlineMinutesText: String,
    ) {
        mutate(UiMessage.Resource(R.string.message_task_created)) { database ->
            val scheduledAt = parseEditorDateTime(scheduleText)
            val updated = RoutinifyEngine.createTask(
                database = database,
                name = name,
                description = description,
                scheduledAtEpochMillis = scheduledAt,
                subtasks = RoutinifyEngine.buildSubtasks(splitLines(subtaskText)),
                deadlinePolicy = deadlineFromText(deadlineMinutesText),
                notificationPolicy = notificationPolicy(database),
            )
            updated.tasks.lastOrNull()?.let(notificationScheduler::scheduleTask)
            updated
        }
    }

    fun editTask(
        taskId: String,
        name: String,
        description: String,
        scheduleText: String,
        subtaskText: String,
        deadlineMinutesText: String,
    ) {
        mutate(UiMessage.Resource(R.string.message_task_edited)) { database ->
            val updated = RoutinifyEngine.editTask(
                database = database,
                taskId = taskId,
                name = name,
                description = description,
                scheduledAtEpochMillis = parseEditorDateTime(scheduleText),
                subtasks = RoutinifyEngine.buildSubtasks(splitLines(subtaskText)),
                deadlinePolicy = deadlineFromText(deadlineMinutesText),
                notificationPolicy = notificationPolicy(database),
                changeReason = "edited from task screen",
            )
            updated.tasks.firstOrNull { it.id == taskId }?.let(notificationScheduler::scheduleTask)
            updated
        }
    }

    fun createRoutine(
        name: String,
        description: String,
        scheduleText: String,
        subtaskText: String,
        recurrenceRule: RecurrenceRule,
        deadlineMinutesText: String,
    ) {
        mutate(UiMessage.Resource(R.string.message_routine_created)) { database ->
            RoutinifyEngine.createRoutine(
                database = database,
                name = name,
                description = description,
                recurrenceRule = recurrenceRule,
                startAtEpochMillis = parseEditorDateTime(scheduleText),
                subtasks = RoutinifyEngine.buildSubtasks(splitLines(subtaskText)),
                deadlinePolicy = deadlineFromText(deadlineMinutesText),
                notificationPolicy = notificationPolicy(database),
            )
        }
    }

    fun editRoutine(
        routineId: String,
        name: String,
        description: String,
        scheduleText: String,
        subtaskText: String,
        recurrenceRule: RecurrenceRule,
        deadlineMinutesText: String,
    ) {
        mutate(UiMessage.Resource(R.string.message_routine_edited)) { database ->
            RoutinifyEngine.editRoutine(
                database = database,
                routineId = routineId,
                name = name,
                description = description,
                recurrenceRule = recurrenceRule,
                startAtEpochMillis = parseEditorDateTime(scheduleText),
                subtasks = RoutinifyEngine.buildSubtasks(splitLines(subtaskText)),
                deadlinePolicy = deadlineFromText(deadlineMinutesText),
                notificationPolicy = notificationPolicy(database),
                changeReason = "edited from routines screen",
            )
        }
    }

    fun completeTask(taskId: String, allowIncompleteSubtasks: Boolean = false) {
        mutate(UiMessage.Resource(R.string.message_task_status_updated)) { database ->
            RoutinifyEngine.completeTask(
                database = database,
                taskId = taskId,
                allowIncompleteSubtasks = allowIncompleteSubtasks,
            )
        }
    }

    fun reopenTask(taskId: String) {
        mutate(UiMessage.Resource(R.string.message_task_reopened)) { database ->
            RoutinifyEngine.reopenTask(database, taskId)
        }
    }

    fun dismissTask(taskId: String, allowIncompleteSubtasks: Boolean = false) {
        mutate(UiMessage.Resource(R.string.message_task_status_updated)) { database ->
            RoutinifyEngine.dismissTask(
                database = database,
                taskId = taskId,
                allowIncompleteSubtasks = allowIncompleteSubtasks,
            )
        }
    }

    fun deleteTask(taskId: String, permanently: Boolean) {
        mutate(
            if (permanently) {
                UiMessage.Resource(R.string.message_task_deleted)
            } else {
                UiMessage.Resource(R.string.message_task_archived)
            },
        ) { database ->
            RoutinifyEngine.deleteTask(
                database = database,
                taskId = taskId,
                permanently = permanently,
            )
        }
    }

    fun completeOccurrence(occurrenceId: String, allowIncompleteSubtasks: Boolean = false) {
        mutate(UiMessage.Resource(R.string.message_occurrence_status_updated)) { database ->
            RoutinifyEngine.completeOccurrence(
                database = database,
                occurrenceId = occurrenceId,
                allowIncompleteSubtasks = allowIncompleteSubtasks,
            )
        }
    }

    fun dismissOccurrence(occurrenceId: String, allowIncompleteSubtasks: Boolean = false) {
        mutate(UiMessage.Resource(R.string.message_occurrence_status_updated)) { database ->
            RoutinifyEngine.dismissOccurrence(
                database = database,
                occurrenceId = occurrenceId,
                allowIncompleteSubtasks = allowIncompleteSubtasks,
            )
        }
    }

    fun markTaskSubtask(taskId: String, subtaskId: String, status: SubtaskStatus) {
        mutate(UiMessage.Resource(R.string.message_subtask_updated)) { database ->
            RoutinifyEngine.markSubtask(database, taskId, subtaskId, status, isOccurrence = false)
        }
    }

    fun markOccurrenceSubtask(occurrenceId: String, subtaskId: String, status: SubtaskStatus) {
        mutate(UiMessage.Resource(R.string.message_subtask_updated)) { database ->
            RoutinifyEngine.markSubtask(
                database,
                occurrenceId,
                subtaskId,
                status,
                isOccurrence = true
            )
        }
    }

    fun freezeRoutine(
        routineId: String,
        startAtEpochMillis: Long,
        endAtEpochMillis: Long,
        reason: String,
    ) {
        mutate(UiMessage.Resource(R.string.message_routine_paused)) { database ->
            RoutinifyEngine.pauseRoutines(
                database = database,
                routineIds = listOf(routineId),
                startAtEpochMillis = startAtEpochMillis,
                endAtEpochMillis = endAtEpochMillis,
                reason = reason,
            )
        }
    }

    fun resumeRoutine(routineId: String) {
        mutate(UiMessage.Resource(R.string.message_routine_resumed)) { database ->
            RoutinifyEngine.resumeRoutine(database, routineId)
        }
    }

    fun deleteRoutine(routineId: String, permanently: Boolean) {
        mutate(
            if (permanently) {
                UiMessage.Resource(R.string.message_routine_deleted)
            } else {
                UiMessage.Resource(R.string.message_routine_archived)
            },
        ) { database ->
            RoutinifyEngine.deleteRoutine(
                database = database,
                routineId = routineId,
                permanently = permanently,
            )
        }
    }

    fun createBackup() {
        viewModelScope.launch(ioDispatcher) {
            runCatching {
                val current = currentDatabase()
                repository.createBackup(current)
            }.onSuccess { updated ->
                _uiState.value = RoutinifyUiState.Content(updated)
                _messages.emit(
                    UiMessage.Resource(
                        R.string.message_backup_created,
                        listOf(repository.backupPath()),
                    ),
                )
            }.onFailure { emitFailure(it) }
        }
    }

    fun exportBackup(destination: Uri) {
        viewModelScope.launch(ioDispatcher) {
            runCatching {
                val current = currentDatabase()
                repository.exportBackup(current, destination)
            }.onSuccess { updated ->
                _uiState.value = RoutinifyUiState.Content(updated)
                _messages.emit(UiMessage.Resource(R.string.message_backup_exported))
            }.onFailure { emitFailure(it) }
        }
    }

    fun restoreBackup() {
        viewModelScope.launch(ioDispatcher) {
            runCatching { repository.restoreBackup() }
                .onSuccess { restored ->
                    _uiState.value = RoutinifyUiState.Content(restored)
                    notificationScheduler.rescheduleAll(restored)
                    _messages.emit(UiMessage.Resource(R.string.message_backup_restored))
                }
                .onFailure { emitFailure(it) }
        }
    }

    fun importBackup(source: Uri) {
        viewModelScope.launch(ioDispatcher) {
            runCatching { repository.importBackup(source) }
                .onSuccess { restored ->
                    _uiState.value = RoutinifyUiState.Content(restored)
                    notificationScheduler.rescheduleAll(restored)
                    _messages.emit(UiMessage.Resource(R.string.message_backup_imported))
                }
                .onFailure { emitFailure(it) }
        }
    }

    fun updateQuietHours(enabled: Boolean) {
        mutate(
            if (enabled) {
                UiMessage.Resource(R.string.message_quiet_hours_enabled)
            } else {
                UiMessage.Resource(R.string.message_quiet_hours_disabled)
            },
        ) { database ->
            database.copy(
                revision = database.revision + 1,
                userSettings = database.userSettings.copy(quietHoursEnabled = enabled),
            )
        }
    }

    fun updateThemeMode(themeMode: ThemeMode) {
        mutate(UiMessage.Resource(R.string.message_theme_updated)) { database ->
            database.copy(
                revision = database.revision + 1,
                userSettings = database.userSettings.copy(themeMode = themeMode),
            )
        }
    }

    fun updateDynamicColor(enabled: Boolean) {
        mutate(UiMessage.Resource(R.string.message_theme_updated)) { database ->
            database.copy(
                revision = database.revision + 1,
                userSettings = database.userSettings.copy(dynamicColor = enabled),
            )
        }
    }

    fun updateDashboardVisibleCards(cards: List<DashboardCard>) {
        mutate(UiMessage.Resource(R.string.message_dashboard_updated)) { database ->
            database.copy(
                revision = database.revision + 1,
                userSettings = database.userSettings.copy(
                    dashboardVisibleCards = cards
                        .distinct()
                        .sortedBy(DashboardCard::ordinal),
                ),
            )
        }
    }

    fun resetDashboardVisibleCards() {
        updateDashboardVisibleCards(DashboardCard.entries)
    }

    fun updateExpandedStatisticsSections(sections: List<StatisticsSection>) {
        mutate(UiMessage.Resource(R.string.message_statistics_updated)) { database ->
            database.copy(
                revision = database.revision + 1,
                userSettings = database.userSettings.copy(
                    expandedStatisticsSections = sections
                        .distinct()
                        .sortedBy(StatisticsSection::ordinal),
                ),
            )
        }
    }

    private fun initialize() {
        viewModelScope.launch(ioDispatcher) {
            runCatching {
                val loaded = repository.load()
                val updated = prepareDatabase(loaded)
                repository.save(updated)
                updated
            }.onSuccess { database ->
                _uiState.value = RoutinifyUiState.Content(database)
            }.onFailure {
                _uiState.value = RoutinifyUiState.Content(RoutinifyDatabase())
                _messages.emit(UiMessage.Resource(R.string.message_initialize_failed))
            }
        }
    }

    private fun mutate(
        successMessage: UiMessage? = null,
        block: (RoutinifyDatabase) -> RoutinifyDatabase,
    ) {
        viewModelScope.launch(ioDispatcher) {
            runCatching { prepareDatabase(block(currentDatabase())) }
                .onSuccess { updated ->
                    repository.save(updated)
                    notificationScheduler.rescheduleAll(updated)
                    _uiState.value = RoutinifyUiState.Content(updated)
                    if (successMessage != null) {
                        _messages.emit(successMessage)
                    }
                }
                .onFailure { emitFailure(it) }
        }
    }

    private suspend fun emitFailure(throwable: Throwable) {
        _messages.emit(
            throwable.message?.let(UiMessage::Dynamic)
                ?: UiMessage.Resource(R.string.message_action_failed)
        )
    }

    private fun currentDatabase(): RoutinifyDatabase =
        (uiState.value as? RoutinifyUiState.Content)?.database ?: RoutinifyDatabase()

    private fun deadlineFromText(value: String): DeadlinePolicy {
        val minutes = value.trim().toLongOrNull() ?: return DeadlinePolicy(DeadlineMode.DISABLED)
        return DeadlinePolicy(
            mode = DeadlineMode.RELATIVE_AFTER_SCHEDULED,
            relativeMinutes = minutes,
        )
    }

    private fun notificationPolicy(database: RoutinifyDatabase): NotificationPolicy =
        NotificationPolicy(
            quietHoursEnabled = database.userSettings.quietHoursEnabled,
            quietStartHour = database.userSettings.quietStartHour,
            quietEndHour = database.userSettings.quietEndHour,
        )

    private fun splitLines(value: String): List<String> = value
        .replace(',', '\n')
        .lines()
        .map(String::trim)
        .filter(String::isNotBlank)

    private fun prepareDatabase(database: RoutinifyDatabase): RoutinifyDatabase {
        val today = RoutinifyEngine.todayStart()
        val generated = RoutinifyEngine.generateOccurrences(database, today, today + HORIZON_MS)
        return RoutinifyEngine.markMissedDueItems(generated)
    }

    companion object {
        private const val HORIZON_MS: Long = 30L * 24L * 60L * 60L * 1000L

        fun factory(applicationContext: Context): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                RoutinifyAppViewModel(
                    repository = RoutinifyRepository(applicationContext),
                    notificationScheduler = AndroidNotificationScheduler(applicationContext),
                )
            }
        }
    }
}

interface NotificationScheduler {
    fun scheduleTask(task: TaskDefinition)

    fun scheduleOccurrence(
        occurrence: RoutineOccurrence,
        routineName: String,
        policy: NotificationPolicy,
    )

    fun rescheduleAll(database: RoutinifyDatabase)
}

private class AndroidNotificationScheduler(
    private val context: Context,
) : NotificationScheduler {
    override fun scheduleTask(task: TaskDefinition) {
        RoutinifyNotificationScheduler.scheduleTask(context, task)
    }

    override fun scheduleOccurrence(
        occurrence: RoutineOccurrence,
        routineName: String,
        policy: NotificationPolicy,
    ) {
        RoutinifyNotificationScheduler.scheduleOccurrence(context, occurrence, routineName, policy)
    }

    override fun rescheduleAll(database: RoutinifyDatabase) {
        database.tasks.forEach(::scheduleTask)
        database.occurrences.forEach { occurrence ->
            val routine =
                database.routines.firstOrNull { it.id == occurrence.routineId } ?: return@forEach
            scheduleOccurrence(
                occurrence = occurrence,
                routineName = routine.name,
                policy = routine.notificationPolicy,
            )
        }
    }
}
