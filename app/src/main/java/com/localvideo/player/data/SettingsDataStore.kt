package com.localvideo.player.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.localvideo.player.data.model.PanelLayoutConfig
import com.localvideo.player.data.model.PlayerSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.playerDataStore: DataStore<Preferences> by preferencesDataStore(name = "player_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val DRAG_SCRUB_SENSITIVITY = floatPreferencesKey("drag_scrub_sensitivity")
        val AUTO_HIDE_SECONDS = intPreferencesKey("auto_hide_seconds")
        val PORTRAIT_LIST_DEFAULT_VISIBLE = booleanPreferencesKey("portrait_list_default_visible")

        val PORTRAIT_PANEL_X = floatPreferencesKey("portrait_panel_x")
        val PORTRAIT_PANEL_Y = floatPreferencesKey("portrait_panel_y")
        val PORTRAIT_PANEL_SCALE = floatPreferencesKey("portrait_panel_scale")

        val LANDSCAPE_PANEL_X = floatPreferencesKey("landscape_panel_x")
        val LANDSCAPE_PANEL_Y = floatPreferencesKey("landscape_panel_y")
        val LANDSCAPE_PANEL_SCALE = floatPreferencesKey("landscape_panel_scale")
    }

    val settingsFlow: Flow<PlayerSettings> = context.playerDataStore.data.map { prefs ->
        PlayerSettings(
            dragScrubSensitivity = (prefs[Keys.DRAG_SCRUB_SENSITIVITY] ?: 1.0f).coerceIn(0.25f, 3.0f),
            autoHideSeconds = prefs[Keys.AUTO_HIDE_SECONDS] ?: 3,
            portraitListDefaultVisible = prefs[Keys.PORTRAIT_LIST_DEFAULT_VISIBLE] ?: false,
            portraitPanel = PanelLayoutConfig(
                xFraction = (prefs[Keys.PORTRAIT_PANEL_X] ?: 0.50f).coerceIn(0f, 1f),
                yFraction = (prefs[Keys.PORTRAIT_PANEL_Y] ?: 0.96f).coerceIn(0f, 1f),
                scale = (prefs[Keys.PORTRAIT_PANEL_SCALE] ?: 1.0f).coerceIn(0.8f, 1.2f)
            ),
            landscapePanel = PanelLayoutConfig(
                xFraction = (prefs[Keys.LANDSCAPE_PANEL_X] ?: 0.94f).coerceIn(0f, 1f),
                yFraction = (prefs[Keys.LANDSCAPE_PANEL_Y] ?: 0.94f).coerceIn(0f, 1f),
                scale = (prefs[Keys.LANDSCAPE_PANEL_SCALE] ?: 1.0f).coerceIn(0.8f, 1.2f)
            )
        )
    }

    suspend fun setDragScrubSensitivity(value: Float) {
        context.playerDataStore.edit { it[Keys.DRAG_SCRUB_SENSITIVITY] = value.coerceIn(0.25f, 3.0f) }
    }

    suspend fun setAutoHideSeconds(seconds: Int) {
        context.playerDataStore.edit { it[Keys.AUTO_HIDE_SECONDS] = seconds }
    }

    suspend fun setPortraitListDefaultVisible(visible: Boolean) {
        context.playerDataStore.edit { it[Keys.PORTRAIT_LIST_DEFAULT_VISIBLE] = visible }
    }

    suspend fun setPanelLayout(isLandscape: Boolean, config: PanelLayoutConfig) {
        context.playerDataStore.edit { prefs ->
            if (isLandscape) {
                prefs[Keys.LANDSCAPE_PANEL_X] = config.xFraction.coerceIn(0f, 1f)
                prefs[Keys.LANDSCAPE_PANEL_Y] = config.yFraction.coerceIn(0f, 1f)
                prefs[Keys.LANDSCAPE_PANEL_SCALE] = config.scale.coerceIn(0.8f, 1.2f)
            } else {
                prefs[Keys.PORTRAIT_PANEL_X] = config.xFraction.coerceIn(0f, 1f)
                prefs[Keys.PORTRAIT_PANEL_Y] = config.yFraction.coerceIn(0f, 1f)
                prefs[Keys.PORTRAIT_PANEL_SCALE] = config.scale.coerceIn(0.8f, 1.2f)
            }
        }
    }
}
