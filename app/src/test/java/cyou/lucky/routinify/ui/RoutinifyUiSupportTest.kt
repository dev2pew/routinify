package cyou.lucky.routinify.ui

import cyou.lucky.routinify.domain.ItemStatus
import cyou.lucky.routinify.domain.JournalEntry
import cyou.lucky.routinify.domain.NotificationPolicy
import cyou.lucky.routinify.domain.RecurrenceRule
import cyou.lucky.routinify.domain.RoutineSnapshot
import cyou.lucky.routinify.domain.RoutineVersion
import cyou.lucky.routinify.domain.RoutineDefinition
import cyou.lucky.routinify.domain.RoutineOccurrence
import cyou.lucky.routinify.domain.StatisticsSection
import cyou.lucky.routinify.domain.TaskSnapshot
import cyou.lucky.routinify.domain.TaskVersion
import cyou.lucky.routinify.domain.TaskDefinition
import cyou.lucky.routinify.domain.DeadlinePolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class RoutinifyUiSupportTest {
    private val zoneId: ZoneId = ZoneId.of("UTC")

    @Test
    fun historyAnchorPrefersTodayThenFutureThenLatestPast() {
        val now = epoch("2026-05-09T12:00:00Z")
        val ordered = listOf(
            occurrence("past-1", "2026-05-07T09:00:00Z"),
            occurrence("past-2", "2026-05-08T09:00:00Z"),
            occurrence("today", "2026-05-09T18:00:00Z"),
            occurrence("future", "2026-05-10T09:00:00Z"),
        )

        assertEquals(
            2,
            resolveHistoryAnchorIndex(ordered, now = now, zoneId = zoneId),
        )
        assertEquals(
            2,
            resolveHistoryAnchorIndex(
                ordered.filterNot { it.id == "today" },
                now = now,
                zoneId = zoneId,
            ),
        )
        assertEquals(
            1,
            resolveHistoryAnchorIndex(
                ordered.take(2),
                now = now,
                zoneId = zoneId,
            ),
        )
    }

    @Test
    fun currentOccurrencePrefersActionableTodayThenUpcomingPending() {
        val now = epoch("2026-05-09T12:00:00Z")
        val occurrences = listOf(
            occurrence("future", "2026-05-11T08:00:00Z"),
            occurrence("today-missed", "2026-05-09T08:00:00Z", status = ItemStatus.MISSED),
            occurrence("today-done", "2026-05-09T09:00:00Z", status = ItemStatus.DONE),
        )

        assertEquals(
            "today-missed",
            selectCurrentRoutineOccurrence(occurrences, now = now, zoneId = zoneId)?.id,
        )
        assertEquals(
            "future",
            selectCurrentRoutineOccurrence(
                occurrences.filterNot { it.id == "today-missed" },
                now = now,
                zoneId = zoneId,
            )?.id,
        )
        assertNull(
            selectCurrentRoutineOccurrence(
                occurrences.map { it.copy(status = ItemStatus.DONE) },
                now = now,
                zoneId = zoneId,
            ),
        )
    }

    @Test
    fun splitTasksForDefaultViewGroupsActiveAndTerminalTasks() {
        val now = epoch("2026-05-09T12:00:00Z")
        val sections = splitTasksForDefaultView(
            tasks = listOf(
                task("yesterday", "2026-05-08T09:00:00Z"),
                task("today-early", "2026-05-09T08:00:00Z"),
                task("today-late", "2026-05-09T18:00:00Z"),
                task("done", "2026-05-09T11:00:00Z", status = ItemStatus.DONE_PARTIALLY),
                task("dismissed", "2026-05-09T12:00:00Z", status = ItemStatus.DISMISSED),
                task("deleted", "2026-05-09T10:00:00Z", status = ItemStatus.DELETED),
                task("tomorrow", "2026-05-10T09:00:00Z"),
            ),
            now = now,
            zoneId = zoneId,
        )

        assertEquals(listOf("yesterday", "today-early", "today-late"), sections.today.map { it.id })
        assertEquals(listOf("tomorrow"), sections.upcoming.map { it.id })
        assertEquals(listOf("done"), sections.completed.map { it.id })
        assertEquals(listOf("dismissed"), sections.dismissed.map { it.id })
        assertEquals(listOf("deleted"), sections.archived.map { it.id })
    }

    @Test
    fun splitRoutinesForDefaultViewGroupsTodayFutureAndFrozenRoutines() {
        val now = epoch("2026-05-09T12:00:00Z")
        val todayRoutine = routine("today", "2026-05-01T07:00:00Z")
        val futureRoutine = routine("future", "2026-05-01T08:00:00Z")
        val quietRoutine = routine("quiet", "2026-05-11T09:00:00Z", paused = true)
        val completedRoutine = routine("completed", "2026-05-01T10:00:00Z")

        val sections = splitRoutinesForDefaultView(
            routines = listOf(futureRoutine, quietRoutine, todayRoutine, completedRoutine),
            occurrencesByRoutineId = mapOf(
                todayRoutine.id to listOf(
                    occurrence(
                        id = "today-occurrence",
                        scheduledAt = "2026-05-09T18:00:00Z",
                        routineId = todayRoutine.id,
                    ),
                ),
                futureRoutine.id to listOf(
                    occurrence(
                        id = "future-occurrence",
                        scheduledAt = "2026-05-10T08:00:00Z",
                        routineId = futureRoutine.id,
                    ),
                ),
                completedRoutine.id to listOf(
                    occurrence(
                        id = "completed-occurrence",
                        scheduledAt = "2026-05-08T08:00:00Z",
                        routineId = completedRoutine.id,
                        status = ItemStatus.DONE,
                    ),
                ),
            ),
            now = now,
            zoneId = zoneId,
        )

        assertEquals(listOf("today"), sections.today.map { it.routine.id })
        assertEquals(listOf("future"), sections.upcoming.map { it.routine.id })
        assertEquals(listOf("completed"), sections.completed.map { it.routine.id })
        assertEquals(listOf("quiet"), sections.frozen.map { it.routine.id })
    }

    @Test
    fun dndActionResolutionPrefersZenModeThenConditionProvider() {
        assertEquals(
            android.provider.Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS,
            resolveDndSettingsAction(
                setOf(
                    android.provider.Settings.ACTION_CONDITION_PROVIDER_SETTINGS,
                    android.provider.Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS,
                ),
            ),
        )
        assertEquals(
            android.provider.Settings.ACTION_CONDITION_PROVIDER_SETTINGS,
            resolveDndSettingsAction(
                setOf(android.provider.Settings.ACTION_CONDITION_PROVIDER_SETTINGS),
            ),
        )
        assertNull(resolveDndSettingsAction(emptySet()))
    }

    @Test
    fun statisticsUiMappingsHandleEmptyAndSparseHistory() {
        assertTrue(mapCompletionHistoryPoints(emptyMap()).isEmpty())
        assertTrue(mapStatusDistributionSegments(emptyMap()).isEmpty())

        val points = mapCompletionHistoryPoints(
            mapOf(
                "2026-05-01" to 1,
                "2026-05-03" to 4,
                "broken" to 99,
            ),
        )
        assertEquals(2, points.size)
        assertEquals("2026-05-01", points.first().date.toString())

        val heatmap = buildMonthlyHeatmapCells(points, resolveHeatmapMonth(points))
        assertEquals(31, heatmap.size)
        assertEquals(4, heatmap.single { it.date.dayOfMonth == 3 }.count)

        val segments = mapStatusDistributionSegments(
            mapOf(
                ItemStatus.DONE to 3,
                ItemStatus.MISSED to 1,
                ItemStatus.PENDING to 0,
            ),
        )
        assertEquals(2, segments.size)
        assertEquals(1f, segments.sumOf { it.fraction.toDouble() }.toFloat(), 0.001f)
    }

    @Test
    fun statisticsAccordionDefaultsKeepAuditSectionsCollapsed() {
        assertEquals(
            listOf(
                StatisticsSection.VISUAL_STATISTICS,
                StatisticsSection.DETAILED_STATISTICS,
                StatisticsSection.COMPLETION_HISTORY,
            ),
            defaultExpandedStatisticsSections,
        )
    }

    @Test
    fun journalAndVersionFiltersMatchStructuredQueries() {
        val journalEntries = listOf(
            JournalEntry(
                id = "journal-1",
                createdAtEpochMillis = epoch("2026-05-09T09:00:00Z"),
                eventType = "task edited",
                message = "Laundry renamed",
                entityId = "task-laundry",
                metadata = "wash-room",
            ),
            JournalEntry(
                id = "journal-2",
                createdAtEpochMillis = epoch("2026-05-09T10:00:00Z"),
                eventType = "routine frozen",
                message = "Morning run frozen",
                occurrenceId = "occ-2",
            ),
        )
        val taskVersions = listOf(
            taskVersion(
                id = "task-version-1",
                taskId = "task-laundry",
                name = "Laundry",
                changeReason = "renamed",
            ),
            taskVersion(
                id = "task-version-2",
                taskId = "task-dishes",
                name = "Dishes",
                changeReason = "created",
            ),
        )
        val routineVersions = listOf(
            routineVersion(
                id = "routine-version-1",
                routineId = "routine-run",
                name = "Morning run",
                changeReason = "freeze",
            ),
            routineVersion(
                id = "routine-version-2",
                routineId = "routine-read",
                name = "Read",
                changeReason = "created",
            ),
        )

        assertEquals(
            listOf("journal-1"),
            filterJournalEntries(journalEntries, "wash-room").map { it.id },
        )
        assertEquals(
            listOf("journal-2"),
            filterJournalEntries(journalEntries, "occ-2").map { it.id },
        )
        assertEquals(
            listOf("task-version-1"),
            filterTaskVersions(taskVersions, "renamed").map { it.id },
        )
        assertEquals(
            listOf("routine-version-1"),
            filterRoutineVersions(routineVersions, "morning").map { it.id },
        )
    }

    private fun occurrence(
        id: String,
        scheduledAt: String,
        routineId: String = "routine-1",
        status: ItemStatus = ItemStatus.PENDING,
    ): RoutineOccurrence = RoutineOccurrence(
        id = id,
        routineId = routineId,
        routineVersionId = "version-1",
        scheduledAtEpochMillis = epoch(scheduledAt),
        status = status,
        subtasks = emptyList(),
        createdAtEpochMillis = epoch(scheduledAt),
    )

    private fun task(
        id: String,
        scheduledAt: String,
        status: ItemStatus = ItemStatus.PENDING,
    ): TaskDefinition = TaskDefinition(
        id = id,
        activeVersionId = "task-version-$id",
        name = id,
        scheduledAtEpochMillis = epoch(scheduledAt),
        status = status,
        createdAtEpochMillis = epoch(scheduledAt),
        updatedAtEpochMillis = epoch(scheduledAt),
    )

    private fun routine(
        id: String,
        startAt: String,
        paused: Boolean = false,
    ): RoutineDefinition = RoutineDefinition(
        id = id,
        activeVersionId = "routine-version-$id",
        name = id,
        recurrenceRule = RecurrenceRule(),
        startAtEpochMillis = epoch(startAt),
        subtasks = emptyList(),
        paused = paused,
        createdAtEpochMillis = epoch(startAt),
        updatedAtEpochMillis = epoch(startAt),
    )

    private fun epoch(value: String): Long =
        ZonedDateTime.parse(value).withZoneSameInstant(zoneId).toInstant().toEpochMilli()

    private fun taskVersion(
        id: String,
        taskId: String,
        name: String,
        changeReason: String,
    ): TaskVersion = TaskVersion(
        id = id,
        parentVersionId = null,
        taskId = taskId,
        versionNumber = 1,
        snapshot = TaskSnapshot(
            name = name,
            description = "",
            scheduledAtEpochMillis = epoch("2026-05-09T08:00:00Z"),
            subtasks = emptyList(),
            deadlinePolicy = DeadlinePolicy(),
            notificationPolicy = NotificationPolicy(enabled = false),
            status = ItemStatus.PENDING,
        ),
        createdAtEpochMillis = epoch("2026-05-09T08:00:00Z"),
        changeReason = changeReason,
    )

    private fun routineVersion(
        id: String,
        routineId: String,
        name: String,
        changeReason: String,
    ): RoutineVersion = RoutineVersion(
        id = id,
        parentVersionId = null,
        routineId = routineId,
        versionNumber = 1,
        snapshot = RoutineSnapshot(
            name = name,
            description = "",
            recurrenceRule = RecurrenceRule(),
            startAtEpochMillis = epoch("2026-05-09T08:00:00Z"),
            subtasks = emptyList(),
            deadlinePolicy = DeadlinePolicy(),
            notificationPolicy = NotificationPolicy(enabled = false),
            status = ItemStatus.PENDING,
            paused = false,
        ),
        createdAtEpochMillis = epoch("2026-05-09T08:00:00Z"),
        changeReason = changeReason,
    )
}
