package com.benben.capricornustimer.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.benben.capricornustimer.data.Task
import com.benben.capricornustimer.common.formatResetTime
import com.benben.capricornustimer.domain.Schedule
import com.benben.capricornustimer.domain.SubtaskSummary
import com.benben.capricornustimer.domain.TimeMath
import com.benben.capricornustimer.domain.TodayOverview
import com.benben.capricornustimer.domain.TopLevelSummary
import com.benben.capricornustimer.ui.theme.HeroCoral
import com.benben.capricornustimer.ui.theme.HeroEnd
import com.benben.capricornustimer.ui.theme.HeroGold
import com.benben.capricornustimer.ui.theme.HeroStart
import com.benben.capricornustimer.ui.theme.HeroTextPrimary
import com.benben.capricornustimer.ui.theme.HeroTextSecondary
import com.benben.capricornustimer.ui.theme.rememberTaskAccents
import com.benben.capricornustimer.ui.theme.resolvedTaskAccent
import com.benben.capricornustimer.ui.theme.taskAccentAt
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

@Composable
fun TodayScreen(
    today: TodayOverview,
    now: Long,
    resetMinute: Int,
    collapsedParents: Set<Long>,
    onToggleTimer: (Long) -> Unit,
    onToggleExpand: (Long) -> Unit,
    onAddTask: () -> Unit,
    onAddSubtask: (TopLevelSummary) -> Unit,
    onEditTask: (Task) -> Unit,
    onDeleteTask: (Task) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 118.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "brand") { BrandRow() }
        item(key = "hero") { TodayHero(today = today, now = now, resetMinute = resetMinute) }
        item(key = "section") { TodaySectionHeader(taskCount = today.taskCount, resetMinute = resetMinute) }
        if (today.topLevel.isEmpty()) {
            item(key = "empty") { EmptyTodayState(onAddTask = onAddTask) }
        } else {
            items(items = today.topLevel, key = { it.task.id }) { summary ->
                TopLevelTaskCard(
                    summary = summary,
                    now = now,
                    collapsed = summary.task.id in collapsedParents,
                    onToggleExpand = { onToggleExpand(summary.task.id) },
                    onToggleTimer = onToggleTimer,
                    onAddSubtask = { onAddSubtask(summary) },
                    onEditTask = onEditTask,
                    onDeleteTask = onDeleteTask,
                )
            }
            item(key = "footer") { TodayFooterHint() }
        }
    }
}

@Composable
private fun BrandRow() {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SparkleMark(modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text = "CAPRICORNUS",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.2.sp,
            color = colors.onSurface,
        )
        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(colors.primary),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = "每日循环",
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun TodayHero(today: TodayOverview, now: Long, resetMinute: Int) {
    val zone = ZoneId.systemDefault()
    val hour = Instant.ofEpochMilli(now).atZone(zone).hour
    val greeting = when (hour) {
        in 5..10 -> "早上好"
        in 11..13 -> "中午好"
        in 14..17 -> "下午好"
        in 18..22 -> "晚上好"
        else -> "夜深了"
    }
    val dateText = "${today.day.monthValue}月${today.day.dayOfMonth}日"
    val weekday = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")[today.day.dayOfWeek.value - 1]

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(30.dp))
            .background(Brush.linearGradient(listOf(HeroStart, HeroEnd))),
    ) {
        HeroConstellation(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(196.dp),
        )
        Column(modifier = Modifier.padding(horizontal = 22.dp, vertical = 20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "$dateText · $weekday",
                    style = MaterialTheme.typography.labelMedium,
                    color = HeroTextSecondary,
                    letterSpacing = 0.8.sp,
                )
                Spacer(Modifier.weight(1f))
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SparkleMark(
                        modifier = Modifier.size(11.dp),
                        color = HeroGold,
                        dotColor = Color.Transparent,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.labelSmall,
                        color = HeroTextPrimary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = "今日专注",
                style = MaterialTheme.typography.labelMedium,
                color = HeroTextSecondary,
                letterSpacing = 1.6.sp,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = TimeMath.formatClock(today.todayTotalMs),
                style = MaterialTheme.typography.displayLarge,
                color = HeroTextPrimary,
                maxLines = 1,
                softWrap = false,
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HeroPill {
                    if (today.runningCount > 0) {
                        PulsingDot(color = HeroCoral, size = 7.dp)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${today.runningCount} 个计时中",
                            style = MaterialTheme.typography.labelSmall,
                            color = HeroTextPrimary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .border(1.3.dp, HeroTextSecondary, CircleShape),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "等待开始",
                            style = MaterialTheme.typography.labelSmall,
                            color = HeroTextSecondary,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
                HeroPill {
                    Text(
                        text = "${today.taskCount} 项任务",
                        style = MaterialTheme.typography.labelSmall,
                        color = HeroTextPrimary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = if (resetMinute == 0) {
                        "零点重置"
                    } else {
                        "每日 ${formatResetTime(resetMinute)} 重置"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = HeroTextSecondary.copy(alpha = 0.78f),
                )
            }
        }
    }
}

@Composable
private fun HeroPill(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.13f))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
private fun HeroConstellation(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeWidth = 1.dp.toPx()
        drawCircle(
            color = HeroGold.copy(alpha = 0.09f),
            radius = w * 0.44f,
            center = Offset(w * 0.82f, h * 0.22f),
            style = Stroke(width = 1.4.dp.toPx()),
        )
        drawCircle(
            color = HeroGold.copy(alpha = 0.06f),
            radius = w * 0.31f,
            center = Offset(w * 0.82f, h * 0.22f),
            style = Stroke(width = strokeWidth),
        )
        val points = listOf(
            Offset(w * 0.22f, h * 0.78f),
            Offset(w * 0.44f, h * 0.54f),
            Offset(w * 0.64f, h * 0.67f),
            Offset(w * 0.84f, h * 0.38f),
            Offset(w * 0.96f, h * 0.60f),
            Offset(w * 0.62f, h * 0.92f),
        )
        val path = Path().apply {
            moveTo(points[0].x, points[0].y)
            lineTo(points[1].x, points[1].y)
            lineTo(points[2].x, points[2].y)
            lineTo(points[1].x, points[1].y)
            lineTo(points[3].x, points[3].y)
            lineTo(points[4].x, points[4].y)
            lineTo(points[2].x, points[2].y)
            lineTo(points[5].x, points[5].y)
            lineTo(points[0].x, points[0].y)
        }
        drawPath(
            path = path,
            color = HeroTextPrimary.copy(alpha = 0.16f),
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )
        points.forEachIndexed { index, point ->
            drawCircle(
                color = HeroGold.copy(alpha = if (index % 2 == 0) 0.62f else 0.38f),
                radius = if (index == 2) 3.dp.toPx() else 2.dp.toPx(),
                center = point,
            )
        }
        // 几颗散落的星点，让背景更有呼吸感。
        drawCircle(HeroGold.copy(alpha = 0.45f), radius = 1.4.dp.toPx(), center = Offset(w * 0.12f, h * 0.24f))
        drawCircle(HeroTextPrimary.copy(alpha = 0.35f), radius = 1.1.dp.toPx(), center = Offset(w * 0.78f, h * 0.86f))
        drawCircle(HeroGold.copy(alpha = 0.5f), radius = 1.2.dp.toPx(), center = Offset(w * 0.36f, h * 0.18f))
    }
}

@Composable
private fun TodaySectionHeader(taskCount: Int, resetMinute: Int) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, start = 2.dp, end = 2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "今日任务",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.onBackground,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (resetMinute == 0) {
                    "零点清零今日时长，历史累计一直保留"
                } else {
                    "每天 ${formatResetTime(resetMinute)} 清零今日时长，历史累计一直保留"
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
        if (taskCount > 0) {
            Text(
                text = "$taskCount 项",
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 2.dp),
            )
        }
    }
}

@Composable
private fun TopLevelTaskCard(
    summary: TopLevelSummary,
    now: Long,
    collapsed: Boolean,
    onToggleExpand: () -> Unit,
    onToggleTimer: (Long) -> Unit,
    onAddSubtask: () -> Unit,
    onEditTask: (Task) -> Unit,
    onDeleteTask: (Task) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val accents = rememberTaskAccents()
    val accent = taskAccentAt(summary.task.colorIndex, accents)
    val shape = RoundedCornerShape(26.dp)
    var menuOpen by remember { mutableStateOf(false) }

    val container by animateColorAsState(
        targetValue = if (summary.isRunning) lerp(colors.surfaceContainerLow, accent, 0.075f) else colors.surfaceContainerLow,
        animationSpec = tween(360),
        label = "taskCardColor",
    )
    val borderColor by animateColorAsState(
        targetValue = if (summary.isRunning) accent.copy(alpha = 0.72f) else colors.outlineVariant.copy(alpha = 0.58f),
        animationSpec = tween(360),
        label = "taskCardBorder",
    )
    val clockColor by animateColorAsState(
        targetValue = if (summary.isRunning) accent else colors.onSurface,
        animationSpec = tween(360),
        label = "taskClockColor",
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = container,
        border = BorderStroke(if (summary.isRunning) 1.5.dp else 1.dp, borderColor),
        shadowElevation = if (summary.isRunning) 8.dp else 3.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // 卡片头部：色块头像、标题、折叠/更多操作
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(enabled = summary.isProject, onClick = onToggleExpand),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TaskAvatar(
                    title = summary.task.title,
                    accent = accent,
                    running = summary.isRunning,
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = summary.task.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (summary.isProject) {
                            "${summary.children.size} 个子任务 · ${Schedule.label(summary.task)}"
                        } else {
                            "${Schedule.label(summary.task)} · 累计 ${TimeMath.formatCompact(summary.totalMs)}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (summary.isProject) {
                    IconButton(
                        onClick = onToggleExpand,
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            imageVector = if (collapsed) AppIcons.ChevronDown else AppIcons.ChevronUp,
                            contentDescription = if (collapsed) "展开子任务" else "收起子任务",
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Box {
                    IconButton(
                        onClick = { menuOpen = true },
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            imageVector = AppIcons.More,
                            contentDescription = "任务操作",
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        containerColor = colors.surfaceContainerHigh,
                        shape = RoundedCornerShape(18.dp),
                    ) {
                        DropdownMenuItem(
                            text = { Text("添加子任务", style = MaterialTheme.typography.labelLarge) },
                            leadingIcon = { Icon(AppIcons.Add, null, tint = accent, modifier = Modifier.size(19.dp)) },
                            onClick = {
                                menuOpen = false
                                onAddSubtask()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("编辑任务", style = MaterialTheme.typography.labelLarge) },
                            leadingIcon = {
                                Icon(AppIcons.Edit, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            },
                            onClick = {
                                menuOpen = false
                                onEditTask(summary.task)
                            },
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = colors.outlineVariant.copy(alpha = 0.6f),
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "删除任务",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.error,
                                )
                            },
                            leadingIcon = { Icon(AppIcons.Delete, null, tint = colors.error, modifier = Modifier.size(19.dp)) },
                            onClick = {
                                menuOpen = false
                                onDeleteTask(summary.task)
                            },
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // 计时汇总行
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (summary.isProject) "今日合计" else "今日",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant,
                            letterSpacing = 0.4.sp,
                        )
                        if (summary.isRunning) {
                            Spacer(Modifier.width(8.dp))
                            PulsingDot(color = accent, size = 6.dp)
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (summary.runningCount > 1) "${summary.runningCount} 个计时中" else "计时中",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = TimeMath.formatClock(summary.todayMs),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 32.sp,
                            lineHeight = 38.sp,
                        ),
                        color = clockColor,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                if (summary.isProject) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "累计",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                        )
                        Text(
                            text = TimeMath.formatCompact(summary.totalMs),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                } else {
                    TimerActionButton(
                        running = summary.isRunning,
                        accent = accent,
                        onClick = { onToggleTimer(summary.task.id) },
                    )
                }
            }

            if (summary.isProject) {
                AnimatedVisibility(
                    visible = !collapsed,
                    enter = expandVertically(tween(260)) + fadeIn(tween(220)),
                    exit = shrinkVertically(tween(220)) + fadeOut(tween(140)),
                ) {
                    Column {
                        Spacer(Modifier.height(14.dp))
                        ChildrenPanel(
                            summary = summary,
                            now = now,
                            parentAccent = accent,
                            onToggleTimer = onToggleTimer,
                            onAddSubtask = onAddSubtask,
                            onEditTask = onEditTask,
                            onDeleteTask = onDeleteTask,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskAvatar(
    title: String,
    accent: Color,
    running: Boolean,
    size: Int = 46,
) {
    val shape = RoundedCornerShape(15.dp)
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(shape)
            .background(accent.copy(alpha = 0.15f))
            .border(
                width = 1.dp,
                color = accent.copy(alpha = if (running) 0.6f else 0.22f),
                shape = shape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = firstGrapheme(title),
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 21.sp,
            ),
            color = accent,
            maxLines = 1,
        )
    }
}

@Composable
fun TimerActionButton(
    running: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val background by animateColorAsState(
        targetValue = if (running) colors.onSurface else accent.copy(alpha = 0.15f),
        animationSpec = tween(260),
        label = "timerButtonBackground",
    )
    val foreground by animateColorAsState(
        targetValue = if (running) colors.surface else accent,
        animationSpec = tween(260),
        label = "timerButtonForeground",
    )
    val height = if (compact) 36.dp else 42.dp
    val horizontal = if (compact) 10.dp else 14.dp

    Surface(
        onClick = onClick,
        modifier = modifier.height(height),
        shape = CircleShape,
        color = background,
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = horizontal),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = if (running) AppIcons.Stop else AppIcons.Play,
                contentDescription = null,
                tint = foreground,
                modifier = Modifier.size(if (compact) 12.dp else 14.dp),
            )
            Spacer(Modifier.width(if (compact) 5.dp else 6.dp))
            Text(
                text = if (running) "停止" else "开始",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = if (compact) 12.sp else 13.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = foreground,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ChildrenPanel(
    summary: TopLevelSummary,
    now: Long,
    parentAccent: Color,
    onToggleTimer: (Long) -> Unit,
    onAddSubtask: () -> Unit,
    onEditTask: (Task) -> Unit,
    onDeleteTask: (Task) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surfaceContainer)
            .padding(8.dp),
    ) {
        if (summary.children.isEmpty()) {
            Text(
                text = "把大任务拆成小步骤，每一步单独计时，总时长会自动汇总到这里。",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            )
        } else {
            summary.children.forEach { child ->
                ChildRow(
                    child = child,
                    now = now,
                    parentColorIndex = summary.task.colorIndex,
                    onToggleTimer = onToggleTimer,
                    onEditTask = onEditTask,
                    onDeleteTask = onDeleteTask,
                )
            }
        }

        if (summary.ownTotalMs > 0L) {
            DirectTimeRow(summary = summary)
        }

        Spacer(Modifier.height(if (summary.children.isEmpty()) 2.dp else 6.dp))
        Surface(
            onClick = onAddSubtask,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, parentAccent.copy(alpha = if (summary.children.isEmpty()) 0.45f else 0.30f)),
        ) {
            Row(
                modifier = Modifier.padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = AppIcons.Add,
                    contentDescription = null,
                    tint = parentAccent,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (summary.children.isEmpty()) "添加第一个子任务" else "添加子任务",
                    style = MaterialTheme.typography.labelMedium,
                    color = parentAccent,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun ChildRow(
    child: SubtaskSummary,
    now: Long,
    parentColorIndex: Int,
    onToggleTimer: (Long) -> Unit,
    onEditTask: (Task) -> Unit,
    onDeleteTask: (Task) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val accents = rememberTaskAccents()
    val accent = resolvedTaskAccent(child.task.colorIndex, parentColorIndex, accents)
    var menuOpen by remember { mutableStateOf(false) }
    val rowBackground by animateColorAsState(
        targetValue = if (child.running) accent.copy(alpha = 0.11f) else Color.Transparent,
        animationSpec = tween(300),
        label = "childRowBackground",
    )
    val clockColor by animateColorAsState(
        targetValue = if (child.running) accent else colors.onSurface,
        animationSpec = tween(300),
        label = "childClockColor",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .background(rowBackground)
            .padding(start = 10.dp, end = 2.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(accent),
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = child.task.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (child.running) {
                    Spacer(Modifier.width(6.dp))
                    PulsingDot(color = accent, size = 5.dp)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "计时中",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
            Spacer(Modifier.height(1.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = TimeMath.formatClock(child.todayMs),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        lineHeight = 25.sp,
                        fontFeatureSettings = "tnum",
                    ),
                    color = clockColor,
                    maxLines = 1,
                    softWrap = false,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "累计 ${TimeMath.formatCompact(child.totalMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(4.dp))
        TimerActionButton(
            running = child.running,
            accent = accent,
            onClick = { onToggleTimer(child.task.id) },
            compact = true,
        )
        Box {
            IconButton(
                onClick = { menuOpen = true },
                modifier = Modifier.size(30.dp),
            ) {
                Icon(
                    imageVector = AppIcons.More,
                    contentDescription = "子任务操作",
                    tint = colors.onSurfaceVariant.copy(alpha = 0.85f),
                    modifier = Modifier.size(18.dp),
                )
            }
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                containerColor = colors.surfaceContainerHigh,
                shape = RoundedCornerShape(18.dp),
            ) {
                DropdownMenuItem(
                    text = { Text("编辑子任务", style = MaterialTheme.typography.labelLarge) },
                    leadingIcon = {
                        Icon(AppIcons.Edit, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    },
                    onClick = {
                        menuOpen = false
                        onEditTask(child.task)
                    },
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            "删除子任务",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.error,
                        )
                    },
                    leadingIcon = { Icon(AppIcons.Delete, null, tint = colors.error, modifier = Modifier.size(19.dp)) },
                    onClick = {
                        menuOpen = false
                        onDeleteTask(child.task)
                    },
                )
            }
        }
    }
}

@Composable
private fun DirectTimeRow(summary: TopLevelSummary) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(colors.outline),
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "直接记录",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
            )
            Text(
                text = "升级为大任务前的计时",
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = TimeMath.formatClock(summary.ownTodayMs),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                ),
                color = colors.onSurface,
            )
            Text(
                text = "累计 ${TimeMath.formatCompact(summary.ownTotalMs)}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TodayFooterHint() {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SparkleMark(
            modifier = Modifier.size(11.dp),
            color = colors.outline,
            dotColor = Color.Transparent,
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = "支持多个任务同时计时，大任务时长由子任务自动汇总",
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun EmptyTodayState(onAddTask: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        EmptyClockIllustration(modifier = Modifier.size(144.dp))
        Spacer(Modifier.height(12.dp))
        Text(
            text = "今天还是一张白纸",
            style = MaterialTheme.typography.headlineSmall,
            color = colors.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "新建一个循环任务，或者把大任务拆成小步骤，\n然后从第一件小事开始计时。",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            lineHeight = 22.sp,
        )
        Spacer(Modifier.height(18.dp))
        Surface(
            onClick = onAddTask,
            shape = CircleShape,
            color = colors.primary,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = AppIcons.Add,
                    contentDescription = null,
                    tint = colors.onPrimary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "新建任务",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onPrimary,
                )
            }
        }
    }
}

@Composable
private fun EmptyClockIllustration(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Canvas(modifier = modifier) {
        val c = center
        val r = size.minDimension / 2f
        val thin = 1.3.dp.toPx()
        drawCircle(color = colors.primaryContainer.copy(alpha = 0.55f), radius = r * 0.92f, center = c)
        drawCircle(
            color = colors.primary.copy(alpha = 0.22f),
            radius = r * 0.72f,
            center = c,
            style = Stroke(width = thin),
        )
        drawArc(
            color = colors.primary.copy(alpha = 0.45f),
            startAngle = -64f,
            sweepAngle = 122f,
            useCenter = false,
            topLeft = Offset(c.x - r * 0.84f, c.y - r * 0.84f),
            size = Size(r * 1.68f, r * 1.68f),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
        )
        drawArc(
            color = colors.secondary.copy(alpha = 0.55f),
            startAngle = 130f,
            sweepAngle = 62f,
            useCenter = false,
            topLeft = Offset(c.x - r * 0.72f, c.y - r * 0.72f),
            size = Size(r * 1.44f, r * 1.44f),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
        )
        drawCircle(
            color = colors.primary,
            radius = r * 0.34f,
            center = c,
            style = Stroke(width = 3.dp.toPx()),
        )
        drawLine(
            color = colors.primary,
            start = c,
            end = Offset(c.x, c.y - r * 0.20f),
            strokeWidth = 2.6.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = colors.primary,
            start = c,
            end = Offset(c.x + r * 0.15f, c.y + r * 0.08f),
            strokeWidth = 2.6.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawCircle(color = colors.secondary, radius = 4.dp.toPx(), center = Offset(c.x + r * 0.72f, c.y - r * 0.52f))
        drawCircle(color = colors.tertiary, radius = 2.6.dp.toPx(), center = Offset(c.x - r * 0.74f, c.y + r * 0.36f))
        drawCircle(
            color = colors.outline.copy(alpha = 0.45f),
            radius = 2.dp.toPx(),
            center = Offset(c.x + r * 0.34f, c.y + r * 0.76f),
        )
    }
}

private fun firstGrapheme(title: String): String {
    val trimmed = title.trim()
    if (trimmed.isEmpty()) return "·"
    val codePoint = trimmed.codePointAt(0)
    return String(Character.toChars(codePoint)).uppercase(Locale.getDefault())
}
