package cyou.lucky.routinify.ui

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.annotation.StringRes
import cyou.lucky.routinify.R
import cyou.lucky.routinify.domain.ItemStatus
import cyou.lucky.routinify.domain.JournalEntry
import cyou.lucky.routinify.domain.RoutineDefinition
import cyou.lucky.routinify.domain.RoutineOccurrence
import cyou.lucky.routinify.domain.RoutineVersion
import cyou.lucky.routinify.domain.StatisticsSection
import cyou.lucky.routinify.domain.TaskDefinition
import cyou.lucky.routinify.domain.TaskVersion
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

internal enum class HistorySortOrder {
    ASCENDING,
    DESCENDING,
}

internal data class CompletionHistoryPoint(
    val date: LocalDate,
    val count: Int,
)

internal data class CompletionHeatmapCell(
    val date: LocalDate,
    val count: Int,
)

internal data class StatusDistributionSegment(
    val status: ItemStatus,
    val count: Int,
    val fraction: Float,
)

internal data class DefaultTaskSections(
    val today: List<TaskDefinition>,
    val upcoming: List<TaskDefinition>,
    val completed: List<TaskDefinition>,
    val dismissed: List<TaskDefinition>,
    val archived: List<TaskDefinition>,
)

internal data class RoutineListEntry(
    val routine: RoutineDefinition,
    val currentOccurrence: RoutineOccurrence?,
)

internal data class DefaultRoutineSections(
    val today: List<RoutineListEntry>,
    val upcoming: List<RoutineListEntry>,
    val completed: List<RoutineListEntry>,
    val dismissed: List<RoutineListEntry>,
    val frozen: List<RoutineListEntry>,
    val archived: List<RoutineListEntry>,
)

private val dndSettingsActionOrder = listOf(
    Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS,
    Settings.ACTION_CONDITION_PROVIDER_SETTINGS,
)

internal val defaultExpandedStatisticsSections: List<StatisticsSection> = listOf(
    StatisticsSection.VISUAL_STATISTICS,
    StatisticsSection.DETAILED_STATISTICS,
    StatisticsSection.COMPLETION_HISTORY,
)

internal fun sortOccurrences(
    occurrences: List<RoutineOccurrence>,
    sortOrder: HistorySortOrder,
): List<RoutineOccurrence> = when (sortOrder) {
    HistorySortOrder.ASCENDING -> occurrences.sortedBy { it.scheduledAtEpochMillis }
    HistorySortOrder.DESCENDING -> occurrences.sortedByDescending { it.scheduledAtEpochMillis }
}

internal fun resolveHistoryAnchorIndex(
    orderedOccurrences: List<RoutineOccurrence>,
    now: Long = System.currentTimeMillis(),
    zoneId: ZoneId = ZoneId.systemDefault(),
): Int {
    if (orderedOccurrences.isEmpty()) return 0
    val today = Instant.ofEpochMilli(now).atZone(zoneId).toLocalDate()
    val todayIndex = orderedOccurrences.indexOfFirst {
        it.scheduledAtEpochMillis.toLocalDate(zoneId) == today
    }
    if (todayIndex >= 0) return todayIndex
    val nearestFuture = orderedOccurrences
        .filter { it.scheduledAtEpochMillis > now }
        .minByOrNull { it.scheduledAtEpochMillis }
    if (nearestFuture != null) {
        return orderedOccurrences.indexOfFirst { it.id == nearestFuture.id }
    }
    val latestPast = orderedOccurrences
        .filter { it.scheduledAtEpochMillis <= now }
        .maxByOrNull { it.scheduledAtEpochMillis }
        ?: return 0
    return orderedOccurrences.indexOfFirst { it.id == latestPast.id }
}

internal fun selectCurrentRoutineOccurrence(
    occurrences: List<RoutineOccurrence>,
    now: Long = System.currentTimeMillis(),
    zoneId: ZoneId = ZoneId.systemDefault(),
): RoutineOccurrence? {
    val today = Instant.ofEpochMilli(now).atZone(zoneId).toLocalDate()
    val actionableToday = occurrences
        .filter {
            (it.status == ItemStatus.PENDING || it.status == ItemStatus.MISSED) &&
                    it.scheduledAtEpochMillis.toLocalDate(zoneId) == today
        }
        .minByOrNull { it.scheduledAtEpochMillis }
    if (actionableToday != null) return actionableToday
    return occurrences
        .filter {
            it.status == ItemStatus.PENDING &&
                    it.scheduledAtEpochMillis > now
        }
        .minByOrNull { it.scheduledAtEpochMillis }
}

internal fun splitTasksForDefaultView(
    tasks: List<TaskDefinition>,
    now: Long = System.currentTimeMillis(),
    zoneId: ZoneId = ZoneId.systemDefault(),
): DefaultTaskSections {
    val today = Instant.ofEpochMilli(now).atZone(zoneId).toLocalDate()
    val visibleTasks = tasks
        .sortedBy { it.scheduledAtEpochMillis }
    val activeToday = visibleTasks.filter { task ->
        task.status in listOf(ItemStatus.PENDING, ItemStatus.MISSED) &&
                task.scheduledAtEpochMillis.toLocalDate(zoneId) <= today
    }
    val upcoming = visibleTasks.filter { task ->
        task.status == ItemStatus.PENDING &&
                task.scheduledAtEpochMillis.toLocalDate(zoneId).isAfter(today)
    }
    val completed = visibleTasks.filter { task ->
        task.status in listOf(
            ItemStatus.DONE,
            ItemStatus.DONE_LATE,
            ItemStatus.DONE_PARTIALLY,
        )
    }
    val dismissed = visibleTasks.filter { it.status == ItemStatus.DISMISSED }
    val archived = visibleTasks.filter {
        it.status == ItemStatus.ARCHIVED || it.status == ItemStatus.DELETED
    }
    return DefaultTaskSections(
        today = activeToday,
        upcoming = upcoming,
        completed = completed,
        dismissed = dismissed,
        archived = archived,
    )
}

internal fun splitRoutinesForDefaultView(
    routines: List<RoutineDefinition>,
    occurrencesByRoutineId: Map<String, List<RoutineOccurrence>>,
    now: Long = System.currentTimeMillis(),
    zoneId: ZoneId = ZoneId.systemDefault(),
): DefaultRoutineSections {
    val today = Instant.ofEpochMilli(now).atZone(zoneId).toLocalDate()
    val sortedEntries = routines.map { routine ->
        RoutineListEntry(
            routine = routine,
            currentOccurrence = surfaceRoutineOccurrence(
                occurrences = occurrencesByRoutineId[routine.id].orEmpty(),
                now = now,
                zoneId = zoneId,
            ),
        )
    }.sortedBy { entry ->
        entry.currentOccurrence?.scheduledAtEpochMillis ?: entry.routine.startAtEpochMillis
    }
    val todayEntries = sortedEntries.filter { entry ->
        val occurrence = entry.currentOccurrence
        !entry.routine.paused &&
                entry.routine.status !in listOf(ItemStatus.ARCHIVED, ItemStatus.DELETED) &&
                occurrence?.status in listOf(ItemStatus.PENDING, ItemStatus.MISSED) &&
                occurrence?.scheduledAtEpochMillis?.toLocalDate(zoneId) == today
    }
    val upcomingEntries = sortedEntries.filter { entry ->
        val occurrence = entry.currentOccurrence
        !entry.routine.paused &&
                entry.routine.status !in listOf(ItemStatus.ARCHIVED, ItemStatus.DELETED) &&
                entry !in todayEntries &&
                (
                        occurrence == null ||
                                (occurrence.status == ItemStatus.PENDING &&
                                        occurrence.scheduledAtEpochMillis.toLocalDate(zoneId)
                                            .isAfter(today))
                        )
    }
    val completedEntries = sortedEntries.filter { entry ->
        entry.currentOccurrence?.status in listOf(
            ItemStatus.DONE,
            ItemStatus.DONE_LATE,
            ItemStatus.DONE_PARTIALLY,
        )
    }
    val dismissedEntries = sortedEntries.filter {
        it.currentOccurrence?.status == ItemStatus.DISMISSED
    }
    val frozenEntries = sortedEntries.filter { it.routine.paused }
    val archivedEntries = sortedEntries.filter {
        it.routine.status == ItemStatus.ARCHIVED || it.routine.status == ItemStatus.DELETED
    }
    return DefaultRoutineSections(
        today = todayEntries,
        upcoming = upcomingEntries,
        completed = completedEntries,
        dismissed = dismissedEntries,
        frozen = frozenEntries,
        archived = archivedEntries,
    )
}

internal fun resolveDndSettingsAction(availableActions: Set<String>): String? =
    dndSettingsActionOrder.firstOrNull(availableActions::contains)

internal fun buildDndSettingsIntent(context: Context): Intent? {
    val availableActions = dndSettingsActionOrder.filter { action ->
        Intent(action).resolveActivity(context.packageManager) != null
    }.toSet()
    val action = resolveDndSettingsAction(availableActions) ?: return null
    return Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}

internal fun openDndSettings(context: Context): Boolean {
    val intent = buildDndSettingsIntent(context) ?: return false
    return runCatching {
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}

internal fun mapCompletionHistoryPoints(
    history: Map<String, Int>,
): List<CompletionHistoryPoint> = history.entries
    .mapNotNull { (date, count) ->
        runCatching {
            CompletionHistoryPoint(LocalDate.parse(date), count)
        }.getOrNull()
    }
    .sortedBy { it.date }

internal fun mapStatusDistributionSegments(
    distribution: Map<ItemStatus, Int>,
): List<StatusDistributionSegment> {
    val filtered = distribution
        .filterValues { it > 0 }
        .toList()
    val total = filtered.sumOf { it.second }
    if (total == 0) return emptyList()
    return filtered.map { (status, count) ->
        StatusDistributionSegment(
            status = status,
            count = count,
            fraction = count.toFloat() / total.toFloat(),
        )
    }
}

internal fun resolveHeatmapMonth(
    points: List<CompletionHistoryPoint>,
    today: LocalDate = LocalDate.now(),
): YearMonth = points.lastOrNull()?.date?.let(YearMonth::from) ?: YearMonth.from(today)

internal fun buildMonthlyHeatmapCells(
    points: List<CompletionHistoryPoint>,
    month: YearMonth,
): List<CompletionHeatmapCell> {
    val countsByDate = points.associate { it.date to it.count }
    return (1..month.lengthOfMonth()).map { day ->
        val date = month.atDay(day)
        CompletionHeatmapCell(
            date = date,
            count = countsByDate[date] ?: 0,
        )
    }
}

internal fun filterJournalEntries(
    entries: List<JournalEntry>,
    query: String,
): List<JournalEntry> {
    val normalized = query.trim().lowercase()
    if (normalized.isEmpty()) return entries
    return entries.filter { entry ->
        listOf(
            entry.eventType,
            entry.message,
            entry.metadata,
            entry.entityId.orEmpty(),
            entry.versionId.orEmpty(),
            entry.occurrenceId.orEmpty(),
        ).any { candidate ->
            candidate.lowercase().contains(normalized)
        }
    }
}

internal fun filterTaskVersions(
    versions: List<TaskVersion>,
    query: String,
): List<TaskVersion> {
    val normalized = query.trim().lowercase()
    if (normalized.isEmpty()) return versions
    return versions.filter { version ->
        listOf(
            version.taskId,
            version.snapshot.name,
            version.changeReason.orEmpty(),
            version.versionNumber.toString(),
        ).any { candidate ->
            candidate.lowercase().contains(normalized)
        }
    }
}

internal fun filterRoutineVersions(
    versions: List<RoutineVersion>,
    query: String,
): List<RoutineVersion> {
    val normalized = query.trim().lowercase()
    if (normalized.isEmpty()) return versions
    return versions.filter { version ->
        listOf(
            version.routineId,
            version.snapshot.name,
            version.changeReason.orEmpty(),
            version.versionNumber.toString(),
        ).any { candidate ->
            candidate.lowercase().contains(normalized)
        }
    }
}

@StringRes
internal fun dayOfWeekLabelResId(dayValue: Int): Int = when (dayValue) {
    1 -> R.string.weekday_mon
    2 -> R.string.weekday_tue
    3 -> R.string.weekday_wed
    4 -> R.string.weekday_thu
    5 -> R.string.weekday_fri
    6 -> R.string.weekday_sat
    else -> R.string.weekday_sun
}

private fun Long.toLocalDate(zoneId: ZoneId): LocalDate =
    Instant.ofEpochMilli(this).atZone(zoneId).toLocalDate()

private fun surfaceRoutineOccurrence(
    occurrences: List<RoutineOccurrence>,
    now: Long,
    zoneId: ZoneId,
): RoutineOccurrence? = selectCurrentRoutineOccurrence(
    occurrences = occurrences,
    now = now,
    zoneId = zoneId,
) ?: occurrences.maxByOrNull { it.scheduledAtEpochMillis }
