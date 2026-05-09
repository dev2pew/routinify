package cyou.lucky.routinify

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import cyou.lucky.routinify.domain.BatteryOptimizationCard
import cyou.lucky.routinify.domain.DeadlinePolicy
import cyou.lucky.routinify.domain.NotificationPolicy
import cyou.lucky.routinify.domain.RecurrenceFrequency
import cyou.lucky.routinify.domain.RecurrenceRule
import cyou.lucky.routinify.domain.RoutinifyDatabase
import cyou.lucky.routinify.domain.RoutinifyEngine
import cyou.lucky.routinify.domain.UserSettings
import cyou.lucky.routinify.ui.DashboardScreen
import cyou.lucky.routinify.ui.OnboardingScreen
import cyou.lucky.routinify.ui.RoutinifyAppContent
import cyou.lucky.routinify.ui.TasksScreen
import cyou.lucky.routinify.ui.theme.RoutinifyTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoutinifyComposeUiTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun onboardingWalkthroughCanFinish() {
        val resources = composeRule.activity.resources
        var finished = false

        composeRule.setContent {
            RoutinifyTheme {
                OnboardingScreen(onFinish = { finished = true })
            }
        }

        composeRule.onNodeWithText(resources.getString(R.string.onboarding_plan_title))
            .assertIsDisplayed()
        composeRule.onNodeWithText(resources.getString(R.string.action_back))
            .assertIsNotEnabled()
        composeRule.onNodeWithText(resources.getString(R.string.action_next)).performClick()
        composeRule.onNodeWithText(resources.getString(R.string.onboarding_track_title))
            .assertIsDisplayed()
        composeRule.onNodeWithText(resources.getString(R.string.action_back)).performClick()
        composeRule.onNodeWithText(resources.getString(R.string.onboarding_plan_title))
            .assertIsDisplayed()
        repeat(4) {
            composeRule.onNodeWithText(resources.getString(R.string.action_next)).performClick()
        }
        composeRule.onNodeWithText(resources.getString(R.string.action_start)).performClick()

        composeRule.runOnIdle {
            assertTrue(finished)
        }
    }

    @Test
    fun tasksScreenShowsTaskActions() {
        val resources = composeRule.activity.resources
        val task = RoutinifyEngine.createTask(
            database = RoutinifyDatabase(),
            name = "Laundry",
            description = "Run the wash cycle",
            scheduledAtEpochMillis = System.currentTimeMillis() + 60_000,
            subtasks = emptyList(),
            deadlinePolicy = DeadlinePolicy(),
            notificationPolicy = NotificationPolicy(enabled = false),
        ).tasks.single()

        composeRule.setContent {
            RoutinifyTheme {
                TasksScreen(
                    database = RoutinifyDatabase(tasks = listOf(task)),
                    onEdit = {},
                    onComplete = {},
                    onReopen = {},
                    onDelete = {},
                    onSubtask = { _, _, _ -> },
                )
            }
        }

        composeRule.onNodeWithText("Laundry").assertIsDisplayed()
        composeRule.onNodeWithText(resources.getString(R.string.action_complete))
            .assertIsDisplayed()
        composeRule.onNodeWithText(resources.getString(R.string.action_edit)).assertIsDisplayed()
        composeRule.onNodeWithText(resources.getString(R.string.action_archive)).assertIsDisplayed()
    }

    @Test
    fun dashboardDoneTaskShowsWorkingReopenAction() {
        var reopenedTaskId: String? = null
        val created = RoutinifyEngine.createTask(
            database = RoutinifyDatabase(),
            name = "Done laundry",
            description = "Already completed",
            scheduledAtEpochMillis = System.currentTimeMillis(),
            subtasks = emptyList(),
            deadlinePolicy = DeadlinePolicy(),
            notificationPolicy = NotificationPolicy(enabled = false),
        )
        val completedDatabase = RoutinifyEngine.completeTask(created, created.tasks.single().id)
        val completedTask = completedDatabase.tasks.single()

        composeRule.setContent {
            RoutinifyTheme {
                DashboardScreen(
                    database = RoutinifyDatabase(tasks = listOf(completedTask)),
                    onCreateTask = {},
                    onCreateRoutine = {},
                    onCompleteTask = {},
                    onReopenTask = { reopenedTaskId = it },
                    onCompleteOccurrence = {},
                )
            }
        }

        composeRule.onNodeWithText(composeRule.activity.getString(R.string.action_reopen))
            .performClick()

        composeRule.runOnIdle {
            assertEquals(completedTask.id, reopenedTaskId)
        }
    }

    @Test
    fun appShellNavigatesBetweenCoreSections() {
        val resources = composeRule.activity.resources
        val database = seededDatabase()

        composeRule.setContent {
            RoutinifyTheme {
                RoutinifyAppContent(
                    database = database,
                    batteryCard = BatteryOptimizationCard.GREEN,
                    snackbarHostState = remember { SnackbarHostState() },
                    onCompleteOnboarding = {},
                    onSuppressBatteryPrompt = {},
                    onOpenBatterySettings = {},
                    onRequestIgnoreBatteryOptimization = {},
                    onOpenDndSettings = {},
                    onGenerateNextMonthOccurrences = {},
                    onCompleteTask = {},
                    onCompleteOccurrence = {},
                    onReopenTask = {},
                    onArchiveTask = {},
                    onMarkTaskSubtask = { _, _, _ -> },
                    onEditTaskRequest = { _, _, _, _, _, _ -> },
                    onCreateTaskRequest = { _, _, _, _, _ -> },
                    onEditRoutineRequest = { _, _, _, _, _, _, _ -> },
                    onCreateRoutineRequest = { _, _, _, _, _, _ -> },
                    onMarkOccurrenceSubtask = { _, _, _ -> },
                    onPauseRoutine = {},
                    onResumeRoutine = {},
                    onQuietHoursToggle = {},
                    onThemeModeChange = {},
                    onDynamicColorChange = {},
                    onCreateBackup = {},
                    onExportBackup = {},
                    onImportBackup = {},
                )
            }
        }

        composeRule.onNodeWithText(resources.getString(R.string.quick_actions_title))
            .assertIsDisplayed()

        composeRule.onNodeWithText(resources.getString(R.string.nav_tasks)).performClick()
        composeRule.onNodeWithText("Laundry").assertIsDisplayed()
        composeRule.onNodeWithText(resources.getString(R.string.action_archive)).assertIsDisplayed()

        composeRule.onNodeWithText(resources.getString(R.string.nav_routines)).performClick()
        composeRule.onNodeWithText("Morning run").assertIsDisplayed()
        composeRule.onNodeWithText(resources.getString(R.string.action_generate))
            .assertIsDisplayed()
        composeRule.onNodeWithText(resources.getString(R.string.action_history))
            .assertIsDisplayed()

        composeRule.onNodeWithText(resources.getString(R.string.nav_settings)).performClick()
        composeRule.onNodeWithText(resources.getString(R.string.settings_theme_title))
            .assertIsDisplayed()
        composeRule.onNodeWithText(resources.getString(R.string.settings_backup_title))
            .assertIsDisplayed()
        composeRule.onNodeWithText(resources.getString(R.string.action_export_backup))
            .assertIsDisplayed()
        composeRule.onNodeWithText(resources.getString(R.string.action_open_help)).performClick()
        composeRule.onNodeWithText(resources.getString(R.string.help_tasks_title))
            .assertIsDisplayed()
        composeRule.onNodeWithContentDescription(resources.getString(R.string.action_back))
            .performClick()
        composeRule.onNodeWithText(resources.getString(R.string.settings_help_title))
            .assertIsDisplayed()
        composeRule.onAllNodesWithText(resources.getString(R.string.action_add))
            .assertCountEquals(0)
    }

    private fun seededDatabase(): RoutinifyDatabase {
        val now = System.currentTimeMillis()
        val withTask = RoutinifyEngine.createTask(
            database = RoutinifyDatabase(
                userSettings = UserSettings(
                    onboardingCompleted = true,
                    batteryPromptSuppressed = true,
                ),
            ),
            name = "Laundry",
            description = "Run the wash cycle",
            scheduledAtEpochMillis = now + 60_000,
            subtasks = emptyList(),
            deadlinePolicy = DeadlinePolicy(),
            notificationPolicy = NotificationPolicy(enabled = false),
        )
        val withRoutine = RoutinifyEngine.createRoutine(
            database = withTask,
            name = "Morning run",
            description = "Stretch and jog",
            recurrenceRule = RecurrenceRule(RecurrenceFrequency.DAILY),
            startAtEpochMillis = now,
            subtasks = RoutinifyEngine.buildSubtasks(listOf("Warm up")),
            deadlinePolicy = DeadlinePolicy(),
            notificationPolicy = NotificationPolicy(enabled = false),
        )
        return RoutinifyEngine.generateOccurrences(
            database = withRoutine,
            fromEpochMillis = now,
            toEpochMillis = now + 24L * 60L * 60L * 1000L,
            at = now,
        )
    }
}
