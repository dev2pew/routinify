package cyou.lucky.routinify.ui

import cyou.lucky.routinify.domain.ItemStatus
import cyou.lucky.routinify.domain.RoutineOccurrence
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

    private fun occurrence(
        id: String,
        scheduledAt: String,
        status: ItemStatus = ItemStatus.PENDING,
    ): RoutineOccurrence = RoutineOccurrence(
        id = id,
        routineId = "routine-1",
        routineVersionId = "version-1",
        scheduledAtEpochMillis = epoch(scheduledAt),
        status = status,
        subtasks = emptyList(),
        createdAtEpochMillis = epoch(scheduledAt),
    )

    private fun epoch(value: String): Long =
        ZonedDateTime.parse(value).withZoneSameInstant(zoneId).toInstant().toEpochMilli()
}
