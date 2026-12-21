package com.benben.capricornustimer.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.benben.capricornustimer.common.formatChinese
import com.benben.capricornustimer.common.formatFull
import com.benben.capricornustimer.common.formatRange
import com.benben.capricornustimer.common.formatResetTime
import com.benben.capricornustimer.data.Session
import com.benben.capricornustimer.data.Task
import com.benben.capricornustimer.domain.DateRange
import com.benben.capricornustimer.domain.RangeStats
import com.benben.capricornustimer.domain.RangeStatsCalculator
import com.benben.capricornustimer.domain.Schedule
import com.benben.capricornustimer.domain.StatsRangePreset
import com.benben.capricornustimer.domain.TaskRangeStat
import com.benben.capricornustimer.domain.TimeCalculator
import com.benben.capricornustimer.domain.TimeMath
import com.benben.capricornustimer.domain.TrendGranularity
import com.benben.capricornustimer.ui.theme.rememberTaskAccents
import com.benben.capricornustimer.ui.theme.resolvedTaskAccent
import com.benben.capricornustimer.ui.theme.taskAccentAt
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

private enum class DatePickerTarget { START, END }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    tasks: List<Task>,
    sessions: List<Session>,
    now: Long,
    resetMinute: Int,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val accents = rememberTaskAccents()
    val zone = remember { ZoneId.systemDefault() }
    val nowSec = now / 1000L
    val nowRounded = nowSec * 1000L
    val today = remember(nowSec, resetMinute) { TimeMath.dayOf(nowRounded, zone, resetMinute) }

    var preset by remember { mutableStateOf(StatsRangePreset.LAST_7_DAYS) }
    var customStartDay by remember { mutableStateOf<Long?>(null) }
    var customEndDay by remember { mutableStateOf<Long?>(null) }
    var granularityOverride by remember { mutableStateOf<TrendGranularity?>(null) }
    var pickerTarget by remember { mutableStateOf<DatePickerTarget?>(null) }
    var detailTaskId by rememberSaveable { mutableStateOf<Long?>(null) }

    val customStart = customStartDay?.let { LocalDate.ofEpochDay(it) }
    val customEnd = customEndDay?.let { LocalDate.ofEpochDay(it) }
    val range = remember(preset, today, customStart, customEnd) {
        RangeStatsCalculator.resolveRange(preset, today, customStart, customEnd)
    }
    val availableGranularities = remember(range) { RangeStatsCalculator.availableGranularities(range) }
    val granularity = granularityOverride?.takeIf { it in availableGranularities }
        ?: RangeStatsCalculator.defaultGranularity(range, preset)
    val stats = remember(tasks, sessions, nowSec, resetMinute, range, granularity) {
        RangeStatsCalculator.build(tasks, sessions, nowRounded, zone, resetMinute, range, granularity)
    }
    val todayOverview = remember(tasks, sessions, nowSec, resetMinute) {
        TimeCalculator.buildToday(tasks, sessions, nowRounded, zone, resetMinute)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "brand") { StatsBrandRow() }
        item(key = "title") {
            Column(modifier = Modifier.padding(top = 4.dp, start = 2.dp)) {
                Text(
                    text = "统计",
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.onBackground,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "选一个时间范围，看清每一段专注。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
        }
        item(key = "range") {
            RangeSelectorCard(
                preset = preset,
                range = range,
                start = customStart ?: range.start,
                end = customEnd ?: range.end,
                onPresetSelect = { next ->
                    if (next == StatsRangePreset.CUSTOM && customStartDay == null) {
                        customStartDay = today.minusDays(29).toEpochDay()
                        customEndDay = today.toEpochDay()
                    }
                    preset = next
                    granularityOverride = null
                },
                onPickStart = { pickerTarget = DatePickerTarget.START },
                onPickEnd = { pickerTarget = DatePickerTarget.END },
            )
        }
        item(key = "overview") {
            RangeOverviewCard(stats = stats, preset = preset, today = today)
        }
        item(key = "trend") {
            TrendCard(
                stats = stats,
                today = today,
                available = availableGranularities,
                granularity = granularity,
                onGranularityChange = { granularityOverride = it },
            )
        }
        item(key = "goal") { GoalComparisonCard(stats = stats) }
        item(key = "share") { TaskShareCard(stats = stats) }
        item(key = "rankingHeader") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, start = 2.dp, end = 2.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = "任务排行",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onBackground,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "按区间时长",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }
        }
        if (stats.ranked.isEmpty()) {
            item(key = "rankingEmpty") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = colors.surfaceContainerLow,
                    border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.55f)),
                ) {
                    Text(
                        text = if (tasks.isEmpty()) {
                            "还没有任务。去「今日」页创建一个循环任务，开始记录第一段专注吧。"
                        } else {
                            "所选区间内还没有计时记录。换个时间范围，或者去「今日」页开始计时。"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
                    )
                }
            }
        } else {
            itemsIndexed(
                items = stats.ranked,
                key = { _, item -> item.task.id },
            ) { index, stat ->
                RankingCard(
                    rank = index + 1,
                    stat = stat,
                    onClick = { detailTaskId = stat.task.id },
                )
            }
            item(key = "footer") {
                Text(
                    text = "统计按每日${resetWord(resetMinute)}划分自然日，跨日计时会自动拆分到对应日期；历史累计不受区间影响。",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, start = 8.dp, end = 8.dp),
                )
            }
        }
    }

    val detailStat = detailTaskId?.let { id -> stats.taskStats.firstOrNull { it.task.id == id } }
    if (detailStat != null) {
        val detailTrend = remember(detailStat.task.id, tasks, sessions, nowSec, resetMinute, range, granularity) {
            val ids = buildSet {
                add(detailStat.task.id)
                detailStat.children.forEach { add(it.task.id) }
            }
            val subTasks = listOf(detailStat.task) + detailStat.children.map { it.task }
            val subSessions = sessions.filter { it.taskId in ids }
            RangeStatsCalculator.build(
                tasks = subTasks,
                sessions = subSessions,
                now = nowRounded,
                zone = zone,
                resetMinute = resetMinute,
                range = range,
                granularity = granularity,
            ).trend
        }
        val detailTodayMs = todayOverview.topLevel.firstOrNull { it.task.id == detailStat.task.id }?.todayMs ?: 0L
        TaskDetailSheet(
            stat = detailStat,
            range = range,
            trend = detailTrend,
            granularity = granularity,
            today = today,
            todayMs = detailTodayMs,
            resetMinute = resetMinute,
            onDismiss = { detailTaskId = null },
        )
    }

    if (pickerTarget != null) {
        val target = pickerTarget!!
        key(target) {
            val initial = when (target) {
                DatePickerTarget.START -> customStart ?: range.start
                DatePickerTarget.END -> customEnd ?: range.end
            }
            val todayMillis = today.toPickerMillis()
            val pickerState = rememberDatePickerState(
                initialSelectedDateMillis = initial.toPickerMillis(),
                selectableDates = object : SelectableDates {
                    override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis <= todayMillis
                    override fun isSelectableYear(year: Int): Boolean = year <= today.year
                },
            )
            DatePickerDialog(
                onDismissRequest = { pickerTarget = null },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val selected = pickerState.selectedDateMillis?.toPickerDate()
                            if (selected != null) {
                                val clamped = if (selected.isAfter(today)) today else selected
                                when (target) {
                                    DatePickerTarget.START -> {
                                        val end = customEnd ?: today
                                        if (clamped.isAfter(end)) {
                                            customStartDay = end.toEpochDay()
                                            customEndDay = clamped.toEpochDay()
                                        } else {
                                            customStartDay = clamped.toEpochDay()
                                        }
                                    }
                                    DatePickerTarget.END -> {
                                        val start = customStart ?: today.minusDays(29)
                                        if (clamped.isBefore(start)) {
                                            customEndDay = start.toEpochDay()
                                            customStartDay = clamped.toEpochDay()
                                        } else {
                                            customEndDay = clamped.toEpochDay()
                                        }
                                    }
                                }
                                granularityOverride = null
                            }
                            pickerTarget = null
                        },
                    ) {
                        Text("确定", color = colors.primary, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pickerTarget = null }) {
                        Text("取消", color = colors.onSurfaceVariant)
                    }
                },
            ) {
                DatePicker(
                    state = pickerState,
                    showModeToggle = false,
                )
            }
        }
    }
}

private fun LocalDate.toPickerMillis(): Long =
    atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private fun Long.toPickerDate(): LocalDate =
    Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

private fun resetWord(resetMinute: Int): String =
    if (resetMinute == 0) "零点" else formatResetTime(resetMinute)

private fun formatPercent(share: Float): String {
    val percent = share.coerceIn(0f, 1f) * 100f
    return if (percent >= 10f) {
        "${percent.roundToInt()}%"
    } else {
        String.format(Locale.US, "%.1f%%", percent)
    }
}

@Composable
private fun StatsBrandRow() {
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
                .background(colors.secondary),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = "专注档案",
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun RangeSelectorCard(
    preset: StatsRangePreset,
    range: DateRange,
    start: LocalDate,
    end: LocalDate,
    onPresetSelect: (StatsRangePreset) -> Unit,
    onPickStart: () -> Unit,
    onPickEnd: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = colors.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.55f)),
        shadowElevation = 2.dp,
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatsRangePreset.entries.forEach { item ->
                    RangeChip(
                        label = item.chipLabel,
                        selected = preset == item,
                        onClick = { onPresetSelect(item) },
                    )
                }
            }
            if (preset == StatsRangePreset.CUSTOM) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DateField(
                        label = "开始日期",
                        date = start,
                        onClick = onPickStart,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "至",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                    DateField(
                        label = "结束日期",
                        date = end,
                        onClick = onPickEnd,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun RangeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) colors.primary else colors.surfaceContainerLowest,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) colors.primary else colors.outlineVariant.copy(alpha = 0.7f),
        ),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            maxLines = 1,
        )
    }
}

@Composable
private fun DateField(
    label: String,
    date: LocalDate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceContainer,
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = date.formatFull(),
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun RangeOverviewCard(
    stats: RangeStats,
    preset: StatsRangePreset,
    today: LocalDate,
) {
    val colors = MaterialTheme.colorScheme
    val title = when (preset) {
        StatsRangePreset.LAST_7_DAYS -> "近 7 天专注"
        StatsRangePreset.LAST_30_DAYS -> "近 30 天专注"
        StatsRangePreset.THIS_MONTH -> "本月专注"
        StatsRangePreset.THIS_YEAR -> "今年专注"
        StatsRangePreset.CUSTOM -> "区间专注"
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(30.dp),
        color = colors.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.58f)),
        shadowElevation = 3.dp,
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                        letterSpacing = 0.6.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = TimeMath.formatCompact(stats.totalMs),
                        style = MaterialTheme.typography.headlineLarge,
                        color = colors.onBackground,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${stats.range.formatRange()} · ${stats.range.days} 天",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "日均",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = TimeMath.formatCompact(stats.dailyAverageMs),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onSurface,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "专注天数",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${stats.activeDays} / ${stats.range.days} 天",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onSurface,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = colors.surfaceContainer,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "统计截至 ${today.formatChinese()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "历史累计 ${TimeMath.formatCompact(stats.allTimeMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun TrendCard(
    stats: RangeStats,
    today: LocalDate,
    available: List<TrendGranularity>,
    granularity: TrendGranularity,
    onGranularityChange: (TrendGranularity) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val peak = stats.trend.maxByOrNull { it.totalMs }?.takeIf { it.totalMs > 0L }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = colors.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.55f)),
        shadowElevation = 2.dp,
    ) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "时间趋势",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "按${granularity.label}汇总区间时长",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
                if (available.size > 1) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        available.forEach { item ->
                            GranularityChip(
                                label = item.label,
                                selected = item == granularity,
                                onClick = { onGranularityChange(item) },
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            TrendBarChart(
                buckets = stats.trend,
                today = today,
                barAreaHeight = 128.dp,
            )
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (peak != null) {
                        "峰值 ${TimeMath.formatCompact(peak.totalMs)} · ${peak.start.formatFull()}${if (peak.end != peak.start) "–${peak.end.formatFull()}" else ""}"
                    } else {
                        "区间内暂无计时记录"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "合计 ${TimeMath.formatCompact(stats.totalMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun GranularityChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) colors.primary else colors.surfaceContainer,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            maxLines = 1,
        )
    }
}

@Composable
private fun GoalComparisonCard(stats: RangeStats) {
    val colors = MaterialTheme.colorScheme
    val accents = rememberTaskAccents()
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = colors.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.55f)),
        shadowElevation = 2.dp,
    ) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "目标对比",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "每日目标 × 区间计划天数",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
                if (stats.goalStats.isNotEmpty()) {
                    Text(
                        text = "${stats.goalPercent}%",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            if (stats.goalStats.isEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "还没有设置每日目标。编辑任务时填写「每日目标」，这里会按循环计划天数对比实际时长与目标。",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    lineHeight = 18.sp,
                )
            } else {
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "实际 ${TimeMath.formatCompact(stats.goalActualMs)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurface,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "目标 ${TimeMath.formatCompact(stats.goalTotalMs)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(7.dp))
                ProgressTrack(
                    progress = if (stats.goalTotalMs > 0L) stats.goalActualMs.toFloat() / stats.goalTotalMs.toFloat() else 0f,
                    color = colors.primary,
                    track = colors.surfaceContainerHighest,
                    height = 8,
                )
                Spacer(Modifier.height(16.dp))
                stats.goalStats
                    .sortedWith(compareByDescending<TaskRangeStat> { it.goalProgress }.thenByDescending { it.rangeMs })
                    .forEachIndexed { index, stat ->
                        val accent = taskAccentAt(stat.task.colorIndex, accents)
                        if (index > 0) Spacer(Modifier.height(12.dp))
                        GoalRow(stat = stat, accent = accent)
                    }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "总达成率 = 已设目标任务的实际时长合计 ÷ 目标合计；未设置目标的任务不参与对比。",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    lineHeight = 16.sp,
                )
            }
        }
    }
}

@Composable
private fun GoalRow(stat: TaskRangeStat, accent: Color) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stat.task.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "${stat.goalPercent}% · ${TimeMath.formatShort(stat.rangeMs)} / ${TimeMath.formatShort(stat.goalMs)}",
                style = MaterialTheme.typography.labelSmall,
                color = if (stat.goalProgress >= 1f) accent else colors.onSurfaceVariant,
                fontWeight = if (stat.goalProgress >= 1f) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
            )
        }
        Spacer(Modifier.height(6.dp))
        ProgressTrack(
            progress = stat.goalProgress.coerceIn(0f, 1f),
            color = accent,
            track = colors.surfaceContainerHighest,
            height = 5,
        )
    }
}

@Composable
private fun TaskShareCard(stats: RangeStats) {
    val colors = MaterialTheme.colorScheme
    val accents = rememberTaskAccents()
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = colors.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.55f)),
        shadowElevation = 2.dp,
    ) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "任务时间占比",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "按所选区间",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                )
            }
            if (stats.ranked.isEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "所选区间内还没有计时记录，暂时无法计算占比。",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    lineHeight = 18.sp,
                )
            } else {
                val top = stats.ranked.take(6)
                val rest = stats.ranked.drop(6)
                val restMs = rest.sumOf { it.rangeMs }
                val slices = buildList {
                    top.forEach { stat ->
                        add(DonutSlice(stat.rangeMs, taskAccentAt(stat.task.colorIndex, accents)))
                    }
                    if (restMs > 0L) add(DonutSlice(restMs, colors.outline))
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ShareDonutChart(
                        slices = slices,
                        centerLabel = "区间合计",
                        centerValue = TimeMath.formatShort(stats.totalMs),
                        modifier = Modifier.size(142.dp),
                        strokeWidth = 18.dp,
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        top.forEach { stat ->
                            LegendRow(
                                color = taskAccentAt(stat.task.colorIndex, accents),
                                title = stat.task.title,
                                percent = formatPercent(stat.share),
                            )
                        }
                        if (restMs > 0L) {
                            LegendRow(
                                color = colors.outline,
                                title = "其他 ${rest.size} 项",
                                percent = formatPercent(restMs.toFloat() / stats.totalMs.toFloat()),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "占比 = 任务区间时长 ÷ 区间总时长；子任务时长已汇总到所属大任务。",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    lineHeight = 16.sp,
                )
            }
        }
    }
}

@Composable
private fun LegendRow(
    color: Color,
    title: String,
    percent: String,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = percent,
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
private fun RankingCard(
    rank: Int,
    stat: TaskRangeStat,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val accents = rememberTaskAccents()
    val accent = taskAccentAt(stat.task.colorIndex, accents)
    val share = stat.share.coerceIn(0f, 1f)
    val baseMeta = if (stat.isProject) {
        "${stat.children.size} 个子任务 · ${Schedule.label(stat.task)}"
    } else {
        Schedule.label(stat.task)
    }
    val meta = if (stat.hasGoal) "$baseMeta · 目标 ${stat.goalPercent}%" else baseMeta

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.55f)),
        shadowElevation = 2.dp,
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = rank.toString().padStart(2, '0'),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                    ),
                    color = if (rank <= 3) accent else colors.onSurfaceVariant,
                    modifier = Modifier.width(24.dp),
                )
                Spacer(Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = firstCharacter(stat.task.title),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = accent,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stat.task.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = TimeMath.formatCompact(stat.rangeMs),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "占 ${formatPercent(share)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = AppIcons.ChevronRight,
                    contentDescription = null,
                    tint = colors.outline,
                    modifier = Modifier.size(16.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceContainerHigh),
            ) {
                if (share > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(share.coerceAtLeast(0.045f))
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(accent.copy(alpha = 0.72f), accent),
                                ),
                            ),
                    )
                }
            }
        }
    }
}

private fun firstCharacter(title: String): String {
    val trimmed = title.trim()
    if (trimmed.isEmpty()) return "·"
    return String(Character.toChars(trimmed.codePointAt(0)))
}
