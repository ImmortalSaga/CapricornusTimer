package com.benben.capricornustimer.domain

import com.benben.capricornustimer.data.Session
import com.benben.capricornustimer.data.Task
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** 闭区间 [start, end] 的自然日（逻辑日）范围。 */
data class DateRange(val start: LocalDate, val end: LocalDate) {
    val days: Int get() = (ChronoUnit.DAYS.between(start, end).toInt() + 1).coerceAtLeast(1)

    operator fun contains(day: LocalDate): Boolean = !day.isBefore(start) && !day.isAfter(end)
}

enum class StatsRangePreset(val chipLabel: String, val title: String) {
    LAST_7_DAYS("近 7 天", "近 7 天"),
    LAST_30_DAYS("近 30 天", "近 30 天"),
    THIS_MONTH("月度", "本月"),
    THIS_YEAR("年度", "今年"),
    CUSTOM("自定义", "自定义区间");

    /** 截止到 [today]（含）的默认区间；自定义区间由界面状态决定，这里给出近 30 天作为默认值。 */
    fun defaultRange(today: LocalDate): DateRange = when (this) {
        LAST_7_DAYS -> DateRange(today.minusDays(6), today)
        LAST_30_DAYS -> DateRange(today.minusDays(29), today)
        THIS_MONTH -> DateRange(today.withDayOfMonth(1), today)
        THIS_YEAR -> DateRange(today.withDayOfYear(1), today)
        CUSTOM -> DateRange(today.minusDays(29), today)
    }
}

enum class TrendGranularity(val label: String) {
    DAY("日"),
    WEEK("周"),
    MONTH("月"),
}

data class TrendBucket(
    val start: LocalDate,
    val end: LocalDate,
    val totalMs: Long,
)

data class SubtaskRangeStat(
    val task: Task,
    val rangeMs: Long,
    val shareOfParent: Float,
)

data class TaskRangeStat(
    val task: Task,
    val rangeMs: Long,
    /** 顶层任务自身直接记录的时长（升级为大任务前的计时）。 */
    val ownMs: Long,
    /** 占所选区间全部时长的比例，0..1。 */
    val share: Float,
    /** 区间目标 = 每日目标 × 区间内计划天数；未设置目标或区间内无计划日时为 0。 */
    val goalMs: Long,
    val scheduledDays: Int,
    val dailyGoalMin: Int,
    val children: List<SubtaskRangeStat>,
    /** 该任务（含子任务）的历史累计时长，不受所选区间限制。 */
    val allTimeMs: Long = 0L,
) {
    val hasChildren: Boolean get() = children.isNotEmpty()
    val isProject: Boolean get() = task.isProject || hasChildren
    val hasGoal: Boolean get() = goalMs > 0L
    val goalProgress: Float get() = if (goalMs > 0L) (rangeMs.toFloat() / goalMs.toFloat()).coerceAtLeast(0f) else 0f
    val goalPercent: Int get() = if (goalMs > 0L) (rangeMs.toDouble() / goalMs.toDouble() * 100.0).roundToInt() else 0
}

data class RangeStats(
    val range: DateRange,
    val today: LocalDate,
    val totalMs: Long,
    /** 区间总时长 ÷ 区间天数（含没有记录的日子）。 */
    val dailyAverageMs: Long,
    val activeDays: Int,
    val trend: List<TrendBucket>,
    val granularity: TrendGranularity,
    /** 所有顶层任务（含区间内 0 时长的任务），按时长降序。 */
    val taskStats: List<TaskRangeStat>,
    val allTimeMs: Long,
) {
    val ranked: List<TaskRangeStat> get() = taskStats.filter { it.rangeMs > 0L }
    val goalStats: List<TaskRangeStat> get() = taskStats.filter { it.hasGoal }
    val goalTotalMs: Long get() = goalStats.sumOf { it.goalMs }
    val goalActualMs: Long get() = goalStats.sumOf { it.rangeMs }
    val goalPercent: Int
        get() = if (goalTotalMs > 0L) (goalActualMs.toDouble() / goalTotalMs.toDouble() * 100.0).roundToInt() else 0
}

object RangeStatsCalculator {

    /** 根据区间跨度提供有意义的趋势粒度（避免只有 1 根柱子的无意义视图）。 */
    fun availableGranularities(range: DateRange): List<TrendGranularity> {
        val days = range.days
        return when {
            days <= 7 -> listOf(TrendGranularity.DAY)
            days <= 62 -> listOf(TrendGranularity.DAY, TrendGranularity.WEEK)
            days <= 400 -> listOf(TrendGranularity.WEEK, TrendGranularity.MONTH)
            else -> listOf(TrendGranularity.MONTH)
        }
    }

    fun defaultGranularity(range: DateRange, preset: StatsRangePreset): TrendGranularity {
        val available = availableGranularities(range)
        return when {
            preset == StatsRangePreset.THIS_YEAR && TrendGranularity.MONTH in available -> TrendGranularity.MONTH
            TrendGranularity.DAY in available -> TrendGranularity.DAY
            TrendGranularity.WEEK in available -> TrendGranularity.WEEK
            else -> TrendGranularity.MONTH
        }
    }

    /** 把界面上的预设与自定义日期整理为合法区间：结束日期不晚于今天，开始不晚于结束。 */
    fun resolveRange(
        preset: StatsRangePreset,
        today: LocalDate,
        customStart: LocalDate? = null,
        customEnd: LocalDate? = null,
    ): DateRange {
        if (preset != StatsRangePreset.CUSTOM) return preset.defaultRange(today)
        val rawStart = customStart ?: today.minusDays(29)
        val rawEnd = customEnd ?: today
        val end = if (rawEnd.isAfter(today)) today else rawEnd
        val start = if (rawStart.isAfter(end)) end else rawStart
        return DateRange(start, end)
    }

    fun build(
        tasks: List<Task>,
        sessions: List<Session>,
        now: Long,
        zone: ZoneId,
        resetMinute: Int,
        range: DateRange,
        granularity: TrendGranularity,
    ): RangeStats {
        val days = range.days
        val rangeStartMs = TimeMath.startOfDay(range.start, zone, resetMinute)
        val rangeEndMs = TimeMath.endOfDay(range.end, zone, resetMinute)
        val rangeStartEpochDay = range.start.toEpochDay()
        val dayTotals = LongArray(days)

        // 只遍历每个会话真正覆盖的逻辑日，避免区间放大后做“会话数 × 天数”的全量笛卡尔积。
        for (session in sessions) {
            val start = max(session.startedAt, rangeStartMs)
            val end = min(TimeMath.effectiveEnd(session, now), rangeEndMs)
            if (end <= start) continue
            var day = TimeMath.dayOf(start, zone, resetMinute)
            while (!day.isAfter(range.end)) {
                val dayStart = TimeMath.startOfDay(day, zone, resetMinute)
                if (dayStart >= end) break
                val dayEnd = TimeMath.endOfDay(day, zone, resetMinute)
                val overlap = min(end, dayEnd) - max(start, dayStart)
                if (overlap > 0L) {
                    val index = (day.toEpochDay() - rangeStartEpochDay).toInt()
                    if (index in 0 until days) dayTotals[index] += overlap
                }
                day = day.plusDays(1)
            }
        }

        val sessionsByTask = sessions.groupBy { it.taskId }
        fun rangeMsOf(taskId: Long): Long =
            sessionsByTask[taskId].orEmpty().sumOf { TimeMath.overlap(it, rangeStartMs, rangeEndMs, now) }
        fun allTimeMsOf(taskId: Long): Long =
            sessionsByTask[taskId].orEmpty().sumOf { TimeMath.durationOf(it, now) }

        val childrenByParent = tasks.filter { it.parentId != null }.groupBy { it.parentId }
        val tops = tasks.filter { it.parentId == null }
            .sortedWith(compareBy<Task> { it.sortOrder }.thenBy { it.id })

        data class Raw(
            val task: Task,
            val ownMs: Long,
            val children: List<Pair<Task, Long>>,
            val rangeMs: Long,
            val ownAllTimeMs: Long,
            val childrenAllTimeMs: Long,
        )

        val raws = tops.map { top ->
            val own = rangeMsOf(top.id)
            val childTasks = childrenByParent[top.id]
                .orEmpty()
                .sortedWith(compareBy<Task> { it.sortOrder }.thenBy { it.id })
            val children = childTasks.map { it to rangeMsOf(it.id) }
            val childrenAllTime = childTasks.sumOf { allTimeMsOf(it.id) }
            Raw(top, own, children, own + children.sumOf { it.second }, allTimeMsOf(top.id), childrenAllTime)
        }
        val totalMs = raws.sumOf { it.rangeMs }

        val taskStats = raws.map { raw ->
            val task = raw.task
            val goalMin = task.dailyGoalMin.coerceAtLeast(0)
            var scheduledDays = 0
            var goalMs = 0L
            if (goalMin > 0) {
                val createdDay = TimeMath.dayOf(task.createdAt, zone, resetMinute)
                val from = if (createdDay.isAfter(range.start)) createdDay else range.start
                var day = from
                while (!day.isAfter(range.end)) {
                    if (Schedule.isScheduledOn(task, day)) scheduledDays++
                    day = day.plusDays(1)
                }
                goalMs = scheduledDays.toLong() * goalMin * 60_000L
            }
            val childStats = raw.children.map { (child, ms) ->
                SubtaskRangeStat(
                    task = child,
                    rangeMs = ms,
                    shareOfParent = if (raw.rangeMs > 0L) ms.toFloat() / raw.rangeMs.toFloat() else 0f,
                )
            }
            TaskRangeStat(
                task = task,
                rangeMs = raw.rangeMs,
                ownMs = raw.ownMs,
                share = if (totalMs > 0L) raw.rangeMs.toFloat() / totalMs.toFloat() else 0f,
                goalMs = goalMs,
                scheduledDays = scheduledDays,
                dailyGoalMin = goalMin,
                children = childStats,
                allTimeMs = raw.ownAllTimeMs + raw.childrenAllTimeMs,
            )
        }.sortedWith(compareByDescending<TaskRangeStat> { it.rangeMs }.thenBy { it.task.sortOrder }.thenBy { it.task.id })

        val dayDates = (0 until days).map { range.start.plusDays(it.toLong()) }
        val trend = bucketize(dayDates, dayTotals, range, granularity)
        val allTimeMs = sessions.sumOf { TimeMath.durationOf(it, now) }

        return RangeStats(
            range = range,
            today = TimeMath.dayOf(now, zone, resetMinute),
            totalMs = totalMs,
            dailyAverageMs = totalMs / days.toLong(),
            activeDays = dayTotals.count { it > 0L },
            trend = trend,
            granularity = granularity,
            taskStats = taskStats,
            allTimeMs = allTimeMs,
        )
    }

    private fun bucketize(
        dayDates: List<LocalDate>,
        dayTotals: LongArray,
        range: DateRange,
        granularity: TrendGranularity,
    ): List<TrendBucket> = when (granularity) {
        TrendGranularity.DAY -> dayDates.mapIndexed { index, day ->
            TrendBucket(start = day, end = day, totalMs = dayTotals[index])
        }

        TrendGranularity.WEEK -> {
            val byDay = dayDates.indices.associate { dayDates[it] to dayTotals[it] }
            val buckets = mutableListOf<TrendBucket>()
            var monday = range.start.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            while (!monday.isAfter(range.end)) {
                val weekEnd = monday.plusDays(6)
                val segStart = if (monday.isBefore(range.start)) range.start else monday
                val segEnd = if (weekEnd.isAfter(range.end)) range.end else weekEnd
                var sum = 0L
                var day = segStart
                while (!day.isAfter(segEnd)) {
                    sum += byDay[day] ?: 0L
                    day = day.plusDays(1)
                }
                buckets += TrendBucket(start = segStart, end = segEnd, totalMs = sum)
                monday = monday.plusWeeks(1)
            }
            buckets
        }

        TrendGranularity.MONTH -> {
            val buckets = mutableListOf<TrendBucket>()
            var cursor = range.start
            while (!cursor.isAfter(range.end)) {
                val month = YearMonth.from(cursor)
                val monthStart = month.atDay(1)
                val monthEnd = month.atEndOfMonth()
                val segStart = if (monthStart.isBefore(range.start)) range.start else monthStart
                val segEnd = if (monthEnd.isAfter(range.end)) range.end else monthEnd
                var sum = 0L
                var day = segStart
                while (!day.isAfter(segEnd)) {
                    val index = (day.toEpochDay() - range.start.toEpochDay()).toInt()
                    if (index in dayTotals.indices) sum += dayTotals[index]
                    day = day.plusDays(1)
                }
                buckets += TrendBucket(start = segStart, end = segEnd, totalMs = sum)
                cursor = monthEnd.plusDays(1)
            }
            buckets
        }
    }
}
