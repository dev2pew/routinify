import cyou.lucky.routinify.domain.DeadlineMode
import cyou.lucky.routinify.domain.DeadlinePolicy
import cyou.lucky.routinify.domain.ItemStatus
import cyou.lucky.routinify.domain.NotificationPolicy
import cyou.lucky.routinify.domain.RecurrenceFrequency
import cyou.lucky.routinify.domain.RecurrenceRule
import cyou.lucky.routinify.domain.RoutinifyDatabase
import cyou.lucky.routinify.domain.RoutinifyEngine
import cyou.lucky.routinify.domain.Subtask
import cyou.lucky.routinify.domain.SubtaskStatus
import java.time.LocalDateTime
import java.time.ZoneId

private val zone: ZoneId = ZoneId.of("UTC")
private const val DAY: Long = 24L * 60L * 60L * 1000L

fun main() {
    run("future occurrences use edited routine version") { futureOccurrencesUseEditedVersion() }
    run("completed past occurrence keeps old version") { completedPastOccurrenceKeepsOldVersion() }
    run("completed task record keeps old version after edit") { completedTaskRecordKeepsOldVersion() }
    run("duplicate completion blocked until reopen") { duplicateCompletionBlockedUntilReopen() }
    run("missing subtask id is rejected") { missingSubtaskIdIsRejected() }
    run("nested subtasks gate parent completion") { nestedSubtasksGateParentCompletion() }
    run("late completion preserves missed timestamp") { lateCompletionPreservesMissedTimestamp() }
    run("invalid deadlines rejected") { invalidDeadlinesRejected() }
    run("backup validation rejects broken version references") { backupValidationRejectsBrokenVersionReferences() }
    run("healthy backup validates") { healthyBackupValidates() }
    run("status correction updates stats with audit entry") { statusCorrectionUpdatesStats() }
    println("All domain regression checks passed.")
}

private fun run(name: String, block: () -> Unit) {
    try {
        block()
        println("PASS: $name")
    } catch (error: Throwable) {
        System.err.println("FAIL: $name")
        throw error
    }
}

private fun futureOccurrencesUseEditedVersion() {
    val start = epoch("2026-04-01T08:00")
    val editAt = epoch("2026-04-03T09:00")
    val generated = RoutinifyEngine.generateOccurrences(
        createDailyRoutine(start),
        start,
        start + 5 * DAY,
        at = start
    )
    val oldVersion = generated.routines.single().activeVersionId
    val edited = RoutinifyEngine.editRoutine(
        database = generated,
        routineId = generated.routines.single().id,
        name = "morning walk",
        description = "updated",
        recurrenceRule = RecurrenceRule(RecurrenceFrequency.DAILY),
        startAtEpochMillis = start,
        subtasks = RoutinifyEngine.buildSubtasks(listOf("shoes", "water")),
        deadlinePolicy = DeadlinePolicy(
            DeadlineMode.RELATIVE_AFTER_SCHEDULED,
            relativeMinutes = 60
        ),
        notificationPolicy = NotificationPolicy(enabled = false),
        editedAtEpochMillis = editAt,
    )
    val newVersion = edited.routines.single().activeVersionId
    check(oldVersion != newVersion)
    check(edited.occurrences.filter { it.scheduledAtEpochMillis < editAt }
        .all { it.routineVersionId == oldVersion })
    check(edited.occurrences.filter { it.scheduledAtEpochMillis >= editAt }
        .all { it.routineVersionId == newVersion })
    check(edited.occurrences.filter { it.scheduledAtEpochMillis >= editAt }
        .all { it.subtasks.size == 2 })
}

private fun completedPastOccurrenceKeepsOldVersion() {
    val start = epoch("2026-04-01T08:00")
    val generated = RoutinifyEngine.generateOccurrences(
        createDailyRoutine(start),
        start,
        start + DAY,
        at = start
    )
    val first = generated.occurrences.minBy { it.scheduledAtEpochMillis }
    val oldVersion = first.routineVersionId
    val marked = RoutinifyEngine.markSubtask(
        generated,
        first.id,
        first.subtasks.single().id,
        SubtaskStatus.DONE,
        isOccurrence = true
    )
    val completed =
        RoutinifyEngine.completeOccurrence(marked, first.id, first.scheduledAtEpochMillis)
    val edited = RoutinifyEngine.editRoutine(
        database = completed,
        routineId = completed.routines.single().id,
        name = "changed",
        description = "changed",
        recurrenceRule = RecurrenceRule(RecurrenceFrequency.DAILY),
        startAtEpochMillis = start,
        subtasks = RoutinifyEngine.buildSubtasks(listOf("new step")),
        deadlinePolicy = DeadlinePolicy(),
        notificationPolicy = NotificationPolicy(enabled = false),
        editedAtEpochMillis = start + DAY / 2,
    )
    check(edited.occurrences.first { it.id == first.id }.routineVersionId == oldVersion)
    check(edited.completionRecords.single().versionId == oldVersion)
}

private fun completedTaskRecordKeepsOldVersion() {
    val scheduled = epoch("2026-04-05T10:00")
    val created = RoutinifyEngine.createTask(
        RoutinifyDatabase(),
        "pay bills",
        "initial",
        scheduled,
        emptyList(),
        DeadlinePolicy(),
        NotificationPolicy(enabled = false),
        scheduled - DAY
    )
    val completed = RoutinifyEngine.completeTask(created, created.tasks.single().id, scheduled)
    val completionVersion = completed.completionRecords.single().versionId
    val edited = RoutinifyEngine.editTask(
        completed,
        completed.tasks.single().id,
        "pay utilities",
        "edited",
        scheduled,
        emptyList(),
        DeadlinePolicy(),
        NotificationPolicy(enabled = false),
        editedAtEpochMillis = scheduled + DAY
    )
    check(edited.taskVersions.size == 2)
    check(edited.completionRecords.single().versionId == completionVersion)
    check(edited.tasks.single().activeVersionId != completionVersion)
}

private fun duplicateCompletionBlockedUntilReopen() {
    val scheduled = epoch("2026-04-05T10:00")
    val created = RoutinifyEngine.createTask(
        RoutinifyDatabase(),
        "call",
        "",
        scheduled,
        emptyList(),
        DeadlinePolicy(),
        NotificationPolicy(enabled = false),
        scheduled - DAY
    )
    val completed = RoutinifyEngine.completeTask(created, created.tasks.single().id, scheduled)
    expectIllegal {
        RoutinifyEngine.completeTask(
            completed,
            completed.tasks.single().id,
            scheduled + 1
        )
    }
    val reopened = RoutinifyEngine.reopenTask(completed, completed.tasks.single().id, scheduled + 2)
    val completedAgain =
        RoutinifyEngine.completeTask(reopened, reopened.tasks.single().id, scheduled + 3)
    check(completedAgain.completionRecords.size == 2)
}

private fun missingSubtaskIdIsRejected() {
    val scheduled = epoch("2026-04-05T10:00")
    val created = RoutinifyEngine.createTask(
        RoutinifyDatabase(),
        "clean",
        "",
        scheduled,
        RoutinifyEngine.buildSubtasks(listOf("desk")),
        DeadlinePolicy(),
        NotificationPolicy(enabled = false),
        scheduled - DAY
    )
    expectIllegal {
        RoutinifyEngine.markSubtask(
            created,
            created.tasks.single().id,
            "missing",
            SubtaskStatus.DONE,
            isOccurrence = false
        )
    }
}

private fun nestedSubtasksGateParentCompletion() {
    val scheduled = epoch("2026-04-05T10:00")
    val child = Subtask(id = "child", name = "child")
    val parent = Subtask(
        id = "parent",
        name = "parent",
        status = SubtaskStatus.DONE,
        children = listOf(child)
    )
    val created = RoutinifyEngine.createTask(
        RoutinifyDatabase(),
        "nested",
        "",
        scheduled,
        listOf(parent),
        DeadlinePolicy(),
        NotificationPolicy(enabled = false),
        scheduled - DAY
    )
    expectIllegal { RoutinifyEngine.completeTask(created, created.tasks.single().id, scheduled) }
    val resolved = RoutinifyEngine.markSubtask(
        created,
        created.tasks.single().id,
        "child",
        SubtaskStatus.SKIPPED,
        isOccurrence = false
    )
    check(
        RoutinifyEngine.completeTask(
            resolved,
            resolved.tasks.single().id,
            scheduled
        ).tasks.single().status == ItemStatus.DONE
    )
}

private fun lateCompletionPreservesMissedTimestamp() {
    val scheduled = epoch("2026-04-05T10:00")
    val created = RoutinifyEngine.createTask(
        RoutinifyDatabase(),
        "deadline",
        "",
        scheduled,
        emptyList(),
        DeadlinePolicy(DeadlineMode.RELATIVE_AFTER_SCHEDULED, relativeMinutes = 10),
        NotificationPolicy(enabled = false),
        scheduled - DAY
    )
    val missedAt = scheduled + 11 * 60_000
    val missed = RoutinifyEngine.markMissedDueItems(created, missedAt)
    val completed = RoutinifyEngine.completeTask(missed, missed.tasks.single().id, missedAt + 1)
    check(completed.tasks.single().status == ItemStatus.DONE_LATE)
    check(completed.completionRecords.single().missedAtEpochMillis == missedAt)
}

private fun invalidDeadlinesRejected() {
    val scheduled = epoch("2026-04-05T10:00")
    expectIllegal {
        RoutinifyEngine.createTask(
            RoutinifyDatabase(),
            "bad exact",
            "",
            scheduled,
            emptyList(),
            DeadlinePolicy(DeadlineMode.EXACT_DATE_TIME, exactAtEpochMillis = scheduled - 1),
            NotificationPolicy(enabled = false),
            scheduled - DAY
        )
    }
    expectIllegal {
        RoutinifyEngine.createTask(
            RoutinifyDatabase(),
            "bad relative",
            "",
            scheduled,
            emptyList(),
            DeadlinePolicy(DeadlineMode.RELATIVE_AFTER_SCHEDULED, relativeMinutes = -1),
            NotificationPolicy(enabled = false),
            scheduled - DAY
        )
    }
}

private fun backupValidationRejectsBrokenVersionReferences() {
    val start = epoch("2026-04-01T08:00")
    val generated =
        RoutinifyEngine.generateOccurrences(createDailyRoutine(start), start, start, at = start)
    expectIllegal {
        RoutinifyEngine.validateBackup(
            generated.copy(
                occurrences = listOf(
                    generated.occurrences.single().copy(routineVersionId = "missing-version")
                )
            )
        )
    }
}

private fun healthyBackupValidates() {
    val scheduled = epoch("2026-04-05T10:00")
    val created = RoutinifyEngine.createTask(
        RoutinifyDatabase(),
        "healthy",
        "",
        scheduled,
        emptyList(),
        DeadlinePolicy(),
        NotificationPolicy(enabled = false),
        scheduled - DAY
    )
    val completed = RoutinifyEngine.completeTask(created, created.tasks.single().id, scheduled)
    RoutinifyEngine.validateBackup(completed)
}

private fun statusCorrectionUpdatesStats() {
    val scheduled = epoch("2026-04-05T10:00")
    val created = RoutinifyEngine.createTask(
        RoutinifyDatabase(),
        "correct me",
        "",
        scheduled,
        emptyList(),
        DeadlinePolicy(),
        NotificationPolicy(enabled = false),
        scheduled - DAY
    )
    val completed = RoutinifyEngine.completeTask(created, created.tasks.single().id, scheduled)
    val corrected = RoutinifyEngine.statusCorrection(
        completed,
        completed.completionRecords.single().id,
        ItemStatus.DISMISSED,
        "accidental tap",
        scheduled + 1
    )
    check(RoutinifyEngine.statistics(corrected, zone).totalCompleted == 0)
    check(corrected.journalRecords.any {
        it.eventType == "status correction" && it.message.contains(
            "accidental tap"
        )
    })
}

private fun createDailyRoutine(start: Long): RoutinifyDatabase = RoutinifyEngine.createRoutine(
    database = RoutinifyDatabase(),
    name = "daily",
    description = "",
    recurrenceRule = RecurrenceRule(RecurrenceFrequency.DAILY),
    startAtEpochMillis = start,
    subtasks = RoutinifyEngine.buildSubtasks(listOf("step")),
    deadlinePolicy = DeadlinePolicy(),
    notificationPolicy = NotificationPolicy(enabled = false),
    createdAtEpochMillis = start - DAY,
)

private fun expectIllegal(block: () -> Unit) {
    try {
        block()
    } catch (_: IllegalArgumentException) {
        return
    }
    error("Expected IllegalArgumentException")
}

private fun epoch(value: String): Long =
    LocalDateTime.parse(value).atZone(zone).toInstant().toEpochMilli()
