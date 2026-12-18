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
    ) = Task(
        id = id,
        parentId = parentId,
        title = title,
        colorIndex = 0,
        repeatMask = repeatMask,
        onceDay = onceDay,
        sortOrder = sortOrder,
        createdAt = 0L,
        isProject = isProject,
    )

    private fun session(id: Long, taskId: Long, start: Long, end: Long? = null) =
        Session(id = id, taskId = taskId, startedAt = start, endedAt = end)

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

    // ---------- 跨零点拆分 ----------

    @Test
    fun sessionCrossingMidnightIsSplitAcrossDays() {
        val tasks = listOf(task(1))
        val sessions = listOf(session(1, 1, at(2026, 12, 17, 23, 50), at(2026, 12, 18, 0, 20)))

        val day1 = TimeCalculator.buildToday(tasks, sessions, at(2026, 12, 17, 23, 55), zone)
        assertEquals(5L * 60_000L, day1.todayTotalMs) // 只统计到当前时刻

        val day2 = TimeCalculator.buildToday(tasks, sessions, at(2026, 12, 18, 1, 0), zone)
        assertEquals(20L * 60_000L, day2.todayTotalMs)
        assertEquals(30L * 60_000L, day2.topLevel.single().totalMs)

        val stats = TimeCalculator.buildStats(tasks, sessions, at(2026, 12, 18, 1, 0), zone)
        assertEquals(10L * 60_000L, stats.weekDays[stats.weekDays.lastIndex - 1].totalMs)
        assertEquals(20L * 60_000L, stats.weekDays.last().totalMs)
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

    // ---------- 统计页聚合 ----------

    @Test
    fun statsWeekWindowAndRankingAreCorrect() {
        val tasks = listOf(task(1, title = "阅读", sortOrder = 1), task(2, title = "运动", sortOrder = 2))
        val sessions = listOf(
            session(1, 1, at(2026, 12, 11, 10, 0), at(2026, 12, 11, 10, 30)), // 窗口外：30 分钟
            session(2, 1, at(2026, 12, 12, 10, 0), at(2026, 12, 12, 10, 20)), // 窗口内：20 分钟
            session(3, 2, at(2026, 12, 18, 9, 0), at(2026, 12, 18, 9, 15)),   // 今天：15 分钟
        )
        val now = at(2026, 12, 18, 12, 0)
        val stats = TimeCalculator.buildStats(tasks, sessions, now, zone)

        assertEquals(7, stats.weekDays.size)
        assertEquals(LocalDate.of(2026, 12, 12), stats.weekDays.first().day)
        assertEquals(LocalDate.of(2026, 12, 18), stats.weekDays.last().day)
        assertEquals(35L * 60_000L, stats.weekTotalMs)
        assertEquals(5L * 60_000L, stats.weekAverageMs)
        assertEquals(2, stats.activeDays)
        assertEquals(65L * 60_000L, stats.allTimeMs)

        // 排行按累计时长：阅读累计 50 分钟排第一（近 7 天 20 分钟），运动累计与近 7 天均为 15 分钟
        assertEquals(1L, stats.ranking[0].task.id)
        assertEquals(50L * 60_000L, stats.ranking[0].totalMs)
        assertEquals(20L * 60_000L, stats.ranking[0].weekMs)
        assertEquals(2L, stats.ranking[1].task.id)
        assertEquals(15L * 60_000L, stats.ranking[1].weekMs)
        assertEquals(15L * 60_000L, stats.ranking[0].todayMs + stats.ranking[1].todayMs)
    }

    @Test
    fun inactiveOneOffStillAppearsInStatsButNotToday() {
        val friday = LocalDate.of(2026, 12, 18)
        val oneOff = task(1, title = "一次性任务", repeatMask = REPEAT_ONCE, onceDay = friday.toEpochDay())
        val tasks = listOf(oneOff)
        val sessions = listOf(session(1, 1, at(2026, 12, 18, 9, 0), at(2026, 12, 18, 9, 30)))

        val today = TimeCalculator.buildToday(tasks, sessions, at(2026, 12, 19, 9, 0), zone)
        assertTrue(today.topLevel.isEmpty())
        assertEquals(0L, today.todayTotalMs)

        val stats = TimeCalculator.buildStats(tasks, sessions, at(2026, 12, 19, 9, 0), zone)
        assertEquals(1, stats.ranking.size)
        assertEquals(30L * 60_000L, stats.ranking.single().totalMs)
        assertEquals(0L, stats.ranking.single().todayMs)
        assertEquals(30L * 60_000L, stats.allTimeMs)
    }
}
