package com.syxhen.addroidhome.tile

import android.content.Context
import androidx.core.content.edit

/**
 * Configures what tapping the Quick Settings tile does when DNS protection is currently active.
 * When protection is paused or disabled, tapping the tile always re-enables it immediately.
 */
enum class QuickSettingsTileAction(
    val storageKey: String,
    val label: String,
    val pauseDurationMillis: Long?,
) {
    Pause5Minutes(
        storageKey = "pause_5m",
        label = "Pause 5 min",
        pauseDurationMillis = 5L * 60_000L,
    ),
    Pause15Minutes(
        storageKey = "pause_15m",
        label = "Pause 15 min",
        pauseDurationMillis = 15L * 60_000L,
    ),
    Pause1Hour(
        storageKey = "pause_1h",
        label = "Pause 1 hour",
        pauseDurationMillis = 60L * 60_000L,
    ),
    ToggleOff(
        storageKey = "toggle_off",
        label = "Toggle off",
        pauseDurationMillis = null,
    ),
    ;

    companion object {
        val Default: QuickSettingsTileAction = Pause5Minutes

        fun fromStorageKey(key: String?): QuickSettingsTileAction =
            entries.firstOrNull { it.storageKey == key } ?: Default
    }
}

interface QuickSettingsTilePreferences {
    fun getTapAction(): QuickSettingsTileAction
    fun setTapAction(action: QuickSettingsTileAction)
}

class SharedPreferencesQuickSettingsTilePreferences(
    context: Context,
) : QuickSettingsTilePreferences {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun getTapAction(): QuickSettingsTileAction =
        QuickSettingsTileAction.fromStorageKey(prefs.getString(KEY_TAP_ACTION, null))

    override fun setTapAction(action: QuickSettingsTileAction) {
        prefs.edit {
            putString(KEY_TAP_ACTION, action.storageKey)
        }
    }

    private companion object {
        const val PREFS_NAME = "addroid_home_tile_prefs"
        const val KEY_TAP_ACTION = "qs_tile_tap_action"
    }
}
