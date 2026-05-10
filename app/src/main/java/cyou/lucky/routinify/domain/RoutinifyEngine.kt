package cyou.lucky.routinify.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID
import kotlin.math.roundToInt

object RoutinifyEngine {
    private const val MAX_DEADLINE_DAYS = 366L
    private const val DAY_MS = 24L * 60L * 60L * 1000L
    private val dayFormatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun now(): Long = System.currentTimeMillis()

    fun newId(): String = UUID.randomUUID().toString()

    fun createTask(
        database: RoutinifyDatabase,
        name: String,
        description: String,
        scheduledAtEpochMillis: Long,
        subtasks: List<Subtask>,
        deadlinePolicy: DeadlinePolicy,
        notificationPolicy: NotificationPolicy,
        createdAtEpochMillis: Long = now(),
        changeReason: String? = "initial task version",
    ): RoutinifyDatabase {
        validateName(name)
        validateScheduledAt(scheduledAtEpochMillis)
        validateDeadline(deadlinePolicy, scheduledAtEpochMillis)
        val taskId = newId()
        val versionId = newId()
        val task = TaskDefinition(
            id = taskId,
            activeVersionId = versionId,
            name = name.trim(),
            description = description.trim(),
            scheduledAtEpochMillis = scheduledAtEpochMillis,
            subtasks = subtasks,
            deadlinePolicy = deadlinePolicy,
            notificationPolicy = notificationPolicy,
            createdAtEpochMillis = createdAtEpochMillis,
            updatedAtEpochMillis = createdAtEpochMillis,
        )
        val version = TaskVersion(
            id = versionId,
            parentVersionId = null,
            taskId = taskId,
            versionNumber = 1,
            snapshot = task.toSnapshot(),
            createdAtEpochMillis = createdAtEpochMillis,
            changeReason = changeReason,
        )
        return database.copy(
            revision = database.revision + 1,
            tasks = database.tasks + task,
            taskVersions = database.taskVersions + version,
            journalRecords = database.journalRecords + journal(
                eventType = "task created",
                message = "Task '${task.name}' was created.",
                kind = ItemKind.TASK,
                entityId = task.id,
                versionId = version.id,
                at = createdAtEpochMillis,
            ),
        )
    }

    fun editTask(
        database: RoutinifyDatabase,
        taskId: String,
        name: String,
        description: String,
        scheduledAtEpochMillis: Long,
        subtasks: List<Subtask>,
        deadlinePolicy: DeadlinePolicy,
        notificationPolicy: NotificationPolicy,
        changeReason: String? = "task edited",
        editedAtEpochMillis: Long = now(),
    ): RoutinifyDatabase {
        validateName(name)
        validateScheduledAt(scheduledAtEpochMillis)
        validateDeadline(deadlinePolicy, scheduledAtEpochMillis)
        val task = database.tasks.firstOrNull { it.id == taskId }
            ?: throw IllegalArgumentException("Task was not found.")
        val lastVersion = database.taskVersions
            .filter { it.taskId == taskId }
            .maxByOrNull { it.versionNumber }
        val newVersionId = newId()
        val updatedTask = task.copy(
            activeVersionId = newVersionId,
            name = name.trim(),
            description = description.trim(),
            scheduledAtEpochMillis = scheduledAtEpochMillis,
            subtasks = subtasks,
            deadlinePolicy = deadlinePolicy,
            notificationPolicy = notificationPolicy,
            updatedAtEpochMillis = editedAtEpochMillis,
        )
        val version = TaskVersion(
            id = newVersionId,
            parentVersionId = task.activeVersionId,
            taskId = taskId,
            versionNumber = (lastVersion?.versionNumber ?: 0) + 1,
            snapshot = updatedTask.toSnapshot(),
            createdAtEpochMillis = editedAtEpochMillis,
            changeReason = changeReason,
        )
        return database.copy(
            revision = database.revision + 1,
            tasks = database.tasks.replace(task.id, updatedTask) { it.id },
            taskVersions = database.taskVersions + version,
            journalRecords = database.journalRecords + journal(
                eventType = "task edited",
                message = "Task '${task.name}' was edited. Historical records still reference their original versions.",
                kind = ItemKind.TASK,
                entityId = task.id,
                versionId = version.id,
                at = editedAtEpochMillis,
            ),
        )
    }

    fun softDeleteTask(
        database: RoutinifyDatabase,
        taskId: String,
        at: Long = now(),
    ): RoutinifyDatabase {
        val task = database.tasks.firstOrNull { it.id == taskId }
            ?: throw IllegalArgumentException("Task was not found.")
        val deleted = task.copy(
            status = ItemStatus.DELETED,
            deletedAtEpochMillis = at,
            updatedAtEpochMillis = at
        )
        return database.copy(
            revision = database.revision + 1,
            tasks = database.tasks.replace(taskId, deleted) { it.id },
            journalRecords = database.journalRecords + journal(
                eventType = "task deleted",
                message = "Task '${task.name}' was archived instead of being erased because history may reference it.",
                kind = ItemKind.TASK,
                entityId = task.id,
                versionId = task.activeVersionId,
                at = at,
            ),
        )
    }

    fun deleteTask(
        database: RoutinifyDatabase,
        taskId: String,
        permanently: Boolean,
        at: Long = now(),
    ): RoutinifyDatabase = if (permanently) {
        hardDeleteTask(database, taskId)
    } else {
        softDeleteTask(database, taskId, at)
    }

    fun canPermanentlyDeleteTask(
        database: RoutinifyDatabase,
        taskId: String,
    ): Boolean {
        val task = database.tasks.firstOrNull { it.id == taskId } ?: return false
        return task.completedAtEpochMillis == null &&
                task.missedAtEpochMillis == null &&
                database.completionRecords.none { it.kind == ItemKind.TASK && it.itemId == taskId }
    }

    fun createRoutine(
        database: RoutinifyDatabase,
        name: String,
        description: String,
        recurrenceRule: RecurrenceRule,
        startAtEpochMillis: Long,
        subtasks: List<Subtask>,
        deadlinePolicy: DeadlinePolicy,
        notificationPolicy: NotificationPolicy,
        createdAtEpochMillis: Long = now(),
    ): RoutinifyDatabase {
        validateName(name)
        validateScheduledAt(startAtEpochMillis)
        val normalizedRecurrence = normalizeRecurrenceRule(recurrenceRule, startAtEpochMillis)
        validateRecurrence(normalizedRecurrence)
        require(subtasks.isNotEmpty()) { "Routine must contain at least one subtask." }
        validateDeadline(deadlinePolicy, startAtEpochMillis)
        val routineId = newId()
        val versionId = newId()
        val routine = RoutineDefinition(
            id = routineId,
            activeVersionId = versionId,
            name = name.trim(),
            description = description.trim(),
            recurrenceRule = normalizedRecurrence,
            startAtEpochMillis = startAtEpochMillis,
            subtasks = subtasks,
            deadlinePolicy = deadlinePolicy,
            notificationPolicy = notificationPolicy,
            createdAtEpochMillis = createdAtEpochMillis,
            updatedAtEpochMillis = createdAtEpochMillis,
        )
        val version = RoutineVersion(
            id = versionId,
            parentVersionId = null,
            routineId = routineId,
            versionNumber = 1,
            snapshot = routine.toSnapshot(),
            createdAtEpochMillis = createdAtEpochMillis,
            changeReason = "initial routine version",
        )
        return database.copy(
            revision = database.revision + 1,
            routines = database.routines + routine,
            routineVersions = database.routineVersions + version,
            journalRecords = database.journalRecords + journal(
                eventType = "routine created",
                message = "Routine '${routine.name}' was created.",
                kind = ItemKind.ROUTINE,
                entityId = routine.id,
                versionId = version.id,
                at = createdAtEpochMillis,
            ),
        )
    }

    fun editRoutine(
        database: RoutinifyDatabase,
        routineId: String,
        name: String,
        description: String,
        recurrenceRule: RecurrenceRule,
        startAtEpochMillis: Long,
        subtasks: List<Subtask>,
        deadlinePolicy: DeadlinePolicy,
        notificationPolicy: NotificationPolicy,
        changeReason: String? = "routine edited",
        editedAtEpochMillis: Long = now(),
    ): RoutinifyDatabase {
        validateName(name)
        validateScheduledAt(startAtEpochMillis)
        val normalizedRecurrence = normalizeRecurrenceRule(recurrenceRule, startAtEpochMillis)
        validateRecurrence(normalizedRecurrence)
        require(subtasks.isNotEmpty()) { "Routine must contain at least one subtask." }
        validateDeadline(deadlinePolicy, startAtEpochMillis)
        val routine = database.routines.firstOrNull { it.id == routineId }
            ?: throw IllegalArgumentException("Routine was not found.")
        val lastVersion = database.routineVersions
            .filter { it.routineId == routineId }
            .maxByOrNull { it.versionNumber }
        val newVersionId = newId()
        val updatedRoutine = routine.copy(
            activeVersionId = newVersionId,
            name = name.trim(),
            description = description.trim(),
            recurrenceRule = normalizedRecurrence,
            startAtEpochMillis = startAtEpochMillis,
            subtasks = subtasks,
            deadlinePolicy = deadlinePolicy,
            notificationPolicy = notificationPolicy,
            updatedAtEpochMillis = editedAtEpochMillis,
        )
        val version = RoutineVersion(
            id = newVersionId,
            parentVersionId = routine.activeVersionId,
            routineId = routineId,
            versionNumber = (lastVersion?.versionNumber ?: 0) + 1,
            snapshot = updatedRoutine.toSnapshot(),
            createdAtEpochMillis = editedAtEpochMillis,
            changeReason = changeReason,
        )
        val refreshedFutureOccurrences = database.occurrences.map { occurrence ->
            if (occurrence.routineId == routineId &&
                occurrence.status == ItemStatus.PENDING &&
                occurrence.scheduledAtEpochMillis >= editedAtEpochMillis
            ) {
                occurrence.copy(
                    routineVersionId = newVersionId,
                    subtasks = subtasks,
                    deadlineAtEpochMillis = deadlineAt(
                        deadlinePolicy,
                        occurrence.scheduledAtEpochMillis
                    ),
                )
            } else {
                occurrence
            }
        }
        return database.copy(
            revision = database.revision + 1,
            routines = database.routines.replace(routineId, updatedRoutine) { it.id },
            routineVersions = database.routineVersions + version,
            occurrences = refreshedFutureOccurrences,
            journalRecords = database.journalRecords + journal(
                eventType = "routine edited",
                message = "Routine '${routine.name}' was edited. Future pending occurrences use version ${version.versionNumber}.",
                kind = ItemKind.ROUTINE,
                entityId = routine.id,
                versionId = version.id,
                at = editedAtEpochMillis,
            ),
        )
    }

    fun pauseRoutines(
        database: RoutinifyDatabase,
        routineIds: List<String>,
        startAtEpochMillis: Long,
        endAtEpochMillis: Long,
        reason: String,
        at: Long = now(),
    ): RoutinifyDatabase {
        require(routineIds.isNotEmpty()) { "Select at least one routine to pause." }
        require(endAtEpochMillis >= startAtEpochMillis) { "Pause end date must be after the start date." }
        val pause = PausePeriod(
            id = newId(),
            startAtEpochMillis = startAtEpochMillis,
            endAtEpochMillis = endAtEpochMillis,
            affectedRoutineIds = routineIds,
            reason = reason.trim(),
            createdAtEpochMillis = at,
        )
        val pausedRoutines = database.routines.map { routine ->
            if (routine.id in routineIds) routine.copy(
                paused = true,
                updatedAtEpochMillis = at
            ) else routine
        }
        return database.copy(
            revision = database.revision + 1,
            routines = pausedRoutines,
            pausePeriods = database.pausePeriods + pause,
            journalRecords = database.journalRecords + journal(
                eventType = "routine paused",
                message = "${routineIds.size} routine(s) paused. Paused days will not be counted as missed by default.",
                kind = ItemKind.ROUTINE,
                entityId = routineIds.joinToString(","),
                at = at,
            ),
        )
    }

    fun resumeRoutine(
        database: RoutinifyDatabase,
        routineId: String,
        at: Long = now(),
    ): RoutinifyDatabase {
        val routine = database.routines.firstOrNull { it.id == routineId }
            ?: throw IllegalArgumentException("Routine was not found.")
        return database.copy(
            revision = database.revision + 1,
            routines = database.routines.replace(
                routineId,
                routine.copy(paused = false, updatedAtEpochMillis = at)
            ) { it.id },
            journalRecords = database.journalRecords + journal(
                eventType = "routine resumed",
                message = "Routine '${routine.name}' was resumed.",
                kind = ItemKind.ROUTINE,
                entityId = routineId,
                versionId = routine.activeVersionId,
                at = at,
            ),
        )
    }

    fun softDeleteRoutine(
        database: RoutinifyDatabase,
        routineId: String,
        at: Long = now(),
    ): RoutinifyDatabase {
        val routine = database.routines.firstOrNull { it.id == routineId }
            ?: throw IllegalArgumentException("Routine was not found.")
        val deleted = routine.copy(
            status = ItemStatus.DELETED,
            deletedAtEpochMillis = at,
            updatedAtEpochMillis = at,
        )
        return database.copy(
            revision = database.revision + 1,
            routines = database.routines.replace(routineId, deleted) { it.id },
            journalRecords = database.journalRecords + journal(
                eventType = "routine deleted",
                message = "Routine '${routine.name}' was archived instead of being erased because history may reference it.",
                kind = ItemKind.ROUTINE,
                entityId = routine.id,
                versionId = routine.activeVersionId,
                at = at,
            ),
        )
    }

    fun deleteRoutine(
        database: RoutinifyDatabase,
        routineId: String,
        permanently: Boolean,
        at: Long = now(),
    ): RoutinifyDatabase = if (permanently) {
        hardDeleteRoutine(database, routineId)
    } else {
        softDeleteRoutine(database, routineId, at)
    }

    fun canPermanentlyDeleteRoutine(
        database: RoutinifyDatabase,
        routineId: String,
    ): Boolean {
        val routine = database.routines.firstOrNull { it.id == routineId } ?: return false
        return routine.deletedAtEpochMillis == null &&
                database.occurrences.none { it.routineId == routineId } &&
                database.completionRecords.none { it.itemId == routineId } &&
                database.pausePeriods.none { routineId in it.affectedRoutineIds }
    }

    fun generateOccurrences(
        database: RoutinifyDatabase,
        fromEpochMillis: Long,
        toEpochMillis: Long,
        at: Long = now(),
    ): RoutinifyDatabase {
        require(toEpochMillis >= fromEpochMillis) { "Generation range is invalid." }
        var next = database
        val newOccurrences = mutableListOf<RoutineOccurrence>()
        for (routine in database.routines) {
            if (routine.status in listOf(
                    ItemStatus.DELETED,
                    ItemStatus.ARCHIVED
                ) || routine.paused
            ) continue
            val dates = generateDates(routine, fromEpochMillis, toEpochMillis)
            for (scheduledAt in dates) {
                if (isPaused(database, routine.id, scheduledAt)) continue
                val alreadyExists = next.occurrences.any {
                    it.routineId == routine.id && sameMinute(it.scheduledAtEpochMillis, scheduledAt)
                }
                if (alreadyExists) continue
                newOccurrences += RoutineOccurrence(
                    id = newId(),
                    routineId = routine.id,
                    routineVersionId = routine.activeVersionId,
                    scheduledAtEpochMillis = scheduledAt,
                    deadlineAtEpochMillis = deadlineAt(routine.deadlinePolicy, scheduledAt),
                    subtasks = routine.subtasks,
                    createdAtEpochMillis = at,
                )
            }
        }
        if (newOccurrences.isEmpty()) return database
        next = next.copy(
            revision = next.revision + 1,
            occurrences = next.occurrences + newOccurrences,
            journalRecords = next.journalRecords + newOccurrences.map { occurrence ->
                journal(
                    eventType = "occurrence generated",
                    message = "Routine occurrence generated for ${formatDateTime(occurrence.scheduledAtEpochMillis)}.",
                    kind = ItemKind.ROUTINE_OCCURRENCE,
                    entityId = occurrence.routineId,
                    versionId = occurrence.routineVersionId,
                    occurrenceId = occurrence.id,
                    at = at,
                )
            },
        )
        return next
    }

    fun markSubtask(
        database: RoutinifyDatabase,
        ownerId: String,
        subtaskId: String,
        status: SubtaskStatus,
        isOccurrence: Boolean,
        at: Long = now(),
    ): RoutinifyDatabase {
        return if (isOccurrence) {
            val occurrence = database.occurrences.firstOrNull { it.id == ownerId }
                ?: throw IllegalArgumentException("Occurrence was not found.")
            require(occurrence.subtasks.containsSubtask(subtaskId)) { "Subtask was not found." }
            val updatedOccurrence =
                occurrence.copy(subtasks = occurrence.subtasks.markSubtask(subtaskId, status))
            val updatedDatabase = database.copy(
                revision = database.revision + 1,
                occurrences = database.occurrences.replace(ownerId, updatedOccurrence) { it.id },
                journalRecords = database.journalRecords + subtaskJournal(
                    status,
                    ownerId,
                    subtaskId,
                    ItemKind.ROUTINE_OCCURRENCE,
                    occurrence.routineId,
                    occurrence.routineVersionId,
                    at
                ),
            )
            autoResolveOccurrenceAfterSubtaskChange(
                database = updatedDatabase,
                previousOccurrence = occurrence,
                updatedOccurrence = updatedOccurrence,
                at = at,
            )
        } else {
            val task = database.tasks.firstOrNull { it.id == ownerId }
                ?: throw IllegalArgumentException("Task was not found.")
            require(task.subtasks.containsSubtask(subtaskId)) { "Subtask was not found." }
            val updatedTask = task.copy(
                subtasks = task.subtasks.markSubtask(subtaskId, status),
                updatedAtEpochMillis = at
            )
            val updatedDatabase = database.copy(
                revision = database.revision + 1,
                tasks = database.tasks.replace(ownerId, updatedTask) { it.id },
                journalRecords = database.journalRecords + subtaskJournal(
                    status,
                    ownerId,
                    subtaskId,
                    ItemKind.TASK,
                    task.id,
                    task.activeVersionId,
                    at
                ),
            )
            autoResolveTaskAfterSubtaskChange(
                database = updatedDatabase,
                previousTask = task,
                updatedTask = updatedTask,
                at = at,
            )
        }
    }

    fun completeTask(
        database: RoutinifyDatabase,
        taskId: String,
        at: Long = now(),
        allowIncompleteSubtasks: Boolean = false,
    ): RoutinifyDatabase {
        val task = database.tasks.firstOrNull { it.id == taskId }
            ?: throw IllegalArgumentException("Task was not found.")
        require(task.status != ItemStatus.DELETED) { "Deleted tasks cannot be completed." }
        require(!task.status.isCompletionTerminal()) {
            "Task is already completed. Reopen it before completing it again."
        }
        require(allowIncompleteSubtasks || allRequiredSubtasksFinished(task.subtasks)) {
            "Complete, skip, miss, or dismiss every required subtask first."
        }
        val status = resolveCompletionStatus(
            subtasks = task.subtasks,
            deadlineAtEpochMillis = deadlineAt(task.deadlinePolicy, task.scheduledAtEpochMillis),
            completedAtEpochMillis = at,
        )
        return applyTaskTerminalStatus(database, task, status, at)
    }

    fun completeOccurrence(
        database: RoutinifyDatabase,
        occurrenceId: String,
        at: Long = now(),
        allowIncompleteSubtasks: Boolean = false,
    ): RoutinifyDatabase {
        val occurrence = database.occurrences.firstOrNull { it.id == occurrenceId }
            ?: throw IllegalArgumentException("Occurrence was not found.")
        require(!occurrence.status.isCompletionTerminal()) { "Occurrence is already completed." }
        require(allowIncompleteSubtasks || allRequiredSubtasksFinished(occurrence.subtasks)) {
            "Complete, skip, miss, or dismiss every required subtask first."
        }
        val status = resolveCompletionStatus(
            subtasks = occurrence.subtasks,
            deadlineAtEpochMillis = occurrence.deadlineAtEpochMillis,
            completedAtEpochMillis = at,
        )
        return applyOccurrenceTerminalStatus(database, occurrence, status, at)
    }

    fun dismissTask(
        database: RoutinifyDatabase,
        taskId: String,
        at: Long = now(),
        allowIncompleteSubtasks: Boolean = false,
    ): RoutinifyDatabase {
        val task = database.tasks.firstOrNull { it.id == taskId }
            ?: throw IllegalArgumentException("Task was not found.")
        require(task.status != ItemStatus.DELETED) { "Deleted tasks cannot be dismissed." }
        require(!task.status.isTerminalForManualAction()) { "Task is already resolved." }
        require(allowIncompleteSubtasks || allRequiredSubtasksFinished(task.subtasks)) {
            "Complete, skip, miss, or dismiss every required subtask first."
        }
        return applyTaskTerminalStatus(database, task, ItemStatus.DISMISSED, at)
    }

    fun dismissOccurrence(
        database: RoutinifyDatabase,
        occurrenceId: String,
        at: Long = now(),
        allowIncompleteSubtasks: Boolean = false,
    ): RoutinifyDatabase {
        val occurrence = database.occurrences.firstOrNull { it.id == occurrenceId }
            ?: throw IllegalArgumentException("Occurrence was not found.")
        require(!occurrence.status.isTerminalForManualAction()) { "Occurrence is already resolved." }
        require(allowIncompleteSubtasks || allRequiredSubtasksFinished(occurrence.subtasks)) {
            "Complete, skip, miss, or dismiss every required subtask first."
        }
        return applyOccurrenceTerminalStatus(database, occurrence, ItemStatus.DISMISSED, at)
    }

    fun reopenTask(
        database: RoutinifyDatabase,
        taskId: String,
        at: Long = now(),
    ): RoutinifyDatabase {
        val task = database.tasks.firstOrNull { it.id == taskId }
            ?: throw IllegalArgumentException("Task was not found.")
        return database.copy(
            revision = database.revision + 1,
            tasks = database.tasks.replace(
                taskId,
                task.copy(
                    status = ItemStatus.PENDING,
                    completedAtEpochMillis = null,
                    updatedAtEpochMillis = at
                )
            ) { it.id },
            journalRecords = database.journalRecords + journal(
                eventType = "item reopened",
                message = "Task '${task.name}' was reopened.",
                kind = ItemKind.TASK,
                entityId = task.id,
                versionId = task.activeVersionId,
                at = at,
            ),
        )
    }

    fun markMissedDueItems(database: RoutinifyDatabase, at: Long = now()): RoutinifyDatabase {
        val missedTasks = database.tasks.map { task ->
            val deadline = deadlineAt(task.deadlinePolicy, task.scheduledAtEpochMillis)
            if (task.status == ItemStatus.PENDING && deadline != null && at > deadline) {
                task.copy(
                    status = ItemStatus.MISSED,
                    missedAtEpochMillis = at,
                    updatedAtEpochMillis = at
                )
            } else {
                task
            }
        }
        val missedOccurrences = database.occurrences.map { occurrence ->
            if (occurrence.status == ItemStatus.PENDING && occurrence.deadlineAtEpochMillis != null && at > occurrence.deadlineAtEpochMillis) {
                occurrence.copy(status = ItemStatus.MISSED, missedAtEpochMillis = at)
            } else {
                occurrence
            }
        }
        val taskEvents = missedTasks.filter { task ->
            val old = database.tasks.first { it.id == task.id }
            old.status != ItemStatus.MISSED && task.status == ItemStatus.MISSED
        }.map { task ->
            journal(
                "item marked missed",
                "Task '${task.name}' became missed after its deadline.",
                ItemKind.TASK,
                task.id,
                task.activeVersionId,
                at = at
            )
        }
        val occurrenceEvents = missedOccurrences.filter { occurrence ->
            val old = database.occurrences.first { it.id == occurrence.id }
            old.status != ItemStatus.MISSED && occurrence.status == ItemStatus.MISSED
        }.map { occurrence ->
            journal(
                "item marked missed",
                "Routine occurrence became missed after its deadline.",
                ItemKind.ROUTINE_OCCURRENCE,
                occurrence.routineId,
                occurrence.routineVersionId,
                occurrence.id,
                at = at
            )
        }
        if (taskEvents.isEmpty() && occurrenceEvents.isEmpty()) return database
        return database.copy(
            revision = database.revision + 1,
            tasks = missedTasks,
            occurrences = missedOccurrences,
            journalRecords = database.journalRecords + taskEvents + occurrenceEvents,
        )
    }

    fun extendTaskDeadline(
        database: RoutinifyDatabase,
        taskId: String,
        newDeadlineAtEpochMillis: Long,
        at: Long = now(),
    ): RoutinifyDatabase {
        val task = database.tasks.firstOrNull { it.id == taskId }
            ?: throw IllegalArgumentException("Task was not found.")
        validateDeadline(
            DeadlinePolicy(
                DeadlineMode.MANUAL_EXTENDED,
                extendedUntilEpochMillis = newDeadlineAtEpochMillis
            ), task.scheduledAtEpochMillis
        )
        val updated = task.copy(
            deadlinePolicy = task.deadlinePolicy.copy(
                mode = DeadlineMode.MANUAL_EXTENDED,
                extendedUntilEpochMillis = newDeadlineAtEpochMillis
            ),
            updatedAtEpochMillis = at,
        )
        return database.copy(
            revision = database.revision + 1,
            tasks = database.tasks.replace(taskId, updated) { it.id },
            journalRecords = database.journalRecords + journal(
                eventType = "deadline extended",
                message = "Deadline for '${task.name}' extended to ${
                    formatDateTime(
                        newDeadlineAtEpochMillis
                    )
                }.",
                kind = ItemKind.TASK,
                entityId = task.id,
                versionId = task.activeVersionId,
                at = at,
            ),
        )
    }

    fun statusCorrection(
        database: RoutinifyDatabase,
        completionRecordId: String,
        newStatus: ItemStatus,
        reason: String,
        at: Long = now(),
    ): RoutinifyDatabase {
        val record = database.completionRecords.firstOrNull { it.id == completionRecordId }
            ?: throw IllegalArgumentException("Completion record was not found.")
        val corrected = record.copy(status = newStatus, completedAtEpochMillis = at)
        return database.copy(
            revision = database.revision + 1,
            completionRecords = database.completionRecords.replace(
                completionRecordId,
                corrected
            ) { it.id },
            journalRecords = database.journalRecords + journal(
                eventType = "status correction",
                message = "Completion status corrected from ${record.status} to $newStatus. Reason: ${reason.ifBlank { "not provided" }}",
                kind = record.kind,
                entityId = record.itemId,
                versionId = record.versionId,
                occurrenceId = record.occurrenceId,
                at = at,
            ),
        )
    }

    fun statistics(
        database: RoutinifyDatabase,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): StatisticsSummary {
        val records = database.completionRecords
        val totalCompleted =
            records.count {
                it.status == ItemStatus.DONE ||
                        it.status == ItemStatus.DONE_LATE ||
                        it.status == ItemStatus.DONE_PARTIALLY
            }
        val doneLate = records.count { it.status == ItemStatus.DONE_LATE }
        val doneOnTime = records.count { it.status == ItemStatus.DONE }
        val totalMissed =
            database.tasks.count { it.status == ItemStatus.MISSED } + database.occurrences.count { it.status == ItemStatus.MISSED }
        val skipped = database.tasks.flatMap { it.subtasks.flatten() }
            .count { it.status == SubtaskStatus.SKIPPED } +
                database.occurrences.flatMap { it.subtasks.flatten() }
                    .count { it.status == SubtaskStatus.SKIPPED }
        val dismissed = database.tasks.flatMap { it.subtasks.flatten() }
            .count { it.status == SubtaskStatus.DISMISSED } +
                database.occurrences.flatMap { it.subtasks.flatten() }
                    .count { it.status == SubtaskStatus.DISMISSED }
        val denominator = totalCompleted + totalMissed + skipped + dismissed
        val successRate =
            if (denominator == 0) 0.0 else (totalCompleted.toDouble() / denominator.toDouble()) * 100.0
        val failureRate =
            if (denominator == 0) 0.0 else (totalMissed.toDouble() / denominator.toDouble()) * 100.0
        val history = records
            .filter {
                it.status == ItemStatus.DONE ||
                        it.status == ItemStatus.DONE_LATE ||
                        it.status == ItemStatus.DONE_PARTIALLY
            }
            .groupingBy { formatDate(it.completedAtEpochMillis, zoneId) }
            .eachCount()
            .toSortedMap()
        val statusDistribution = buildMap {
            ItemStatus.entries.forEach { status ->
                val count = database.tasks.count { it.status == status } +
                        database.occurrences.count { it.status == status } +
                        database.completionRecords.count { it.status == status }
                if (count > 0) put(status, count)
            }
        }
        val streaks = calculateStreaks(history.keys.map { LocalDate.parse(it) }.toSet())
        val pausedDays = database.pausePeriods.sumOf { pause ->
            val start = Instant.ofEpochMilli(pause.startAtEpochMillis).atZone(zoneId).toLocalDate()
            val end = Instant.ofEpochMilli(pause.endAtEpochMillis).atZone(zoneId).toLocalDate()
            (end.toEpochDay() - start.toEpochDay() + 1).coerceAtLeast(0)
        }.toInt()
        val delays = records.mapNotNull { record ->
            val deadline = record.deadlineAtEpochMillis ?: return@mapNotNull null
            ((record.completedAtEpochMillis - deadline) / 60000L).takeIf { it > 0 }
        }
        return StatisticsSummary(
            totalCompleted = totalCompleted,
            totalMissed = totalMissed,
            doneOnTime = doneOnTime,
            doneLate = doneLate,
            skipped = skipped,
            dismissed = dismissed,
            successRate = successRate,
            failureRate = failureRate,
            currentStreak = streaks.first,
            longestStreak = streaks.second,
            pausedDaysCount = pausedDays,
            averageCompletionDelayMinutes = if (delays.isEmpty()) 0L else delays.average()
                .roundToInt().toLong(),
            completionHistoryByDate = history,
            statusDistribution = statusDistribution,
        )
    }

    fun backupCreated(database: RoutinifyDatabase, at: Long = now()): RoutinifyDatabase {
        val meta = BackupMetadata(
            id = newId(),
            createdAtEpochMillis = at,
            schemaVersion = database.schemaVersion,
            itemCount = database.tasks.size + database.routines.size + database.occurrences.size + database.journalRecords.size,
        )
        return database.copy(
            revision = database.revision + 1,
            backupMetadata = database.backupMetadata + meta,
            journalRecords = database.journalRecords + journal(
                eventType = "backup created",
                message = "Backup created with ${meta.itemCount} tracked records.",
                at = at,
            ),
        )
    }

    fun restoreCompleted(database: RoutinifyDatabase, at: Long = now()): RoutinifyDatabase {
        validateBackup(database)
        return database.copy(
            revision = database.revision + 1,
            journalRecords = database.journalRecords + journal(
                eventType = "restore completed",
                message = "Restore completed and backup structure validated.",
                at = at,
            ),
        )
    }

    fun validateBackup(database: RoutinifyDatabase) {
        require(database.schemaVersion == 1) { "Unsupported backup schema version: ${database.schemaVersion}." }
        val taskIds = database.tasks.map { it.id }.toSet()
        val routineIds = database.routines.map { it.id }.toSet()
        val taskVersionIds = database.taskVersions.map { it.id }.toSet()
        val routineVersionIds = database.routineVersions.map { it.id }.toSet()
        val occurrenceIds = database.occurrences.map { it.id }.toSet()
        require(database.tasks.all { it.activeVersionId in taskVersionIds }) { "Backup contains tasks without matching active versions." }
        require(database.routines.all { it.activeVersionId in routineVersionIds }) { "Backup contains routines without matching active versions." }
        require(database.taskVersions.all { it.taskId in taskIds }) { "Backup contains task versions without matching tasks." }
        require(database.routineVersions.all { it.routineId in routineIds }) { "Backup contains routine versions without matching routines." }
        require(database.occurrences.all { it.routineId in routineIds }) { "Backup contains routine occurrences without matching routines." }
        require(database.occurrences.all { it.routineVersionId in routineVersionIds }) { "Backup contains routine occurrences without matching routine versions." }
        require(database.completionRecords.all { record ->
            when (record.kind) {
                ItemKind.TASK -> record.itemId in taskIds && record.versionId in taskVersionIds && record.occurrenceId == null
                ItemKind.ROUTINE_OCCURRENCE -> record.itemId in routineIds && record.versionId in routineVersionIds && record.occurrenceId in occurrenceIds
                else -> false
            }
        }) { "Backup contains completion records with broken entity, version, or occurrence references." }
    }

    fun deadlineAt(policy: DeadlinePolicy, scheduledAtEpochMillis: Long): Long? =
        when (policy.mode) {
            DeadlineMode.DISABLED -> null
            DeadlineMode.EXACT_DATE_TIME -> policy.exactAtEpochMillis
            DeadlineMode.RELATIVE_AFTER_SCHEDULED -> scheduledAtEpochMillis + ((policy.relativeMinutes
                ?: 0L) * 60_000L)

            DeadlineMode.MANUAL_EXTENDED -> policy.extendedUntilEpochMillis
                ?: policy.exactAtEpochMillis
        }

    fun buildSubtasks(names: List<String>): List<Subtask> = names
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .map { name -> Subtask(id = newId(), name = name) }

    fun parseDateTime(value: String, zoneId: ZoneId = ZoneId.systemDefault()): Long {
        val normalized = value.trim().replace('T', ' ')
        val localDateTime =
            LocalDateTime.parse(normalized, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
        return localDateTime.atZone(zoneId).toInstant().toEpochMilli()
    }

    fun todayStart(zoneId: ZoneId = ZoneId.systemDefault()): Long =
        LocalDate.now(zoneId).atStartOfDay(zoneId).toInstant().toEpochMilli()

    fun endOfToday(zoneId: ZoneId = ZoneId.systemDefault()): Long =
        LocalDate.now(zoneId).plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1

    fun formatDateTime(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String = Instant
        .ofEpochMilli(epochMillis)
        .atZone(zoneId)
        .toLocalDateTime()
        .format(DateTimeFormatter.ofPattern("d MMMM yyyy HH:mm"))

    fun formatDate(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String = Instant
        .ofEpochMilli(epochMillis)
        .atZone(zoneId)
        .toLocalDate()
        .format(dayFormatter)

    fun isQuietNow(
        policy: NotificationPolicy,
        at: Long = now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Boolean {
        if (!policy.quietHoursEnabled) return false
        val hour = Instant.ofEpochMilli(at).atZone(zoneId).hour
        val start = policy.quietStartHour.coerceIn(0, 23)
        val end = policy.quietEndHour.coerceIn(0, 23)
        return if (start <= end) {
            hour in start until end
        } else {
            hour >= start || hour < end
        }
    }

    fun mapBatteryOptimization(
        isIgnoringOptimizations: Boolean?,
        isPowerSaveMode: Boolean
    ): BatteryOptimizationCard = when {
        isIgnoringOptimizations == true -> BatteryOptimizationCard.GREEN
        isIgnoringOptimizations == false && isPowerSaveMode -> BatteryOptimizationCard.RED
        isIgnoringOptimizations == false -> BatteryOptimizationCard.YELLOW
        else -> BatteryOptimizationCard.YELLOW
    }

    private fun validateName(name: String) {
        require(name.trim().isNotEmpty()) { "Name is required." }
    }

    private fun validateScheduledAt(epochMillis: Long) {
        require(epochMillis > 0L) { "Date and time are required." }
    }

    private fun validateDeadline(policy: DeadlinePolicy, scheduledAtEpochMillis: Long) {
        val deadline = deadlineAt(policy, scheduledAtEpochMillis) ?: return
        require(deadline >= scheduledAtEpochMillis) { "Deadline cannot be before the scheduled time." }
        require(deadline - scheduledAtEpochMillis <= MAX_DEADLINE_DAYS * DAY_MS) { "Deadline is unrealistically far away." }
        if (policy.mode == DeadlineMode.RELATIVE_AFTER_SCHEDULED) {
            require((policy.relativeMinutes ?: 0L) > 0L) { "Relative deadline must be positive." }
        }
    }

    private fun validateRecurrence(rule: RecurrenceRule) {
        require(rule.interval in 1..365) { "Recurrence interval must be between 1 and 365." }
        require(rule.daysOfWeek.all { it in 1..7 }) { "Week days must use ISO values 1..7." }
        if (rule.frequency == RecurrenceFrequency.WEEKLY) {
            require(rule.daysOfWeek.isNotEmpty()) { "Select at least one weekday." }
        }
        if (rule.frequency == RecurrenceFrequency.MONTHLY) {
            require((rule.dayOfMonth ?: 0) in 1..31) { "Day of month must be between 1 and 31." }
        }
    }

    private fun normalizeRecurrenceRule(
        rule: RecurrenceRule,
        startAtEpochMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): RecurrenceRule {
        val startDate = Instant.ofEpochMilli(startAtEpochMillis).atZone(zoneId).toLocalDate()
        val normalizedDays = when (rule.frequency) {
            RecurrenceFrequency.WEEKLY -> {
                val selectedDays = rule.daysOfWeek
                    .filter { it in 1..7 }
                    .distinct()
                    .sorted()
                if (selectedDays.isEmpty()) {
                    listOf(startDate.dayOfWeek.value)
                } else {
                    selectedDays
                }
            }

            else -> emptyList()
        }
        val normalizedDayOfMonth = when (rule.frequency) {
            RecurrenceFrequency.MONTHLY -> (rule.dayOfMonth ?: startDate.dayOfMonth)
                .coerceIn(1, 31)

            else -> null
        }
        return rule.copy(
            daysOfWeek = normalizedDays,
            dayOfMonth = normalizedDayOfMonth,
        )
    }

    private fun generateDates(
        routine: RoutineDefinition,
        fromEpochMillis: Long,
        toEpochMillis: Long
    ): List<Long> {
        val zone = ZoneId.systemDefault()
        val start = Instant.ofEpochMilli(routine.startAtEpochMillis).atZone(zone).toLocalDateTime()
        val from = Instant.ofEpochMilli(fromEpochMillis).atZone(zone).toLocalDate()
        val to = Instant.ofEpochMilli(toEpochMillis).atZone(zone).toLocalDate()
        val time = start.toLocalTime()
        val result = mutableListOf<Long>()
        var date = maxOf(start.toLocalDate(), from)
        while (!date.isAfter(to)) {
            if (matchesRecurrence(routine.recurrenceRule, start.toLocalDate(), date)) {
                result += LocalDateTime.of(date, time).atZone(zone).toInstant().toEpochMilli()
            }
            date = date.plusDays(1)
        }
        return result
    }

    private fun matchesRecurrence(
        rule: RecurrenceRule,
        start: LocalDate,
        candidate: LocalDate
    ): Boolean {
        if (candidate.isBefore(start)) return false
        return when (rule.frequency) {
            RecurrenceFrequency.DAILY -> ((candidate.toEpochDay() - start.toEpochDay()) % rule.interval) == 0L
            RecurrenceFrequency.WEEKLY -> {
                val weeks = (candidate.toEpochDay() - start.toEpochDay()) / 7L
                val intervalMatches = weeks % rule.interval == 0L
                val selectedDays = rule.daysOfWeek.ifEmpty { listOf(start.dayOfWeek.value) }
                val dayMatches = candidate.dayOfWeek.value in selectedDays
                intervalMatches && dayMatches
            }

            RecurrenceFrequency.MONTHLY -> {
                val months =
                    (candidate.year - start.year) * 12 + candidate.monthValue - start.monthValue
                if (months < 0 || months % rule.interval != 0) {
                    false
                } else {
                    val selectedDay = (rule.dayOfMonth ?: start.dayOfMonth).coerceIn(1, 31)
                    val clampedDay = minOf(selectedDay, candidate.lengthOfMonth())
                    candidate.dayOfMonth == clampedDay
                }
            }
        }
    }

    private fun isPaused(
        database: RoutinifyDatabase,
        routineId: String,
        scheduledAtEpochMillis: Long
    ): Boolean = database.pausePeriods.any { pause ->
        routineId in pause.affectedRoutineIds && scheduledAtEpochMillis in pause.startAtEpochMillis..pause.endAtEpochMillis
    }

    private fun sameMinute(left: Long, right: Long): Boolean = left / 60_000L == right / 60_000L

    private fun TaskDefinition.toSnapshot(): TaskSnapshot = TaskSnapshot(
        name = name,
        description = description,
        scheduledAtEpochMillis = scheduledAtEpochMillis,
        subtasks = subtasks,
        deadlinePolicy = deadlinePolicy,
        notificationPolicy = notificationPolicy,
        status = status,
    )

    private fun RoutineDefinition.toSnapshot(): RoutineSnapshot = RoutineSnapshot(
        name = name,
        description = description,
        recurrenceRule = recurrenceRule,
        startAtEpochMillis = startAtEpochMillis,
        subtasks = subtasks,
        deadlinePolicy = deadlinePolicy,
        notificationPolicy = notificationPolicy,
        status = status,
        paused = paused,
    )

    private fun <T, K> List<T>.replace(id: K, replacement: T, idSelector: (T) -> K): List<T> =
        map { item ->
            if (idSelector(item) == id) replacement else item
        }

    private fun List<Subtask>.markSubtask(subtaskId: String, status: SubtaskStatus): List<Subtask> =
        map { subtask ->
            if (subtask.id == subtaskId) {
                subtask.copy(status = status)
            } else {
                subtask.copy(children = subtask.children.markSubtask(subtaskId, status))
            }
        }

    private fun List<Subtask>.containsSubtask(subtaskId: String): Boolean = any { subtask ->
        subtask.id == subtaskId || subtask.children.containsSubtask(subtaskId)
    }

    private fun List<Subtask>.flatten(): List<Subtask> =
        flatMap { subtask -> listOf(subtask) + subtask.children.flatten() }

    private fun allRequiredSubtasksFinished(subtasks: List<Subtask>): Boolean =
        subtasks.flatten().all { subtask ->
            !subtask.required || subtask.status != SubtaskStatus.PENDING
        }

    private fun hasSkippedOrDismissedSubtask(subtasks: List<Subtask>): Boolean =
        subtasks.flatten().any { subtask ->
            subtask.status == SubtaskStatus.SKIPPED || subtask.status == SubtaskStatus.DISMISSED
        }

    private fun resolveCompletionStatus(
        subtasks: List<Subtask>,
        deadlineAtEpochMillis: Long?,
        completedAtEpochMillis: Long,
    ): ItemStatus {
        if (hasSkippedOrDismissedSubtask(subtasks)) {
            return ItemStatus.DONE_PARTIALLY
        }
        return if (deadlineAtEpochMillis != null && completedAtEpochMillis > deadlineAtEpochMillis) {
            ItemStatus.DONE_LATE
        } else {
            ItemStatus.DONE
        }
    }

    private fun applyTaskTerminalStatus(
        database: RoutinifyDatabase,
        task: TaskDefinition,
        status: ItemStatus,
        at: Long,
    ): RoutinifyDatabase {
        val deadline = deadlineAt(task.deadlinePolicy, task.scheduledAtEpochMillis)
        val completion = CompletionRecord(
            id = newId(),
            itemId = task.id,
            versionId = task.activeVersionId,
            kind = ItemKind.TASK,
            scheduledAtEpochMillis = task.scheduledAtEpochMillis,
            deadlineAtEpochMillis = deadline,
            missedAtEpochMillis = task.missedAtEpochMillis,
            completedAtEpochMillis = at,
            status = status,
        )
        val updated = task.copy(
            status = status,
            completedAtEpochMillis = at,
            updatedAtEpochMillis = at,
        )
        return database.copy(
            revision = database.revision + 1,
            tasks = database.tasks.replace(task.id, updated) { it.id },
            completionRecords = database.completionRecords + completion,
            journalRecords = database.journalRecords + journal(
                eventType = status.eventType(),
                message = "Task '${task.name}' marked ${status.displayName()}.",
                kind = ItemKind.TASK,
                entityId = task.id,
                versionId = task.activeVersionId,
                at = at,
            ),
        )
    }

    private fun applyOccurrenceTerminalStatus(
        database: RoutinifyDatabase,
        occurrence: RoutineOccurrence,
        status: ItemStatus,
        at: Long,
    ): RoutinifyDatabase {
        val completion = CompletionRecord(
            id = newId(),
            itemId = occurrence.routineId,
            versionId = occurrence.routineVersionId,
            occurrenceId = occurrence.id,
            kind = ItemKind.ROUTINE_OCCURRENCE,
            scheduledAtEpochMillis = occurrence.scheduledAtEpochMillis,
            deadlineAtEpochMillis = occurrence.deadlineAtEpochMillis,
            missedAtEpochMillis = occurrence.missedAtEpochMillis,
            completedAtEpochMillis = at,
            status = status,
        )
        val updated = occurrence.copy(
            status = status,
            completedAtEpochMillis = at,
        )
        return database.copy(
            revision = database.revision + 1,
            occurrences = database.occurrences.replace(occurrence.id, updated) { it.id },
            completionRecords = database.completionRecords + completion,
            journalRecords = database.journalRecords + journal(
                eventType = status.eventType(),
                message = "Routine occurrence marked ${status.displayName()}.",
                kind = ItemKind.ROUTINE_OCCURRENCE,
                entityId = occurrence.routineId,
                versionId = occurrence.routineVersionId,
                occurrenceId = occurrence.id,
                at = at,
            ),
        )
    }

    private fun autoResolveTaskAfterSubtaskChange(
        database: RoutinifyDatabase,
        previousTask: TaskDefinition,
        updatedTask: TaskDefinition,
        at: Long,
    ): RoutinifyDatabase {
        if (!updatedTask.status.isActiveForAutoResolution()) return database
        if (!allRequiredSubtasksFinished(updatedTask.subtasks)) return database
        if (previousTask.status.isCompletionTerminal()) return database
        val status = resolveCompletionStatus(
            subtasks = updatedTask.subtasks,
            deadlineAtEpochMillis = deadlineAt(
                updatedTask.deadlinePolicy,
                updatedTask.scheduledAtEpochMillis,
            ),
            completedAtEpochMillis = at,
        )
        return applyTaskTerminalStatus(database, updatedTask, status, at)
    }

    private fun autoResolveOccurrenceAfterSubtaskChange(
        database: RoutinifyDatabase,
        previousOccurrence: RoutineOccurrence,
        updatedOccurrence: RoutineOccurrence,
        at: Long,
    ): RoutinifyDatabase {
        if (!updatedOccurrence.status.isActiveForAutoResolution()) return database
        if (!allRequiredSubtasksFinished(updatedOccurrence.subtasks)) return database
        if (previousOccurrence.status.isCompletionTerminal()) return database
        val status = resolveCompletionStatus(
            subtasks = updatedOccurrence.subtasks,
            deadlineAtEpochMillis = updatedOccurrence.deadlineAtEpochMillis,
            completedAtEpochMillis = at,
        )
        return applyOccurrenceTerminalStatus(database, updatedOccurrence, status, at)
    }

    private fun hardDeleteTask(
        database: RoutinifyDatabase,
        taskId: String,
    ): RoutinifyDatabase {
        require(canPermanentlyDeleteTask(database, taskId)) {
            "Task has historical records and must be archived instead of erased."
        }
        require(database.tasks.any { it.id == taskId }) { "Task was not found." }
        return database.copy(
            revision = database.revision + 1,
            tasks = database.tasks.filterNot { it.id == taskId },
            taskVersions = database.taskVersions.filterNot { it.taskId == taskId },
            journalRecords = database.journalRecords.filterNot {
                it.entityId == taskId && it.kind == ItemKind.TASK
            },
        )
    }

    private fun hardDeleteRoutine(
        database: RoutinifyDatabase,
        routineId: String,
    ): RoutinifyDatabase {
        require(canPermanentlyDeleteRoutine(database, routineId)) {
            "Routine has historical records and must be archived instead of erased."
        }
        require(database.routines.any { it.id == routineId }) { "Routine was not found." }
        return database.copy(
            revision = database.revision + 1,
            routines = database.routines.filterNot { it.id == routineId },
            routineVersions = database.routineVersions.filterNot { it.routineId == routineId },
            journalRecords = database.journalRecords.filterNot {
                it.entityId == routineId && (it.kind == ItemKind.ROUTINE || it.kind == ItemKind.ROUTINE_OCCURRENCE)
            },
        )
    }

    private fun ItemStatus.displayName(): String = name.lowercase().replace('_', ' ')

    private fun ItemStatus.eventType(): String = when (this) {
        ItemStatus.DONE_LATE -> "item marked done late"
        ItemStatus.DISMISSED -> "item dismissed"
        else -> "status changed"
    }

    private fun ItemStatus.isCompletionTerminal(): Boolean = this == ItemStatus.DONE ||
            this == ItemStatus.DONE_LATE ||
            this == ItemStatus.DONE_PARTIALLY

    private fun ItemStatus.isTerminalForManualAction(): Boolean = isCompletionTerminal() ||
            this == ItemStatus.DISMISSED ||
            this == ItemStatus.DELETED ||
            this == ItemStatus.ARCHIVED

    private fun ItemStatus.isActiveForAutoResolution(): Boolean = this == ItemStatus.PENDING ||
            this == ItemStatus.MISSED

    private fun subtaskJournal(
        status: SubtaskStatus,
        ownerId: String,
        subtaskId: String,
        kind: ItemKind,
        entityId: String,
        versionId: String,
        at: Long,
    ): JournalEntry {
        val event = when (status) {
            SubtaskStatus.DONE -> "subtask marked done"
            SubtaskStatus.SKIPPED -> "subtask skipped"
            SubtaskStatus.MISSED -> "subtask missed"
            SubtaskStatus.DISMISSED -> "subtask dismissed"
            SubtaskStatus.PENDING -> "subtask marked pending"
        }
        return journal(
            eventType = event,
            message = "Subtask status changed to ${status.name.lowercase()}.",
            kind = kind,
            entityId = entityId,
            versionId = versionId,
            occurrenceId = if (kind == ItemKind.ROUTINE_OCCURRENCE) ownerId else null,
            metadata = "subtaskId=$subtaskId",
            at = at,
        )
    }

    private fun calculateStreaks(dates: Set<LocalDate>): Pair<Int, Int> {
        if (dates.isEmpty()) return 0 to 0
        val sorted = dates.sorted()
        var longest = 1
        var currentRun = 1
        for (i in 1 until sorted.size) {
            if (sorted[i - 1].plusDays(1) == sorted[i]) {
                currentRun += 1
            } else {
                longest = maxOf(longest, currentRun)
                currentRun = 1
            }
        }
        longest = maxOf(longest, currentRun)
        var current = 0
        var cursor = LocalDate.now()
        while (cursor in dates) {
            current += 1
            cursor = cursor.minusDays(1)
        }
        return current to longest
    }

    private fun journal(
        eventType: String,
        message: String,
        kind: ItemKind = ItemKind.SYSTEM,
        entityId: String? = null,
        versionId: String? = null,
        occurrenceId: String? = null,
        metadata: String = "",
        at: Long = now(),
    ): JournalEntry = JournalEntry(
        id = newId(),
        createdAtEpochMillis = at,
        eventType = eventType,
        message = message,
        kind = kind,
        entityId = entityId,
        versionId = versionId,
        occurrenceId = occurrenceId,
        metadata = metadata,
    )
}
