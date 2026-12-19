package com.benben.capricornustimer.data

import android.content.Context
import android.content.SharedPreferences

enum class ThemeMode(val label: String) {
    LIGHT("亮"),
    DARK("暗"),
    SYSTEM("跟随系统"),
}

/** 应用设置：[xianxiaMode] 开启后每日统计在次日 04:00 重置，否则在 00:00 重置。 */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val xianxiaMode: Boolean = false,
) {
    val resetHour: Int get() = if (xianxiaMode) 4 else 0
}

class SettingsStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): AppSettings {
        val theme = runCatching {
            ThemeMode.valueOf(prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name)
        }.getOrDefault(ThemeMode.SYSTEM)
        return AppSettings(
            themeMode = theme,
            xianxiaMode = prefs.getBoolean(KEY_XIANXIA, false),
        )
    }

    fun save(settings: AppSettings) {
        prefs.edit()
            .putString(KEY_THEME, settings.themeMode.name)
            .putBoolean(KEY_XIANXIA, settings.xianxiaMode)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "capricornus_settings"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_XIANXIA = "xianxia_mode"
    }
}
