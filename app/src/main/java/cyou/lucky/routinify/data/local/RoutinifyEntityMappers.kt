package cyou.lucky.routinify.data.local

import cyou.lucky.routinify.domain.BackupMetadata
import cyou.lucky.routinify.domain.CompletionRecord
import cyou.lucky.routinify.domain.JournalEntry
import cyou.lucky.routinify.domain.PausePeriod
import cyou.lucky.routinify.domain.RoutineDefinition
import cyou.lucky.routinify.domain.RoutineOccurrence
import cyou.lucky.routinify.domain.RoutineVersion
import cyou.lucky.routinify.domain.RoutinifyDatabase
import cyou.lucky.routinify.domain.TaskDefinition
import cyou.lucky.routinify.domain.TaskVersion
import cyou.lucky.routinify.domain.UserSettings

internal fun RoutinifyDatabase.toPersistedSnapshot(): PersistedSnapshot = PersistedSnapshot(
    storeState = StoreStateEntity(
        schemaVersion = schemaVersion,
        revision = revision,
        notificationPolicies = notificationPolicies,
    ),
    tasks = tasks.map(TaskDefinition::toEntity),
    taskVersions = taskVersions.map(TaskVersion::toEntity),
    routines = routines.map(RoutineDefinition::toEntity),
    routineVersions = routineVersions.map(RoutineVersion::toEntity),
    occurrences = occurrences.map(RoutineOccurrence::toEntity),
    completionRecords = completionRecords.map(CompletionRecord::toEntity),
    journalEntries = journalRecords.map(JournalEntry::toEntity),
    pausePeriods = pausePeriods.map(PausePeriod::toEntity),
    backupMetadata = backupMetadata.map(BackupMetadata::toEntity),
)

internal fun PersistedSnapshot.toDomain(
    userSettings: UserSettings,
): RoutinifyDatabase = RoutinifyDatabase(
    schemaVersion = storeState?.schemaVersion ?: 1,
    revision = storeState?.revision ?: 0,
    tasks = tasks.map(TaskEntity::toDomain),
    taskVersions = taskVersions.map(TaskVersionEntity::toDomain),
    routines = routines.map(RoutineEntity::toDomain),
    routineVersions = routineVersions.map(RoutineVersionEntity::toDomain),
    occurrences = occurrences.map(RoutineOccurrenceEntity::toDomain),
    completionRecords = completionRecords.map(CompletionRecordEntity::toDomain),
    journalRecords = journalEntries.map(JournalEntryEntity::toDomain),
    pausePeriods = pausePeriods.map(PausePeriodEntity::toDomain),
    userSettings = userSettings,
    notificationPolicies = storeState?.notificationPolicies ?: emptyList(),
    backupMetadata = backupMetadata.map(BackupMetadataEntity::toDomain),
)

private fun TaskDefinition.toEntity(): TaskEntity = TaskEntity(
    id = id,
    activeVersionId = activeVersionId,
    name = name,
    description = description,
    scheduledAtEpochMillis = scheduledAtEpochMillis,
    subtasks = subtasks,
    deadlinePolicy = deadlinePolicy,
    notificationPolicy = notificationPolicy,
    status = status,
    createdAtEpochMillis = createdAtEpochMillis,
    updatedAtEpochMillis = updatedAtEpochMillis,
    completedAtEpochMillis = completedAtEpochMillis,
    missedAtEpochMillis = missedAtEpochMillis,
    deletedAtEpochMillis = deletedAtEpochMillis,
)

private fun TaskEntity.toDomain(): TaskDefinition = TaskDefinition(
    id = id,
    activeVersionId = activeVersionId,
    name = name,
    description = description,
    scheduledAtEpochMillis = scheduledAtEpochMillis,
    subtasks = subtasks,
    deadlinePolicy = deadlinePolicy,
    notificationPolicy = notificationPolicy,
    status = status,
    createdAtEpochMillis = createdAtEpochMillis,
    updatedAtEpochMillis = updatedAtEpochMillis,
    completedAtEpochMillis = completedAtEpochMillis,
    missedAtEpochMillis = missedAtEpochMillis,
    deletedAtEpochMillis = deletedAtEpochMillis,
)

private fun TaskVersion.toEntity(): TaskVersionEntity = TaskVersionEntity(
    id = id,
    parentVersionId = parentVersionId,
    taskId = taskId,
    versionNumber = versionNumber,
    snapshot = snapshot,
    createdAtEpochMillis = createdAtEpochMillis,
    changeReason = changeReason,
)

private fun TaskVersionEntity.toDomain(): TaskVersion = TaskVersion(
    id = id,
    parentVersionId = parentVersionId,
    taskId = taskId,
    versionNumber = versionNumber,
    snapshot = snapshot,
    createdAtEpochMillis = createdAtEpochMillis,
    changeReason = changeReason,
)

private fun RoutineDefinition.toEntity(): RoutineEntity = RoutineEntity(
    id = id,
    activeVersionId = activeVersionId,
    name = name,
    description = description,
    recurrenceRule = recurrenceRule,
    startAtEpochMillis = startAtEpochMillis,
    subtasks = subtasks,
    deadlinePolicy = deadlinePolicy,
    notificationPolicy = notificationPolicy,
    status = status,
    createdAtEpochMillis = createdAtEpochMillis,
    updatedAtEpochMillis = updatedAtEpochMillis,
    paused = paused,
    deletedAtEpochMillis = deletedAtEpochMillis,
)

private fun RoutineEntity.toDomain(): RoutineDefinition = RoutineDefinition(
    id = id,
    activeVersionId = activeVersionId,
    name = name,
    description = description,
    recurrenceRule = recurrenceRule,
    startAtEpochMillis = startAtEpochMillis,
    subtasks = subtasks,
    deadlinePolicy = deadlinePolicy,
    notificationPolicy = notificationPolicy,
    status = status,
    createdAtEpochMillis = createdAtEpochMillis,
    updatedAtEpochMillis = updatedAtEpochMillis,
    paused = paused,
    deletedAtEpochMillis = deletedAtEpochMillis,
)

private fun RoutineVersion.toEntity(): RoutineVersionEntity = RoutineVersionEntity(
    id = id,
    parentVersionId = parentVersionId,
    routineId = routineId,
    versionNumber = versionNumber,
    snapshot = snapshot,
    createdAtEpochMillis = createdAtEpochMillis,
    changeReason = changeReason,
)

private fun RoutineVersionEntity.toDomain(): RoutineVersion = RoutineVersion(
    id = id,
    parentVersionId = parentVersionId,
    routineId = routineId,
    versionNumber = versionNumber,
    snapshot = snapshot,
    createdAtEpochMillis = createdAtEpochMillis,
    changeReason = changeReason,
)

private fun RoutineOccurrence.toEntity(): RoutineOccurrenceEntity = RoutineOccurrenceEntity(
    id = id,
    routineId = routineId,
    routineVersionId = routineVersionId,
    scheduledAtEpochMillis = scheduledAtEpochMillis,
    deadlineAtEpochMillis = deadlineAtEpochMillis,
    status = status,
    subtasks = subtasks,
    createdAtEpochMillis = createdAtEpochMillis,
    completedAtEpochMillis = completedAtEpochMillis,
    missedAtEpochMillis = missedAtEpochMillis,
)

private fun RoutineOccurrenceEntity.toDomain(): RoutineOccurrence = RoutineOccurrence(
    id = id,
    routineId = routineId,
    routineVersionId = routineVersionId,
    scheduledAtEpochMillis = scheduledAtEpochMillis,
    deadlineAtEpochMillis = deadlineAtEpochMillis,
    status = status,
    subtasks = subtasks,
    createdAtEpochMillis = createdAtEpochMillis,
    completedAtEpochMillis = completedAtEpochMillis,
    missedAtEpochMillis = missedAtEpochMillis,
)

private fun CompletionRecord.toEntity(): CompletionRecordEntity = CompletionRecordEntity(
    id = id,
    itemId = itemId,
    versionId = versionId,
    occurrenceId = occurrenceId,
    kind = kind,
    scheduledAtEpochMillis = scheduledAtEpochMillis,
    deadlineAtEpochMillis = deadlineAtEpochMillis,
    missedAtEpochMillis = missedAtEpochMillis,
    completedAtEpochMillis = completedAtEpochMillis,
    status = status,
)

private fun CompletionRecordEntity.toDomain(): CompletionRecord = CompletionRecord(
    id = id,
    itemId = itemId,
    versionId = versionId,
    occurrenceId = occurrenceId,
    kind = kind,
    scheduledAtEpochMillis = scheduledAtEpochMillis,
    deadlineAtEpochMillis = deadlineAtEpochMillis,
    missedAtEpochMillis = missedAtEpochMillis,
    completedAtEpochMillis = completedAtEpochMillis,
    status = status,
)

private fun JournalEntry.toEntity(): JournalEntryEntity = JournalEntryEntity(
    id = id,
    createdAtEpochMillis = createdAtEpochMillis,
    eventType = eventType,
    message = message,
    kind = kind,
    entityId = entityId,
    versionId = versionId,
    occurrenceId = occurrenceId,
    metadata = metadata,
)

private fun JournalEntryEntity.toDomain(): JournalEntry = JournalEntry(
    id = id,
    createdAtEpochMillis = createdAtEpochMillis,
    eventType = eventType,
    message = message,
    kind = kind,
    entityId = entityId,
    versionId = versionId,
    occurrenceId = occurrenceId,
    metadata = metadata,
)

private fun PausePeriod.toEntity(): PausePeriodEntity = PausePeriodEntity(
    id = id,
    startAtEpochMillis = startAtEpochMillis,
    endAtEpochMillis = endAtEpochMillis,
    affectedRoutineIds = affectedRoutineIds,
    reason = reason,
    createdAtEpochMillis = createdAtEpochMillis,
    resumedAtEpochMillis = resumedAtEpochMillis,
)

private fun PausePeriodEntity.toDomain(): PausePeriod = PausePeriod(
    id = id,
    startAtEpochMillis = startAtEpochMillis,
    endAtEpochMillis = endAtEpochMillis,
    affectedRoutineIds = affectedRoutineIds,
    reason = reason,
    createdAtEpochMillis = createdAtEpochMillis,
    resumedAtEpochMillis = resumedAtEpochMillis,
)

private fun BackupMetadata.toEntity(): BackupMetadataEntity = BackupMetadataEntity(
    id = id,
    createdAtEpochMillis = createdAtEpochMillis,
    schemaVersion = schemaVersion,
    itemCount = itemCount,
)

private fun BackupMetadataEntity.toDomain(): BackupMetadata = BackupMetadata(
    id = id,
    createdAtEpochMillis = createdAtEpochMillis,
    schemaVersion = schemaVersion,
    itemCount = itemCount,
)
