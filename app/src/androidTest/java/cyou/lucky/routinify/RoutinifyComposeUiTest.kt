package cyou.lucky.routinify

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import cyou.lucky.routinify.domain.BatteryOptimizationCard
import cyou.lucky.routinify.domain.DashboardCard
import cyou.lucky.routinify.domain.DeadlinePolicy
import cyou.lucky.routinify.domain.ItemKind
import cyou.lucky.routinify.domain.ItemStatus
import cyou.lucky.routinify.domain.JournalEntry
import cyou.lucky.routinify.domain.NotificationPolicy
import cyou.lucky.routinify.domain.RecurrenceFrequency
import cyou.lucky.routinify.domain.RecurrenceRule
import cyou.lucky.routinify.domain.RoutineSnapshot
import cyou.lucky.routinify.domain.RoutineVersion
import cyou.lucky.routinify.domain.RoutinifyDatabase
import cyou.lucky.routinify.domain.RoutinifyEngine
import cyou.lucky.routinify.domain.StatisticsSection
import cyou.lucky.routinify.domain.SubtaskStatus
import cyou.lucky.routinify.domain.TaskSnapshot
import cyou.lucky.routinify.domain.TaskVersion
import cyou.lucky.routinify.domain.UserSettings
import cyou.lucky.routinify.ui.DashboardScreen
import cyou.lucky.routinify.ui.OnboardingScreen
import cyou.lucky.routinify.ui.RoutinesScreen
import cyou.lucky.routinify.ui.RoutinifyAppContent
import cyou.lucky.routinify.ui.StatisticsScreen
import cyou.lucky.routinify.ui.TasksScreen
import cyou.lucky.routinify.ui.formatDisplayDateTime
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
                    onComplete = { _, _ -> },
                    onDismiss = { _, _ -> },
                    onReopen = {},
                    onDelete = { _, _ -> },
                    onSubtask = { _, _, _ -> },
                )
            }
        }

        composeRule.onNodeWithText("Laundry").assertIsDisplayed()
        composeRule.onNodeWithContentDescription(resources.getString(R.string.action_complete))
            .assertIsDisplayed()
        composeRule.onNodeWithContentDescription(resources.getString(R.string.action_edit))
            .assertIsDisplayed()
        composeRule.onNodeWithContentDescription(
            resources.getString(R.string.action_delete_permanently),
        ).assertIsDisplayed()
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

        composeRule.onNodeWithContentDescription(composeRule.activity.getString(R.string.action_reopen))
            .performClick()

        composeRule.runOnIdle {
            assertEquals(completedTask.id, reopenedTaskId)
        }
    }

    @Test
    fun dashboardCustomizationHidesShowsAndResetsCards() {
        val resources = composeRule.activity.resources

        composeRule.setContent {
            var database by remember { mutableStateOf(seededDatabase()) }

            RoutinifyTheme {
                RoutinifyAppContent(
                    database = database,
                    batteryCard = BatteryOptimizationCard.GREEN,
                    snackbarHostState = remember { SnackbarHostState() },
                    onCompleteOnboarding = {},
                    onSuppressBatteryPrompt = {},
                    onOpenBatterySettings = {},
                    onRequestIgnoreBatteryOptimization = {},
                    onOpenDndSettings = { true },
                    onCompleteTask = { _, _ -> },
                    onDismissTask = { _, _ -> },
                    onCompleteOccurrence = { _, _ -> },
                    onDismissOccurrence = { _, _ -> },
                    onReopenTask = {},
                    onDeleteTask = { _, _ -> },
                    onMarkTaskSubtask = { _, _, _ -> },
                    onEditTaskRequest = { _, _, _, _, _, _ -> },
                    onCreateTaskRequest = { _, _, _, _, _ -> },
                    onEditRoutineRequest = { _, _, _, _, _, _, _ -> },
                    onCreateRoutineRequest = { _, _, _, _, _, _ -> },
                    onMarkOccurrenceSubtask = { _, _, _ -> },
                    onFreezeRoutine = { _, _, _, _ -> },
                    onResumeRoutine = {},
                    onDeleteRoutine = { _, _ -> },
                    onQuietHoursToggle = {},
                    onUpdateDashboardVisibleCards = { cards ->
                        database = database.copy(
                            userSettings = database.userSettings.copy(
                                dashboardVisibleCards = cards,
                            ),
                        )
                    },
                    onResetDashboardVisibleCards = {
                        database = database.copy(
                            userSettings = database.userSettings.copy(
                                dashboardVisibleCards = DashboardCard.entries,
                            ),
                        )
                    },
                    onUpdateExpandedStatisticsSections = { _ -> },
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
        composeRule.onNodeWithContentDescription(
            resources.getString(R.string.action_dashboard_menu),
        ).performClick()
        composeRule.onNodeWithText(resources.getString(R.string.action_customize_dashboard))
            .performClick()
        composeRule.onNodeWithText(resources.getString(R.string.quick_actions_title))
            .performClick()
        composeRule.onNodeWithText(resources.getString(R.string.action_save)).performClick()
        composeRule.onAllNodesWithText(resources.getString(R.string.quick_actions_title))
            .assertCountEquals(0)

        composeRule.onNodeWithContentDescription(
            resources.getString(R.string.action_dashboard_menu),
        ).performClick()
        composeRule.onNodeWithText(resources.getString(R.string.action_reset_defaults))
            .performClick()
        composeRule.onNodeWithText(resources.getString(R.string.quick_actions_title))
            .assertIsDisplayed()
    }

    @Test
    fun routineCardExposesCurrentOccurrenceSubtasksWithoutOpeningHistory() {
        val resources = composeRule.activity.resources
        var capturedOwnerId: String? = null
        var capturedStatus: SubtaskStatus? = null
        val database = seededDatabase()
        val subtaskDescription = resources.getString(
            R.string.subtask_chip_description,
            "Warm up",
            resources.getString(R.string.status_pending),
        )

        composeRule.setContent {
            RoutinifyTheme {
                RoutinesScreen(
                    database = database,
                    onEdit = {},
                    onCompleteOccurrence = { _, _ -> },
                    onDismissOccurrence = { _, _ -> },
                    onSubtask = { ownerId, _, status ->
                        capturedOwnerId = ownerId
                        capturedStatus = status
                    },
                    onFreeze = { _, _, _, _ -> },
                    onResume = {},
                    onDeleteRoutine = { _, _ -> },
                )
            }
        }

        composeRule.onNodeWithText(resources.getString(R.string.section_current_occurrence))
            .assertIsDisplayed()
        composeRule.onNodeWithContentDescription(subtaskDescription).performClick()
        composeRule.onNodeWithText(resources.getString(R.string.action_done)).performClick()

        composeRule.runOnIdle {
            assertEquals(database.occurrences.single().id, capturedOwnerId)
            assertEquals(SubtaskStatus.DONE, capturedStatus)
        }
    }

    @Test
    fun taskSubtaskLongPressResetsToPending() {
        val resources = composeRule.activity.resources
        var capturedStatus: SubtaskStatus? = null
        val created = RoutinifyEngine.createTask(
            database = RoutinifyDatabase(),
            name = "Fold laundry",
            description = "Finish the basket",
            scheduledAtEpochMillis = System.currentTimeMillis() + 60_000,
            subtasks = RoutinifyEngine.buildSubtasks(listOf("Fold towels")),
            deadlinePolicy = DeadlinePolicy(),
            notificationPolicy = NotificationPolicy(enabled = false),
        )
        val subtaskId = created.tasks.single().subtasks.single().id
        val marked = RoutinifyEngine.markSubtask(
            database = created,
            ownerId = created.tasks.single().id,
            subtaskId = subtaskId,
            status = SubtaskStatus.DONE,
            isOccurrence = false,
        )
        val doneDescription = resources.getString(
            R.string.subtask_chip_description,
            "Fold towels",
            resources.getString(R.string.status_done),
        )

        composeRule.setContent {
            RoutinifyTheme {
                TasksScreen(
                    database = marked,
                    onEdit = {},
                    onComplete = { _, _ -> },
                    onDismiss = { _, _ -> },
                    onReopen = {},
                    onDelete = { _, _ -> },
                    onSubtask = { _, _, status -> capturedStatus = status },
                )
            }
        }

        composeRule.onNodeWithContentDescription(doneDescription)
            .performTouchInput { longClick() }

        composeRule.runOnIdle {
            assertEquals(SubtaskStatus.PENDING, capturedStatus)
        }
    }

    @Test
    fun routineOccurrencesDialogDefaultsToAscendingAndCanReverseSort() {
        val resources = composeRule.activity.resources
        val database = seededDatabaseWithHistory()
        val ordered = database.occurrences.sortedBy { it.scheduledAtEpochMillis }
        val oldest = formatDisplayDateTime(ordered.first().scheduledAtEpochMillis)
        val newest = formatDisplayDateTime(ordered.last().scheduledAtEpochMillis)

        composeRule.setContent {
            RoutinifyTheme {
                RoutinesScreen(
                    database = database,
                    onEdit = {},
                    onCompleteOccurrence = { _, _ -> },
                    onDismissOccurrence = { _, _ -> },
                    onSubtask = { _, _, _ -> },
                    onFreeze = { _, _, _, _ -> },
                    onResume = {},
                    onDeleteRoutine = { _, _ -> },
                )
            }
        }

        composeRule.onNodeWithContentDescription(resources.getString(R.string.action_occurrences))
            .performClick()

        val oldestTop = composeRule.onNodeWithText(oldest).fetchSemanticsNode().boundsInRoot.top
        val newestTop = composeRule.onNodeWithText(newest).fetchSemanticsNode().boundsInRoot.top
        assertTrue(oldestTop < newestTop)

        composeRule.onNodeWithContentDescription(
            resources.getString(R.string.action_sort_newest_first),
        ).performClick()

        val oldestTopAfter =
            composeRule.onNodeWithText(oldest).fetchSemanticsNode().boundsInRoot.top
        val newestTopAfter =
            composeRule.onNodeWithText(newest).fetchSemanticsNode().boundsInRoot.top
        assertTrue(newestTopAfter < oldestTopAfter)
    }

    @Test
    fun routineOccurrencesDialogAutoScrollsToTodayOccurrence() {
        val database = seededDatabaseWithLongHistory()
        val todayOccurrence = database.occurrences.single {
            it.id == "today-occurrence"
        }
        val todayLabel = formatDisplayDateTime(todayOccurrence.scheduledAtEpochMillis)

        composeRule.setContent {
            RoutinifyTheme {
                RoutinesScreen(
                    database = database,
                    onEdit = {},
                    onCompleteOccurrence = { _, _ -> },
                    onDismissOccurrence = { _, _ -> },
                    onSubtask = { _, _, _ -> },
                    onFreeze = { _, _, _, _ -> },
                    onResume = {},
                    onDeleteRoutine = { _, _ -> },
                )
            }
        }

        composeRule.onNodeWithContentDescription(composeRule.activity.getString(R.string.action_occurrences))
            .performClick()
        composeRule.onNodeWithText(todayLabel).assertIsDisplayed()
    }

    @Test
    fun tasksScreenShowsTodaySectionBeforeOtherTasks() {
        val todayStart = RoutinifyEngine.todayStart()
        val created = RoutinifyEngine.createTask(
            database = RoutinifyDatabase(),
            name = "Today task",
            description = "",
            scheduledAtEpochMillis = todayStart + 10 * 60 * 60 * 1000L,
            subtasks = emptyList(),
            deadlinePolicy = DeadlinePolicy(),
            notificationPolicy = NotificationPolicy(enabled = false),
        )
        val database = RoutinifyEngine.createTask(
            database = created,
            name = "Tomorrow task",
            description = "",
            scheduledAtEpochMillis = todayStart + DAY + 10 * 60 * 60 * 1000L,
            subtasks = emptyList(),
            deadlinePolicy = DeadlinePolicy(),
            notificationPolicy = NotificationPolicy(enabled = false),
        )

        composeRule.setContent {
            RoutinifyTheme {
                TasksScreen(
                    database = database,
                    onEdit = {},
                    onComplete = { _, _ -> },
                    onDismiss = { _, _ -> },
                    onReopen = {},
                    onDelete = { _, _ -> },
                    onSubtask = { _, _, _ -> },
                )
            }
        }

        composeRule.onNodeWithText(composeRule.activity.getString(R.string.section_today_tasks))
            .assertIsDisplayed()
        composeRule.onNodeWithText(composeRule.activity.getString(R.string.section_upcoming_tasks))
            .assertIsDisplayed()

        val todayTop =
            composeRule.onNodeWithText("Today task").fetchSemanticsNode().boundsInRoot.top
        val tomorrowTop =
            composeRule.onNodeWithText("Tomorrow task").fetchSemanticsNode().boundsInRoot.top
        assertTrue(todayTop < tomorrowTop)
    }

    @Test
    fun routinesScreenShowsTodaySectionBeforeOtherRoutines() {
        val todayStart = RoutinifyEngine.todayStart()
        val withTodayRoutine = RoutinifyEngine.createRoutine(
            database = RoutinifyDatabase(),
            name = "Today routine",
            description = "",
            recurrenceRule = RecurrenceRule(RecurrenceFrequency.DAILY),
            startAtEpochMillis = todayStart + 7 * 60 * 60 * 1000L,
            subtasks = RoutinifyEngine.buildSubtasks(listOf("step")),
            deadlinePolicy = DeadlinePolicy(),
            notificationPolicy = NotificationPolicy(enabled = false),
        )
        val withFutureRoutine = RoutinifyEngine.createRoutine(
            database = withTodayRoutine,
            name = "Tomorrow routine",
            description = "",
            recurrenceRule = RecurrenceRule(RecurrenceFrequency.DAILY),
            startAtEpochMillis = todayStart + DAY + 7 * 60 * 60 * 1000L,
            subtasks = RoutinifyEngine.buildSubtasks(listOf("step")),
            deadlinePolicy = DeadlinePolicy(),
            notificationPolicy = NotificationPolicy(enabled = false),
        )
        val database = RoutinifyEngine.generateOccurrences(
            database = withFutureRoutine,
            fromEpochMillis = todayStart,
            toEpochMillis = todayStart + 2 * DAY,
            at = todayStart,
        )

        composeRule.setContent {
            RoutinifyTheme {
                RoutinesScreen(
                    database = database,
                    onEdit = {},
                    onCompleteOccurrence = { _, _ -> },
                    onDismissOccurrence = { _, _ -> },
                    onSubtask = { _, _, _ -> },
                    onFreeze = { _, _, _, _ -> },
                    onResume = {},
                    onDeleteRoutine = { _, _ -> },
                )
            }
        }

        composeRule.onNodeWithText(composeRule.activity.getString(R.string.section_today_routines))
            .assertIsDisplayed()
        composeRule.onNodeWithText(composeRule.activity.getString(R.string.section_upcoming_routines))
            .assertIsDisplayed()

        val todayTop =
            composeRule.onNodeWithText("Today routine").fetchSemanticsNode().boundsInRoot.top
        val futureTop =
            composeRule.onNodeWithText("Tomorrow routine").fetchSemanticsNode().boundsInRoot.top
        assertTrue(todayTop < futureTop)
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
                    onOpenDndSettings = { true },
                    onCompleteTask = { _, _ -> },
                    onDismissTask = { _, _ -> },
                    onCompleteOccurrence = { _, _ -> },
                    onDismissOccurrence = { _, _ -> },
                    onReopenTask = {},
                    onDeleteTask = { _, _ -> },
                    onMarkTaskSubtask = { _, _, _ -> },
                    onEditTaskRequest = { _, _, _, _, _, _ -> },
                    onCreateTaskRequest = { _, _, _, _, _ -> },
                    onEditRoutineRequest = { _, _, _, _, _, _, _ -> },
                    onCreateRoutineRequest = { _, _, _, _, _, _ -> },
                    onMarkOccurrenceSubtask = { _, _, _ -> },
                    onFreezeRoutine = { _, _, _, _ -> },
                    onResumeRoutine = {},
                    onDeleteRoutine = { _, _ -> },
                    onQuietHoursToggle = {},
                    onUpdateDashboardVisibleCards = {},
                    onResetDashboardVisibleCards = {},
                    onUpdateExpandedStatisticsSections = { _ -> },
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
        composeRule.onNodeWithContentDescription(
            resources.getString(R.string.action_delete_permanently),
        ).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(resources.getString(R.string.action_new_task))
            .assertIsDisplayed()

        composeRule.onNodeWithText(resources.getString(R.string.nav_routines)).performClick()
        composeRule.onNodeWithText("Morning run").assertIsDisplayed()
        composeRule.onAllNodesWithContentDescription(resources.getString(R.string.action_generate))
            .assertCountEquals(0)
        composeRule.onNodeWithContentDescription(resources.getString(R.string.action_new_routine))
            .assertIsDisplayed()

        composeRule.onNodeWithText(resources.getString(R.string.nav_settings)).performClick()
        composeRule.onNodeWithText(resources.getString(R.string.settings_theme_title))
            .assertIsDisplayed()
        composeRule.onNodeWithText(resources.getString(R.string.settings_backup_title))
            .assertIsDisplayed()
        composeRule.onAllNodesWithText(resources.getString(R.string.action_save_internal_backup))
            .assertCountEquals(0)
        composeRule.onAllNodesWithText(resources.getString(R.string.action_enable_quiet_hours))
            .assertCountEquals(0)
        composeRule.onAllNodesWithText(resources.getString(R.string.action_disable_quiet_hours))
            .assertCountEquals(0)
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

    @Test
    fun batteryDialogDeclineSuppressesFuturePrompt() {
        val resources = composeRule.activity.resources

        composeRule.setContent {
            var database by remember {
                mutableStateOf(
                    RoutinifyDatabase(
                        userSettings = UserSettings(
                            onboardingCompleted = true,
                            batteryPromptSuppressed = false,
                        ),
                    ),
                )
            }

            RoutinifyTheme {
                RoutinifyAppContent(
                    database = database,
                    batteryCard = BatteryOptimizationCard.YELLOW,
                    snackbarHostState = remember { SnackbarHostState() },
                    onCompleteOnboarding = {},
                    onSuppressBatteryPrompt = {
                        database = database.copy(
                            userSettings = database.userSettings.copy(
                                batteryPromptSuppressed = true,
                            ),
                        )
                    },
                    onOpenBatterySettings = {},
                    onRequestIgnoreBatteryOptimization = {},
                    onOpenDndSettings = { true },
                    onCompleteTask = { _, _ -> },
                    onDismissTask = { _, _ -> },
                    onCompleteOccurrence = { _, _ -> },
                    onDismissOccurrence = { _, _ -> },
                    onReopenTask = {},
                    onDeleteTask = { _, _ -> },
                    onMarkTaskSubtask = { _, _, _ -> },
                    onEditTaskRequest = { _, _, _, _, _, _ -> },
                    onCreateTaskRequest = { _, _, _, _, _ -> },
                    onEditRoutineRequest = { _, _, _, _, _, _, _ -> },
                    onCreateRoutineRequest = { _, _, _, _, _, _ -> },
                    onMarkOccurrenceSubtask = { _, _, _ -> },
                    onFreezeRoutine = { _, _, _, _ -> },
                    onResumeRoutine = {},
                    onDeleteRoutine = { _, _ -> },
                    onQuietHoursToggle = {},
                    onUpdateDashboardVisibleCards = {},
                    onResetDashboardVisibleCards = {},
                    onUpdateExpandedStatisticsSections = { _ -> },
                    onThemeModeChange = {},
                    onDynamicColorChange = {},
                    onCreateBackup = {},
                    onExportBackup = {},
                    onImportBackup = {},
                )
            }
        }

        composeRule.onNodeWithText(resources.getString(R.string.dialog_battery_title))
            .assertIsDisplayed()
        composeRule.onNodeWithText(resources.getString(R.string.action_decline)).performClick()
        composeRule.onAllNodesWithText(resources.getString(R.string.dialog_battery_title))
            .assertCountEquals(0)
    }

    @Test
    fun statisticsScreenOmitsDashboardSummaryCardsAndPlacesJournalLast() {
        val resources = composeRule.activity.resources

        composeRule.setContent {
            var database by remember { mutableStateOf(seededDatabase()) }

            RoutinifyTheme {
                StatisticsScreen(
                    database = database,
                    onUpdateExpandedSections = { sections ->
                        database = database.copy(
                            userSettings = database.userSettings.copy(
                                expandedStatisticsSections = sections,
                            ),
                        )
                    },
                )
            }
        }

        composeRule.onAllNodesWithText(resources.getString(R.string.summary_completed))
            .assertCountEquals(0)

        val routineVersionsTop = composeRule.onNodeWithText(
            resources.getString(R.string.section_routine_versions),
        ).fetchSemanticsNode().boundsInRoot.top
        val journalTop = composeRule.onNodeWithText(
            resources.getString(R.string.section_journal_log),
        ).fetchSemanticsNode().boundsInRoot.top

        assertTrue(journalTop > routineVersionsTop)
    }

    @Test
    fun statisticsScreenKeepsAuditSectionsCollapsedByDefaultAndFiltersSearch() {
        val resources = composeRule.activity.resources

        composeRule.setContent {
            var database by remember { mutableStateOf(seededStatisticsAuditDatabase()) }

            RoutinifyTheme {
                StatisticsScreen(
                    database = database,
                    onUpdateExpandedSections = { sections ->
                        database = database.copy(
                            userSettings = database.userSettings.copy(
                                expandedStatisticsSections = sections,
                            ),
                        )
                    },
                )
            }
        }

        composeRule.onAllNodesWithText("Laundry renamed").assertCountEquals(0)

        composeRule.onNodeWithContentDescription(
            resources.getString(
                R.string.action_expand_section,
                resources.getString(R.string.section_journal_log),
            ),
        ).performClick()

        val journalSearchLabel = resources.getString(R.string.label_search_journal)
        composeRule.onNodeWithContentDescription(journalSearchLabel).performTextInput("routine")
        composeRule.onAllNodesWithText("Laundry renamed").assertCountEquals(0)
        composeRule.onNodeWithText("Routine frozen for travel").assertIsDisplayed()

        composeRule.onNodeWithContentDescription(
            resources.getString(
                R.string.action_expand_section,
                resources.getString(R.string.section_task_versions),
            ),
        ).performClick()

        val taskVersionSearchLabel = resources.getString(R.string.label_search_task_versions)
        composeRule.onNodeWithContentDescription(taskVersionSearchLabel).performTextInput("laundry")
        composeRule.onNodeWithText("Laundry").assertIsDisplayed()
        composeRule.onAllNodesWithText("Dishes").assertCountEquals(0)
    }

    @Test
    fun taskOverflowOpensHistoryPropertiesAndVersionsDialogs() {
        val database = seededDatabase()
        val resources = composeRule.activity.resources

        composeRule.setContent {
            RoutinifyTheme {
                TasksScreen(
                    database = database,
                    onEdit = {},
                    onComplete = { _, _ -> },
                    onDismiss = { _, _ -> },
                    onReopen = {},
                    onDelete = { _, _ -> },
                    onSubtask = { _, _, _ -> },
                )
            }
        }

        composeRule.onNodeWithContentDescription(resources.getString(R.string.action_more))
            .performClick()
        composeRule.onNodeWithText(resources.getString(R.string.action_history)).performClick()
        composeRule.onNodeWithText(
            resources.getString(R.string.dialog_task_history_title, "Laundry"),
        ).assertIsDisplayed()
        composeRule.onNodeWithText(resources.getString(R.string.action_close)).performClick()

        composeRule.onNodeWithContentDescription(resources.getString(R.string.action_more))
            .performClick()
        composeRule.onNodeWithText(resources.getString(R.string.action_properties)).performClick()
        composeRule.onNodeWithText(
            resources.getString(R.string.dialog_task_properties_title, "Laundry"),
        ).assertIsDisplayed()
        composeRule.onNodeWithText(resources.getString(R.string.action_close)).performClick()

        composeRule.onNodeWithContentDescription(resources.getString(R.string.action_more))
            .performClick()
        composeRule.onNodeWithText(resources.getString(R.string.action_version_history))
            .performClick()
        composeRule.onNodeWithText(
            resources.getString(R.string.dialog_task_versions_title, "Laundry"),
        ).assertIsDisplayed()
    }

    @Test
    fun incompleteTaskManualCompleteShowsConfirmationDialog() {
        val task = RoutinifyEngine.createTask(
            database = RoutinifyDatabase(),
            name = "Laundry",
            description = "",
            scheduledAtEpochMillis = System.currentTimeMillis() + 60_000,
            subtasks = RoutinifyEngine.buildSubtasks(listOf("Fold towels")),
            deadlinePolicy = DeadlinePolicy(),
            notificationPolicy = NotificationPolicy(enabled = false),
        )

        composeRule.setContent {
            RoutinifyTheme {
                TasksScreen(
                    database = task,
                    onEdit = {},
                    onComplete = { _, _ -> },
                    onDismiss = { _, _ -> },
                    onReopen = {},
                    onDelete = { _, _ -> },
                    onSubtask = { _, _, _ -> },
                )
            }
        }

        composeRule.onNodeWithContentDescription(
            composeRule.activity.getString(R.string.action_complete),
        ).performClick()
        composeRule.onNodeWithText(
            composeRule.activity.getString(R.string.dialog_confirm_incomplete_title),
        ).assertIsDisplayed()
    }

    @Test
    fun freezeActionOpensDialogAndSavesRange() {
        val database = seededDatabase()
        var capturedRoutineId: String? = null
        var capturedStart: Long? = null
        var capturedEnd: Long? = null

        composeRule.setContent {
            RoutinifyTheme {
                RoutinesScreen(
                    database = database,
                    onEdit = {},
                    onCompleteOccurrence = { _, _ -> },
                    onDismissOccurrence = { _, _ -> },
                    onSubtask = { _, _, _ -> },
                    onFreeze = { routineId, startAt, endAt, _ ->
                        capturedRoutineId = routineId
                        capturedStart = startAt
                        capturedEnd = endAt
                    },
                    onResume = {},
                    onDeleteRoutine = { _, _ -> },
                )
            }
        }

        composeRule.onNodeWithContentDescription(
            composeRule.activity.getString(R.string.action_freeze),
        ).performClick()
        composeRule.onNodeWithText(
            composeRule.activity.getString(R.string.dialog_freeze_routine_title),
        ).assertIsDisplayed()
        composeRule.onNodeWithText(composeRule.activity.getString(R.string.action_save))
            .performClick()

        composeRule.runOnIdle {
            assertEquals(database.routines.single().id, capturedRoutineId)
            assertTrue((capturedEnd ?: 0L) >= (capturedStart ?: Long.MAX_VALUE))
        }
    }

    private fun seededDatabase(): RoutinifyDatabase {
        val now = RoutinifyEngine.todayStart() + 8 * 60 * 60 * 1000L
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

    private fun seededDatabaseWithHistory(): RoutinifyDatabase {
        val now = RoutinifyEngine.todayStart() + 8 * 60 * 60 * 1000L
        val start = now - 2L * 24L * 60L * 60L * 1000L
        val withRoutine = RoutinifyEngine.createRoutine(
            database = RoutinifyDatabase(
                userSettings = UserSettings(
                    onboardingCompleted = true,
                    batteryPromptSuppressed = true,
                ),
            ),
            name = "Morning run",
            description = "Stretch and jog",
            recurrenceRule = RecurrenceRule(RecurrenceFrequency.DAILY),
            startAtEpochMillis = start,
            subtasks = RoutinifyEngine.buildSubtasks(listOf("Warm up")),
            deadlinePolicy = DeadlinePolicy(),
            notificationPolicy = NotificationPolicy(enabled = false),
        )
        return RoutinifyEngine.generateOccurrences(
            database = withRoutine,
            fromEpochMillis = start,
            toEpochMillis = now + 2L * 24L * 60L * 60L * 1000L,
            at = now,
        )
    }

    private fun seededDatabaseWithLongHistory(): RoutinifyDatabase {
        val now = RoutinifyEngine.todayStart() + 8 * 60 * 60 * 1000L
        val start = now - 12L * 24L * 60L * 60L * 1000L
        val withRoutine = RoutinifyEngine.createRoutine(
            database = RoutinifyDatabase(
                userSettings = UserSettings(
                    onboardingCompleted = true,
                    batteryPromptSuppressed = true,
                ),
            ),
            name = "Morning run",
            description = "Stretch and jog",
            recurrenceRule = RecurrenceRule(RecurrenceFrequency.DAILY),
            startAtEpochMillis = start,
            subtasks = RoutinifyEngine.buildSubtasks(listOf("Warm up")),
            deadlinePolicy = DeadlinePolicy(),
            notificationPolicy = NotificationPolicy(enabled = false),
        )
        val generated = RoutinifyEngine.generateOccurrences(
            database = withRoutine,
            fromEpochMillis = start,
            toEpochMillis = now + 12L * 24L * 60L * 60L * 1000L,
            at = now,
        )
        val todayOccurrence =
            generated.occurrences.minBy { kotlin.math.abs(it.scheduledAtEpochMillis - now) }
        return generated.copy(
            occurrences = generated.occurrences.map { occurrence ->
                if (occurrence.id == todayOccurrence.id) {
                    occurrence.copy(id = "today-occurrence")
                } else {
                    occurrence
                }
            },
        )
    }

    private fun seededStatisticsAuditDatabase(): RoutinifyDatabase {
        val now = RoutinifyEngine.todayStart() + 8 * 60 * 60 * 1000L
        return RoutinifyDatabase(
            userSettings = UserSettings(
                onboardingCompleted = true,
                batteryPromptSuppressed = true,
                expandedStatisticsSections = listOf(
                    StatisticsSection.VISUAL_STATISTICS,
                    StatisticsSection.DETAILED_STATISTICS,
                    StatisticsSection.COMPLETION_HISTORY,
                ),
            ),
            taskVersions = listOf(
                TaskVersion(
                    id = "task-version-laundry",
                    parentVersionId = null,
                    taskId = "task-laundry",
                    versionNumber = 2,
                    snapshot = TaskSnapshot(
                        name = "Laundry",
                        description = "Run the wash cycle",
                        scheduledAtEpochMillis = now,
                        subtasks = emptyList(),
                        deadlinePolicy = DeadlinePolicy(),
                        notificationPolicy = NotificationPolicy(enabled = false),
                        status = ItemStatus.PENDING,
                    ),
                    createdAtEpochMillis = now,
                    changeReason = "renamed",
                ),
                TaskVersion(
                    id = "task-version-dishes",
                    parentVersionId = null,
                    taskId = "task-dishes",
                    versionNumber = 1,
                    snapshot = TaskSnapshot(
                        name = "Dishes",
                        description = "Clear the sink",
                        scheduledAtEpochMillis = now - DAY,
                        subtasks = emptyList(),
                        deadlinePolicy = DeadlinePolicy(),
                        notificationPolicy = NotificationPolicy(enabled = false),
                        status = ItemStatus.PENDING,
                    ),
                    createdAtEpochMillis = now - DAY,
                    changeReason = "created",
                ),
            ),
            routineVersions = listOf(
                RoutineVersion(
                    id = "routine-version-run",
                    parentVersionId = null,
                    routineId = "routine-run",
                    versionNumber = 3,
                    snapshot = RoutineSnapshot(
                        name = "Morning run",
                        description = "Stretch and jog",
                        recurrenceRule = RecurrenceRule(RecurrenceFrequency.DAILY),
                        startAtEpochMillis = now - DAY,
                        subtasks = emptyList(),
                        deadlinePolicy = DeadlinePolicy(),
                        notificationPolicy = NotificationPolicy(enabled = false),
                        status = ItemStatus.PENDING,
                        paused = false,
                    ),
                    createdAtEpochMillis = now,
                    changeReason = "freeze",
                ),
            ),
            journalRecords = listOf(
                JournalEntry(
                    id = "journal-laundry",
                    createdAtEpochMillis = now,
                    eventType = "task edited",
                    message = "Laundry renamed",
                    kind = ItemKind.TASK,
                    entityId = "task-laundry",
                    metadata = "laundry",
                ),
                JournalEntry(
                    id = "journal-routine",
                    createdAtEpochMillis = now - DAY,
                    eventType = "routine frozen",
                    message = "Routine frozen for travel",
                    kind = ItemKind.ROUTINE,
                    entityId = "routine-run",
                    metadata = "routine",
                ),
            ),
        )
    }

    private companion object {
        const val DAY: Long = 24L * 60L * 60L * 1000L
    }
}
