package com.benben.capricornustimer.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * 轻量本地存储：tasks 保存任务/子任务定义，sessions 保存每一段计时区间。
 * 今日时长不落库，始终由 sessions 与“今天”的时间窗口实时聚合，因此跨天自动归零，
 * 历史累计不会丢失。
 */
class TimerDatabase(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE tasks (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                parent_id INTEGER REFERENCES tasks(id) ON DELETE CASCADE,
                title TEXT NOT NULL,
                color_index INTEGER NOT NULL DEFAULT 0,
                repeat_mask INTEGER NOT NULL DEFAULT 127,
                once_day INTEGER,
                sort_order INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL,
                is_project INTEGER NOT NULL DEFAULT 0,
                daily_goal_min INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE sessions (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                task_id INTEGER NOT NULL REFERENCES tasks(id) ON DELETE CASCADE,
                started_at INTEGER NOT NULL,
                ended_at INTEGER
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX idx_tasks_parent ON tasks(parent_id)")
        db.execSQL("CREATE INDEX idx_sessions_task ON sessions(task_id)")
        db.execSQL("CREATE INDEX idx_sessions_open ON sessions(ended_at)")
        seedDefaults(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE tasks ADD COLUMN is_project INTEGER NOT NULL DEFAULT 0")
            // 已有子任务的普通任务自动认定为“大任务”。
            db.execSQL(
                "UPDATE tasks SET is_project = 1 WHERE id IN (SELECT DISTINCT parent_id FROM tasks WHERE parent_id IS NOT NULL)",
            )
        }
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE tasks ADD COLUMN daily_goal_min INTEGER NOT NULL DEFAULT 0")
        }
    }

    /** 首次启动预置一组可编辑、可删除的示例任务，方便直接体验每日循环与父子任务。 */
    private fun seedDefaults(db: SQLiteDatabase) {
        val now = System.currentTimeMillis()

        fun insert(
            title: String,
            parentId: Long?,
            colorIndex: Int,
            sortOrder: Int,
            isProject: Boolean = false,
        ): Long {
            val values = ContentValues().apply {
                put("parent_id", parentId)
                put("title", title)
                put("color_index", colorIndex)
                put("repeat_mask", REPEAT_DAILY)
                putNull("once_day")
                put("sort_order", sortOrder)
                put("created_at", now + sortOrder)
                put("is_project", if (isProject) 1 else 0)
            }
            return db.insertOrThrow("tasks", null, values)
        }

        val projectId = insert("深度学习", parentId = null, colorIndex = 0, sortOrder = 0, isProject = true)
        insert("文献阅读", parentId = projectId, colorIndex = 2, sortOrder = 0)
        insert("代码实践", parentId = projectId, colorIndex = 4, sortOrder = 1)
        insert("笔记复盘", parentId = projectId, colorIndex = 5, sortOrder = 2)
        insert("阅读", parentId = null, colorIndex = 1, sortOrder = 1)
        insert("运动打卡", parentId = null, colorIndex = 2, sortOrder = 2)
    }

    companion object {
        private const val DB_NAME = "capricornus_timer.db"
        private const val DB_VERSION = 3
    }
}
