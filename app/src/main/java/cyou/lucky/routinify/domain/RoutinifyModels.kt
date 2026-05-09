package cyou.lucky.routinify.domain

import java.io.Serializable

enum class ItemKind : Serializable {
    TASK,
    ROUTINE,
    ROUTINE_OCCURRENCE,
    SUBTASK,
    SYSTEM,
}

enum class ItemStatus : Serializable {
    PENDING,
    DONE,
    DONE_LATE,
    MISSED,
    SKIPPED,
    DISMISSED,
    PAUSED,
    ARCHIVED,
    DELETED,
}

enum class SubtaskStatus : Serializable {
    PENDING,
    DONE,
    SKIPPED,
    MISSED,
    DISMISSED,
}

enum class DeadlineMode : Serializable {
    DISABLED,
    EXACT_DATE_TIME,
    RELATIVE_AFTER_SCHEDULED,
    MANUAL_EXTENDED,
}

enum class RecurrenceFrequency : Serializable {
    DAILY,
    WEEKLY,
    MONTHLY,
}

enum class BatteryOptimizationCard : Serializable {
    RED,
    YELLOW,
    GREEN,
}

data class DeadlinePolicy(
    val mode: DeadlineMode = DeadlineMode.DISABLED,
    val exactAtEpochMillis: Long? = null,
    val relativeMinutes: Long? = null,
    val extendedUntilEpochMillis: Long? = null,
) : Serializable

data class NotificationPolicy(
    val enabled: Boolean = true,
    val remindBeforeMinutes: Long = 10,
    val quietHoursEnabled: Boolean = false,
    val quietStartHour: Int = 22,
    val quietEndHour: Int = 7,
) : Serializable

data class RecurrenceRule(
    val frequency: RecurrenceFrequency = RecurrenceFrequency.DAILY,
    val interval: Int = 1,
    val daysOfWeek: List<Int> = emptyList(),
) : Serializable

data class Subtask(
    val id: String,
    val name: String,
    val description: String = "",
    val required: Boolean = true,
    val status: SubtaskStatus = SubtaskStatus.PENDING,
    val children: List<Subtask> = emptyList(),
) : Serializable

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
) : Serializable

data class TaskSnapshot(
    val name: String,
    val description: String,
    val scheduledAtEpochMillis: Long,
    val subtasks: List<Subtask>,
    val deadlinePolicy: DeadlinePolicy,
    val notificationPolicy: NotificationPolicy,
    val status: ItemStatus,
) : Serializable

data class TaskVersion(
    val id: String,
    val parentVersionId: String?,
    val taskId: String,
    val versionNumber: Int,
    val snapshot: TaskSnapshot,
    val createdAtEpochMillis: Long,
    val changeReason: String? = null,
) : Serializable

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
) : Serializable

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
) : Serializable

data class RoutineVersion(
    val id: String,
    val parentVersionId: String?,
    val routineId: String,
    val versionNumber: Int,
    val snapshot: RoutineSnapshot,
    val createdAtEpochMillis: Long,
    val changeReason: String? = null,
) : Serializable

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
) : Serializable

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
) : Serializable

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
) : Serializable

data class PausePeriod(
    val id: String,
    val startAtEpochMillis: Long,
    val endAtEpochMillis: Long,
    val affectedRoutineIds: List<String>,
    val reason: String = "",
    val createdAtEpochMillis: Long,
    val resumedAtEpochMillis: Long? = null,
) : Serializable

data class UserSettings(
    val onboardingCompleted: Boolean = false,
    val batteryPromptSuppressed: Boolean = false,
    val dynamicColor: Boolean = true,
    val quietHoursEnabled: Boolean = false,
    val quietStartHour: Int = 22,
    val quietEndHour: Int = 7,
) : Serializable

data class BackupMetadata(
    val id: String,
    val createdAtEpochMillis: Long,
    val schemaVersion: Int,
    val itemCount: Int,
) : Serializable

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
) : Serializable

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
) : Serializable
