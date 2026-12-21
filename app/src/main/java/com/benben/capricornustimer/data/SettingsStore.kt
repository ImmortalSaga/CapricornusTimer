package com.benben.capricornustimer.data

import android.content.Context
import android.content.SharedPreferences

enum class ThemeMode(val label: String) {
    LIGHT("亮"),
    DARK("暗"),
    SYSTEM("跟随系统"),
}

/**
 * 应用设置。[xianxiaMode] 开启后可自定义每日重置时间（精确到时分，默认 04:00）；
 * 关闭时固定为每天 00:00 重置。[resetMinuteOfDay] 为一天内的分钟数（0..1439）。
 */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val xianxiaMode: Boolean = false,
    val resetMinuteOfDay: Int = DEFAULT_RESET_MINUTE,
) {
    /** 实际生效的重置时间（分钟数）：非修仙模式恒为 0（零点），修仙模式使用用户设置。 */
    val resetMinute: Int get() = if (xianxiaMode) resetMinuteOfDay.coerceIn(0, 1439) else 0

    /** 兼容旧代码：重置小时（向下取整）。 */
    val resetHour: Int get() = resetMinute / 60

    companion object {
        /** 修仙模式默认重置时间 04:00。 */
        const val DEFAULT_RESET_MINUTE = 240
    }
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
            resetMinuteOfDay = prefs.getInt(KEY_RESET_MINUTE, AppSettings.DEFAULT_RESET_MINUTE),
        )
    }

    fun save(settings: AppSettings) {
        prefs.edit()
            .putString(KEY_THEME, settings.themeMode.name)
            .putBoolean(KEY_XIANXIA, settings.xianxiaMode)
            .putInt(KEY_RESET_MINUTE, settings.resetMinuteOfDay)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "capricornus_settings"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_XIANXIA = "xianxia_mode"
        private const val KEY_RESET_MINUTE = "reset_minute_of_day"
    }
}
