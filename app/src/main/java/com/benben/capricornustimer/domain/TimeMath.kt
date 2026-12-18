package com.benben.capricornustimer.domain

import com.benben.capricornustimer.data.REPEAT_DAILY
import com.benben.capricornustimer.data.REPEAT_ONCE
import com.benben.capricornustimer.data.REPEAT_WEEKDAYS
import com.benben.capricornustimer.data.REPEAT_WEEKEND
import com.benben.capricornustimer.data.Session
import com.benben.capricornustimer.data.Task
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/** 纯时间计算：不依赖 Android，便于单元测试。 */
object TimeMath {

    fun dayOf(epochMs: Long, zone: ZoneId): LocalDate =
        Instant.ofEpochMilli(epochMs).atZone(zone).toLocalDate()

    fun startOfDay(day: LocalDate, zone: ZoneId): Long =
        day.atStartOfDay(zone).toInstant().toEpochMilli()

    fun endOfDay(day: LocalDate, zone: ZoneId): Long =
        day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

    /** 计时开始后的第一个零点；用于跨零点自动结束计时。 */
    fun firstMidnightAfter(epochMs: Long, zone: ZoneId): Long =
        endOfDay(dayOf(epochMs, zone), zone)

    /** 会话在当前时刻 [now] 的有效结束点：进行中的算到 now，尚未发生的部分不计入。 */
    fun effectiveEnd(session: Session, now: Long): Long =
        max(session.startedAt, min(now, session.endedAt ?: now))

    fun durationOf(session: Session, now: Long): Long =
        (effectiveEnd(session, now) - session.startedAt).coerceAtLeast(0L)

    /** 会话与 [rangeStart, rangeEnd) 的重叠时长。 */
    fun overlap(session: Session, rangeStart: Long, rangeEnd: Long, now: Long): Long {
        val start = max(session.startedAt, rangeStart)
        val end = min(effectiveEnd(session, now), rangeEnd)
        return (end - start).coerceAtLeast(0L)
    }

    fun durationInDay(session: Session, day: LocalDate, now: Long, zone: ZoneId): Long =
        overlap(session, startOfDay(day, zone), endOfDay(day, zone), now)

    fun isRunning(session: Session, now: Long): Boolean =
        session.endedAt == null && now >= session.startedAt

    /** 计时器样式：00:25:10。 */
    fun formatClock(ms: Long): String {
        val totalSeconds = ms.coerceAtLeast(0L) / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    }

    /** 中文紧凑样式：2 小时 5 分 / 12 分钟 / 45 秒。 */
    fun formatCompact(ms: Long): String {
        val value = ms.coerceAtLeast(0L)
        val totalMinutes = value / 60_000L
        if (totalMinutes == 0L) {
            val seconds = value / 1000L
            return if (seconds == 0L) "0 分钟" else "$seconds 秒"
        }
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours == 0L -> "$minutes 分钟"
            minutes == 0L -> "$hours 小时"
            else -> "$hours 小时 $minutes 分"
        }
    }

    /** 统计小卡片使用的极简样式：2h 05m / 35m / 0m。 */
    fun formatShort(ms: Long): String {
        val value = ms.coerceAtLeast(0L)
        if (value < 60_000L) {
            val seconds = value / 1000L
            return if (seconds == 0L) "0m" else "${seconds}s"
        }
        val totalMinutes = value / 60_000L
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return if (hours == 0L) "${minutes}m" else "${hours}h ${String.format(Locale.US, "%02d", minutes)}m"
    }
}

object Schedule {

    fun isScheduledOn(task: Task, day: LocalDate): Boolean {
        if (task.repeatMask == REPEAT_ONCE) {
            return task.onceDay == day.toEpochDay()
        }
        val bit = 1 shl (day.dayOfWeek.value - 1)
        return (task.repeatMask and bit) != 0
    }

    fun label(task: Task): String = when (task.repeatMask) {
        REPEAT_DAILY -> "每天"
        REPEAT_WEEKDAYS -> "工作日"
        REPEAT_WEEKEND -> "周末"
        REPEAT_ONCE -> "仅一次"
        else -> "自定义"
    }
}
