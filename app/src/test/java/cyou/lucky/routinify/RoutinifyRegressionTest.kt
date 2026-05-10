package cyou.lucky.routinify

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
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.TimeZone

class RoutinifyRegressionTest {
    private val zone: ZoneId = ZoneId.of("UTC")
    private lateinit var originalTimeZone: TimeZone

    @Before
    fun setUpTimeZone() {
        originalTimeZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone(zone))
    }

    @After
    fun restoreTimeZone() {
        TimeZone.setDefault(originalTimeZone)
    }

    @Test
    fun futurePendingOccurrencesMoveToNewRoutineVersionAfterRoutineEdit() {
        val start = epoch("2026-04-01T08:00")
        val editAt = epoch("2026-04-03T09:00")
        val database = createDailyRoutine(start)
        val generated =
            RoutinifyEngine.generateOccurrences(database, start, start + 5 * DAY, at = start)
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

        assertNotEquals(oldVersion, newVersion)
        assertTrue(edited.occurrences.filter { it.scheduledAtEpochMillis < editAt }
            .all { it.routineVersionId == oldVersion })
        assertTrue(edited.occurrences.filter { it.scheduledAtEpochMillis >= editAt }
            .all { it.routineVersionId == newVersion })
        assertTrue(edited.occurrences.filter { it.scheduledAtEpochMillis >= editAt }
            .all { it.subtasks.size == 2 })
    }

    @Test
    fun futurePendingCustomWeeklyOccurrencesKeepScheduleAfterRoutineEdit() {
        val start = epoch("2026-04-06T18:30")
        val editAt = epoch("2026-04-09T09:00")
        val database = createRoutine(
            start = start,
            recurrenceRule = RecurrenceRule(
                frequency = RecurrenceFrequency.WEEKLY,
                daysOfWeek = listOf(1, 3, 5),
            ),
        )
        val generated = RoutinifyEngine.generateOccurrences(
            database = database,
            fromEpochMillis = start,
            toEpochMillis = epoch("2026-04-17T18:30"),
            at = start,
        )
        val oldVersion = generated.routines.single().activeVersionId
        val futureBefore = generated.occurrences
            .filter { it.scheduledAtEpochMillis >= editAt }
            .map { it.scheduledAtEpochMillis }

        val edited = RoutinifyEngine.editRoutine(
            database = generated,
            routineId = generated.routines.single().id,
            name = "gym v2",
            description = "updated",
            recurrenceRule = RecurrenceRule(
                frequency = RecurrenceFrequency.WEEKLY,
                daysOfWeek = listOf(1, 3, 5),
            ),
            startAtEpochMillis = start,
            subtasks = RoutinifyEngine.buildSubtasks(listOf("warm up", "log")),
            deadlinePolicy = DeadlinePolicy(),
            notificationPolicy = NotificationPolicy(enabled = false),
            editedAtEpochMillis = editAt,
        )
        val newVersion = edited.routines.single().activeVersionId
        val futureAfter = edited.occurrences
            .filter { it.scheduledAtEpochMillis >= editAt }
            .map { it.scheduledAtEpochMillis }

        assertNotEquals(oldVersion, newVersion)
        assertEquals(futureBefore, futureAfter)
        assertTrue(edited.occurrences.filter { it.scheduledAtEpochMillis < editAt }
            .all { it.routineVersionId == oldVersion })
        assertTrue(edited.occurrences.filter { it.scheduledAtEpochMillis >= editAt }
            .all { it.routineVersionId == newVersion && it.subtasks.size == 2 })
    }

    @Test
    fun futurePendingCustomMonthlyOccurrencesKeepScheduleAfterRoutineEdit() {
        val start = epoch("2026-01-31T09:00")
        val editAt = epoch("2026-02-01T09:00")
        val database = createRoutine(
            start = start,
            recurrenceRule = RecurrenceRule(
                frequency = RecurrenceFrequency.MONTHLY,
                dayOfMonth = 31,
            ),
        )
        val generated = RoutinifyEngine.generateOccurrences(
            database = database,
            fromEpochMillis = start,
            toEpochMillis = epoch("2026-05-31T09:00"),
            at = start,
        )
        val oldVersion = generated.routines.single().activeVersionId
        val futureBefore = generated.occurrences
            .filter { it.scheduledAtEpochMillis >= editAt }
            .map { it.scheduledAtEpochMillis }

        val edited = RoutinifyEngine.editRoutine(
            database = generated,
            routineId = generated.routines.single().id,
            name = "billing v2",
            description = "updated",
            recurrenceRule = RecurrenceRule(
                frequency = RecurrenceFrequency.MONTHLY,
                dayOfMonth = 31,
            ),
            startAtEpochMillis = start,
            subtasks = RoutinifyEngine.buildSubtasks(listOf("review", "publish")),
            deadlinePolicy = DeadlinePolicy(),
            notificationPolicy = NotificationPolicy(enabled = false),
            editedAtEpochMillis = editAt,
        )
        val newVersion = edited.routines.single().activeVersionId
        val futureAfter = edited.occurrences
            .filter { it.scheduledAtEpochMillis >= editAt }
            .map { it.scheduledAtEpochMillis }

        assertNotEquals(oldVersion, newVersion)
        assertEquals(futureBefore, futureAfter)
        assertTrue(edited.occurrences.filter { it.scheduledAtEpochMillis < editAt }
            .all { it.routineVersionId == oldVersion })
        assertTrue(edited.occurrences.filter { it.scheduledAtEpochMillis >= editAt }
            .all { it.routineVersionId == newVersion && it.subtasks.size == 2 })
    }

    @Test
    fun completedPastOccurrenceKeepsOldVersionAfterRoutineEdit() {
        val start = epoch("2026-04-01T08:00")
        val database = createDailyRoutine(start)
        val generated =
            RoutinifyEngine.generateOccurrences(database, start, start + DAY, at = start)
        val firstOccurrence = generated.occurrences.minBy { it.scheduledAtEpochMillis }
        val oldVersion = firstOccurrence.routineVersionId
        val doneSubtask = firstOccurrence.subtasks.single().id
        val marked = RoutinifyEngine.markSubtask(
            generated,
            firstOccurrence.id,
            doneSubtask,
            SubtaskStatus.DONE,
            isOccurrence = true
        )
        val completed = RoutinifyEngine.completeOccurrence(
            marked,
            firstOccurrence.id,
            firstOccurrence.scheduledAtEpochMillis
        )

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

        assertEquals(
            oldVersion,
            edited.occurrences.first { it.id == firstOccurrence.id }.routineVersionId
        )
        assertEquals(oldVersion, edited.completionRecords.single().versionId)
    }

    @Test
    fun completedTaskVersionRecordIsImmutableAfterTaskEdit() {
        val scheduled = epoch("2026-04-05T10:00")
        val created = RoutinifyEngine.createTask(
            database = RoutinifyDatabase(),
            name = "pay bills",
            description = "initial",
            scheduledAtEpochMillis = scheduled,
            subtasks = emptyList(),
            deadlinePolicy = DeadlinePolicy(),
            notificationPolicy = NotificationPolicy(enabled = false),
            createdAtEpochMillis = scheduled - DAY,
        )
        val completed = RoutinifyEngine.completeTask(created, created.tasks.single().id, scheduled)
        val completionVersion = completed.completionRecords.single().versionId

        val edited = RoutinifyEngine.editTask(
            database = completed,
            taskId = completed.tasks.single().id,
            name = "pay utilities",
            description = "edited",
            scheduledAtEpochMillis = scheduled,
            subtasks = emptyList(),
            deadlinePolicy = DeadlinePolicy(),
            notificationPolicy = NotificationPolicy(enabled = false),
            editedAtEpochMillis = scheduled + DAY,
        )

        assertEquals(2, edited.taskVersions.size)
        assertEquals(completionVersion, edited.completionRecords.single().versionId)
        assertNotEquals(completionVersion, edited.tasks.single().activeVersionId)
    }

    @Test
    fun completingAlreadyCompletedTaskIsRejectedUntilReopened() {
        val scheduled = epoch("2026-04-05T10:00")
        val created = RoutinifyEngine.createTask(
            database = RoutinifyDatabase(),
            name = "call",
            description = "",
            scheduledAtEpochMillis = scheduled,
            subtasks = emptyList(),
            deadlinePolicy = DeadlinePolicy(),
            notificationPolicy = NotificationPolicy(enabled = false),
            createdAtEpochMillis = scheduled - DAY,
        )
        val completed = RoutinifyEngine.completeTask(created, created.tasks.single().id, scheduled)

        assertThrows(IllegalArgumentException::class.java) {
            RoutinifyEngine.completeTask(completed, completed.tasks.single().id, scheduled + 1)
        }

        val reopened =
            RoutinifyEngine.reopenTask(completed, completed.tasks.single().id, scheduled + 2)
        val completedAgain =
            RoutinifyEngine.completeTask(reopened, reopened.tasks.single().id, scheduled + 3)

        assertEquals(2, completedAgain.completionRecords.size)
        assertTrue(completedAgain.journalRecords.any { it.eventType == "item reopened" })
    }

    @Test
    fun missingSubtaskIdDoesNotCreateFalseJournalEntry() {
        val scheduled = epoch("2026-04-05T10:00")
        val created = RoutinifyEngine.createTask(
            database = RoutinifyDatabase(),
            name = "clean",
            description = "",
            scheduledAtEpochMillis = scheduled,
            subtasks = RoutinifyEngine.buildSubtasks(listOf("desk")),
            deadlinePolicy = DeadlinePolicy(),
            notificationPolicy = NotificationPolicy(enabled = false),
            createdAtEpochMillis = scheduled - DAY,
        )

        assertThrows(IllegalArgumentException::class.java) {
            RoutinifyEngine.markSubtask(
                created,
                created.tasks.single().id,
                "missing",
                SubtaskStatus.DONE,
                isOccurrence = false
            )
        }
    }

    @Test
    fun nestedRequiredSubtaskBlocksParentUntilResolved() {
        val scheduled = epoch("2026-04-05T10:00")
        val child = Subtask(id = "child", name = "child")
        val parent = Subtask(id = "parent", name = "parent", children = listOf(child))
        val created = RoutinifyEngine.createTask(
            database = RoutinifyDatabase(),
            name = "nested",
            description = "",
            scheduledAtEpochMillis = scheduled,
            subtasks = listOf(parent.copy(status = SubtaskStatus.DONE)),
            deadlinePolicy = DeadlinePolicy(),
            notificationPolicy = NotificationPolicy(enabled = false),
            createdAtEpochMillis = scheduled - DAY,
        )

        assertThrows(IllegalArgumentException::class.java) {
            RoutinifyEngine.completeTask(created, created.tasks.single().id, scheduled)
        }

        val resolved = RoutinifyEngine.markSubtask(
            created,
            created.tasks.single().id,
            "child",
            SubtaskStatus.SKIPPED,
            isOccurrence = false
        )
        val completed =
            RoutinifyEngine.completeTask(resolved, resolved.tasks.single().id, scheduled)

        assertEquals(ItemStatus.DONE, completed.tasks.single().status)
    }

    @Test
    fun lateCompletionAfterMissedStatePreservesMissedTimestamp() {
        val scheduled = epoch("2026-04-05T10:00")
        val created = RoutinifyEngine.createTask(
            database = RoutinifyDatabase(),
            name = "deadline",
            description = "",
            scheduledAtEpochMillis = scheduled,
            subtasks = emptyList(),
            deadlinePolicy = DeadlinePolicy(
                DeadlineMode.RELATIVE_AFTER_SCHEDULED,
                relativeMinutes = 10
            ),
            notificationPolicy = NotificationPolicy(enabled = false),
            createdAtEpochMillis = scheduled - DAY,
        )
        val missedAt = scheduled + 11 * 60_000
        val missed = RoutinifyEngine.markMissedDueItems(created, missedAt)
        val completed = RoutinifyEngine.completeTask(missed, missed.tasks.single().id, missedAt + 1)

        assertEquals(ItemStatus.DONE_LATE, completed.tasks.single().status)
        assertEquals(missedAt, completed.completionRecords.single().missedAtEpochMillis)
    }

    @Test
    fun invalidDeadlineValuesAreRejected() {
        val scheduled = epoch("2026-04-05T10:00")

        assertThrows(IllegalArgumentException::class.java) {
            RoutinifyEngine.createTask(
                database = RoutinifyDatabase(),
                name = "bad exact",
                description = "",
                scheduledAtEpochMillis = scheduled,
                subtasks = emptyList(),
                deadlinePolicy = DeadlinePolicy(
                    DeadlineMode.EXACT_DATE_TIME,
                    exactAtEpochMillis = scheduled - 1
                ),
                notificationPolicy = NotificationPolicy(enabled = false),
                createdAtEpochMillis = scheduled - DAY,
            )
        }

        assertThrows(IllegalArgumentException::class.java) {
            RoutinifyEngine.createTask(
                database = RoutinifyDatabase(),
                name = "bad relative",
                description = "",
                scheduledAtEpochMillis = scheduled,
                subtasks = emptyList(),
                deadlinePolicy = DeadlinePolicy(
                    DeadlineMode.RELATIVE_AFTER_SCHEDULED,
                    relativeMinutes = -1
                ),
                notificationPolicy = NotificationPolicy(enabled = false),
                createdAtEpochMillis = scheduled - DAY,
            )
        }
    }

    @Test
    fun backupValidationRejectsBrokenOccurrenceVersionReferences() {
        val start = epoch("2026-04-01T08:00")
        val database = createDailyRoutine(start)
        val generated = RoutinifyEngine.generateOccurrences(database, start, start, at = start)
        val broken = generated.copy(
            occurrences = listOf(
                generated.occurrences.single().copy(routineVersionId = "missing-version")
            ),
        )

        assertThrows(IllegalArgumentException::class.java) {
            RoutinifyEngine.validateBackup(broken)
        }
    }

    @Test
    fun backupValidationAcceptsHealthyDatabaseWithCompletions() {
        val scheduled = epoch("2026-04-05T10:00")
        val created = RoutinifyEngine.createTask(
            database = RoutinifyDatabase(),
            name = "healthy",
            description = "",
            scheduledAtEpochMillis = scheduled,
            subtasks = emptyList(),
            deadlinePolicy = DeadlinePolicy(),
            notificationPolicy = NotificationPolicy(enabled = false),
            createdAtEpochMillis = scheduled - DAY,
        )
        val completed = RoutinifyEngine.completeTask(created, created.tasks.single().id, scheduled)

        RoutinifyEngine.validateBackup(completed)
    }

    @Test
    fun statusCorrectionCreatesAuditEntryAndRecalculatesStats() {
        val scheduled = epoch("2026-04-05T10:00")
        val created = RoutinifyEngine.createTask(
            database = RoutinifyDatabase(),
            name = "correct me",
            description = "",
            scheduledAtEpochMillis = scheduled,
            subtasks = emptyList(),
            deadlinePolicy = DeadlinePolicy(),
            notificationPolicy = NotificationPolicy(enabled = false),
            createdAtEpochMillis = scheduled - DAY,
        )
        val completed = RoutinifyEngine.completeTask(created, created.tasks.single().id, scheduled)
        val corrected = RoutinifyEngine.statusCorrection(
            database = completed,
            completionRecordId = completed.completionRecords.single().id,
            newStatus = ItemStatus.DISMISSED,
            reason = "accidental tap",
            at = scheduled + 1,
        )
        val stats = RoutinifyEngine.statistics(corrected, zone)

        assertEquals(0, stats.totalCompleted)
        assertTrue(corrected.journalRecords.any {
            it.eventType == "status correction" && it.message.contains(
                "accidental tap"
            )
        })
    }

    private fun createDailyRoutine(start: Long): RoutinifyDatabase = createRoutine(
        start = start,
        recurrenceRule = RecurrenceRule(RecurrenceFrequency.DAILY),
    )

    private fun createRoutine(
        start: Long,
        recurrenceRule: RecurrenceRule,
    ): RoutinifyDatabase = RoutinifyEngine.createRoutine(
        database = RoutinifyDatabase(),
        name = "daily",
        description = "",
        recurrenceRule = recurrenceRule,
        startAtEpochMillis = start,
        subtasks = RoutinifyEngine.buildSubtasks(listOf("step")),
        deadlinePolicy = DeadlinePolicy(),
        notificationPolicy = NotificationPolicy(enabled = false),
        createdAtEpochMillis = start - DAY,
    )

    private fun epoch(value: String): Long =
        LocalDateTime.parse(value).atZone(zone).toInstant().toEpochMilli()

    private companion object {
        const val DAY: Long = 24L * 60L * 60L * 1000L
    }
}
