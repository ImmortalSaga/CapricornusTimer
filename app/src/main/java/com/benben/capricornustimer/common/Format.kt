package com.benben.capricornustimer.common

import com.benben.capricornustimer.domain.DateRange
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val SHORT_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("M.d")
private val FULL_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy.M.d")
private val CHINESE_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy年M月d日")

/** 区间展示：同年显示 “12.12 – 12.18”，跨年补全年份。 */
fun DateRange.formatRange(): String =
    if (start.year == end.year) {
        "${start.format(SHORT_DATE)} – ${end.format(SHORT_DATE)}"
    } else {
        "${start.format(FULL_DATE)} – ${end.format(FULL_DATE)}"
    }

fun LocalDate.formatChinese(): String = format(CHINESE_DATE)

fun LocalDate.formatFull(): String = format(FULL_DATE)

/** 把一天内的分钟数（0..1439）格式化为 “HH:mm”。 */
fun formatResetTime(minuteOfDay: Int): String {
    val m = minuteOfDay.coerceIn(0, 1439)
    return String.format(Locale.US, "%02d:%02d", m / 60, m % 60)
}
