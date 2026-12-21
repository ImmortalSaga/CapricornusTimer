package com.benben.capricornustimer.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.benben.capricornustimer.domain.Schedule
import com.benben.capricornustimer.domain.TimeMath
import java.time.ZoneId

/**
 * 任务与计时会话仓库。所有写操作均为同步方法，由 ViewModel 统一放到 IO 线程并串行执行。
 */
class TaskRepository(context: Context) {

    private val helper = TimerDatabase(context.applicationContext)
    private val zone: ZoneId get() = ZoneId.systemDefault()

    fun loadAll(): AppData {
        val db = helper.readableDatabase
        val tasks = db.query(
            "tasks",
            TASK_COLUMNS,
            null,
            null,
            null,
            null,
            "sort_order ASC, id ASC",
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(cursor.toTask())
            }
        }
        val sessions = db.query(
            "sessions",
            SESSION_COLUMNS,
            null,
            null,
            null,
            null,
            "started_at ASC, id ASC",
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(cursor.toSession())
            }
        }
        return AppData(tasks = tasks, sessions = sessions)
    }

    /**
     * 跨重置点自动收口：任何在上一个逻辑日开始的未结束计时，都在开始当天的下一个重置点结束
     * （零点重置时为次日 00:00，修仙模式为用户设置的重置时刻）。这样昨天的时长完整保留，今天从零开始。
     */
    fun reconcileOpenSessions(now: Long, resetMinute: Int = 0) {
        val db = helper.writableDatabase
        val stale = mutableListOf<Pair<Long, Long>>()
        db.query(
            "sessions",
            arrayOf("id", "started_at"),
            "ended_at IS NULL",
            null,
            null,
            null,
            null,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                val startedAt = cursor.getLong(1)
                val resetAt = TimeMath.firstResetAfter(startedAt, zone, resetMinute)
                if (resetAt <= now) {
                    stale.add(id to resetAt)
                }
            }
        }
        if (stale.isEmpty()) return
        db.inTransaction {
            for ((id, resetAt) in stale) {
                db.execSQL(
                    "UPDATE sessions SET ended_at = MAX(started_at, ?) WHERE id = ? AND ended_at IS NULL",
                    arrayOf<Any>(resetAt, id),
                )
            }
        }
    }

    /**
     * 新建顶层任务或子任务。
     * 往一个普通任务下添加第一个子任务时，它会自动升级为大任务；若它正在计时，会先停止。
     * 顶层任务只能使用 16 种基础色；子任务额外允许 16..31 的父色系亮度档位。
     */
    fun addTask(
        title: String,
        parentId: Long?,
        colorIndex: Int,
        repeatMask: Int,
        onceDay: Long?,
        isProject: Boolean,
        dailyGoalMin: Int,
        now: Long,
        resetMinute: Int = 0,
    ): Long {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return -1L
        val db = helper.writableDatabase
        return db.inTransaction {
            if (parentId == null) {
                val values = ContentValues().apply {
                    putNull("parent_id")
                    put("title", cleanTitle)
                    put("color_index", colorIndex.coerceIn(0, TASK_COLOR_COUNT - 1))
                    put("repeat_mask", repeatMask)
                    if (repeatMask == REPEAT_ONCE) {
                        put("once_day", onceDay ?: todayEpochDay(now, resetMinute))
                    } else {
                        putNull("once_day")
                    }
                    put("sort_order", nextSortOrder(db, null))
                    put("created_at", now)
                    put("is_project", if (isProject) 1 else 0)
                    put("daily_goal_min", dailyGoalMin.coerceIn(0, MAX_DAILY_GOAL_MIN))
                }
                db.insertOrThrow("tasks", null, values)
            } else {
                val parent = findTask(db, parentId)
                if (parent == null || parent.parentId != null) return@inTransaction -1L
                // 普通任务升级为大任务前，停止它自己的计时；历史直接时长继续保留在汇总中。
                db.execSQL(
                    "UPDATE sessions SET ended_at = MAX(started_at, ?) WHERE task_id = ? AND ended_at IS NULL",
                    arrayOf<Any>(now, parentId),
                )
                db.execSQL("UPDATE tasks SET is_project = 1 WHERE id = ?", arrayOf<Any>(parentId))
                val values = ContentValues().apply {
                    put("parent_id", parentId)
                    put("title", cleanTitle)
                    put("color_index", colorIndex.coerceIn(0, TASK_COLOR_MAX))
                    put("repeat_mask", REPEAT_DAILY)
                    putNull("once_day")
                    put("sort_order", nextSortOrder(db, parentId))
                    put("created_at", now)
                    put("is_project", 0)
                    put("daily_goal_min", 0)
                }
                db.insertOrThrow("tasks", null, values)
            }
        }
    }

    fun updateTask(
        taskId: Long,
        title: String,
        colorIndex: Int,
        repeatMask: Int,
        onceDay: Long?,
        dailyGoalMin: Int,
        now: Long,
        resetMinute: Int = 0,
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val db = helper.writableDatabase
        db.inTransaction {
            val existing = findTask(db, taskId) ?: return@inTransaction
            val isSubtask = existing.parentId != null
            val values = ContentValues().apply {
                put("title", cleanTitle)
                put("color_index", colorIndex.coerceIn(0, if (isSubtask) TASK_COLOR_MAX else TASK_COLOR_COUNT - 1))
                put("daily_goal_min", if (isSubtask) 0 else dailyGoalMin.coerceIn(0, MAX_DAILY_GOAL_MIN))
            }
            if (!isSubtask) {
                val newOnceDay = if (repeatMask == REPEAT_ONCE) {
                    onceDay ?: existing.onceDay ?: todayEpochDay(now, resetMinute)
                } else {
                    null
                }
                val scheduleChanged = existing.repeatMask != repeatMask ||
                    (repeatMask == REPEAT_ONCE && existing.onceDay != newOnceDay)
                if (scheduleChanged) {
                    stopTreeTimers(db, taskId, now)
                }
                values.put("repeat_mask", repeatMask)
                if (newOnceDay == null) values.putNull("once_day") else values.put("once_day", newOnceDay)
            }
            db.update("tasks", values, "id = ?", arrayOf(taskId.toString()))
        }
    }

    fun deleteTask(taskId: Long) {
        helper.writableDatabase.delete("tasks", "id = ?", arrayOf(taskId.toString()))
    }

    /**
     * 开始计时。只有“叶子任务”（普通任务或子任务）可以计时，大任务本身不计时。
     * 如果任务在当前逻辑日不在循环计划内，或已在计时，则拒绝开始。
     */
    fun startTask(taskId: Long, now: Long, resetMinute: Int = 0): Boolean {
        val db = helper.writableDatabase
        return db.inTransaction {
            val task = findTask(db, taskId) ?: return@inTransaction false
            if (task.isProject || countChildren(db, taskId) > 0) return@inTransaction false
            val top = if (task.parentId == null) task else findTask(db, task.parentId) ?: return@inTransaction false
            if (!Schedule.isScheduledOn(top, TimeMath.dayOf(now, zone, resetMinute))) return@inTransaction false
            if (hasOpenSession(db, taskId)) return@inTransaction false
            val values = ContentValues().apply {
                put("task_id", taskId)
                put("started_at", now)
                putNull("ended_at")
            }
            db.insertOrThrow("sessions", null, values) >= 0L
        }
    }

    fun stopTask(taskId: Long, now: Long) {
        helper.writableDatabase.execSQL(
            "UPDATE sessions SET ended_at = MAX(started_at, ?) WHERE task_id = ? AND ended_at IS NULL",
            arrayOf<Any>(now, taskId),
        )
    }

    fun close() {
        helper.close()
    }

    private fun todayEpochDay(now: Long, resetMinute: Int): Long =
        TimeMath.dayOf(now, zone, resetMinute).toEpochDay()

    private fun nextSortOrder(db: SQLiteDatabase, parentId: Long?): Int {
        val sql = if (parentId == null) {
            "SELECT COALESCE(MAX(sort_order), -1) + 1 FROM tasks WHERE parent_id IS NULL"
        } else {
            "SELECT COALESCE(MAX(sort_order), -1) + 1 FROM tasks WHERE parent_id = $parentId"
        }
        return db.rawQuery(sql, null).use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
    }

    private fun findTask(db: SQLiteDatabase, taskId: Long): Task? {
        return db.query(
            "tasks",
            TASK_COLUMNS,
            "id = ?",
            arrayOf(taskId.toString()),
            null,
            null,
            null,
            "1",
        ).use { cursor ->
            if (cursor.moveToFirst()) cursor.toTask() else null
        }
    }

    private fun countChildren(db: SQLiteDatabase, taskId: Long): Int {
        return db.rawQuery("SELECT COUNT(*) FROM tasks WHERE parent_id = ?", arrayOf(taskId.toString()))
            .use { cursor -> if (cursor.moveToFirst()) cursor.getInt(0) else 0 }
    }

    private fun hasOpenSession(db: SQLiteDatabase, taskId: Long): Boolean {
        return db.rawQuery(
            "SELECT COUNT(*) FROM sessions WHERE task_id = ? AND ended_at IS NULL",
            arrayOf(taskId.toString()),
        ).use { cursor -> cursor.moveToFirst() && cursor.getInt(0) > 0 }
    }

    private fun stopTreeTimers(db: SQLiteDatabase, topTaskId: Long, now: Long) {
        db.execSQL(
            """
            UPDATE sessions SET ended_at = MAX(started_at, ?)
            WHERE ended_at IS NULL
              AND task_id IN (SELECT id FROM tasks WHERE id = ? OR parent_id = ?)
            """.trimIndent(),
            arrayOf<Any>(now, topTaskId, topTaskId),
        )
    }

    private fun Cursor.toTask(): Task = Task(
        id = getLong(getColumnIndexOrThrow("id")),
        parentId = getColumnIndexOrThrow("parent_id").let { if (isNull(it)) null else getLong(it) },
        title = getString(getColumnIndexOrThrow("title")),
        colorIndex = getInt(getColumnIndexOrThrow("color_index")),
        repeatMask = getInt(getColumnIndexOrThrow("repeat_mask")),
        onceDay = getColumnIndexOrThrow("once_day").let { if (isNull(it)) null else getLong(it) },
        sortOrder = getInt(getColumnIndexOrThrow("sort_order")),
        createdAt = getLong(getColumnIndexOrThrow("created_at")),
        isProject = getInt(getColumnIndexOrThrow("is_project")) != 0,
        dailyGoalMin = getInt(getColumnIndexOrThrow("daily_goal_min")),
    )

    private fun Cursor.toSession(): Session = Session(
        id = getLong(getColumnIndexOrThrow("id")),
        taskId = getLong(getColumnIndexOrThrow("task_id")),
        startedAt = getLong(getColumnIndexOrThrow("started_at")),
        endedAt = getColumnIndexOrThrow("ended_at").let { if (isNull(it)) null else getLong(it) },
    )

    private inline fun <T> SQLiteDatabase.inTransaction(block: () -> T): T {
        beginTransaction()
        try {
            val result = block()
            setTransactionSuccessful()
            return result
        } finally {
            endTransaction()
        }
    }

    companion object {
        private val TASK_COLUMNS = arrayOf(
            "id", "parent_id", "title", "color_index", "repeat_mask", "once_day",
            "sort_order", "created_at", "is_project", "daily_goal_min",
        )
        private val SESSION_COLUMNS = arrayOf("id", "task_id", "started_at", "ended_at")
    }
}
