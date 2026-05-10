package cyou.lucky.routinify.domain

import kotlinx.serialization.Serializable
import java.io.Serializable as JavaSerializable

@Serializable
enum class ItemKind : JavaSerializable {
    TASK,
    ROUTINE,
    ROUTINE_OCCURRENCE,
    SUBTASK,
    SYSTEM,
}

@Serializable
enum class ItemStatus : JavaSerializable {
    PENDING,
    DONE,
    DONE_LATE,
    DONE_PARTIALLY,
    MISSED,
    SKIPPED,
    DISMISSED,
    PAUSED,
    ARCHIVED,
    DELETED,
}

@Serializable
enum class SubtaskStatus : JavaSerializable {
    PENDING,
    DONE,
    SKIPPED,
    MISSED,
    DISMISSED,
}

@Serializable
enum class DeadlineMode : JavaSerializable {
    DISABLED,
    EXACT_DATE_TIME,
    RELATIVE_AFTER_SCHEDULED,
    MANUAL_EXTENDED,
}

@Serializable
enum class RecurrenceFrequency : JavaSerializable {
    DAILY,
    WEEKLY,
    MONTHLY,
}

@Serializable
enum class BatteryOptimizationCard : JavaSerializable {
    RED,
    YELLOW,
    GREEN,
}

@Serializable
enum class ThemeMode : JavaSerializable {
    SYSTEM,
    LIGHT,
    DARK,
}

@Serializable
enum class DashboardCard : JavaSerializable {
    QUICK_ACTIONS,
    SUMMARY,
    TODAY_TASKS,
    TODAY_OCCURRENCES,
    UPCOMING,
    OVERDUE,
}

@Serializable
enum class StatisticsSection : JavaSerializable {
    VISUAL_STATISTICS,
    DETAILED_STATISTICS,
    COMPLETION_HISTORY,
    TASK_VERSIONS,
    ROUTINE_VERSIONS,
    JOURNAL_LOG,
}

@Serializable
data class DeadlinePolicy(
    val mode: DeadlineMode = DeadlineMode.DISABLED,
    val exactAtEpochMillis: Long? = null,
    val relativeMinutes: Long? = null,
    val extendedUntilEpochMillis: Long? = null,
) : JavaSerializable

@Serializable
data class NotificationPolicy(
    val enabled: Boolean = true,
    val remindBeforeMinutes: Long = 10,
    val quietHoursEnabled: Boolean = false,
    val quietStartHour: Int = 22,
    val quietEndHour: Int = 7,
) : JavaSerializable

@Serializable
data class RecurrenceRule(
    val frequency: RecurrenceFrequency = RecurrenceFrequency.DAILY,
    val interval: Int = 1,
    val daysOfWeek: List<Int> = emptyList(),
    val dayOfMonth: Int? = null,
) : JavaSerializable

@Serializable
data class Subtask(
    val id: String,
    val name: String,
    val description: String = "",
    val required: Boolean = true,
    val status: SubtaskStatus = SubtaskStatus.PENDING,
    val children: List<Subtask> = emptyList(),
) : JavaSerializable

@Serializable
data class TaskDefinition(
    val id: String,
    val activeVersionId: String,
    val name: String,
    val description: String = "",
    val scheduledAtEpochMillis: Long,
    val subtasks: List<Subtask> = emptyList(),
    val deadlinePolicy: DeadlinePolicy = DeadlinePolicy(),
    val notificationPolicy: NotificationPolicy = NotificationPolicy(),
    val status: ItemStatus = ItemStatus.PENDING,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
    val completedAtEpochMillis: Long? = null,
    val missedAtEpochMillis: Long? = null,
    val deletedAtEpochMillis: Long? = null,
) : JavaSerializable

@Serializable
data class TaskSnapshot(
    val name: String,
    val description: String,
    val scheduledAtEpochMillis: Long,
    val subtasks: List<Subtask>,
    val deadlinePolicy: DeadlinePolicy,
    val notificationPolicy: NotificationPolicy,
    val status: ItemStatus,
) : JavaSerializable

@Serializable
data class TaskVersion(
    val id: String,
    val parentVersionId: String?,
    val taskId: String,
    val versionNumber: Int,
    val snapshot: TaskSnapshot,
    val createdAtEpochMillis: Long,
    val changeReason: String? = null,
) : JavaSerializable

@Serializable
data class RoutineDefinition(
    val id: String,
    val activeVersionId: String,
    val name: String,
    val description: String = "",
    val recurrenceRule: RecurrenceRule,
    val startAtEpochMillis: Long,
    val subtasks: List<Subtask>,
    val deadlinePolicy: DeadlinePolicy = DeadlinePolicy(),
    val notificationPolicy: NotificationPolicy = NotificationPolicy(),
    val status: ItemStatus = ItemStatus.PENDING,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
    val paused: Boolean = false,
    val deletedAtEpochMillis: Long? = null,
) : JavaSerializable

@Serializable
data class RoutineSnapshot(
    val name: String,
    val description: String,
    val recurrenceRule: RecurrenceRule,
    val startAtEpochMillis: Long,
    val subtasks: List<Subtask>,
    val deadlinePolicy: DeadlinePolicy,
    val notificationPolicy: NotificationPolicy,
    val status: ItemStatus,
    val paused: Boolean,
) : JavaSerializable

@Serializable
data class RoutineVersion(
    val id: String,
    val parentVersionId: String?,
    val routineId: String,
    val versionNumber: Int,
    val snapshot: RoutineSnapshot,
    val createdAtEpochMillis: Long,
    val changeReason: String? = null,
) : JavaSerializable

@Serializable
data class RoutineOccurrence(
    val id: String,
    val routineId: String,
    val routineVersionId: String,
    val scheduledAtEpochMillis: Long,
    val deadlineAtEpochMillis: Long? = null,
    val status: ItemStatus = ItemStatus.PENDING,
    val subtasks: List<Subtask> = emptyList(),
    val createdAtEpochMillis: Long,
    val completedAtEpochMillis: Long? = null,
    val missedAtEpochMillis: Long? = null,
) : JavaSerializable

@Serializable
data class CompletionRecord(
    val id: String,
    val itemId: String,
    val versionId: String,
    val occurrenceId: String? = null,
    val kind: ItemKind,
    val scheduledAtEpochMillis: Long,
    val deadlineAtEpochMillis: Long? = null,
    val missedAtEpochMillis: Long? = null,
    val completedAtEpochMillis: Long,
    val status: ItemStatus,
) : JavaSerializable

@Serializable
data class JournalEntry(
    val id: String,
    val createdAtEpochMillis: Long,
    val eventType: String,
    val message: String,
    val kind: ItemKind = ItemKind.SYSTEM,
    val entityId: String? = null,
    val versionId: String? = null,
    val occurrenceId: String? = null,
    val metadata: String = "",
) : JavaSerializable

@Serializable
data class PausePeriod(
    val id: String,
    val startAtEpochMillis: Long,
    val endAtEpochMillis: Long,
    val affectedRoutineIds: List<String>,
    val reason: String = "",
    val createdAtEpochMillis: Long,
    val resumedAtEpochMillis: Long? = null,
) : JavaSerializable

@Serializable
data class UserSettings(
    val onboardingCompleted: Boolean = false,
    val batteryPromptSuppressed: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val quietHoursEnabled: Boolean = false,
    val quietStartHour: Int = 22,
    val quietEndHour: Int = 7,
    val dashboardVisibleCards: List<DashboardCard> = DashboardCard.entries,
    val expandedStatisticsSections: List<StatisticsSection> = listOf(
        StatisticsSection.VISUAL_STATISTICS,
        StatisticsSection.DETAILED_STATISTICS,
        StatisticsSection.COMPLETION_HISTORY,
    ),
) : JavaSerializable

@Serializable
data class BackupMetadata(
    val id: String,
    val createdAtEpochMillis: Long,
    val schemaVersion: Int,
    val itemCount: Int,
) : JavaSerializable

@Serializable
data class StatisticsSummary(
    val totalCompleted: Int,
    val totalMissed: Int,
    val doneOnTime: Int,
    val doneLate: Int,
    val skipped: Int,
    val dismissed: Int,
    val successRate: Double,
    val failureRate: Double,
    val currentStreak: Int,
    val longestStreak: Int,
    val pausedDaysCount: Int,
    val averageCompletionDelayMinutes: Long,
    val completionHistoryByDate: Map<String, Int>,
    val statusDistribution: Map<ItemStatus, Int>,
) : JavaSerializable

@Serializable
data class RoutinifyDatabase(
    val schemaVersion: Int = 1,
    val revision: Long = 0,
    val tasks: List<TaskDefinition> = emptyList(),
    val taskVersions: List<TaskVersion> = emptyList(),
    val routines: List<RoutineDefinition> = emptyList(),
    val routineVersions: List<RoutineVersion> = emptyList(),
    val occurrences: List<RoutineOccurrence> = emptyList(),
    val completionRecords: List<CompletionRecord> = emptyList(),
    val journalRecords: List<JournalEntry> = emptyList(),
    val pausePeriods: List<PausePeriod> = emptyList(),
    val userSettings: UserSettings = UserSettings(),
    val notificationPolicies: List<NotificationPolicy> = emptyList(),
    val backupMetadata: List<BackupMetadata> = emptyList(),
) : JavaSerializable
