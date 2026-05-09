package cyou.lucky.routinify.ui

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import cyou.lucky.routinify.R
import cyou.lucky.routinify.domain.RoutinifyDatabase
import kotlinx.serialization.Serializable

@Serializable
data object DashboardRoute

@Serializable
data object TasksRoute

@Serializable
data object RoutinesRoute

@Serializable
data object StatisticsRoute

@Serializable
data object HelpRoute

@Serializable
data object SettingsRoute

enum class AppDestination(
    @param:StringRes val labelResId: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    DASHBOARD(R.string.nav_dashboard, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    TASKS(R.string.nav_tasks, Icons.Rounded.Checklist, Icons.Outlined.Checklist),
    ROUTINES(R.string.nav_routines, Icons.Rounded.Autorenew, Icons.Outlined.Autorenew),
    STATS(R.string.nav_statistics, Icons.Rounded.Insights, Icons.Outlined.Insights),
    SETTINGS(R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings),
    ;

    val route: Any
        get() = when (this) {
            DASHBOARD -> DashboardRoute
            TASKS -> TasksRoute
            ROUTINES -> RoutinesRoute
            STATS -> StatisticsRoute
            SETTINGS -> SettingsRoute
        }

    companion object {
        fun fromDestination(destination: NavDestination?): AppDestination = when {
            destination?.hasRoute<DashboardRoute>() == true -> DASHBOARD
            destination?.hasRoute<TasksRoute>() == true -> TASKS
            destination?.hasRoute<RoutinesRoute>() == true -> ROUTINES
            destination?.hasRoute<StatisticsRoute>() == true -> STATS
            destination?.hasRoute<SettingsRoute>() == true -> SETTINGS
            destination?.hasRoute<HelpRoute>() == true -> SETTINGS
            else -> DASHBOARD
        }
    }
}

sealed interface EditorTarget {
    data object NewTask : EditorTarget
    data object NewRoutine : EditorTarget
    data class EditTask(val id: String) : EditorTarget
    data class EditRoutine(val id: String) : EditorTarget
}

sealed interface RoutinifyUiState {
    data object Loading : RoutinifyUiState
    data class Content(val database: RoutinifyDatabase) : RoutinifyUiState
}

sealed interface UiMessage {
    data class Dynamic(val value: String) : UiMessage

    data class Resource(
        @param:StringRes val resId: Int,
        val formatArgs: List<Any> = emptyList(),
    ) : UiMessage
}

fun UiMessage.resolve(context: Context): String = when (this) {
    is UiMessage.Dynamic -> value
    is UiMessage.Resource -> context.getString(resId, *formatArgs.toTypedArray())
}
