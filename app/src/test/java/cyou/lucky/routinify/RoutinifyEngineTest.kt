package cyou.lucky.routinify

import cyou.lucky.routinify.domain.DeadlineMode
import cyou.lucky.routinify.domain.DeadlinePolicy
import cyou.lucky.routinify.domain.ItemStatus
import cyou.lucky.routinify.domain.NotificationPolicy
import cyou.lucky.routinify.domain.RecurrenceFrequency
import cyou.lucky.routinify.domain.RecurrenceRule
import cyou.lucky.routinify.domain.RoutinifyDatabase
import cyou.lucky.routinify.domain.RoutinifyEngine
import cyou.lucky.routinify.domain.SubtaskStatus
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.TimeZone

class RoutinifyEngineTest {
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
    fun deadlineTransition_marksPendingItemMissedAfterDeadline() {
        val scheduled = epoch("2026-04-03T19:00")
        val database = RoutinifyEngine.createTask(
            database = RoutinifyDatabase(),
            name = "meetup",
            description = "friend",
            scheduledAtEpochMillis = scheduled,
            subtasks = emptyList(),
            deadlinePolicy = DeadlinePolicy(
                DeadlineMode.RELATIVE_AFTER_SCHEDULED,
                relativeMinutes = 30
            ),
            notificationPolicy = NotificationPolicy(enabled = false),
            createdAtEpochMillis = scheduled - 10_000,
        )

        val updated = RoutinifyEngine.markMissedDueItems(database, scheduled + 31 * 60_000)

        assertEquals(ItemStatus.MISSED, updated.tasks.single().status)
        assertTrue(updated.journalRecords.any { it.eventType == "item marked missed" })
    }

    @Test
    fun doneLateBehavior_recordsLateCompletionAfterDeadline() {
        val scheduled = epoch("2026-04-03T19:00")
        val database = RoutinifyEngine.createTask(
            database = RoutinifyDatabase(),
            name = "meetup",
            description = "friend",
            scheduledAtEpochMillis = scheduled,
            subtasks = emptyList(),
            deadlinePolicy = DeadlinePolicy(
                DeadlineMode.RELATIVE_AFTER_SCHEDULED,
                relativeMinutes = 10
            ),
            notificationPolicy = NotificationPolicy(enabled = false),
            createdAtEpochMillis = scheduled - 10_000,
        )

        val completed = RoutinifyEngine.completeTask(
            database,
            database.tasks.single().id,
            scheduled + 11 * 60_000
        )

        assertEquals(ItemStatus.DONE_LATE, completed.tasks.single().status)
        assertEquals(ItemStatus.DONE_LATE, completed.completionRecords.single().status)
    }

    @Test
    fun parentItemCannotCompleteWhileRequiredSubtaskPending() {
        val scheduled = epoch("2026-04-03T19:00")
        val database = RoutinifyEngine.createTask(
            database = RoutinifyDatabase(),
            name = "laundry",
            description = "wash",
            scheduledAtEpochMillis = scheduled,
            subtasks = RoutinifyEngine.buildSubtasks(listOf("load clothes")),
            deadlinePolicy = DeadlinePolicy(),
            notificationPolicy = NotificationPolicy(enabled = false),
            createdAtEpochMillis = scheduled - 10_000,
        )

        assertThrows(IllegalArgumentException::class.java) {
            RoutinifyEngine.completeTask(database, database.tasks.single().id, scheduled)
        }
    }

    @Test
    fun subtaskStatusChangeCreatesJournalEntry() {
        val scheduled = epoch("2026-04-03T19:00")
        val database = RoutinifyEngine.createTask(
            database = RoutinifyDatabase(),
            name = "laundry",
            description = "wash",
            scheduledAtEpochMillis = scheduled,
            subtasks = RoutinifyEngine.buildSubtasks(listOf("load clothes")),
            deadlinePolicy = DeadlinePolicy(),
            notificationPolicy = NotificationPolicy(enabled = false),
            createdAtEpochMillis = scheduled - 10_000,
        )
        val task = database.tasks.single()
        val subtask = task.subtasks.single()

        val updated = RoutinifyEngine.markSubtask(
            database,
            task.id,
            subtask.id,
            SubtaskStatus.DONE,
            isOccurrence = false
        )

        assertEquals(SubtaskStatus.DONE, updated.tasks.single().subtasks.single().status)
        assertTrue(updated.journalRecords.any { it.eventType == "subtask marked done" })
    }

    @Test
    fun resolvingLastSubtaskAutoMarksTaskDonePartiallyWhenSkippedExists() {
        val scheduled = epoch("2026-04-03T19:00")
        val database = RoutinifyEngine.createTask(
            database = RoutinifyDatabase(),
            name = "travel prep",
            description = "",
            scheduledAtEpochMillis = scheduled,
            subtasks = RoutinifyEngine.buildSubtasks(listOf("pack", "print ticket")),
            deadlinePolicy = DeadlinePolicy(),
            notificationPolicy = NotificationPolicy(enabled = false),
            createdAtEpochMillis = scheduled - 10_000,
        )
        val task = database.tasks.single()
        val skipped = RoutinifyEngine.markSubtask(
            database = database,
            ownerId = task.id,
            subtaskId = task.subtasks.first().id,
            status = SubtaskStatus.SKIPPED,
            isOccurrence = false,
        )

        val resolved = RoutinifyEngine.markSubtask(
            database = skipped,
            ownerId = task.id,
            subtaskId = task.subtasks.last().id,
            status = SubtaskStatus.DONE,
            isOccurrence = false,
            at = scheduled,
        )

        assertEquals(ItemStatus.DONE_PARTIALLY, resolved.tasks.single().status)
        assertEquals(ItemStatus.DONE_PARTIALLY, resolved.completionRecords.single().status)
    }

    @Test
    fun dismissTaskCreatesDismissedCompletionRecord() {
        val scheduled = epoch("2026-04-03T19:00")
        val database = RoutinifyEngine.createTask(
            database = RoutinifyDatabase(),
            name = "meeting",
            description = "",
            scheduledAtEpochMillis = scheduled,
            subtasks = emptyList(),
            deadlinePolicy = DeadlinePolicy(),
            notificationPolicy = NotificationPolicy(enabled = false),
            createdAtEpochMillis = scheduled - 10_000,
        )

        val dismissed = RoutinifyEngine.dismissTask(database, database.tasks.single().id, scheduled)

        assertEquals(ItemStatus.DISMISSED, dismissed.tasks.single().status)
        assertEquals(ItemStatus.DISMISSED, dismissed.completionRecords.single().status)
    }

    @Test
    fun permanentDeleteErasesHistoryFreeTask() {
        val scheduled = epoch("2026-04-03T19:00")
        val database = RoutinifyEngine.createTask(
            database = RoutinifyDatabase(),
            name = "scratch",
            description = "",
            scheduledAtEpochMillis = scheduled,
            subtasks = emptyList(),
            deadlinePolicy = DeadlinePolicy(),
            notificationPolicy = NotificationPolicy(enabled = false),
            createdAtEpochMillis = scheduled - 10_000,
        )
        val task = database.tasks.single()

        val deleted = RoutinifyEngine.deleteTask(
            database = database,
            taskId = task.id,
            permanently = true,
            at = scheduled,
        )

        assertTrue(deleted.tasks.none { it.id == task.id })
        assertTrue(deleted.taskVersions.none { it.taskId == task.id })
        assertTrue(deleted.journalRecords.none { it.entityId == task.id })
    }

    @Test
    fun recurrenceGenerationCreatesSeparateOccurrenceReferencingCurrentVersion() {
        val start = epoch("2026-04-03T08:00")
        val database = RoutinifyEngine.createRoutine(
            database = RoutinifyDatabase(),
            name = "morning run",
            description = "run",
            recurrenceRule = RecurrenceRule(RecurrenceFrequency.DAILY),
            startAtEpochMillis = start,
            subtasks = RoutinifyEngine.buildSubtasks(listOf("shoes")),
            deadlinePolicy = DeadlinePolicy(),
            notificationPolicy = NotificationPolicy(enabled = false),
            createdAtEpochMillis = start - 10_000,
        )

        val generated = RoutinifyEngine.generateOccurrences(database, start, start + 2 * DAY)

        assertEquals(3, generated.occurrences.size)
        assertEquals(
            database.routines.single().activeVersionId,
            generated.occurrences.first().routineVersionId
        )
        assertTrue(generated.journalRecords.any { it.eventType == "occurrence generated" })
    }

    @Test
    fun weeklyRecurrenceGeneratesSelectedWeekdaysOnly() {
        val start = epoch("2026-04-06T07:00")
        val database = RoutinifyEngine.createRoutine(
            database = RoutinifyDatabase(),
            name = "gym",
            description = "strength",
            recurrenceRule = RecurrenceRule(
                frequency = RecurrenceFrequency.WEEKLY,
                daysOfWeek = listOf(1, 3, 5),
            ),
            startAtEpochMillis = start,
            subtasks = RoutinifyEngine.buildSubtasks(listOf("warm up")),
            deadlinePolicy = DeadlinePolicy(),
            notificationPolicy = NotificationPolicy(enabled = false),
            createdAtEpochMillis = start - 10_000,
        )

        val generated = RoutinifyEngine.generateOccurrences(
            database = database,
            fromEpochMillis = start,
            toEpochMillis = start + 6 * DAY,
            at = start,
        )

        assertEquals(
            listOf("2026-04-06", "2026-04-08", "2026-04-10"),
            generated.occurrences.map { dateOf(it.scheduledAtEpochMillis) },
        )
    }

    @Test
    fun monthlyRecurrenceClampsToLastValidDayForShortMonths() {
        val start = epoch("2026-01-31T09:00")
        val database = RoutinifyEngine.createRoutine(
            database = RoutinifyDatabase(),
            name = "billing",
            description = "close books",
            recurrenceRule = RecurrenceRule(
                frequency = RecurrenceFrequency.MONTHLY,
                dayOfMonth = 31,
            ),
            startAtEpochMillis = start,
            subtasks = RoutinifyEngine.buildSubtasks(listOf("review")),
            deadlinePolicy = DeadlinePolicy(),
            notificationPolicy = NotificationPolicy(enabled = false),
            createdAtEpochMillis = start - 10_000,
        )

        val generated = RoutinifyEngine.generateOccurrences(
            database = database,
            fromEpochMillis = start,
            toEpochMillis = epoch("2026-04-30T09:00"),
            at = start,
        )

        assertEquals(
            listOf("2026-01-31", "2026-02-28", "2026-03-31", "2026-04-30"),
            generated.occurrences.map { dateOf(it.scheduledAtEpochMillis) },
        )
    }

    @Test
    fun monthlyRecurrenceHandlesFebruaryFallbackDeterministically() {
        val start = epoch("2025-01-29T09:00")
        val database = RoutinifyEngine.createRoutine(
            database = RoutinifyDatabase(),
            name = "check-in",
            description = "monthly",
            recurrenceRule = RecurrenceRule(
                frequency = RecurrenceFrequency.MONTHLY,
                dayOfMonth = 29,
            ),
            startAtEpochMillis = start,
            subtasks = RoutinifyEngine.buildSubtasks(listOf("note")),
            deadlinePolicy = DeadlinePolicy(),
            notificationPolicy = NotificationPolicy(enabled = false),
            createdAtEpochMillis = start - 10_000,
        )

        val generated = RoutinifyEngine.generateOccurrences(
            database = database,
            fromEpochMillis = start,
            toEpochMillis = epoch("2025-03-29T09:00"),
            at = start,
        )

        assertEquals(
            listOf("2025-01-29", "2025-02-28", "2025-03-29"),
            generated.occurrences.map { dateOf(it.scheduledAtEpochMillis) },
        )
    }

    @Test
    fun recurrenceGenerationDoesNotDuplicateCustomScheduleOccurrences() {
        val start = epoch("2026-04-06T18:30")
        val database = RoutinifyEngine.createRoutine(
            database = RoutinifyDatabase(),
            name = "practice",
            description = "language",
            recurrenceRule = RecurrenceRule(
                frequency = RecurrenceFrequency.WEEKLY,
                daysOfWeek = listOf(2, 4),
            ),
            startAtEpochMillis = start,
            subtasks = RoutinifyEngine.buildSubtasks(listOf("review cards")),
            deadlinePolicy = DeadlinePolicy(),
            notificationPolicy = NotificationPolicy(enabled = false),
            createdAtEpochMillis = start - 10_000,
        )

        val firstPass = RoutinifyEngine.generateOccurrences(
            database = database,
            fromEpochMillis = start,
            toEpochMillis = start + 7 * DAY,
            at = start,
        )
        val secondPass = RoutinifyEngine.generateOccurrences(
            database = firstPass,
            fromEpochMillis = start,
            toEpochMillis = start + 7 * DAY,
            at = start,
        )

        assertEquals(firstPass.occurrences.size, secondPass.occurrences.size)
        assertEquals(
            secondPass.occurrences.size,
            secondPass.occurrences.map { it.scheduledAtEpochMillis }.distinct().size,
        )
    }

    @Test
    fun editingRoutineCreatesNewVersionWithoutMutatingOldOccurrenceReference() {
        val start = epoch("2026-04-03T08:00")
        val database = RoutinifyEngine.createRoutine(
            database = RoutinifyDatabase(),
            name = "morning run",
            description = "run",
            recurrenceRule = RecurrenceRule(RecurrenceFrequency.DAILY),
            startAtEpochMillis = start,
            subtasks = RoutinifyEngine.buildSubtasks(listOf("shoes")),
            deadlinePolicy = DeadlinePolicy(),
            notificationPolicy = NotificationPolicy(enabled = false),
            createdAtEpochMillis = start - 10_000,
        )
        val withOccurrence = RoutinifyEngine.generateOccurrences(database, start, start)
        val oldVersion = withOccurrence.occurrences.single().routineVersionId

        val edited = RoutinifyEngine.editRoutine(
            database = withOccurrence,
            routineId = withOccurrence.routines.single().id,
            name = "morning walk",
            description = "walk",
            recurrenceRule = RecurrenceRule(RecurrenceFrequency.DAILY),
            startAtEpochMillis = start,
            subtasks = RoutinifyEngine.buildSubtasks(listOf("shoes", "water")),
            deadlinePolicy = DeadlinePolicy(),
            notificationPolicy = NotificationPolicy(enabled = false),
            editedAtEpochMillis = start + DAY,
        )

        assertEquals(2, edited.routineVersions.size)
        assertEquals(oldVersion, edited.occurrences.single().routineVersionId)
    }

    @Test
    fun pausedRoutineDoesNotGenerateMissedRecordsByDefault() {
        val start = epoch("2026-04-03T08:00")
        val database = RoutinifyEngine.createRoutine(
            database = RoutinifyDatabase(),
            name = "morning run",
            description = "run",
            recurrenceRule = RecurrenceRule(RecurrenceFrequency.DAILY),
            startAtEpochMillis = start,
            subtasks = RoutinifyEngine.buildSubtasks(listOf("shoes")),
            deadlinePolicy = DeadlinePolicy(
                DeadlineMode.RELATIVE_AFTER_SCHEDULED,
                relativeMinutes = 30
            ),
            notificationPolicy = NotificationPolicy(enabled = false),
            createdAtEpochMillis = start - 10_000,
        )
        val paused = RoutinifyEngine.pauseRoutines(
            database,
            listOf(database.routines.single().id),
            start,
            start + DAY,
            "trip",
            start
        )
        val generated = RoutinifyEngine.generateOccurrences(paused, start, start + DAY)

        assertEquals(0, generated.occurrences.size)
        assertEquals(1, generated.pausePeriods.size)
    }

    @Test
    fun statisticsReflectCompletionAndLateRecords() {
        val scheduled = epoch("2026-04-03T19:00")
        val database = RoutinifyEngine.createTask(
            database = RoutinifyDatabase(),
            name = "meetup",
            description = "friend",
            scheduledAtEpochMillis = scheduled,
            subtasks = emptyList(),
            deadlinePolicy = DeadlinePolicy(
                DeadlineMode.RELATIVE_AFTER_SCHEDULED,
                relativeMinutes = 10
            ),
            notificationPolicy = NotificationPolicy(enabled = false),
            createdAtEpochMillis = scheduled - 10_000,
        )
        val completed = RoutinifyEngine.completeTask(
            database,
            database.tasks.single().id,
            scheduled + 11 * 60_000
        )

        val stats = RoutinifyEngine.statistics(completed)

        assertEquals(1, stats.totalCompleted)
        assertEquals(1, stats.doneLate)
        assertEquals(100, stats.successRate.toInt())
    }

    @Test
    fun quietHoursHandlesRangesAcrossMidnight() {
        val policy =
            NotificationPolicy(quietHoursEnabled = true, quietStartHour = 22, quietEndHour = 7)
        val lateNight = epoch("2026-04-03T23:00")
        val noon = epoch("2026-04-03T12:00")

        assertTrue(RoutinifyEngine.isQuietNow(policy, lateNight, zone))
        assertEquals(false, RoutinifyEngine.isQuietNow(policy, noon, zone))
    }

    @Test
    fun batteryOptimizationMappingUsesSafeFallbacks() {
        assertEquals(
            cyou.lucky.routinify.domain.BatteryOptimizationCard.GREEN,
            RoutinifyEngine.mapBatteryOptimization(true, false)
        )
        assertEquals(
            cyou.lucky.routinify.domain.BatteryOptimizationCard.RED,
            RoutinifyEngine.mapBatteryOptimization(false, true)
        )
        assertEquals(
            cyou.lucky.routinify.domain.BatteryOptimizationCard.YELLOW,
            RoutinifyEngine.mapBatteryOptimization(null, false)
        )
    }

    @Test
    fun backupValidationRejectsBrokenReferences() {
        val broken = RoutinifyDatabase(
            taskVersions = listOf(
                cyou.lucky.routinify.domain.TaskVersion(
                    id = "v1",
                    parentVersionId = null,
                    taskId = "missing",
                    versionNumber = 1,
                    snapshot = cyou.lucky.routinify.domain.TaskSnapshot(
                        name = "x",
                        description = "",
                        scheduledAtEpochMillis = 1L,
                        subtasks = emptyList(),
                        deadlinePolicy = DeadlinePolicy(),
                        notificationPolicy = NotificationPolicy(),
                        status = ItemStatus.PENDING,
                    ),
                    createdAtEpochMillis = 1L,
                ),
            ),
        )

        assertThrows(IllegalArgumentException::class.java) { RoutinifyEngine.validateBackup(broken) }
    }

    private fun epoch(value: String): Long =
        LocalDateTime.parse(value).atZone(zone).toInstant().toEpochMilli()

    private fun dateOf(epochMillis: Long): String =
        Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate().toString()

    private companion object {
        const val DAY: Long = 24L * 60L * 60L * 1000L
    }
}
