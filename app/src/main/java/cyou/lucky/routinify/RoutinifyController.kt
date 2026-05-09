package cyou.lucky.routinify

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import cyou.lucky.routinify.data.RoutinifyRepository
import cyou.lucky.routinify.domain.DeadlineMode
import cyou.lucky.routinify.domain.DeadlinePolicy
import cyou.lucky.routinify.domain.ItemStatus
import cyou.lucky.routinify.domain.NotificationPolicy
import cyou.lucky.routinify.domain.RecurrenceFrequency
import cyou.lucky.routinify.domain.RecurrenceRule
import cyou.lucky.routinify.domain.RoutinifyDatabase
import cyou.lucky.routinify.domain.RoutinifyEngine
import cyou.lucky.routinify.domain.SubtaskStatus
import cyou.lucky.routinify.notifications.RoutinifyNotificationScheduler
import java.time.ZoneId

class RoutinifyController(
    context: Context,
) {
    private val appContext = context.applicationContext
    private val repository = RoutinifyRepository(appContext)

    var database by mutableStateOf(RoutinifyDatabase())
        private set

    var message by mutableStateOf<String?>(null)
        private set

    fun initialize() {
        runAction(successMessage = null) {
            val loaded = repository.load()
            val today = RoutinifyEngine.todayStart()
            val horizon = today + 30L * 24L * 60L * 60L * 1000L
            RoutinifyEngine.markMissedDueItems(
                RoutinifyEngine.generateOccurrences(loaded, today, horizon),
            )
        }
    }

    fun clearMessage() {
        message = null
    }

    fun completeOnboarding() {
        val updated = database.copy(
            revision = database.revision + 1,
            userSettings = database.userSettings.copy(onboardingCompleted = true),
        )
        commit(updated, null)
    }

    fun suppressBatteryPrompt() {
        val updated = database.copy(
            revision = database.revision + 1,
            userSettings = database.userSettings.copy(batteryPromptSuppressed = true),
        )
        commit(updated, "Battery prompt hidden. You can still manage it from Settings.")
    }

    fun createTask(
        name: String,
        description: String,
        scheduleText: String,
        subtaskText: String,
        deadlineMinutesText: String,
    ) {
        runAction("Task created.") {
            val scheduledAt = RoutinifyEngine.parseDateTime(scheduleText)
            val subtasks = RoutinifyEngine.buildSubtasks(splitLines(subtaskText))
            val deadline = deadlineFromText(deadlineMinutesText)
            val updated = RoutinifyEngine.createTask(
                database = database,
                name = name,
                description = description,
                scheduledAtEpochMillis = scheduledAt,
                subtasks = subtasks,
                deadlinePolicy = deadline,
                notificationPolicy = NotificationPolicy(
                    quietHoursEnabled = database.userSettings.quietHoursEnabled,
                    quietStartHour = database.userSettings.quietStartHour,
                    quietEndHour = database.userSettings.quietEndHour,
                ),
            )
            updated.tasks.lastOrNull()?.let { RoutinifyNotificationScheduler.scheduleTask(appContext, it) }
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
        runAction("Task edited and versioned.") {
            val scheduledAt = RoutinifyEngine.parseDateTime(scheduleText)
            val subtasks = RoutinifyEngine.buildSubtasks(splitLines(subtaskText))
            val updated = RoutinifyEngine.editTask(
                database = database,
                taskId = taskId,
                name = name,
                description = description,
                scheduledAtEpochMillis = scheduledAt,
                subtasks = subtasks,
                deadlinePolicy = deadlineFromText(deadlineMinutesText),
                notificationPolicy = NotificationPolicy(
                    quietHoursEnabled = database.userSettings.quietHoursEnabled,
                    quietStartHour = database.userSettings.quietStartHour,
                    quietEndHour = database.userSettings.quietEndHour,
                ),
                changeReason = "edited from task screen",
            )
            updated.tasks.firstOrNull { it.id == taskId }?.let { RoutinifyNotificationScheduler.scheduleTask(appContext, it) }
            updated
        }
    }

    fun createRoutine(
        name: String,
        description: String,
        scheduleText: String,
        subtaskText: String,
        frequencyText: String,
        deadlineMinutesText: String,
    ) {
        runAction("Routine created.") {
            val startAt = RoutinifyEngine.parseDateTime(scheduleText)
            val subtasks = RoutinifyEngine.buildSubtasks(splitLines(subtaskText))
            val created = RoutinifyEngine.createRoutine(
                database = database,
                name = name,
                description = description,
                recurrenceRule = recurrenceFromText(frequencyText),
                startAtEpochMillis = startAt,
                subtasks = subtasks,
                deadlinePolicy = deadlineFromText(deadlineMinutesText),
                notificationPolicy = NotificationPolicy(
                    quietHoursEnabled = database.userSettings.quietHoursEnabled,
                    quietStartHour = database.userSettings.quietStartHour,
                    quietEndHour = database.userSettings.quietEndHour,
                ),
            )
            val generated = RoutinifyEngine.generateOccurrences(
                created,
                RoutinifyEngine.todayStart(),
                RoutinifyEngine.todayStart() + 30L * 24L * 60L * 60L * 1000L,
            )
            val routine = generated.routines.lastOrNull()
            if (routine != null) {
                generated.occurrences
                    .filter { it.routineId == routine.id }
                    .forEach { occurrence -> RoutinifyNotificationScheduler.scheduleOccurrence(appContext, occurrence, routine.name, routine.notificationPolicy) }
            }
            generated
        }
    }

    fun editRoutine(
        routineId: String,
        name: String,
        description: String,
        scheduleText: String,
        subtaskText: String,
        frequencyText: String,
        deadlineMinutesText: String,
    ) {
        runAction("Routine edited and new version created.") {
            val startAt = RoutinifyEngine.parseDateTime(scheduleText)
            RoutinifyEngine.editRoutine(
                database = database,
                routineId = routineId,
                name = name,
                description = description,
                recurrenceRule = recurrenceFromText(frequencyText),
                startAtEpochMillis = startAt,
                subtasks = RoutinifyEngine.buildSubtasks(splitLines(subtaskText)),
                deadlinePolicy = deadlineFromText(deadlineMinutesText),
                notificationPolicy = NotificationPolicy(
                    quietHoursEnabled = database.userSettings.quietHoursEnabled,
                    quietStartHour = database.userSettings.quietStartHour,
                    quietEndHour = database.userSettings.quietEndHour,
                ),
                changeReason = "edited from routines screen",
            )
        }
    }

    fun generateNextMonthOccurrences() {
        runAction("Routine occurrences generated for the next 30 days.") {
            val today = RoutinifyEngine.todayStart()
            RoutinifyEngine.generateOccurrences(database, today, today + 30L * 24L * 60L * 60L * 1000L)
        }
    }

    fun completeTask(taskId: String) {
        runAction("Task status updated.") { RoutinifyEngine.completeTask(database, taskId) }
    }

    fun reopenTask(taskId: String) {
        runAction("Task reopened.") { RoutinifyEngine.reopenTask(database, taskId) }
    }

    fun deleteTask(taskId: String) {
        runAction("Task archived.") { RoutinifyEngine.softDeleteTask(database, taskId) }
    }

    fun completeOccurrence(occurrenceId: String) {
        runAction("Routine occurrence status updated.") { RoutinifyEngine.completeOccurrence(database, occurrenceId) }
    }

    fun markTaskSubtask(taskId: String, subtaskId: String, status: SubtaskStatus) {
        runAction("Subtask updated.") { RoutinifyEngine.markSubtask(database, taskId, subtaskId, status, isOccurrence = false) }
    }

    fun markOccurrenceSubtask(occurrenceId: String, subtaskId: String, status: SubtaskStatus) {
        runAction("Subtask updated.") { RoutinifyEngine.markSubtask(database, occurrenceId, subtaskId, status, isOccurrence = true) }
    }

    fun pauseRoutineForWeek(routineId: String) {
        runAction("Routine paused for 7 days.") {
            val start = RoutinifyEngine.todayStart()
            val end = start + 7L * 24L * 60L * 60L * 1000L - 1L
            RoutinifyEngine.pauseRoutines(database, listOf(routineId), start, end, "Temporary pause")
        }
    }

    fun resumeRoutine(routineId: String) {
        runAction("Routine resumed.") { RoutinifyEngine.resumeRoutine(database, routineId) }
    }

    fun createBackup() {
        runCatching {
            val updated = repository.createBackup(database)
            database = updated
            message = "Backup created: ${repository.backupPath()}"
        }.onFailure { message = it.message ?: "Could not create backup." }
    }

    fun restoreBackup() {
        runCatching {
            database = repository.restoreBackup()
            message = "Backup restored."
        }.onFailure { message = it.message ?: "Could not restore backup." }
    }

    fun updateQuietHours(enabled: Boolean) {
        val updated = database.copy(
            revision = database.revision + 1,
            userSettings = database.userSettings.copy(quietHoursEnabled = enabled),
        )
        commit(updated, if (enabled) "Quiet hours enabled." else "Quiet hours disabled.")
    }

    private fun runAction(successMessage: String?, block: () -> RoutinifyDatabase) {
        runCatching { block() }
            .onSuccess { commit(it, successMessage) }
            .onFailure { message = it.message ?: "Action failed." }
    }

    private fun commit(updated: RoutinifyDatabase, successMessage: String?) {
        database = updated
        repository.save(updated)
        if (successMessage != null) message = successMessage
    }

    private fun deadlineFromText(value: String): DeadlinePolicy {
        val minutes = value.trim().toLongOrNull() ?: return DeadlinePolicy(DeadlineMode.DISABLED)
        return DeadlinePolicy(mode = DeadlineMode.RELATIVE_AFTER_SCHEDULED, relativeMinutes = minutes)
    }

    private fun recurrenceFromText(value: String): RecurrenceRule {
        val normalized = value.trim().lowercase()
        val frequency = when (normalized) {
            "weekly", "week" -> RecurrenceFrequency.WEEKLY
            "monthly", "month" -> RecurrenceFrequency.MONTHLY
            else -> RecurrenceFrequency.DAILY
        }
        val daysOfWeek = if (frequency == RecurrenceFrequency.WEEKLY) {
            listOf(java.time.LocalDate.now(ZoneId.systemDefault()).dayOfWeek.value)
        } else {
            emptyList()
        }
        return RecurrenceRule(frequency = frequency, interval = 1, daysOfWeek = daysOfWeek)
    }

    private fun splitLines(value: String): List<String> = value
        .replace(',', '\n')
        .lines()
        .map { it.trim() }
        .filter { it.isNotBlank() }
}
