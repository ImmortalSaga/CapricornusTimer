package com.benben.capricornustimer.domain

import com.benben.capricornustimer.data.REPEAT_DAILY
import com.benben.capricornustimer.data.REPEAT_ONCE
import com.benben.capricornustimer.data.REPEAT_WEEKDAYS
import com.benben.capricornustimer.data.REPEAT_WEEKEND
import com.benben.capricornustimer.data.Session
import com.benben.capricornustimer.data.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class TimeCalculatorTest {

    private val zone: ZoneId = ZoneId.of("Asia/Shanghai")

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int, second: Int = 0): Long =
        LocalDateTime.of(year, month, day, hour, minute, second).atZone(zone).toInstant().toEpochMilli()

    private fun task(
        id: Long,
        parentId: Long? = null,
        title: String = "任务$id",
        repeatMask: Int = REPEAT_DAILY,
        onceDay: Long? = null,
        sortOrder: Int = id.toInt(),
        isProject: Boolean = false,
        createdAt: Long = 0L,
        dailyGoalMin: Int = 0,
    ) = Task(
        id = id,
        parentId = parentId,
        title = title,
        colorIndex = 0,
        repeatMask = repeatMask,
        onceDay = onceDay,
        sortOrder = sortOrder,
        createdAt = createdAt,
        isProject = isProject,
        dailyGoalMin = dailyGoalMin,
    )

    private fun session(id: Long, taskId: Long, start: Long, end: Long? = null) =
        Session(id = id, taskId = taskId, startedAt = start, endedAt = end)

    private fun rangeStats(
        tasks: List<Task>,
        sessions: List<Session>,
        now: Long,
        preset: StatsRangePreset,
        granularity: TrendGranularity? = null,
        resetMinute: Int = 0,
        customStart: LocalDate? = null,
        customEnd: LocalDate? = null,
    ): RangeStats {
        val today = TimeMath.dayOf(now, zone, resetMinute)
        val range = RangeStatsCalculator.resolveRange(preset, today, customStart, customEnd)
        val g = granularity ?: RangeStatsCalculator.defaultGranularity(range, preset)
        return RangeStatsCalculator.build(tasks, sessions, now, zone, resetMinute, range, g)
    }

    // ---------- 时间格式 ----------

    @Test
    fun formatClock_padsHoursMinutesSeconds() {
        assertEquals("00:00:00", TimeMath.formatClock(0L))
        assertEquals("00:00:59", TimeMath.formatClock(59_999L))
        assertEquals("01:01:01", TimeMath.formatClock(3_661_000L))
        assertEquals("49:00:00", TimeMath.formatClock(49L * 3_600_000L))
        assertEquals("00:00:00", TimeMath.formatClock(-500L))
    }

    @Test
    fun formatCompact_usesChineseUnits() {
        assertEquals("0 分钟", TimeMath.formatCompact(0L))
        assertEquals("45 秒", TimeMath.formatCompact(45_000L))
        assertEquals("1 分钟", TimeMath.formatCompact(60_000L))
        assertEquals("12 分钟", TimeMath.formatCompact(12L * 60_000L))
        assertEquals("1 小时", TimeMath.formatCompact(3_600_000L))
        assertEquals("1 小时 30 分", TimeMath.formatCompact(90L * 60_000L))
        assertEquals("12 小时 35 分", TimeMath.formatCompact((12L * 60 + 35) * 60_000L))
    }

    @Test
    fun formatShort_fitsStatTiles() {
        assertEquals("0m", TimeMath.formatShort(0L))
        assertEquals("45s", TimeMath.formatShort(45_000L))
        assertEquals("5m", TimeMath.formatShort(5L * 60_000L))
        assertEquals("1h 05m", TimeMath.formatShort(65L * 60_000L))
    }

    // ---------- 每日循环调度 ----------

    @Test
    fun schedule_respectsRepeatMasksAndWeekdays() {
        val friday = LocalDate.of(2026, 12, 18)
        val saturday = LocalDate.of(2026, 12, 19)
        val sunday = LocalDate.of(2026, 12, 20)
        val monday = LocalDate.of(2026, 12, 21)
        assertEquals(5, friday.dayOfWeek.value)

        val daily = task(1, repeatMask = REPEAT_DAILY)
        val weekdays = task(2, repeatMask = REPEAT_WEEKDAYS)
        val weekend = task(3, repeatMask = REPEAT_WEEKEND)
        val once = task(4, repeatMask = REPEAT_ONCE, onceDay = friday.toEpochDay())

        assertTrue(Schedule.isScheduledOn(daily, friday))
        assertTrue(Schedule.isScheduledOn(daily, sunday))

        assertTrue(Schedule.isScheduledOn(weekdays, friday))
        assertTrue(Schedule.isScheduledOn(weekdays, monday))
        assertFalse(Schedule.isScheduledOn(weekdays, saturday))
        assertFalse(Schedule.isScheduledOn(weekdays, sunday))

        assertFalse(Schedule.isScheduledOn(weekend, friday))
        assertTrue(Schedule.isScheduledOn(weekend, saturday))
        assertTrue(Schedule.isScheduledOn(weekend, sunday))

        assertTrue(Schedule.isScheduledOn(once, friday))
        assertFalse(Schedule.isScheduledOn(once, saturday))

        assertEquals("每天", Schedule.label(daily))
        assertEquals("工作日", Schedule.label(weekdays))
        assertEquals("周末", Schedule.label(weekend))
        assertEquals("仅一次", Schedule.label(once))
    }

    // ---------- 每日清零 & 历史累计 ----------

    @Test
    fun todayResetsOnNewDayWhileTotalPersists() {
        val tasks = listOf(task(1))
        val sessions = listOf(
            session(1, 1, at(2026, 12, 17, 23, 50), at(2026, 12, 17, 23, 59)), // 9 分钟
            session(2, 1, at(2026, 12, 18, 0, 10), at(2026, 12, 18, 0, 15)),   // 5 分钟
        )

        val onDay2 = TimeCalculator.buildToday(tasks, sessions, at(2026, 12, 18, 12, 0), zone)
        assertEquals(LocalDate.of(2026, 12, 18), onDay2.day)
        assertEquals(5L * 60_000L, onDay2.todayTotalMs)
        assertEquals(14L * 60_000L, onDay2.topLevel.single().totalMs)

        val onDay3 = TimeCalculator.buildToday(tasks, sessions, at(2026, 12, 19, 0, 0, 1), zone)
        assertEquals(0L, onDay3.todayTotalMs)
        assertEquals(14L * 60_000L, onDay3.topLevel.single().totalMs)
    }

    @Test
    fun runningTimerCountsUpToNowAndDoesNotCountFuture() {
        val tasks = listOf(task(1))
        val sessions = listOf(session(1, 1, at(2026, 12, 18, 10, 0), null))

        val tenMinutesLater = TimeCalculator.buildToday(tasks, sessions, at(2026, 12, 18, 10, 10), zone)
        val leaf = tenMinutesLater.topLevel.single()
        assertTrue(leaf.isRunning)
        assertEquals(10L * 60_000L, leaf.todayMs)
        assertEquals(10L * 60_000L, tenMinutesLater.todayTotalMs)

        // 时钟回拨等异常情况下不产生负数
        val beforeStart = TimeCalculator.buildToday(tasks, sessions, at(2026, 12, 18, 9, 59), zone)
        assertEquals(0L, beforeStart.topLevel.single().todayMs)
    }

    // ---------- 大任务 & 子任务独立计时 ----------

    @Test
    fun projectAggregatesConcurrentSubtasksAndKeepsThemIndependent() {
        val project = task(1, title = "深度学习", isProject = true)
        val reading = task(2, parentId = 1, title = "文献阅读", sortOrder = 0)
        val coding = task(3, parentId = 1, title = "代码实践", sortOrder = 1)
        val tasks = listOf(project, reading, coding)

        val now = at(2026, 12, 18, 10, 5)
        val sessions = listOf(
            session(1, 2, at(2026, 12, 18, 10, 0), null),  // 5 分钟，计时中
            session(2, 3, at(2026, 12, 18, 10, 2), null),  // 3 分钟，计时中
        )

        val overview = TimeCalculator.buildToday(tasks, sessions, now, zone)
        val summary = overview.topLevel.single()
        assertEquals(8L * 60_000L, summary.todayMs)
        assertEquals(8L * 60_000L, summary.totalMs)
        assertEquals(2, summary.runningCount)
        assertEquals(2, overview.runningCount)
        assertEquals(8L * 60_000L, overview.todayTotalMs)

        val childReading = summary.children[0]
        val childCoding = summary.children[1]
        assertEquals(5L * 60_000L, childReading.todayMs)
        assertTrue(childReading.running)
        assertEquals(3L * 60_000L, childCoding.todayMs)
        assertTrue(childCoding.running)
        assertTrue(summary.isProject)
    }

    @Test
    fun stoppingOneSubtaskDoesNotAffectTheOther() {
        val tasks = listOf(
            task(1, isProject = true),
            task(2, parentId = 1, sortOrder = 0),
            task(3, parentId = 1, sortOrder = 1),
        )
        val now = at(2026, 12, 18, 10, 10)
        val sessions = listOf(
            session(1, 2, at(2026, 12, 18, 10, 0), null),                // 仍在计时：10 分钟
            session(2, 3, at(2026, 12, 18, 10, 0), at(2026, 12, 18, 10, 4)), // 已停止：4 分钟
        )
        val summary = TimeCalculator.buildToday(tasks, sessions, now, zone).topLevel.single()
        assertEquals(14L * 60_000L, summary.todayMs)
        assertEquals(1, summary.runningCount)
        assertEquals(10L * 60_000L, summary.children[0].todayMs)
        assertTrue(summary.children[0].running)
        assertEquals(4L * 60_000L, summary.children[1].todayMs)
        assertFalse(summary.children[1].running)
    }

    @Test
    fun convertedTaskKeepsDirectTimeAlongsideSubtaskTime() {
        val project = task(1, isProject = true)
        val childA = task(2, parentId = 1, sortOrder = 0)
        val childB = task(3, parentId = 1, sortOrder = 1)
        val tasks = listOf(project, childA, childB)
        val sessions = listOf(
            session(1, 1, at(2026, 12, 18, 8, 0), at(2026, 12, 18, 8, 10)),  // 升级前直接记录 10 分钟
            session(2, 2, at(2026, 12, 18, 9, 0), at(2026, 12, 18, 9, 5)),   // 子任务 5 分钟
        )
        val summary = TimeCalculator.buildToday(tasks, sessions, at(2026, 12, 18, 12, 0), zone).topLevel.single()
        assertEquals(10L * 60_000L, summary.ownTodayMs)
        assertEquals(15L * 60_000L, summary.todayMs)
        assertTrue(summary.hasDirectTime)
        assertEquals(15L * 60_000L, summary.last7.last())
        assertEquals(0L, summary.children[1].todayMs)
    }

    @Test
    fun emptyProjectIsPresentOnTodayButHasNoTimeAndCannotRun() {
        val project = task(1, title = "新项目", isProject = true)
        val overview = TimeCalculator.buildToday(listOf(project), emptyList(), at(2026, 12, 18, 12, 0), zone)
        val summary = overview.topLevel.single()
        assertTrue(summary.isProject)
        assertTrue(summary.children.isEmpty())
        assertEquals(0L, summary.todayMs)
        assertEquals(0, summary.runningCount)
        assertFalse(Schedule.label(project).isEmpty())
    }

    // ---------- 跨零点 / 跨重置点拆分 ----------

    @Test
    fun sessionCrossingMidnightIsSplitAcrossDays() {
        val tasks = listOf(task(1))
        val sessions = listOf(session(1, 1, at(2026, 12, 17, 23, 50), at(2026, 12, 18, 0, 20)))

        val day1 = TimeCalculator.buildToday(tasks, sessions, at(2026, 12, 17, 23, 55), zone)
        assertEquals(5L * 60_000L, day1.todayTotalMs) // 只统计到当前时刻

        val day2 = TimeCalculator.buildToday(tasks, sessions, at(2026, 12, 18, 1, 0), zone)
        assertEquals(20L * 60_000L, day2.todayTotalMs)
        assertEquals(30L * 60_000L, day2.topLevel.single().totalMs)

        val stats = rangeStats(tasks, sessions, at(2026, 12, 18, 1, 0), StatsRangePreset.LAST_7_DAYS, TrendGranularity.DAY)
        assertEquals(10L * 60_000L, stats.trend[stats.trend.lastIndex - 1].totalMs)
        assertEquals(20L * 60_000L, stats.trend.last().totalMs)
    }

    @Test
    fun firstMidnightAfter_returnsNextLocalDayStart() {
        val start = at(2026, 12, 17, 23, 50)
        val expected = at(2026, 12, 18, 0, 0)
        assertEquals(expected, TimeMath.firstMidnightAfter(start, zone))

        // 纽约 2026-03-08 进入夏令时，当天只有 23 小时；零点仍应落在次日 00:00。
        val ny = ZoneId.of("America/New_York")
        val dstDay = LocalDate.of(2026, 3, 8)
        val dstDayStart = TimeMath.startOfDay(dstDay, ny)
        val dstMidnight = TimeMath.firstMidnightAfter(LocalDateTime.of(2026, 3, 8, 0, 30).atZone(ny).toInstant().toEpochMilli(), ny)
        assertEquals(23L * 3_600_000L, dstMidnight - dstDayStart)
    }

    // ---------- 修仙模式：04:00 重置 ----------

    @Test
    fun resetHour4_movesLogicalDayBoundaryToFourAm() {
        assertEquals(LocalDate.of(2026, 12, 18), TimeMath.dayOf(at(2026, 12, 19, 3, 59), zone, resetMinute = 240))
        assertEquals(LocalDate.of(2026, 12, 19), TimeMath.dayOf(at(2026, 12, 19, 4, 0), zone, resetMinute = 240))
        assertEquals(at(2026, 12, 19, 4, 0), TimeMath.startOfDay(LocalDate.of(2026, 12, 19), zone, resetMinute = 240))
        assertEquals(at(2026, 12, 19, 4, 0), TimeMath.firstResetAfter(at(2026, 12, 18, 23, 50), zone, resetMinute = 240))
        // 零点之后、凌晨四点之前仍属于前一个逻辑日
        val tasks = listOf(task(1))
        val sessions = listOf(session(1, 1, at(2026, 12, 18, 23, 0), at(2026, 12, 19, 1, 0))) // 2 小时
        val beforeFour = TimeCalculator.buildToday(tasks, sessions, at(2026, 12, 19, 2, 0), zone, resetMinute = 240)
        assertEquals(LocalDate.of(2026, 12, 18), beforeFour.day)
        assertEquals(2L * 3_600_000L, beforeFour.todayTotalMs)
        val afterFour = TimeCalculator.buildToday(tasks, sessions, at(2026, 12, 19, 4, 1), zone, resetMinute = 240)
        assertEquals(LocalDate.of(2026, 12, 19), afterFour.day)
        assertEquals(0L, afterFour.todayTotalMs)
    }

    @Test
    fun resetHour4_sessionCrossingFourAmSplitsAcrossLogicalDays() {
        val tasks = listOf(task(1))
        val sessions = listOf(session(1, 1, at(2026, 12, 19, 3, 30), at(2026, 12, 19, 4, 30)))

        val beforeReset = TimeCalculator.buildToday(tasks, sessions, at(2026, 12, 19, 3, 50), zone, resetMinute = 240)
        assertEquals(LocalDate.of(2026, 12, 18), beforeReset.day)
        assertEquals(20L * 60_000L, beforeReset.todayTotalMs)

        val afterReset = TimeCalculator.buildToday(tasks, sessions, at(2026, 12, 19, 4, 10), zone, resetMinute = 240)
        assertEquals(LocalDate.of(2026, 12, 19), afterReset.day)
        assertEquals(10L * 60_000L, afterReset.todayTotalMs)
        assertEquals(40L * 60_000L, afterReset.topLevel.single().totalMs)

        val stats = RangeStatsCalculator.build(
            tasks, sessions, at(2026, 12, 19, 5, 0), zone, resetMinute = 240,
            range = DateRange(LocalDate.of(2026, 12, 17), LocalDate.of(2026, 12, 19)),
            granularity = TrendGranularity.DAY,
        )
        assertEquals(0L, stats.trend[0].totalMs)
        assertEquals(30L * 60_000L, stats.trend[1].totalMs)
        assertEquals(30L * 60_000L, stats.trend[2].totalMs)
        assertEquals(60L * 60_000L, stats.totalMs)
        assertEquals(3, stats.range.days)
    }

    @Test
    fun resetHour4_isDstSafeAroundSpringForward() {
        val ny = ZoneId.of("America/New_York")
        val mar7 = LocalDate.of(2026, 3, 7)
        val mar8Start = TimeMath.startOfDay(LocalDate.of(2026, 3, 8), ny, resetMinute = 240)
        val mar7Start = TimeMath.startOfDay(mar7, ny, resetMinute = 240)
        // 3 月 8 日凌晨 2 点进入夏令时，3 月 7 日的逻辑日只有 23 小时
        assertEquals(23L * 3_600_000L, mar8Start - mar7Start)
        assertEquals(mar7, TimeMath.dayOf(mar8Start - 1, ny, resetMinute = 240))
        assertEquals(LocalDate.of(2026, 3, 8), TimeMath.dayOf(mar8Start, ny, resetMinute = 240))
    }

    // ---------- 统计区间与趋势 ----------

    @Test
    fun rangePresets_resolveToExpectedWindows() {
        val today = LocalDate.of(2026, 12, 18)
        assertEquals(DateRange(LocalDate.of(2026, 12, 12), today), StatsRangePreset.LAST_7_DAYS.defaultRange(today))
        assertEquals(7, StatsRangePreset.LAST_7_DAYS.defaultRange(today).days)
        assertEquals(DateRange(LocalDate.of(2026, 11, 19), today), StatsRangePreset.LAST_30_DAYS.defaultRange(today))
        assertEquals(30, StatsRangePreset.LAST_30_DAYS.defaultRange(today).days)
        assertEquals(DateRange(LocalDate.of(2026, 12, 1), today), StatsRangePreset.THIS_MONTH.defaultRange(today))
        assertEquals(DateRange(LocalDate.of(2026, 1, 1), today), StatsRangePreset.THIS_YEAR.defaultRange(today))

        // 自定义区间：结束日期不晚于今天；开始晚于结束时收敛到结束日
        assertEquals(
            DateRange(LocalDate.of(2026, 12, 10), today),
            RangeStatsCalculator.resolveRange(
                StatsRangePreset.CUSTOM, today,
                customStart = LocalDate.of(2026, 12, 10),
                customEnd = LocalDate.of(2026, 12, 25),
            ),
        )
        assertEquals(
            DateRange(today, today),
            RangeStatsCalculator.resolveRange(
                StatsRangePreset.CUSTOM, today,
                customStart = LocalDate.of(2026, 12, 20),
                customEnd = today,
            ),
        )
    }

    @Test
    fun trendGranularityChoices_matchRangeSpan() {
        val today = LocalDate.of(2026, 12, 18)
        val last7 = DateRange(today.minusDays(6), today)
        val last30 = DateRange(today.minusDays(29), today)
        val year = DateRange(LocalDate.of(2026, 1, 1), today)
        val custom100 = DateRange(today.minusDays(99), today)

        assertEquals(listOf(TrendGranularity.DAY), RangeStatsCalculator.availableGranularities(last7))
        assertEquals(listOf(TrendGranularity.DAY, TrendGranularity.WEEK), RangeStatsCalculator.availableGranularities(last30))
        assertEquals(listOf(TrendGranularity.WEEK, TrendGranularity.MONTH), RangeStatsCalculator.availableGranularities(year))
        assertEquals(listOf(TrendGranularity.WEEK, TrendGranularity.MONTH), RangeStatsCalculator.availableGranularities(custom100))

        assertEquals(TrendGranularity.DAY, RangeStatsCalculator.defaultGranularity(last30, StatsRangePreset.LAST_30_DAYS))
        assertEquals(TrendGranularity.MONTH, RangeStatsCalculator.defaultGranularity(year, StatsRangePreset.THIS_YEAR))
        assertEquals(TrendGranularity.WEEK, RangeStatsCalculator.defaultGranularity(custom100, StatsRangePreset.CUSTOM))
    }

    @Test
    fun last7Stats_aggregatesWindowAverageActiveDaysAndShares() {
        val tasks = listOf(task(1, title = "阅读", sortOrder = 1), task(2, title = "运动", sortOrder = 2))
        val sessions = listOf(
            session(1, 1, at(2026, 12, 11, 10, 0), at(2026, 12, 11, 10, 30)), // 窗口外：30 分钟
            session(2, 1, at(2026, 12, 12, 10, 0), at(2026, 12, 12, 10, 20)), // 窗口内：20 分钟
            session(3, 2, at(2026, 12, 18, 9, 0), at(2026, 12, 18, 9, 15)),   // 今天：15 分钟
        )
        val stats = rangeStats(tasks, sessions, at(2026, 12, 18, 12, 0), StatsRangePreset.LAST_7_DAYS)

        assertEquals(DateRange(LocalDate.of(2026, 12, 12), LocalDate.of(2026, 12, 18)), stats.range)
        assertEquals(7, stats.trend.size)
        assertEquals(35L * 60_000L, stats.totalMs)
        assertEquals(5L * 60_000L, stats.dailyAverageMs)
        assertEquals(2, stats.activeDays)
        assertEquals(65L * 60_000L, stats.allTimeMs)
        assertEquals(35L * 60_000L, stats.trend.sumOf { it.totalMs })

        // 区间排行：阅读 20 分钟（占 4/7），运动 15 分钟（占 3/7）
        assertEquals(2, stats.ranked.size)
        assertEquals(1L, stats.ranked[0].task.id)
        assertEquals(20L * 60_000L, stats.ranked[0].rangeMs)
        assertEquals(20f / 35f, stats.ranked[0].share, 0.0001f)
        assertEquals(2L, stats.ranked[1].task.id)
        assertEquals(15L * 60_000L, stats.ranked[1].rangeMs)
        assertEquals(15f / 35f, stats.ranked[1].share, 0.0001f)
        assertEquals(stats.ranked[0].share + stats.ranked[1].share, 1f, 0.0001f)
    }

    @Test
    fun last30Stats_includesOlderSessionsButExcludesOutsideRange() {
        val tasks = listOf(
            task(1, title = "阅读", sortOrder = 0),
            task(2, title = "运动", sortOrder = 1),
            task(3, title = "学习", sortOrder = 2, isProject = true),
            task(4, parentId = 3, title = "文献阅读", sortOrder = 0),
        )
        val sessions = listOf(
            session(1, 1, at(2026, 11, 1, 10, 0), at(2026, 11, 1, 11, 0)),   // 30 天窗口外：60 分钟
            session(2, 1, at(2026, 11, 20, 10, 0), at(2026, 11, 20, 10, 30)), // 窗口内：30 分钟
            session(3, 1, at(2026, 12, 18, 10, 0), at(2026, 12, 18, 10, 15)), // 今天：15 分钟
            session(4, 2, at(2026, 12, 10, 10, 0), at(2026, 12, 10, 10, 20)), // 20 分钟
            session(5, 4, at(2026, 12, 18, 11, 0), at(2026, 12, 18, 11, 40)), // 子任务 40 分钟
        )
        val now = at(2026, 12, 18, 12, 0)
        val stats = rangeStats(tasks, sessions, now, StatsRangePreset.LAST_30_DAYS)

        assertEquals(DateRange(LocalDate.of(2026, 11, 19), LocalDate.of(2026, 12, 18)), stats.range)
        assertEquals(30, stats.range.days)
        assertEquals(105L * 60_000L, stats.totalMs) // 30 + 15 + 20 + 40
        assertEquals(105L * 60_000L / 30L, stats.dailyAverageMs)
        assertEquals(3, stats.activeDays) // 11-20、12-10、12-18
        assertEquals(165L * 60_000L, stats.allTimeMs) // 含窗口外的 60 分钟
        assertEquals(30, stats.trend.size)

        // 子任务时长汇总进父任务，并按顶层任务计算占比
        assertEquals(3, stats.ranked.size)
        assertEquals(1L, stats.ranked[0].task.id)
        assertEquals(45L * 60_000L, stats.ranked[0].rangeMs)
        assertEquals(45f / 105f, stats.ranked[0].share, 0.0001f)
        assertEquals(3L, stats.ranked[1].task.id)
        assertEquals(40L * 60_000L, stats.ranked[1].rangeMs)
        assertEquals(40f / 105f, stats.ranked[1].share, 0.0001f)
        assertEquals(2L, stats.ranked[2].task.id)
        assertEquals(20f / 105f, stats.ranked[2].share, 0.0001f)
        val project = stats.ranked[1]
        assertEquals(1, project.children.size)
        assertEquals(40L * 60_000L, project.children[0].rangeMs)
        assertEquals(1f, project.children[0].shareOfParent, 0.0001f)
        assertEquals(0L, project.ownMs)
    }

    @Test
    fun weeklyTrendBucketsSplitByNaturalWeeksAndClipRange() {
        val tasks = listOf(task(1))
        val sessions = listOf(
            session(1, 1, at(2026, 12, 10, 9, 0), at(2026, 12, 10, 9, 10)),  // 周四 10m
            session(2, 1, at(2026, 12, 13, 9, 0), at(2026, 12, 13, 9, 5)),    // 周日 5m
            session(3, 1, at(2026, 12, 14, 9, 0), at(2026, 12, 14, 9, 20)),   // 周一 20m
            session(4, 1, at(2026, 12, 20, 9, 0), at(2026, 12, 20, 9, 15)),   // 周日 15m
            session(5, 1, at(2026, 12, 21, 9, 0), at(2026, 12, 21, 9, 30)),   // 周一 30m
            session(6, 1, at(2026, 12, 23, 9, 0), at(2026, 12, 23, 9, 25)),   // 周三 25m
        )
        val range = DateRange(LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 23))
        val stats = RangeStatsCalculator.build(
            tasks, sessions, at(2026, 12, 24, 0, 0), zone, resetMinute = 0, range = range, granularity = TrendGranularity.WEEK,
        )

        assertEquals(3, stats.trend.size)
        assertEquals(LocalDate.of(2026, 12, 10), stats.trend[0].start)
        assertEquals(LocalDate.of(2026, 12, 13), stats.trend[0].end)
        assertEquals(15L * 60_000L, stats.trend[0].totalMs)
        assertEquals(LocalDate.of(2026, 12, 14), stats.trend[1].start)
        assertEquals(LocalDate.of(2026, 12, 20), stats.trend[1].end)
        assertEquals(35L * 60_000L, stats.trend[1].totalMs)
        assertEquals(LocalDate.of(2026, 12, 21), stats.trend[2].start)
        assertEquals(LocalDate.of(2026, 12, 23), stats.trend[2].end)
        assertEquals(55L * 60_000L, stats.trend[2].totalMs)
        assertEquals(stats.totalMs, stats.trend.sumOf { it.totalMs })
    }

    @Test
    fun monthlyTrendBucketsAggregateAcrossMonths() {
        val tasks = listOf(task(1))
        val sessions = listOf(
            session(1, 1, at(2026, 11, 20, 9, 0), at(2026, 11, 20, 9, 10)),  // 10m
            session(2, 1, at(2026, 12, 5, 9, 0), at(2026, 12, 5, 9, 20)),    // 20m
            session(3, 1, at(2026, 12, 31, 23, 30), at(2026, 12, 31, 23, 59)), // 29m
            session(4, 1, at(2027, 1, 1, 0, 0), at(2027, 1, 1, 0, 15)),      // 15m
            session(5, 1, at(2027, 2, 10, 9, 0), at(2027, 2, 10, 9, 25)),    // 25m
        )
        val range = DateRange(LocalDate.of(2026, 11, 15), LocalDate.of(2027, 2, 10))
        val stats = RangeStatsCalculator.build(
            tasks, sessions, at(2027, 2, 10, 12, 0), zone, resetMinute = 0, range = range, granularity = TrendGranularity.MONTH,
        )

        assertEquals(4, stats.trend.size)
        assertEquals(LocalDate.of(2026, 11, 15), stats.trend[0].start)
        assertEquals(LocalDate.of(2026, 11, 30), stats.trend[0].end)
        assertEquals(10L * 60_000L, stats.trend[0].totalMs)
        assertEquals(LocalDate.of(2026, 12, 1), stats.trend[1].start)
        assertEquals(LocalDate.of(2026, 12, 31), stats.trend[1].end)
        assertEquals(49L * 60_000L, stats.trend[1].totalMs)
        assertEquals(LocalDate.of(2027, 1, 1), stats.trend[2].start)
        assertEquals(15L * 60_000L, stats.trend[2].totalMs)
        assertEquals(LocalDate.of(2027, 2, 1), stats.trend[3].start)
        assertEquals(LocalDate.of(2027, 2, 10), stats.trend[3].end)
        assertEquals(25L * 60_000L, stats.trend[3].totalMs)
        assertEquals(stats.totalMs, stats.trend.sumOf { it.totalMs })
    }

    @Test
    fun customRange_excludesOutOfRangeAndKeepsPartialOverlap() {
        val tasks = listOf(task(1))
        val sessions = listOf(
            session(1, 1, at(2026, 12, 5, 23, 30), at(2026, 12, 6, 0, 30)), // 跨入 12-06 的 30m
            session(2, 1, at(2026, 12, 9, 10, 0), at(2026, 12, 9, 11, 0)),   // 60m
            session(3, 1, at(2026, 12, 11, 0, 30), at(2026, 12, 11, 1, 0)),  // 区间外
        )
        val stats = RangeStatsCalculator.build(
            tasks, sessions, at(2026, 12, 18, 12, 0), zone, resetMinute = 0,
            range = DateRange(LocalDate.of(2026, 12, 6), LocalDate.of(2026, 12, 10)),
            granularity = TrendGranularity.DAY,
        )
        assertEquals(90L * 60_000L, stats.totalMs)
        assertEquals(5, stats.trend.size)
        assertEquals(listOf(30L, 0L, 0L, 60L, 0L).map { it * 60_000L }, stats.trend.map { it.totalMs })
        assertEquals(2, stats.activeDays)
        assertEquals(18L * 60_000L, stats.dailyAverageMs)
    }

    // ---------- 目标与实际对比 ----------

    @Test
    fun goal_comparesActualAgainstDailyGoalTimesScheduledDays() {
        val tasks = listOf(
            task(1, title = "每天", sortOrder = 0, dailyGoalMin = 30, createdAt = at(2026, 12, 10, 9, 0)),
            task(2, title = "工作日", sortOrder = 1, repeatMask = REPEAT_WEEKDAYS, dailyGoalMin = 60, createdAt = at(2026, 12, 14, 9, 0)),
            task(3, title = "周末", sortOrder = 2, repeatMask = REPEAT_WEEKEND, dailyGoalMin = 20, createdAt = at(2026, 12, 1, 9, 0)),
            task(4, title = "仅一次", sortOrder = 3, repeatMask = REPEAT_ONCE, onceDay = LocalDate.of(2026, 12, 16).toEpochDay(), dailyGoalMin = 45, createdAt = at(2026, 12, 16, 9, 0)),
            task(5, title = "无目标", sortOrder = 4, createdAt = at(2026, 12, 1, 9, 0)),
        )
        val sessions = listOf(
            session(1, 1, at(2026, 12, 13, 9, 0), at(2026, 12, 13, 10, 0)),    // 60m
            session(2, 1, at(2026, 12, 18, 9, 0), at(2026, 12, 18, 10, 20)),   // 80m → 合计 140m
            session(3, 2, at(2026, 12, 15, 9, 0), at(2026, 12, 15, 14, 30)),   // 330m
            session(4, 3, at(2026, 12, 12, 9, 0), at(2026, 12, 12, 9, 10)),    // 10m
            session(5, 4, at(2026, 12, 16, 9, 0), at(2026, 12, 16, 9, 45)),    // 45m
            session(6, 5, at(2026, 12, 17, 9, 0), at(2026, 12, 17, 10, 40)),   // 100m
        )
        val stats = rangeStats(tasks, sessions, at(2026, 12, 18, 23, 0), StatsRangePreset.LAST_7_DAYS)

        val byId = stats.taskStats.associateBy { it.task.id }
        // 每天：7 天 × 30 分钟 = 210 分钟
        assertEquals(7, byId.getValue(1).scheduledDays)
        assertEquals(210L * 60_000L, byId.getValue(1).goalMs)
        assertEquals(140L * 60_000L, byId.getValue(1).rangeMs)
        assertEquals(67, byId.getValue(1).goalPercent)
        // 工作日：从创建日 12-14（周一）到 12-18（周五）共 5 个计划日 × 60 分钟 = 300 分钟
        assertEquals(5, byId.getValue(2).scheduledDays)
        assertEquals(300L * 60_000L, byId.getValue(2).goalMs)
        assertEquals(110, byId.getValue(2).goalPercent)
        // 周末：12-12、12-13 两天 × 20 分钟 = 40 分钟
        assertEquals(2, byId.getValue(3).scheduledDays)
        assertEquals(40L * 60_000L, byId.getValue(3).goalMs)
        assertEquals(25, byId.getValue(3).goalPercent)
        // 仅一次：只计 1 天 × 45 分钟
        assertEquals(1, byId.getValue(4).scheduledDays)
        assertEquals(45L * 60_000L, byId.getValue(4).goalMs)
        assertEquals(100, byId.getValue(4).goalPercent)
        // 无目标不参与目标对比
        assertFalse(byId.getValue(5).hasGoal)
        assertEquals(0L, byId.getValue(5).goalMs)
        assertTrue(byId.getValue(5).rangeMs > 0L)

        assertEquals(4, stats.goalStats.size)
        assertEquals((210L + 300L + 40L + 45L) * 60_000L, stats.goalTotalMs)
        assertEquals((140L + 330L + 10L + 45L) * 60_000L, stats.goalActualMs)
        assertEquals(88, stats.goalPercent) // 525 / 595 ≈ 88.2%
        // 排行仍包含所有有时长的任务（含无目标的任务）
        assertEquals(5, stats.ranked.size)
    }

    @Test
    fun goal_withNoScheduledDayInRangeIsNotCompared() {
        val weekendTask = task(
            1, title = "周末阅读", repeatMask = REPEAT_WEEKEND, dailyGoalMin = 30,
            createdAt = at(2026, 12, 1, 9, 0),
        )
        // 2026-12-14（周一）~ 12-18（周五）没有周末
        val stats = RangeStatsCalculator.build(
            listOf(weekendTask), emptyList(), at(2026, 12, 18, 12, 0), zone, resetMinute = 0,
            range = DateRange(LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 18)),
            granularity = TrendGranularity.DAY,
        )
        val stat = stats.taskStats.single()
        assertEquals(0, stat.scheduledDays)
        assertEquals(0L, stat.goalMs)
        assertFalse(stat.hasGoal)
        assertTrue(stats.goalStats.isEmpty())
    }

    @Test
    fun goal_usesLogicalDayBoundaryWhenXianxiaModeIsOn() {
        // 12-19 02:00 在修仙模式下仍属于 12-18 逻辑日，这天的 20 分钟计入 12-18 目标日
        val task = task(1, title = "阅读", dailyGoalMin = 30, createdAt = at(2026, 12, 1, 9, 0))
        val sessions = listOf(session(1, 1, at(2026, 12, 19, 1, 0), at(2026, 12, 19, 1, 20)))
        val stats = rangeStats(
            listOf(task), sessions, at(2026, 12, 19, 2, 0), StatsRangePreset.LAST_7_DAYS,
            resetMinute = 240,
        )
        assertEquals(DateRange(LocalDate.of(2026, 12, 12), LocalDate.of(2026, 12, 18)), stats.range)
        val stat = stats.taskStats.single()
        assertEquals(7, stat.scheduledDays) // 12-12 ~ 12-18
        assertEquals(210L * 60_000L, stat.goalMs)
        assertEquals(20L * 60_000L, stat.rangeMs)
        assertEquals(LocalDate.of(2026, 12, 18), stats.trend.last().start)
        assertEquals(20L * 60_000L, stats.trend.last().totalMs)
    }

    @Test
    fun inactiveOneOffStillAppearsInRangeStatsButNotToday() {
        val friday = LocalDate.of(2026, 12, 18)
        val oneOff = task(1, title = "一次性任务", repeatMask = REPEAT_ONCE, onceDay = friday.toEpochDay())
        val tasks = listOf(oneOff)
        val sessions = listOf(session(1, 1, at(2026, 12, 18, 9, 0), at(2026, 12, 18, 9, 30)))

        val today = TimeCalculator.buildToday(tasks, sessions, at(2026, 12, 19, 9, 0), zone)
        assertTrue(today.topLevel.isEmpty())
        assertEquals(0L, today.todayTotalMs)

        val stats = rangeStats(tasks, sessions, at(2026, 12, 19, 9, 0), StatsRangePreset.LAST_7_DAYS)
        assertEquals(1, stats.ranked.size)
        assertEquals(30L * 60_000L, stats.ranked.single().rangeMs)
        assertEquals(30L * 60_000L, stats.totalMs)
        assertEquals(30L * 60_000L, stats.allTimeMs)
        assertEquals(0L, stats.trend.last().totalMs)
        assertEquals(30L * 60_000L, stats.trend[stats.trend.lastIndex - 1].totalMs)
    }

    @Test
    fun resetMinute_arbitraryTime_supportsHourAndMinuteGranularity() {
        // 04:30 重置 = 270 分钟。03:59 属于前一天，04:30 属于当天。
        assertEquals(LocalDate.of(2026, 12, 18), TimeMath.dayOf(at(2026, 12, 19, 4, 29), zone, 270))
        assertEquals(LocalDate.of(2026, 12, 19), TimeMath.dayOf(at(2026, 12, 19, 4, 30), zone, 270))
        assertEquals(at(2026, 12, 19, 4, 30), TimeMath.startOfDay(LocalDate.of(2026, 12, 19), zone, 270))
        assertEquals(at(2026, 12, 19, 4, 30), TimeMath.firstResetAfter(at(2026, 12, 18, 23, 50), zone, 270))
    }

    @Test
    fun resetMinute_arbitraryTime_splitsCrossingSession() {
        val task = task(1, title = "阅读")
        // 04:00 开始，跨过 04:30 重置点到 05:00：30 分钟计入 12-18，30 分钟计入 12-19。
        val sessions = listOf(session(1, 1, at(2026, 12, 19, 4, 0), at(2026, 12, 19, 5, 0)))
        val before = TimeCalculator.buildToday(listOf(task), sessions, at(2026, 12, 19, 4, 10), zone, 270)
        assertEquals(10L * 60_000L, before.todayTotalMs) // 尚未到重置点，只算到今天 04:10
        val after = TimeCalculator.buildToday(listOf(task), sessions, at(2026, 12, 19, 5, 0), zone, 270)
        assertEquals(30L * 60_000L, after.todayTotalMs) // 重置点之后的 30 分钟
    }
}
