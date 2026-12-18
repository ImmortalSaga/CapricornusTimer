package com.benben.capricornustimer.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.benben.capricornustimer.data.REPEAT_DAILY
import com.benben.capricornustimer.data.REPEAT_ONCE
import com.benben.capricornustimer.data.REPEAT_WEEKDAYS
import com.benben.capricornustimer.data.REPEAT_WEEKEND
import com.benben.capricornustimer.data.Task
import com.benben.capricornustimer.domain.Schedule
import com.benben.capricornustimer.domain.TimeMath
import com.benben.capricornustimer.domain.TopLevelSummary
import com.benben.capricornustimer.ui.theme.TaskAccentNames
import com.benben.capricornustimer.ui.theme.rememberTaskAccents
import com.benben.capricornustimer.ui.theme.taskAccentAt
import kotlinx.coroutines.delay
import java.time.LocalDate

data class TaskEditorResult(
    val title: String,
    val colorIndex: Int,
    val repeatMask: Int,
    val isBigTask: Boolean,
    val onceDay: Long?,
)

/**
 * 新建任务 / 添加子任务 / 编辑任务共用的底部弹窗。
 * [parentTitle] 非空且 [existing] 为空时表示“添加子任务”；编辑子任务时根据 existing.parentId 判断。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorSheet(
    existing: Task?,
    parentTitle: String?,
    defaultColorIndex: Int,
    todayEpochDay: Long,
    onDismiss: () -> Unit,
    onSubmit: (TaskEditorResult) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val accents = rememberTaskAccents()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val editing = existing != null
    val subtaskMode = existing?.isSubtask ?: (parentTitle != null)
    val showRepeat = !subtaskMode
    val showKindToggle = !editing && !subtaskMode

    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var colorIndex by remember {
        mutableStateOf((existing?.colorIndex ?: defaultColorIndex).coerceIn(0, accents.lastIndex))
    }
    var repeatMask by remember { mutableStateOf(existing?.repeatMask ?: REPEAT_DAILY) }
    var isBigTask by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    val sheetTitle = when {
        editing && subtaskMode -> "编辑子任务"
        editing -> "编辑任务"
        subtaskMode -> "添加子任务"
        else -> "新建任务"
    }
    val submitText = when {
        editing -> "保存修改"
        subtaskMode -> "添加子任务"
        else -> "创建任务"
    }

    LaunchedEffect(Unit) {
        delay(320)
        runCatching { focusRequester.requestFocus() }
    }

    val submit = {
        val trimmed = title.trim()
        if (trimmed.isNotEmpty()) {
            val resolvedOnceDay = when {
                !showRepeat -> null
                repeatMask != REPEAT_ONCE -> null
                existing?.repeatMask == REPEAT_ONCE && existing.onceDay != null -> existing.onceDay
                else -> todayEpochDay
            }
            onSubmit(
                TaskEditorResult(
                    title = trimmed,
                    colorIndex = colorIndex,
                    repeatMask = if (showRepeat) repeatMask else REPEAT_DAILY,
                    isBigTask = showKindToggle && isBigTask,
                    onceDay = resolvedOnceDay,
                ),
            )
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .size(width = 38.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(colors.outlineVariant),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(bottom = 18.dp)
                .imePadding()
                .navigationBarsPadding(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = sheetTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.onSurface,
                    )
                    if (!editing && parentTitle != null) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "添加到「$parentTitle」",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
                SheetCloseButton(onClick = onDismiss)
            }

            Spacer(Modifier.height(20.dp))
            FieldLabel("任务名称")
            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 24) title = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                placeholder = {
                    Text(
                        text = when {
                            showKindToggle && isBigTask -> "例如：毕业设计"
                            subtaskMode -> "例如：文献精读"
                            else -> "例如：阅读"
                        },
                        color = colors.onSurfaceVariant.copy(alpha = 0.65f),
                    )
                },
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = colors.onSurface,
                    fontWeight = FontWeight.Medium,
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.primary,
                    unfocusedBorderColor = colors.outlineVariant,
                    focusedContainerColor = colors.surfaceContainerLowest,
                    unfocusedContainerColor = colors.surfaceContainerLowest,
                    cursorColor = colors.primary,
                    focusedTextColor = colors.onSurface,
                    unfocusedTextColor = colors.onSurface,
                    focusedPlaceholderColor = colors.onSurfaceVariant.copy(alpha = 0.65f),
                    unfocusedPlaceholderColor = colors.onSurfaceVariant.copy(alpha = 0.65f),
                ),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { submit() }),
            )

            if (showKindToggle) {
                Spacer(Modifier.height(18.dp))
                FieldLabel("任务类型")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    KindOption(
                        selected = !isBigTask,
                        title = "普通任务",
                        subtitle = "独立计时",
                        onClick = { isBigTask = false },
                        modifier = Modifier.weight(1f),
                    )
                    KindOption(
                        selected = isBigTask,
                        title = "大任务",
                        subtitle = "汇总子任务",
                        onClick = { isBigTask = true },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            FieldLabel("标记颜色")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                accents.forEachIndexed { index, accent ->
                    val isSelected = index == colorIndex
                    val checkTint = if (accent.luminance() > 0.5f) Color(0xFF17201E) else Color.White
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) accent else colors.outlineVariant.copy(alpha = 0.45f),
                                shape = CircleShape,
                            )
                            .clickable { colorIndex = index }
                            .semantics {
                                contentDescription = "${TaskAccentNames[index]}色"
                                selected = isSelected
                            }
                            .padding(4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(accent),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = AppIcons.Check,
                                    contentDescription = null,
                                    tint = checkTint,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (showRepeat) {
                Spacer(Modifier.height(18.dp))
                FieldLabel("循环周期")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RepeatOption("每天", repeatMask == REPEAT_DAILY, Modifier.weight(1f)) {
                        repeatMask = REPEAT_DAILY
                    }
                    RepeatOption("工作日", repeatMask == REPEAT_WEEKDAYS, Modifier.weight(1f)) {
                        repeatMask = REPEAT_WEEKDAYS
                    }
                    RepeatOption("周末", repeatMask == REPEAT_WEEKEND, Modifier.weight(1f)) {
                        repeatMask = REPEAT_WEEKEND
                    }
                    RepeatOption("仅一次", repeatMask == REPEAT_ONCE, Modifier.weight(1f)) {
                        repeatMask = REPEAT_ONCE
                    }
                }
                Spacer(Modifier.height(9.dp))
                Text(
                    text = when (repeatMask) {
                        REPEAT_ONCE -> "只在创建当天出现在「今日」列表，不会每天循环。"
                        REPEAT_WEEKDAYS -> "周一至周五自动出现在今日列表，今日时长每天零点清零。"
                        REPEAT_WEEKEND -> "周六、周日自动出现，今日时长每天零点清零。"
                        else -> "每天零点清零今日时长并重新开始，历史累计会一直保留。"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(horizontal = 2.dp),
                )
            }

            if (subtaskMode && !editing) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "子任务会跟随大任务的循环周期，每个子任务都可以独立计时。",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(horizontal = 2.dp),
                )
            }

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = { submit() },
                enabled = title.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary,
                    disabledContainerColor = colors.surfaceContainerHighest,
                    disabledContentColor = colors.onSurfaceVariant.copy(alpha = 0.55f),
                ),
            ) {
                Icon(
                    imageVector = if (editing) AppIcons.Check else AppIcons.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = submitText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        letterSpacing = 0.5.sp,
        modifier = Modifier.padding(start = 2.dp, bottom = 8.dp),
    )
}

@Composable
private fun SheetCloseButton(onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = Modifier.size(36.dp),
        shape = CircleShape,
        color = colors.surfaceContainerHigh,
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = AppIcons.Close,
                contentDescription = "关闭",
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(17.dp),
            )
        }
    }
}

@Composable
private fun KindOption(
    selected: Boolean,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = if (selected) colors.primaryContainer else colors.surfaceContainerLowest,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) colors.primary else colors.outlineVariant.copy(alpha = 0.6f),
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (selected) colors.primary else colors.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(
                        imageVector = AppIcons.Check,
                        contentDescription = null,
                        tint = colors.onPrimary,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) colors.onPrimaryContainer.copy(alpha = 0.8f) else colors.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun RepeatOption(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier.height(40.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) colors.primary else colors.surfaceContainerLowest,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) colors.primary else colors.outlineVariant.copy(alpha = 0.7f),
        ),
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
            )
        }
    }
}

/**
 * 任务详情：展示单个任务的今日、近 7 天、累计时长，以及大任务下各子任务的构成。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailSheet(
    summary: TopLevelSummary,
    today: LocalDate,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val accents = rememberTaskAccents()
    val accent = taskAccentAt(summary.task.colorIndex, accents)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val todayText = "${today.monthValue}月${today.dayOfMonth}日"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .size(width = 38.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(colors.outlineVariant),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(bottom = 18.dp)
                .navigationBarsPadding(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "TASK REPORT · 任务详情",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.2.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(accent),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = summary.task.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = "${Schedule.label(summary.task)} · 今日 $todayText",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
                SheetCloseButton(onClick = onDismiss)
            }

            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatTile("今日", summary.todayMs, Modifier.weight(1f))
                StatTile("近 7 天", summary.weekMs, Modifier.weight(1f))
                StatTile("累计", summary.totalMs, Modifier.weight(1f))
            }

            if (summary.isRunning) {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.11f))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PulsingDot(color = accent, size = 7.dp)
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = if (summary.runningCount > 1) {
                            "${summary.runningCount} 个任务正在计时，时长实时计入统计"
                        } else {
                            "正在计时，时长实时计入统计"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "近 7 天趋势",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "合计 ${TimeMath.formatCompact(summary.weekMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(10.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = colors.surfaceContainer,
            ) {
                WeekBarChart(
                    values = summary.last7,
                    days = (6 downTo 0).map { today.minusDays(it.toLong()) },
                    accent = accent,
                    barAreaHeight = 108.dp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                )
            }

            if (summary.children.isNotEmpty() || summary.hasDirectTime) {
                Spacer(Modifier.height(20.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "时长构成",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "按累计占比",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surfaceContainer,
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                        summary.children.sortedByDescending { it.totalMs }.forEach { child ->
                            BreakdownRow(
                                title = child.task.title,
                                accent = taskAccentAt(child.task.colorIndex, accents),
                                todayMs = child.todayMs,
                                totalMs = child.totalMs,
                                fraction = if (summary.totalMs > 0L) child.totalMs.toFloat() / summary.totalMs.toFloat() else 0f,
                                running = child.running,
                                subtitle = null,
                            )
                        }
                        if (summary.hasDirectTime) {
                            BreakdownRow(
                                title = "直接记录",
                                accent = colors.outline,
                                todayMs = summary.ownTodayMs,
                                totalMs = summary.ownTotalMs,
                                fraction = if (summary.totalMs > 0L) summary.ownTotalMs.toFloat() / summary.totalMs.toFloat() else 0f,
                                running = false,
                                subtitle = "升级为大任务前的计时",
                            )
                        }
                    }
                }
                if (summary.hasChildren) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "每个子任务独立计时，合计会自动汇总到大任务；暂停或停止互不影响。",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        lineHeight = 18.sp,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    valueMs: Long,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceContainer,
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
                maxLines = 1,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = TimeMath.formatShort(valueMs),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.onSurface,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun BreakdownRow(
    title: String,
    accent: Color,
    todayMs: Long,
    totalMs: Long,
    fraction: Float,
    running: Boolean,
    subtitle: String?,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
            Spacer(Modifier.width(9.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (running) {
                        Spacer(Modifier.width(6.dp))
                        PulsingDot(color = accent, size = 5.dp)
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "计时中",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = TimeMath.formatCompact(totalMs),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = "今日 ${TimeMath.formatCompact(todayMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 17.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(colors.surfaceContainerHighest),
        ) {
            if (fraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction.coerceIn(0.03f, 1f))
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(accent),
                )
            }
        }
    }
}
