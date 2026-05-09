package cyou.lucky.routinify.ui

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import cyou.lucky.routinify.R
import cyou.lucky.routinify.domain.RoutinifyDatabase

enum class AppDestination(
    @param:StringRes val labelResId: Int,
    @param:DrawableRes val iconResId: Int,
) {
    DASHBOARD(R.string.nav_dashboard, R.drawable.ic_home),
    TASKS(R.string.nav_tasks, R.drawable.ic_favorite),
    ROUTINES(R.string.nav_routines, R.drawable.ic_account_box),
    STATS(R.string.nav_statistics, R.drawable.ic_favorite),
    HELP(R.string.nav_help, R.drawable.ic_account_box),
    SETTINGS(R.string.nav_settings, R.drawable.ic_home),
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
