package com.benben.capricornustimer.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.collectAsState
import com.benben.capricornustimer.AppTab
import com.benben.capricornustimer.TimerViewModel
import com.benben.capricornustimer.data.SUBTASK_SHADE_BASE
import com.benben.capricornustimer.data.SUBTASK_SHADE_COUNT
import com.benben.capricornustimer.data.TASK_COLOR_COUNT
import com.benben.capricornustimer.data.Task
import com.benben.capricornustimer.domain.TimeCalculator
import com.benben.capricornustimer.domain.TimeMath
import com.benben.capricornustimer.domain.TopLevelSummary
import java.time.ZoneId

private data class EditorRequest(
    val existing: Task?,
    val parent: TopLevelSummary?,
)

@Composable
fun CapricornusTimerApp(viewModel: TimerViewModel) {
    val state by viewModel.uiState.collectAsState()
    val colors = MaterialTheme.colorScheme

    var editorRequest by remember { mutableStateOf<EditorRequest?>(null) }
    var pendingDelete by remember { mutableStateOf<Task?>(null) }
    var pendingConvert by remember { mutableStateOf<TopLevelSummary?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    // 以秒为单位做记忆化：计时显示精确到秒，无需在 300ms 的刷新中重复聚合。
    val nowSecond = state.now / 1000L
    val zone = ZoneId.systemDefault()
    val resetMinute = state.settings.resetMinute
    val todayOverview = remember(state.tasks, state.sessions, nowSecond, resetMinute) {
        TimeCalculator.buildToday(state.tasks, state.sessions, state.now, zone, resetMinute)
    }

    LaunchedEffect(state.errorMessage) {
        val message = state.errorMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearError()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        colors.background,
                        colors.background,
                        lerp(colors.background, colors.primaryContainer, 0.22f),
                    ),
                ),
            ),
    ) {
        if (!state.loaded) {
            LoadingView()
        } else {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = colors.inverseSurface,
                            contentColor = colors.inverseOnSurface,
                            shape = RoundedCornerShape(16.dp),
                        )
                    }
                },
                bottomBar = {
                    FloatingNavBar(
                        selectedTab = state.selectedTab,
                        onSelect = viewModel::selectTab,
                    )
                },
                floatingActionButton = {
                    // 空状态中央已有“新建任务”主按钮，此时不再重复显示悬浮按钮。
                    if (state.selectedTab == AppTab.TODAY && todayOverview.topLevel.isNotEmpty()) {
                        ExtendedFloatingActionButton(
                            onClick = { editorRequest = EditorRequest(existing = null, parent = null) },
                            text = {
                                Text(
                                    text = "新建任务",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            },
                            icon = {
                                Icon(
                                    imageVector = AppIcons.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            shape = RoundedCornerShape(20.dp),
                            containerColor = colors.secondary,
                            contentColor = colors.onSecondary,
                            elevation = FloatingActionButtonDefaults.elevation(
                                defaultElevation = 8.dp,
                                pressedElevation = 4.dp,
                            ),
                        )
                    }
                },
            ) { innerPadding ->
                AnimatedContent(
                    targetState = state.selectedTab,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
                    label = "tabContent",
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) { tab ->
                    when (tab) {
                        AppTab.TODAY -> TodayScreen(
                            today = todayOverview,
                            now = state.now,
                            resetMinute = resetMinute,
                            collapsedParents = state.collapsedParents,
                            onToggleTimer = viewModel::toggleTimer,
                            onToggleExpand = viewModel::toggleParentExpanded,
                            onAddTask = { editorRequest = EditorRequest(existing = null, parent = null) },
                            onAddSubtask = { summary ->
                                if (!summary.isProject && summary.ownTotalMs > 0L) {
                                    pendingConvert = summary
                                } else {
                                    editorRequest = EditorRequest(existing = null, parent = summary)
                                }
                            },
                            onEditTask = { task -> editorRequest = EditorRequest(existing = task, parent = null) },
                            onDeleteTask = { task -> pendingDelete = task },
                        )

                        AppTab.STATS -> StatsScreen(
                            tasks = state.tasks,
                            sessions = state.sessions,
                            now = state.now,
                            resetMinute = resetMinute,
                        )

                        AppTab.SETTINGS -> SettingsScreen(
                            settings = state.settings,
                            onThemeModeChange = viewModel::setThemeMode,
                            onXianxiaChange = viewModel::setXianxiaMode,
                            onResetMinuteChange = viewModel::setResetMinuteOfDay,
                        )
                    }
                }
            }
        }
    }

    // 新建 / 添加子任务 / 编辑
    editorRequest?.let { request ->
        val editing = request.existing
        val parentColorIndex = when {
            editing?.parentId != null -> state.tasks.firstOrNull { it.id == editing.parentId }?.colorIndex
            request.parent != null -> request.parent.task.colorIndex
            else -> null
        }
        val defaultColor = when {
            editing != null -> editing.colorIndex
            request.parent != null -> SUBTASK_SHADE_BASE + (request.parent.children.size % SUBTASK_SHADE_COUNT)
            else -> (state.tasks.count { it.parentId == null } + 2) % TASK_COLOR_COUNT
        }
        TaskEditorSheet(
            existing = editing,
            parentTitle = request.parent?.task?.title,
            parentColorIndex = parentColorIndex,
            defaultColorIndex = defaultColor,
            todayEpochDay = todayOverview.day.toEpochDay(),
            resetMinute = resetMinute,
            onDismiss = { editorRequest = null },
            onSubmit = { result ->
                if (editing != null) {
                    viewModel.updateTask(
                        taskId = editing.id,
                        title = result.title,
                        colorIndex = result.colorIndex,
                        repeatMask = result.repeatMask,
                        onceDay = result.onceDay,
                        dailyGoalMin = result.dailyGoalMin,
                    )
                } else {
                    viewModel.createTask(
                        title = result.title,
                        parentId = request.parent?.task?.id,
                        colorIndex = result.colorIndex,
                        repeatMask = result.repeatMask,
                        onceDay = result.onceDay,
                        isProject = result.isBigTask,
                        dailyGoalMin = result.dailyGoalMin,
                    )
                }
                editorRequest = null
            },
        )
    }

    // 将已有计时的普通任务升级为大任务前的确认
    pendingConvert?.let { summary ->
        AlertDialog(
            onDismissRequest = { pendingConvert = null },
            containerColor = colors.surfaceContainerHigh,
            shape = RoundedCornerShape(28.dp),
            title = {
                Text(
                    text = "升级为「大任务」？",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onSurface,
                )
            },
            text = {
                val runningHint = if (summary.isRunning) "当前正在进行的计时会先停止并计入累计。" else ""
                Text(
                    text = "「${summary.task.title}」已记录 ${TimeMath.formatCompact(summary.totalMs)}。添加子任务后，它会变成汇总型大任务，已有记录保留为「直接记录」，之后请分别对子任务计时。$runningHint",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    lineHeight = 21.sp,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingConvert = null
                        editorRequest = EditorRequest(existing = null, parent = summary)
                    },
                ) {
                    Text("继续添加", color = colors.primary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingConvert = null }) {
                    Text("取消", color = colors.onSurfaceVariant)
                }
            },
        )
    }

    // 删除确认
    pendingDelete?.let { task ->
        val childCount = state.tasks.count { it.parentId == task.id }
        val dialogTitle = if (task.parentId == null) "删除「${task.title}」？" else "删除子任务「${task.title}」？"
        val dialogMessage = when {
            childCount > 0 -> "它下面的 $childCount 个子任务及全部计时记录会一起删除，历史统计也会随之消失，且无法恢复。"
            task.parentId != null -> "这个子任务的全部计时记录会一起删除，大任务的合计时长也会相应减少，且无法恢复。"
            else -> "这个任务的全部计时记录会一起删除，历史统计也会随之消失，且无法恢复。"
        }
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = colors.surfaceContainerHigh,
            shape = RoundedCornerShape(28.dp),
            title = {
                Text(
                    text = dialogTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onSurface,
                )
            },
            text = {
                Text(
                    text = dialogMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    lineHeight = 21.sp,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteTask(task.id)
                        pendingDelete = null
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.error,
                        contentColor = colors.onError,
                    ),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                ) {
                    Text("删除", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("取消", color = colors.onSurfaceVariant)
                }
            },
        )
    }
}

@Composable
private fun LoadingView() {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SparkleMark(modifier = Modifier.size(44.dp))
        Spacer(Modifier.height(16.dp))
        Text(
            text = "CAPRICORNUS",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            letterSpacing = 3.sp,
            color = colors.onSurface,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "正在整理今天的日程…",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
