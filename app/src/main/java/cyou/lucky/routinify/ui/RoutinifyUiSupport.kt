package cyou.lucky.routinify.ui

import android.content.Context
import android.content.Intent
import android.provider.Settings
import cyou.lucky.routinify.domain.ItemStatus
import cyou.lucky.routinify.domain.RoutineOccurrence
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

private val dndSettingsActionOrder = listOf(
    Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS,
    Settings.ACTION_CONDITION_PROVIDER_SETTINGS,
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

private fun Long.toLocalDate(zoneId: ZoneId): LocalDate =
    Instant.ofEpochMilli(this).atZone(zoneId).toLocalDate()
