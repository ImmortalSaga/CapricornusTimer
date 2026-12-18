package com.benben.capricornustimer.data

/** 重复周期使用 7 位掩码表示，bit0 = 周一，bit6 = 周日。 */
const val REPEAT_DAILY = 0b1111111      // 127 每天
const val REPEAT_WEEKDAYS = 0b0011111   // 31  周一至周五
const val REPEAT_WEEKEND = 0b1100000    // 96  周六、周日
const val REPEAT_ONCE = 0               // 仅创建当天出现一次

data class Task(
    val id: Long,
    val parentId: Long?,
    val title: String,
    val colorIndex: Int,
    val repeatMask: Int,
    /** 仅当 repeatMask == REPEAT_ONCE 时有值，为 LocalDate.toEpochDay()。 */
    val onceDay: Long?,
    val sortOrder: Int,
    val createdAt: Long,
    /** 顶层任务是否为“大任务”（汇总型容器，自身不计时）。子任务恒为 false。 */
    val isProject: Boolean = false,
) {
    val isSubtask: Boolean get() = parentId != null
}

data class Session(
    val id: Long,
    val taskId: Long,
    val startedAt: Long,
    /** null 表示正在计时。 */
    val endedAt: Long?,
)

data class AppData(
    val tasks: List<Task>,
    val sessions: List<Session>,
)
