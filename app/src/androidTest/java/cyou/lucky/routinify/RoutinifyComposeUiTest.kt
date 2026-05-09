package cyou.lucky.routinify

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import cyou.lucky.routinify.domain.NotificationPolicy
import cyou.lucky.routinify.domain.RoutinifyDatabase
import cyou.lucky.routinify.domain.RoutinifyEngine
import cyou.lucky.routinify.ui.OnboardingScreen
import cyou.lucky.routinify.ui.TasksScreen
import cyou.lucky.routinify.ui.theme.RoutinifyTheme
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

        composeRule.onNodeWithText(resources.getString(R.string.onboarding_plan_title)).assertIsDisplayed()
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
            deadlinePolicy = cyou.lucky.routinify.domain.DeadlinePolicy(),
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
        composeRule.onNodeWithText(resources.getString(R.string.action_complete)).assertIsDisplayed()
        composeRule.onNodeWithText(resources.getString(R.string.action_edit)).assertIsDisplayed()
        composeRule.onNodeWithText(resources.getString(R.string.action_archive)).assertIsDisplayed()
    }
}
