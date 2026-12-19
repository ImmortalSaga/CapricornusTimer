package com.benben.capricornustimer.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.benben.capricornustimer.data.SUBTASK_SHADE_BASE

// ---------- 品牌基础色：暖纸色与墨色 ----------
val Ink = Color(0xFF1B211F)
val Paper = Color(0xFFF7F3EB)

// ---------- 深色 / 浅色主题共用的今日头部卡片 ----------
val HeroStart = Color(0xFF0D3831)
val HeroEnd = Color(0xFF1D6152)
val HeroTextPrimary = Color(0xFFFFFBF2)
val HeroTextSecondary = Color(0xFFD8E9E2)
val HeroGold = Color(0xFFF3BE68)
val HeroCoral = Color(0xFFFF9C7E)

// ---------- 任务标记色（浅色模式下更深，深色模式下更亮） ----------
private val LightTaskAccents = listOf(
    Color(0xFFC4553A), // 珊瑚
    Color(0xFF9C6C10), // 琥珀
    Color(0xFF18796A), // 青绿
    Color(0xFF2C6BA3), // 湖蓝
    Color(0xFF6553B8), // 鸢尾
    Color(0xFFAA446C), // 玫瑰
    Color(0xFF5B7928), // 苔绿
    Color(0xFF456773), // 岩蓝
)

private val DarkTaskAccents = listOf(
    Color(0xFFFF9C80), // 珊瑚
    Color(0xFFF0C060), // 琥珀
    Color(0xFF70D7C4), // 青绿
    Color(0xFF83BCEF), // 湖蓝
    Color(0xFFB4A8FF), // 鸢尾
    Color(0xFFF2A0BE), // 玫瑰
    Color(0xFFB6D27D), // 苔绿
    Color(0xFF9EC5D2), // 岩蓝
)

val TaskAccentNames = listOf("珊瑚", "琥珀", "青绿", "湖蓝", "鸢尾", "玫瑰", "苔绿", "岩蓝")

@Composable
fun rememberTaskAccents(): List<Color> {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return remember(dark) { if (dark) DarkTaskAccents else LightTaskAccents }
}

/** 子任务可选的父色系 4 个亮度档位（colorIndex = 8..11），只改变父色亮度、不改变色相。 */
val SubtaskShadeNames = listOf("浅一档", "浅半档", "深半档", "深一档")

private val ShadeLightTarget = Color(0xFFFFFBF2)
private val ShadeDarkTarget = Color(0xFF121816)

fun shadeAccent(base: Color, shade: Int): Color = when (Math.floorMod(shade, 4)) {
    0 -> lerp(base, ShadeLightTarget, 0.42f)
    1 -> lerp(base, ShadeLightTarget, 0.22f)
    2 -> lerp(base, ShadeDarkTarget, 0.22f)
    else -> lerp(base, ShadeDarkTarget, 0.42f)
}

fun taskAccentAt(index: Int, accents: List<Color>): Color =
    accents[Math.floorMod(index, accents.size)]

/**
 * 解析任务颜色：顶层任务与旧数据使用 0..7 基础色；
 * 子任务若使用 8..11，则基于父任务的基础色做同色系亮度偏移。
 */
fun resolvedTaskAccent(colorIndex: Int, parentColorIndex: Int?, accents: List<Color>): Color {
    if (colorIndex in accents.indices) return accents[colorIndex]
    val parentBase = accents[Math.floorMod(parentColorIndex ?: 0, accents.size)]
    return shadeAccent(parentBase, colorIndex - SUBTASK_SHADE_BASE)
}
