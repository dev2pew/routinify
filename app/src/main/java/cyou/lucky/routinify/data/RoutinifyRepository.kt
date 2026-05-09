package cyou.lucky.routinify.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import cyou.lucky.routinify.data.local.PersistedSnapshot
import cyou.lucky.routinify.data.local.RoutinifyStoreDatabase
import cyou.lucky.routinify.data.local.UserSettingsStore
import cyou.lucky.routinify.data.local.toDomain
import cyou.lucky.routinify.data.local.toPersistedSnapshot
import cyou.lucky.routinify.domain.JournalEntry
import cyou.lucky.routinify.domain.RoutinifyDatabase
import cyou.lucky.routinify.domain.RoutinifyEngine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileInputStream
import java.io.ObjectInputStream

class RoutinifyRepository(
    context: Context,
) {
    private val appContext = context.applicationContext
    private val storeDatabase = RoutinifyStoreDatabase.getInstance(appContext)
    private val dao = storeDatabase.routinifyDao()
    private val settingsStore = UserSettingsStore(appContext)
    private val backupFile = File(appContext.filesDir, BACKUP_FILE_NAME)
    private val legacyDataFile = File(appContext.filesDir, LEGACY_DATA_FILE_NAME)
    private val legacyBackupFile = File(appContext.filesDir, LEGACY_BACKUP_FILE_NAME)
    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
        prettyPrint = true
    }
    private val importMutex = Mutex()

    suspend fun load(): RoutinifyDatabase {
        ensureLegacyImported()
        return buildCurrentDatabase()
    }

    suspend fun save(database: RoutinifyDatabase) {
        val snapshot = database.toPersistedSnapshot()
        storeDatabase.withTransaction {
            dao.replaceAll(snapshot)
        }
        settingsStore.write(database.userSettings)
    }

    suspend fun createBackup(database: RoutinifyDatabase): RoutinifyDatabase {
        val updated = RoutinifyEngine.backupCreated(database)
        save(updated)
        backupFile.parentFile?.mkdirs()
        backupFile.writeText(json.encodeToString(updated))
        return updated
    }

    suspend fun exportBackup(database: RoutinifyDatabase, destination: Uri): RoutinifyDatabase {
        val updated = createBackup(database)
        appContext.contentResolver.openOutputStream(destination)?.bufferedWriter().use { writer ->
            requireNotNull(writer) {
                appContext.getString(cyou.lucky.routinify.R.string.error_backup_export_failed)
            }
            writer.write(json.encodeToString(updated))
        }
        return updated
    }

    suspend fun restoreBackup(): RoutinifyDatabase {
        val restored = when {
            backupFile.exists() -> json.decodeFromString<RoutinifyDatabase>(backupFile.readText())
            legacyBackupFile.exists() -> readLegacySnapshot(legacyBackupFile)
            else -> throw IllegalArgumentException(appContext.getString(cyou.lucky.routinify.R.string.error_no_backup_exists))
        }
            ?: throw IllegalArgumentException(appContext.getString(cyou.lucky.routinify.R.string.error_backup_unreadable))
        val validated = RoutinifyEngine.restoreCompleted(restored)
        save(validated)
        return validated
    }

    suspend fun importBackup(source: Uri): RoutinifyDatabase {
        val restored =
            appContext.contentResolver.openInputStream(source)?.bufferedReader().use { reader ->
                requireNotNull(reader) {
                    appContext.getString(cyou.lucky.routinify.R.string.error_backup_import_failed)
                }
                json.decodeFromString<RoutinifyDatabase>(reader.readText())
            }
        RoutinifyEngine.validateBackup(restored)
        val validated = RoutinifyEngine.restoreCompleted(restored)
        save(validated)
        return validated
    }

    fun backupPath(): String = backupFile.absolutePath

    private suspend fun ensureLegacyImported() {
        importMutex.withLock {
            if (dao.totalRowCount() > 0) return
            val importedFromData =
                if (legacyDataFile.exists()) readLegacySnapshot(legacyDataFile) else null
            val importedFromBackup =
                if (legacyBackupFile.exists()) readLegacySnapshot(legacyBackupFile) else null
            val imported = importedFromData ?: importedFromBackup ?: return
            val sourceFileName =
                if (importedFromData != null) legacyDataFile.name else legacyBackupFile.name
            val journaled = imported.copy(
                revision = imported.revision + 1,
                journalRecords = imported.journalRecords + JournalEntry(
                    id = RoutinifyEngine.newId(),
                    createdAtEpochMillis = RoutinifyEngine.now(),
                    eventType = "legacy import",
                    message = "Legacy binary data was imported from $sourceFileName into the Room/DataStore store.",
                ),
            )
            save(journaled)
        }
    }

    private suspend fun buildCurrentDatabase(): RoutinifyDatabase {
        val snapshot = PersistedSnapshot(
            storeState = dao.getStoreState(),
            tasks = dao.getTasks(),
            taskVersions = dao.getTaskVersions(),
            routines = dao.getRoutines(),
            routineVersions = dao.getRoutineVersions(),
            occurrences = dao.getOccurrences(),
            completionRecords = dao.getCompletionRecords(),
            journalEntries = dao.getJournalEntries(),
            pausePeriods = dao.getPausePeriods(),
            backupMetadata = dao.getBackupMetadata(),
        )
        return snapshot.toDomain(settingsStore.read())
    }

    private fun readLegacySnapshot(file: File): RoutinifyDatabase? =
        runCatching {
            ObjectInputStream(FileInputStream(file)).use { stream ->
                val database = stream.readObject() as RoutinifyDatabase
                RoutinifyEngine.validateBackup(database)
                database
            }
        }.getOrNull()

    companion object {
        private const val BACKUP_FILE_NAME = "routinify-backup.json"
        private const val LEGACY_DATA_FILE_NAME = "routinify-data.bin"
        private const val LEGACY_BACKUP_FILE_NAME = "routinify-backup.bin"
    }
}
