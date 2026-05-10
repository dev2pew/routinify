package cyou.lucky.routinify.data.local

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import cyou.lucky.routinify.domain.DashboardCard
import cyou.lucky.routinify.domain.StatisticsSection
import cyou.lucky.routinify.domain.ThemeMode
import cyou.lucky.routinify.domain.UserSettings
import kotlinx.coroutines.flow.first

private val Context.userSettingsDataStore by preferencesDataStore(name = "routinify_user_settings")

internal class UserSettingsStore(
    private val context: Context,
) {
    suspend fun read(): UserSettings {
        val preferences = context.userSettingsDataStore.data.first()
        return UserSettings(
            onboardingCompleted = preferences[ONBOARDING_COMPLETED] ?: false,
            batteryPromptSuppressed = preferences[BATTERY_PROMPT_SUPPRESSED] ?: false,
            themeMode = preferences[THEME_MODE]
                ?.let { value -> ThemeMode.entries.firstOrNull { it.name == value } }
                ?: ThemeMode.SYSTEM,
            dynamicColor = preferences[DYNAMIC_COLOR] ?: true,
            quietHoursEnabled = preferences[QUIET_HOURS_ENABLED] ?: false,
            quietStartHour = preferences[QUIET_START_HOUR] ?: 22,
            quietEndHour = preferences[QUIET_END_HOUR] ?: 7,
            dashboardVisibleCards = preferences[DASHBOARD_VISIBLE_CARDS]
                ?.mapNotNull { value -> DashboardCard.entries.firstOrNull { it.name == value } }
                ?.sortedBy(DashboardCard::ordinal)
                ?.takeIf { it.isNotEmpty() }
                ?: DashboardCard.entries,
            expandedStatisticsSections = if (STATISTICS_EXPANDED_SECTIONS in preferences.asMap()) {
                preferences[STATISTICS_EXPANDED_SECTIONS]
                    ?.mapNotNull { value ->
                        StatisticsSection.entries.firstOrNull { it.name == value }
                    }
                    ?.sortedBy(StatisticsSection::ordinal)
                    ?: emptyList()
            } else {
                UserSettings().expandedStatisticsSections
            },
        )
    }

    suspend fun write(settings: UserSettings) {
        context.userSettingsDataStore.edit { preferences ->
            preferences[ONBOARDING_COMPLETED] = settings.onboardingCompleted
            preferences[BATTERY_PROMPT_SUPPRESSED] = settings.batteryPromptSuppressed
            preferences[THEME_MODE] = settings.themeMode.name
            preferences[DYNAMIC_COLOR] = settings.dynamicColor
            preferences[QUIET_HOURS_ENABLED] = settings.quietHoursEnabled
            preferences[QUIET_START_HOUR] = settings.quietStartHour
            preferences[QUIET_END_HOUR] = settings.quietEndHour
            preferences[DASHBOARD_VISIBLE_CARDS] = settings.dashboardVisibleCards
                .map(DashboardCard::name)
                .toSet()
            preferences[STATISTICS_EXPANDED_SECTIONS] = settings.expandedStatisticsSections
                .map(StatisticsSection::name)
                .toSet()
        }
    }

    companion object {
        private val ONBOARDING_COMPLETED: Preferences.Key<Boolean> =
            booleanPreferencesKey("onboarding_completed")
        private val BATTERY_PROMPT_SUPPRESSED: Preferences.Key<Boolean> =
            booleanPreferencesKey("battery_prompt_suppressed")
        private val THEME_MODE: Preferences.Key<String> =
            stringPreferencesKey("theme_mode")
        private val DYNAMIC_COLOR: Preferences.Key<Boolean> =
            booleanPreferencesKey("dynamic_color")
        private val QUIET_HOURS_ENABLED: Preferences.Key<Boolean> =
            booleanPreferencesKey("quiet_hours_enabled")
        private val QUIET_START_HOUR: Preferences.Key<Int> =
            intPreferencesKey("quiet_start_hour")
        private val QUIET_END_HOUR: Preferences.Key<Int> =
            intPreferencesKey("quiet_end_hour")
        private val DASHBOARD_VISIBLE_CARDS: Preferences.Key<Set<String>> =
            stringSetPreferencesKey("dashboard_visible_cards")
        private val STATISTICS_EXPANDED_SECTIONS: Preferences.Key<Set<String>> =
            stringSetPreferencesKey("statistics_expanded_sections")
    }
}
