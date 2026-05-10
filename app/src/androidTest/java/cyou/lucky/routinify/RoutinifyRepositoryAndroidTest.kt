package cyou.lucky.routinify

import androidx.core.net.toUri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import cyou.lucky.routinify.data.RoutinifyRepository
import cyou.lucky.routinify.domain.DashboardCard
import cyou.lucky.routinify.domain.DeadlinePolicy
import cyou.lucky.routinify.domain.NotificationPolicy
import cyou.lucky.routinify.domain.RoutinifyDatabase
import cyou.lucky.routinify.domain.RoutinifyEngine
import cyou.lucky.routinify.domain.StatisticsSection
import cyou.lucky.routinify.domain.UserSettings
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream
import java.io.ObjectOutputStream

@RunWith(AndroidJUnit4::class)
class RoutinifyRepositoryAndroidTest {
    private val appContext = InstrumentationRegistry.getInstrumentation().targetContext
    private val repository = RoutinifyRepository(appContext)

    @Before
    fun setUp() = runBlocking {
        cleanupFiles()
        repository.save(RoutinifyDatabase())
    }

    @After
    fun tearDown() = runBlocking {
        repository.save(RoutinifyDatabase())
        cleanupFiles()
    }

    @Test
    fun loadImportsLegacyBinaryWhenStructuredStoreIsEmpty() = runBlocking {
        val legacyDatabase = RoutinifyEngine.createTask(
            database = RoutinifyDatabase(),
            name = "Legacy task",
            description = "Migrated from binary storage",
            scheduledAtEpochMillis = System.currentTimeMillis() + 60_000,
            subtasks = emptyList(),
            deadlinePolicy = DeadlinePolicy(),
            notificationPolicy = NotificationPolicy(enabled = false),
        )
        ObjectOutputStream(
            FileOutputStream(
                File(
                    appContext.filesDir,
                    "routinify-data.bin"
                )
            )
        ).use { stream ->
            stream.writeObject(legacyDatabase)
        }

        val loaded = repository.load()

        assertEquals("Legacy task", loaded.tasks.single().name)
        assertTrue(loaded.journalRecords.any { it.eventType == "legacy import" })
    }

    @Test
    fun createAndRestoreBackupRoundTripsJsonSnapshot() = runBlocking {
        val created = RoutinifyEngine.createTask(
            database = RoutinifyDatabase(),
            name = "Backup task",
            description = "Stored in JSON backup",
            scheduledAtEpochMillis = System.currentTimeMillis() + 60_000,
            subtasks = emptyList(),
            deadlinePolicy = DeadlinePolicy(),
            notificationPolicy = NotificationPolicy(enabled = false),
        )
        repository.save(created)
        repository.createBackup(created)
        repository.save(RoutinifyDatabase())

        val restored = repository.restoreBackup()

        assertEquals("Backup task", restored.tasks.single().name)
        assertTrue(File(appContext.filesDir, "routinify-backup.json").exists())
    }

    @Test
    fun exportAndImportBackupRoundTripsThroughSelectedUri() = runBlocking {
        val created = RoutinifyEngine.createTask(
            database = RoutinifyDatabase(),
            name = "Portable backup",
            description = "Stored outside private app storage",
            scheduledAtEpochMillis = System.currentTimeMillis() + 60_000,
            subtasks = emptyList(),
            deadlinePolicy = DeadlinePolicy(),
            notificationPolicy = NotificationPolicy(enabled = false),
        )
        val exportFile = File(appContext.filesDir, "portable-backup.json")
        exportFile.delete()

        repository.exportBackup(created, exportFile.toUri())
        repository.save(RoutinifyDatabase())

        val restored = repository.importBackup(exportFile.toUri())

        assertTrue(exportFile.exists())
        assertEquals("Portable backup", restored.tasks.single().name)
    }

    @Test
    fun restoreBackupFailsCleanlyWhenNoBackupExists() = runBlocking {
        cleanupFiles()

        val error = runCatching { repository.restoreBackup() }.exceptionOrNull()

        assertTrue(error is IllegalArgumentException)
        assertEquals(appContext.getString(R.string.error_no_backup_exists), error?.message)
    }

    @Test
    fun dashboardVisibilitySettingsPersistAcrossSaveAndLoad() = runBlocking {
        val database = RoutinifyDatabase(
            userSettings = UserSettings(
                onboardingCompleted = true,
                batteryPromptSuppressed = true,
                dashboardVisibleCards = listOf(
                    DashboardCard.SUMMARY,
                    DashboardCard.OVERDUE,
                ),
            ),
        )

        repository.save(database)
        val loaded = repository.load()

        assertEquals(
            listOf(DashboardCard.SUMMARY, DashboardCard.OVERDUE),
            loaded.userSettings.dashboardVisibleCards,
        )
    }

    @Test
    fun expandedStatisticsSectionsPersistAcrossSaveAndLoad() = runBlocking {
        val database = RoutinifyDatabase(
            userSettings = UserSettings(
                expandedStatisticsSections = listOf(
                    StatisticsSection.VISUAL_STATISTICS,
                    StatisticsSection.JOURNAL_LOG,
                ),
            ),
        )

        repository.save(database)
        val loaded = repository.load()

        assertEquals(
            listOf(
                StatisticsSection.VISUAL_STATISTICS,
                StatisticsSection.JOURNAL_LOG,
            ),
            loaded.userSettings.expandedStatisticsSections,
        )
    }

    @Test
    fun freezePeriodsPersistAcrossSaveAndLoad() = runBlocking {
        val start = System.currentTimeMillis() + 60_000
        val routineDatabase = RoutinifyEngine.createRoutine(
            database = RoutinifyDatabase(),
            name = "Stretch",
            description = "",
            recurrenceRule = cyou.lucky.routinify.domain.RecurrenceRule(),
            startAtEpochMillis = start,
            subtasks = RoutinifyEngine.buildSubtasks(listOf("Warm up")),
            deadlinePolicy = DeadlinePolicy(),
            notificationPolicy = NotificationPolicy(enabled = false),
        )
        val frozen = RoutinifyEngine.pauseRoutines(
            database = routineDatabase,
            routineIds = listOf(routineDatabase.routines.single().id),
            startAtEpochMillis = start,
            endAtEpochMillis = start + 2 * 24L * 60L * 60L * 1000L,
            reason = "Trip",
        )

        repository.save(frozen)
        val loaded = repository.load()

        assertEquals(1, loaded.pausePeriods.size)
        assertEquals("Trip", loaded.pausePeriods.single().reason)
        assertTrue(loaded.routines.single().paused)
    }

    private fun cleanupFiles() {
        listOf(
            "routinify-data.bin",
            "routinify-backup.bin",
            "routinify-backup.json",
            "portable-backup.json",
        ).forEach { name ->
            File(appContext.filesDir, name).takeIf(File::exists)?.delete()
        }
    }
}
