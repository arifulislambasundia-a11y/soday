package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.RouteDay
import com.example.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "sodoy_preferences")

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val SELECTED_ROUTE = stringPreferencesKey("selected_route")
        val AUTO_ROUTE_ENABLED = booleanPreferencesKey("auto_route_enabled")
        val NEARBY_RADIUS_METERS = intPreferencesKey("nearby_radius_meters")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val DUE_REMINDER_ENABLED = booleanPreferencesKey("due_reminder_enabled")
        val LOW_STOCK_ALERT_ENABLED = booleanPreferencesKey("low_stock_alert_enabled")
        val LAST_BACKUP_AT = longPreferencesKey("last_backup_at")
    }

    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        ThemeMode.fromString(prefs[Keys.THEME_MODE])
    }

    val onboardingCompleted: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.ONBOARDING_COMPLETED] ?: false
    }

    val selectedRoute: Flow<RouteDay> = context.dataStore.data.map { prefs ->
        val stored = prefs[Keys.SELECTED_ROUTE]
        if (stored != null) RouteDay.fromName(stored) else RouteDay.todayDefault()
    }

    val autoRouteEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.AUTO_ROUTE_ENABLED] ?: true
    }

    val nearbyRadiusMeters: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[Keys.NEARBY_RADIUS_METERS] ?: 250
    }

    val notificationsEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.NOTIFICATIONS_ENABLED] ?: true
    }

    val dueReminderEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.DUE_REMINDER_ENABLED] ?: true
    }

    val lowStockAlertEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.LOW_STOCK_ALERT_ENABLED] ?: true
    }

    val lastBackupAt: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[Keys.LAST_BACKUP_AT] ?: 0L
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setSelectedRoute(routeDay: RouteDay) {
        context.dataStore.edit { it[Keys.SELECTED_ROUTE] = routeDay.routeName }
    }

    suspend fun setAutoRouteEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_ROUTE_ENABLED] = enabled }
    }

    suspend fun setNearbyRadiusMeters(meters: Int) {
        context.dataStore.edit { it[Keys.NEARBY_RADIUS_METERS] = meters.coerceIn(50, 2000) }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setDueReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DUE_REMINDER_ENABLED] = enabled }
    }

    suspend fun setLowStockAlertEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.LOW_STOCK_ALERT_ENABLED] = enabled }
    }

    suspend fun setLastBackupAt(timestamp: Long) {
        context.dataStore.edit { it[Keys.LAST_BACKUP_AT] = timestamp }
    }
}
