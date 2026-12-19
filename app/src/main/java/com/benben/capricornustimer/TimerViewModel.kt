package com.benben.capricornustimer

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.benben.capricornustimer.data.AppSettings
import com.benben.capricornustimer.data.Session
import com.benben.capricornustimer.data.SettingsStore
import com.benben.capricornustimer.data.Task
import com.benben.capricornustimer.data.TaskRepository
import com.benben.capricornustimer.data.ThemeMode
import com.benben.capricornustimer.domain.TimeMath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.ZoneId

enum class AppTab { TODAY, STATS, SETTINGS }

data class TimerUiState(
    val loaded: Boolean = false,
    val now: Long = System.currentTimeMillis(),
    val tasks: List<Task> = emptyList(),
    val sessions: List<Session> = emptyList(),
    val selectedTab: AppTab = AppTab.TODAY,
    val collapsedParents: Set<Long> = emptySet(),
    val settings: AppSettings = AppSettings(),
    val errorMessage: String? = null,
)

class TimerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = TaskRepository(application)
    private val settingsStore = SettingsStore(application)
    private val zone: ZoneId get() = ZoneId.systemDefault()

    private val _uiState = MutableStateFlow(TimerUiState(settings = settingsStore.load()))
    val uiState = _uiState.asStateFlow()

    /** 串行化数据库读写，避免快速连点开始/停止时出现乱序。 */
    private val dbMutex = Mutex()

    init {
        refresh()
        startTicker()
    }

    fun onAppResumed() {
        if (_uiState.value.loaded) refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            try {
                val data = dbMutex.withLock {
                    withContext(Dispatchers.IO) {
                        val resetHour = _uiState.value.settings.resetHour
                        repository.reconcileOpenSessions(now, resetHour)
                        repository.loadAll()
                    }
                }
                _uiState.update {
                    it.copy(
                        loaded = true,
                        now = now,
                        tasks = data.tasks,
                        sessions = data.sessions,
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(loaded = true, errorMessage = "读取本地数据失败：${e.message ?: "未知错误"}")
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun toggleParentExpanded(taskId: Long) {
        _uiState.update { state ->
            val next = state.collapsedParents.toMutableSet()
            if (!next.add(taskId)) next.remove(taskId)
            state.copy(collapsedParents = next)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        val current = _uiState.value.settings
        if (current.themeMode == mode) return
        val next = current.copy(themeMode = mode)
        settingsStore.save(next)
        _uiState.update { it.copy(settings = next) }
    }

    fun setXianxiaMode(enabled: Boolean) {
        val current = _uiState.value.settings
        if (current.xianxiaMode == enabled) return
        val next = current.copy(xianxiaMode = enabled)
        settingsStore.save(next)
        _uiState.update { it.copy(settings = next) }
        // 重置点改变后需要立即按新规则重新收口未结束的计时并刷新今日/统计。
        refresh()
    }

    fun createTask(
        title: String,
        parentId: Long?,
        colorIndex: Int,
        repeatMask: Int,
        onceDay: Long?,
        isProject: Boolean,
        dailyGoalMin: Int,
    ) {
        mutate { repo, now, resetHour ->
            repo.addTask(
                title = title,
                parentId = parentId,
                colorIndex = colorIndex,
                repeatMask = repeatMask,
                onceDay = onceDay,
                isProject = isProject,
                dailyGoalMin = dailyGoalMin,
                now = now,
                resetHour = resetHour,
            )
        }
    }

    fun updateTask(
        taskId: Long,
        title: String,
        colorIndex: Int,
        repeatMask: Int,
        onceDay: Long?,
        dailyGoalMin: Int,
    ) {
        mutate { repo, now, resetHour ->
            repo.updateTask(
                taskId = taskId,
                title = title,
                colorIndex = colorIndex,
                repeatMask = repeatMask,
                onceDay = onceDay,
                dailyGoalMin = dailyGoalMin,
                now = now,
                resetHour = resetHour,
            )
        }
    }

    fun deleteTask(taskId: Long) {
        mutate { repo, _, _ -> repo.deleteTask(taskId) }
    }

    fun toggleTimer(taskId: Long) {
        val isRunning = _uiState.value.sessions.any { it.taskId == taskId && it.endedAt == null }
        mutate { repo, now, resetHour ->
            if (isRunning) repo.stopTask(taskId, now) else repo.startTask(taskId, now, resetHour)
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun mutate(block: (TaskRepository, Long, Int) -> Unit) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            try {
                val data = dbMutex.withLock {
                    withContext(Dispatchers.IO) {
                        val resetHour = _uiState.value.settings.resetHour
                        block(repository, now, resetHour)
                        repository.reconcileOpenSessions(now, resetHour)
                        repository.loadAll()
                    }
                }
                _uiState.update {
                    it.copy(
                        loaded = true,
                        now = now,
                        tasks = data.tasks,
                        sessions = data.sessions,
                        errorMessage = null,
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(errorMessage = "操作失败：${e.message ?: "未知错误"}")
                }
            }
        }
    }

    /** 每 300ms 推送一次当前时间；跨过逻辑日重置点（零点或 04:00）时自动收口并刷新。 */
    private fun startTicker() {
        viewModelScope.launch {
            while (isActive) {
                delay(300L)
                val now = System.currentTimeMillis()
                val current = _uiState.value
                val resetHour = current.settings.resetHour
                val newDay = TimeMath.dayOf(now, zone, resetHour)
                val oldDay = TimeMath.dayOf(current.now, zone, resetHour)
                if (newDay != oldDay) {
                    refresh()
                } else {
                    _uiState.update { it.copy(now = now) }
                }
            }
        }
    }

    override fun onCleared() {
        repository.close()
        super.onCleared()
    }
}
