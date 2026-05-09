package cyou.lucky.routinify.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import cyou.lucky.routinify.domain.BackupMetadata
import cyou.lucky.routinify.domain.CompletionRecord
import cyou.lucky.routinify.domain.DeadlineMode
import cyou.lucky.routinify.domain.DeadlinePolicy
import cyou.lucky.routinify.domain.ItemKind
import cyou.lucky.routinify.domain.ItemStatus
import cyou.lucky.routinify.domain.JournalEntry
import cyou.lucky.routinify.domain.NotificationPolicy
import cyou.lucky.routinify.domain.PausePeriod
import cyou.lucky.routinify.domain.RecurrenceFrequency
import cyou.lucky.routinify.domain.RecurrenceRule
import cyou.lucky.routinify.domain.RoutineDefinition
import cyou.lucky.routinify.domain.RoutineOccurrence
import cyou.lucky.routinify.domain.RoutineSnapshot
import cyou.lucky.routinify.domain.RoutineVersion
import cyou.lucky.routinify.domain.Subtask
import cyou.lucky.routinify.domain.SubtaskStatus
import cyou.lucky.routinify.domain.TaskDefinition
import cyou.lucky.routinify.domain.TaskSnapshot
import cyou.lucky.routinify.domain.TaskVersion
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Entity(tableName = "store_state")
data class StoreStateEntity(
    @PrimaryKey val id: Int = 1,
    val schemaVersion: Int,
    val revision: Long,
    val notificationPolicies: List<NotificationPolicy>,
)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val id: String,
    val activeVersionId: String,
    val name: String,
    val description: String,
    val scheduledAtEpochMillis: Long,
    val subtasks: List<Subtask>,
    val deadlinePolicy: DeadlinePolicy,
    val notificationPolicy: NotificationPolicy,
    val status: ItemStatus,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
    val completedAtEpochMillis: Long?,
    val missedAtEpochMillis: Long?,
    val deletedAtEpochMillis: Long?,
)

@Entity(tableName = "task_versions")
data class TaskVersionEntity(
    @PrimaryKey val id: String,
    val parentVersionId: String?,
    val taskId: String,
    val versionNumber: Int,
    val snapshot: TaskSnapshot,
    val createdAtEpochMillis: Long,
    val changeReason: String?,
)

@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey val id: String,
    val activeVersionId: String,
    val name: String,
    val description: String,
    val recurrenceRule: RecurrenceRule,
    val startAtEpochMillis: Long,
    val subtasks: List<Subtask>,
    val deadlinePolicy: DeadlinePolicy,
    val notificationPolicy: NotificationPolicy,
    val status: ItemStatus,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
    val paused: Boolean,
    val deletedAtEpochMillis: Long?,
)

@Entity(tableName = "routine_versions")
data class RoutineVersionEntity(
    @PrimaryKey val id: String,
    val parentVersionId: String?,
    val routineId: String,
    val versionNumber: Int,
    val snapshot: RoutineSnapshot,
    val createdAtEpochMillis: Long,
    val changeReason: String?,
)

@Entity(tableName = "routine_occurrences")
data class RoutineOccurrenceEntity(
    @PrimaryKey val id: String,
    val routineId: String,
    val routineVersionId: String,
    val scheduledAtEpochMillis: Long,
    val deadlineAtEpochMillis: Long?,
    val status: ItemStatus,
    val subtasks: List<Subtask>,
    val createdAtEpochMillis: Long,
    val completedAtEpochMillis: Long?,
    val missedAtEpochMillis: Long?,
)

@Entity(tableName = "completion_records")
data class CompletionRecordEntity(
    @PrimaryKey val id: String,
    val itemId: String,
    val versionId: String,
    val occurrenceId: String?,
    val kind: ItemKind,
    val scheduledAtEpochMillis: Long,
    val deadlineAtEpochMillis: Long?,
    val missedAtEpochMillis: Long?,
    val completedAtEpochMillis: Long,
    val status: ItemStatus,
)

@Entity(tableName = "journal_entries")
data class JournalEntryEntity(
    @PrimaryKey val id: String,
    val createdAtEpochMillis: Long,
    val eventType: String,
    val message: String,
    val kind: ItemKind,
    val entityId: String?,
    val versionId: String?,
    val occurrenceId: String?,
    val metadata: String,
)

@Entity(tableName = "pause_periods")
data class PausePeriodEntity(
    @PrimaryKey val id: String,
    val startAtEpochMillis: Long,
    val endAtEpochMillis: Long,
    val affectedRoutineIds: List<String>,
    val reason: String,
    val createdAtEpochMillis: Long,
    val resumedAtEpochMillis: Long?,
)

@Entity(tableName = "backup_metadata")
data class BackupMetadataEntity(
    @PrimaryKey val id: String,
    val createdAtEpochMillis: Long,
    val schemaVersion: Int,
    val itemCount: Int,
)

data class PersistedSnapshot(
    val storeState: StoreStateEntity?,
    val tasks: List<TaskEntity>,
    val taskVersions: List<TaskVersionEntity>,
    val routines: List<RoutineEntity>,
    val routineVersions: List<RoutineVersionEntity>,
    val occurrences: List<RoutineOccurrenceEntity>,
    val completionRecords: List<CompletionRecordEntity>,
    val journalEntries: List<JournalEntryEntity>,
    val pausePeriods: List<PausePeriodEntity>,
    val backupMetadata: List<BackupMetadataEntity>,
)

@Dao
interface RoutinifyDao {
    @Query("SELECT * FROM store_state LIMIT 1")
    suspend fun getStoreState(): StoreStateEntity?

    @Query("SELECT * FROM tasks")
    suspend fun getTasks(): List<TaskEntity>

    @Query("SELECT * FROM task_versions")
    suspend fun getTaskVersions(): List<TaskVersionEntity>

    @Query("SELECT * FROM routines")
    suspend fun getRoutines(): List<RoutineEntity>

    @Query("SELECT * FROM routine_versions")
    suspend fun getRoutineVersions(): List<RoutineVersionEntity>

    @Query("SELECT * FROM routine_occurrences")
    suspend fun getOccurrences(): List<RoutineOccurrenceEntity>

    @Query("SELECT * FROM completion_records")
    suspend fun getCompletionRecords(): List<CompletionRecordEntity>

    @Query("SELECT * FROM journal_entries")
    suspend fun getJournalEntries(): List<JournalEntryEntity>

    @Query("SELECT * FROM pause_periods")
    suspend fun getPausePeriods(): List<PausePeriodEntity>

    @Query("SELECT * FROM backup_metadata")
    suspend fun getBackupMetadata(): List<BackupMetadataEntity>

    @Query(
        """
        SELECT
            (SELECT COUNT(*) FROM tasks) +
            (SELECT COUNT(*) FROM task_versions) +
            (SELECT COUNT(*) FROM routines) +
            (SELECT COUNT(*) FROM routine_versions) +
            (SELECT COUNT(*) FROM routine_occurrences) +
            (SELECT COUNT(*) FROM completion_records) +
            (SELECT COUNT(*) FROM journal_entries) +
            (SELECT COUNT(*) FROM pause_periods) +
            (SELECT COUNT(*) FROM store_state) +
            (SELECT COUNT(*) FROM backup_metadata)
        """,
    )
    suspend fun totalRowCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStoreState(value: StoreStateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(values: List<TaskEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTaskVersions(values: List<TaskVersionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutines(values: List<RoutineEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutineVersions(values: List<RoutineVersionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOccurrences(values: List<RoutineOccurrenceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompletionRecords(values: List<CompletionRecordEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJournalEntries(values: List<JournalEntryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPausePeriods(values: List<PausePeriodEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBackupMetadata(values: List<BackupMetadataEntity>)

    @Query("DELETE FROM tasks")
    suspend fun clearTasks()

    @Query("DELETE FROM store_state")
    suspend fun clearStoreState()

    @Query("DELETE FROM task_versions")
    suspend fun clearTaskVersions()

    @Query("DELETE FROM routines")
    suspend fun clearRoutines()

    @Query("DELETE FROM routine_versions")
    suspend fun clearRoutineVersions()

    @Query("DELETE FROM routine_occurrences")
    suspend fun clearOccurrences()

    @Query("DELETE FROM completion_records")
    suspend fun clearCompletionRecords()

    @Query("DELETE FROM journal_entries")
    suspend fun clearJournalEntries()

    @Query("DELETE FROM pause_periods")
    suspend fun clearPausePeriods()

    @Query("DELETE FROM backup_metadata")
    suspend fun clearBackupMetadata()

    @Transaction
    suspend fun replaceAll(snapshot: PersistedSnapshot) {
        clearStoreState()
        clearBackupMetadata()
        clearPausePeriods()
        clearJournalEntries()
        clearCompletionRecords()
        clearOccurrences()
        clearRoutineVersions()
        clearRoutines()
        clearTaskVersions()
        clearTasks()

        if (snapshot.storeState != null) {
            insertStoreState(snapshot.storeState)
        }
        if (snapshot.tasks.isNotEmpty()) insertTasks(snapshot.tasks)
        if (snapshot.taskVersions.isNotEmpty()) insertTaskVersions(snapshot.taskVersions)
        if (snapshot.routines.isNotEmpty()) insertRoutines(snapshot.routines)
        if (snapshot.routineVersions.isNotEmpty()) insertRoutineVersions(snapshot.routineVersions)
        if (snapshot.occurrences.isNotEmpty()) insertOccurrences(snapshot.occurrences)
        if (snapshot.completionRecords.isNotEmpty()) insertCompletionRecords(snapshot.completionRecords)
        if (snapshot.journalEntries.isNotEmpty()) insertJournalEntries(snapshot.journalEntries)
        if (snapshot.pausePeriods.isNotEmpty()) insertPausePeriods(snapshot.pausePeriods)
        if (snapshot.backupMetadata.isNotEmpty()) insertBackupMetadata(snapshot.backupMetadata)
    }
}

@Database(
    entities = [
        StoreStateEntity::class,
        TaskEntity::class,
        TaskVersionEntity::class,
        RoutineEntity::class,
        RoutineVersionEntity::class,
        RoutineOccurrenceEntity::class,
        CompletionRecordEntity::class,
        JournalEntryEntity::class,
        PausePeriodEntity::class,
        BackupMetadataEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(RoutinifyConverters::class)
abstract class RoutinifyStoreDatabase : RoomDatabase() {
    abstract fun routinifyDao(): RoutinifyDao

    companion object {
        @Volatile
        private var instance: RoutinifyStoreDatabase? = null

        fun getInstance(context: Context): RoutinifyStoreDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    RoutinifyStoreDatabase::class.java,
                    DATABASE_NAME,
                ).build().also { instance = it }
            }

        private const val DATABASE_NAME = "routinify.db"
    }
}

class RoutinifyConverters {
    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    @TypeConverter
    fun deadlineModeToString(value: DeadlineMode?): String? = value?.name

    @TypeConverter
    fun stringToDeadlineMode(value: String?): DeadlineMode? = value?.let(DeadlineMode::valueOf)

    @TypeConverter
    fun itemKindToString(value: ItemKind?): String? = value?.name

    @TypeConverter
    fun stringToItemKind(value: String?): ItemKind? = value?.let(ItemKind::valueOf)

    @TypeConverter
    fun itemStatusToString(value: ItemStatus?): String? = value?.name

    @TypeConverter
    fun stringToItemStatus(value: String?): ItemStatus? = value?.let(ItemStatus::valueOf)

    @TypeConverter
    fun recurrenceFrequencyToString(value: RecurrenceFrequency?): String? = value?.name

    @TypeConverter
    fun stringToRecurrenceFrequency(value: String?): RecurrenceFrequency? = value?.let(RecurrenceFrequency::valueOf)

    @TypeConverter
    fun subtaskStatusToString(value: SubtaskStatus?): String? = value?.name

    @TypeConverter
    fun stringToSubtaskStatus(value: String?): SubtaskStatus? = value?.let(SubtaskStatus::valueOf)

    @TypeConverter
    fun deadlinePolicyToString(value: DeadlinePolicy?): String? = value?.let(json::encodeToString)

    @TypeConverter
    fun stringToDeadlinePolicy(value: String?): DeadlinePolicy? = value?.let(json::decodeFromString)

    @TypeConverter
    fun notificationPolicyToString(value: NotificationPolicy?): String? = value?.let(json::encodeToString)

    @TypeConverter
    fun stringToNotificationPolicy(value: String?): NotificationPolicy? = value?.let(json::decodeFromString)

    @TypeConverter
    fun notificationPoliciesToString(value: List<NotificationPolicy>?): String? =
        value?.let { json.encodeToString(ListSerializer(NotificationPolicy.serializer()), it) }

    @TypeConverter
    fun stringToNotificationPolicies(value: String?): List<NotificationPolicy>? =
        value?.let { json.decodeFromString(ListSerializer(NotificationPolicy.serializer()), it) }

    @TypeConverter
    fun recurrenceRuleToString(value: RecurrenceRule?): String? = value?.let(json::encodeToString)

    @TypeConverter
    fun stringToRecurrenceRule(value: String?): RecurrenceRule? = value?.let(json::decodeFromString)

    @TypeConverter
    fun subtasksToString(value: List<Subtask>?): String? =
        value?.let { json.encodeToString(ListSerializer(Subtask.serializer()), it) }

    @TypeConverter
    fun stringToSubtasks(value: String?): List<Subtask>? =
        value?.let { json.decodeFromString(ListSerializer(Subtask.serializer()), it) }

    @TypeConverter
    fun taskSnapshotToString(value: TaskSnapshot?): String? = value?.let(json::encodeToString)

    @TypeConverter
    fun stringToTaskSnapshot(value: String?): TaskSnapshot? = value?.let(json::decodeFromString)

    @TypeConverter
    fun routineSnapshotToString(value: RoutineSnapshot?): String? = value?.let(json::encodeToString)

    @TypeConverter
    fun stringToRoutineSnapshot(value: String?): RoutineSnapshot? = value?.let(json::decodeFromString)

    @TypeConverter
    fun affectedRoutineIdsToString(value: List<String>?): String? =
        value?.let { json.encodeToString(ListSerializer(String.serializer()), it) }

    @TypeConverter
    fun stringToAffectedRoutineIds(value: String?): List<String>? =
        value?.let { json.decodeFromString(ListSerializer(String.serializer()), it) }
}
