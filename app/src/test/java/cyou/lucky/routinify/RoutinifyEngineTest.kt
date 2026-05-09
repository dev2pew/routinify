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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class RoutinifyEngineTest {
    private val zone: ZoneId = ZoneId.systemDefault()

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

    private companion object {
        const val DAY: Long = 24L * 60L * 60L * 1000L
    }
}
