package com.benben.capricornustimer.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.benben.capricornustimer.data.SUBTASK_SHADE_BASE
import com.benben.capricornustimer.data.SUBTASK_SHADE_COUNT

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
    Color(0xFFB04830), // 砖红
    Color(0xFF7A7A2E), // 橄榄
    Color(0xFF1E7FA8), // 天青
    Color(0xFF9B3E7C), // 品红
    Color(0xFFC8802E), // 蜜橙
    Color(0xFF2E7D5B), // 松绿
    Color(0xFF7B5BA8), // 紫藤
    Color(0xFF4E5E6E), // 石墨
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
    Color(0xFFFF9B74), // 砖红
    Color(0xFFD6D07E), // 橄榄
    Color(0xFF7CC4E8), // 天青
    Color(0xFFED9BCF), // 品红
    Color(0xFFF2B367), // 蜜橙
    Color(0xFF8ED9B5), // 松绿
    Color(0xFFC6AFF0), // 紫藤
    Color(0xFFA9BBC7), // 石墨
)

val TaskAccentNames = listOf(
    "珊瑚", "琥珀", "青绿", "湖蓝", "鸢尾", "玫瑰", "苔绿", "岩蓝",
    "砖红", "橄榄", "天青", "品红", "蜜橙", "松绿", "紫藤", "石墨",
)

@Composable
fun rememberTaskAccents(): List<Color> {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return remember(dark) { if (dark) DarkTaskAccents else LightTaskAccents }
}

/** 子任务可选的父色系 16 个亮度档位（colorIndex = 16..31），只改变父色亮度、不改变色相。 */
val SubtaskShadeNames = listOf(
    "浅八档", "浅七档", "浅六档", "浅五档", "浅四档", "浅三档", "浅二档", "浅一档",
    "深一档", "深二档", "深三档", "深四档", "深五档", "深六档", "深七档", "深八档",
)

private val ShadeLightTarget = Color(0xFFFFFBF2)
private val ShadeDarkTarget = Color(0xFF121816)

/**
 * 把父任务基础色按亮度偏移为 16 档连续色阶：shade=0 最浅，shade=7 接近原色，shade=15 最深。
 * 只调整亮度、保持色相，用于子任务与父任务同色系的区分。
 */
fun shadeAccent(base: Color, shade: Int): Color {
    val s = Math.floorMod(shade, SUBTASK_SHADE_COUNT)
    val t = s / (SUBTASK_SHADE_COUNT - 1).toFloat() // 0（最浅）..1（最深）
    return if (t < 0.5f) {
        lerp(ShadeLightTarget, base, t * 2f)
    } else {
        lerp(base, ShadeDarkTarget, (t - 0.5f) * 2f)
    }
}

fun taskAccentAt(index: Int, accents: List<Color>): Color =
    accents[Math.floorMod(index, accents.size)]

/**
 * 解析任务颜色：顶层任务与旧数据使用 0..15 基础色；
 * 子任务若使用 16..31，则基于父任务的基础色做同色系亮度偏移。
 */
fun resolvedTaskAccent(colorIndex: Int, parentColorIndex: Int?, accents: List<Color>): Color {
    if (colorIndex in accents.indices) return accents[colorIndex]
    val parentBase = accents[Math.floorMod(parentColorIndex ?: 0, accents.size)]
    return shadeAccent(parentBase, colorIndex - SUBTASK_SHADE_BASE)
}
