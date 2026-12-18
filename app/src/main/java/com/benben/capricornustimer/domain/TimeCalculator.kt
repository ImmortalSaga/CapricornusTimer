package com.benben.capricornustimer.domain

import com.benben.capricornustimer.data.Session
import com.benben.capricornustimer.data.Task
import java.time.LocalDate
import java.time.ZoneId

/** 子任务（叶子任务）的独立统计。 */
data class SubtaskSummary(
    val task: Task,
    val todayMs: Long,
    val weekMs: Long,
    val totalMs: Long,
    val running: Boolean,
)

/** 顶层任务的汇总统计。有子任务时，总时长 = 自身直接记录 + 所有子任务之和。 */
data class TopLevelSummary(
    val task: Task,
    val children: List<SubtaskSummary>,
    val ownTodayMs: Long,
    val ownWeekMs: Long,
    val ownTotalMs: Long,
    val todayMs: Long,
    val weekMs: Long,
    val totalMs: Long,
    val last7: List<Long>,
    val runningCount: Int,
) {
    val hasChildren: Boolean get() = children.isNotEmpty()
    /** 是否为“大任务”容器：显式创建的大任务，或已经拥有子任务的顶层任务。 */
    val isProject: Boolean get() = task.isProject || hasChildren
    val hasDirectTime: Boolean get() = ownTotalMs > 0L
    val isRunning: Boolean get() = runningCount > 0
}

data class DayTotal(
    val day: LocalDate,
    val totalMs: Long,
)

data class TodayOverview(
    val day: LocalDate,
    val todayTotalMs: Long,
    val runningCount: Int,
    val taskCount: Int,
    val topLevel: List<TopLevelSummary>,
)

data class StatsOverview(
    val weekDays: List<DayTotal>,
    val weekTotalMs: Long,
    val weekAverageMs: Long,
    val activeDays: Int,
    val allTimeMs: Long,
    val ranking: List<TopLevelSummary>,
)

private data class RawTimes(
    val todayMs: Long,
    val weekMs: Long,
    val totalMs: Long,
    val last7: List<Long>,
    val running: Boolean,
)

object TimeCalculator {

    fun buildToday(tasks: List<Task>, sessions: List<Session>, now: Long, zone: ZoneId): TodayOverview {
        val today = TimeMath.dayOf(now, zone)
        val all = buildSummaries(tasks, sessions, today, now, zone)
        val scheduled = all.filter { Schedule.isScheduledOn(it.task, today) }
        return TodayOverview(
            day = today,
            todayTotalMs = scheduled.sumOf { it.todayMs },
            runningCount = scheduled.sumOf { it.runningCount },
            taskCount = scheduled.size,
            topLevel = scheduled,
        )
    }

    fun buildStats(tasks: List<Task>, sessions: List<Session>, now: Long, zone: ZoneId): StatsOverview {
        val today = TimeMath.dayOf(now, zone)
        val weekDates = (6 downTo 0).map { today.minusDays(it.toLong()) }
        val totalsByDay = weekDates.map { day ->
            sessions.sumOf { TimeMath.durationInDay(it, day, now, zone) }
        }
        val week = weekDates.mapIndexed { index, day -> DayTotal(day, totalsByDay[index]) }
        val weekTotal = totalsByDay.sum()
        val all = buildSummaries(tasks, sessions, today, now, zone)
        val ranking = all
            .filter { Schedule.isScheduledOn(it.task, today) || it.totalMs > 0L }
            .sortedWith(compareByDescending<TopLevelSummary> { it.totalMs }.thenBy { it.task.sortOrder })
        return StatsOverview(
            weekDays = week,
            weekTotalMs = weekTotal,
            weekAverageMs = weekTotal / 7L,
            activeDays = totalsByDay.count { it > 0L },
            allTimeMs = sessions.sumOf { TimeMath.durationOf(it, now) },
            ranking = ranking,
        )
    }

    /** 按顶层任务聚合，子任务始终挂在自己的父任务下。 */
    fun buildSummaries(
        tasks: List<Task>,
        sessions: List<Session>,
        today: LocalDate,
        now: Long,
        zone: ZoneId,
    ): List<TopLevelSummary> {
        val weekDates = (6 downTo 0).map { today.minusDays(it.toLong()) }
        val sessionsByTask = sessions.groupBy { it.taskId }
        val childrenByParent = tasks.filter { it.parentId != null }.groupBy { it.parentId }
        val tops = tasks.filter { it.parentId == null }
            .sortedWith(compareBy<Task> { it.sortOrder }.thenBy { it.id })

        return tops.map { top ->
            val own = rawTimes(sessionsByTask[top.id].orEmpty(), today, weekDates, now, zone)
            val childTasks = childrenByParent[top.id]
                .orEmpty()
                .sortedWith(compareBy<Task> { it.sortOrder }.thenBy { it.id })
            val childTimes = childTasks.map { child ->
                child to rawTimes(sessionsByTask[child.id].orEmpty(), today, weekDates, now, zone)
            }
            val childSummaries = childTimes.map { (child, raw) ->
                SubtaskSummary(
                    task = child,
                    todayMs = raw.todayMs,
                    weekMs = raw.weekMs,
                    totalMs = raw.totalMs,
                    running = raw.running,
                )
            }
            val mergedLast7 = weekDates.indices.map { index ->
                own.last7[index] + childTimes.sumOf { (_, raw) -> raw.last7[index] }
            }
            TopLevelSummary(
                task = top,
                children = childSummaries,
                ownTodayMs = own.todayMs,
                ownWeekMs = own.weekMs,
                ownTotalMs = own.totalMs,
                todayMs = own.todayMs + childSummaries.sumOf { it.todayMs },
                weekMs = own.weekMs + childSummaries.sumOf { it.weekMs },
                totalMs = own.totalMs + childSummaries.sumOf { it.totalMs },
                last7 = mergedLast7,
                runningCount = (if (own.running) 1 else 0) + childSummaries.count { it.running },
            )
        }
    }

    private fun rawTimes(
        sessions: List<Session>,
        today: LocalDate,
        weekDates: List<LocalDate>,
        now: Long,
        zone: ZoneId,
    ): RawTimes {
        var total = 0L
        val last7 = LongArray(weekDates.size)
        var running = false
        for (session in sessions) {
            total += TimeMath.durationOf(session, now)
            if (TimeMath.isRunning(session, now)) running = true
            for (index in weekDates.indices) {
                val ms = TimeMath.durationInDay(session, weekDates[index], now, zone)
                if (ms > 0L) last7[index] += ms
            }
        }
        val todayMs = last7.lastOrNull() ?: 0L
        val weekMs = last7.sum()
        return RawTimes(
            todayMs = todayMs,
            weekMs = weekMs,
            totalMs = total,
            last7 = last7.toList(),
            running = running,
        )
    }
}
