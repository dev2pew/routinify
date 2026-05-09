package cyou.lucky.routinify.data

import android.content.Context
import cyou.lucky.routinify.domain.RoutinifyDatabase
import cyou.lucky.routinify.domain.RoutinifyEngine
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.ObjectInputStream
import java.io.ObjectOutputStream

class RoutinifyRepository(
    private val context: Context,
) {
    private val dataFile: File = File(context.filesDir, DATA_FILE_NAME)
    private val backupFile: File = File(context.filesDir, BACKUP_FILE_NAME)

    fun load(): RoutinifyDatabase {
        if (!dataFile.exists()) return RoutinifyDatabase()
        return runCatching {
            ObjectInputStream(FileInputStream(dataFile)).use { stream ->
                val database = stream.readObject() as RoutinifyDatabase
                RoutinifyEngine.validateBackup(database)
                database
            }
        }.getOrElse {
            RoutinifyDatabase(
                journalRecords = listOf(
                    cyou.lucky.routinify.domain.JournalEntry(
                        id = RoutinifyEngine.newId(),
                        createdAtEpochMillis = RoutinifyEngine.now(),
                        eventType = "storage recovery",
                        message = "Local data file could not be read. A safe empty database was started.",
                    ),
                ),
            )
        }
    }

    fun save(database: RoutinifyDatabase) {
        dataFile.parentFile?.mkdirs()
        ObjectOutputStream(FileOutputStream(dataFile)).use { stream ->
            stream.writeObject(database)
        }
    }

    fun createBackup(database: RoutinifyDatabase): RoutinifyDatabase {
        val updated = RoutinifyEngine.backupCreated(database)
        save(updated)
        ObjectOutputStream(FileOutputStream(backupFile)).use { stream ->
            stream.writeObject(updated)
        }
        return updated
    }

    fun restoreBackup(): RoutinifyDatabase {
        require(backupFile.exists()) { "No backup file exists yet." }
        val restored = ObjectInputStream(FileInputStream(backupFile)).use { stream ->
            stream.readObject() as RoutinifyDatabase
        }
        val validated = RoutinifyEngine.restoreCompleted(restored)
        save(validated)
        return validated
    }

    fun backupPath(): String = backupFile.absolutePath

    companion object {
        private const val DATA_FILE_NAME = "routinify-data.bin"
        private const val BACKUP_FILE_NAME = "routinify-backup.bin"
    }
}
