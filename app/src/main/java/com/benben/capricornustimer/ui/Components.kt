package com.benben.capricornustimer.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.benben.capricornustimer.AppTab
import com.benben.capricornustimer.domain.TimeMath
import com.benben.capricornustimer.domain.TrendBucket
import java.time.LocalDate
import kotlin.math.ceil
import kotlin.math.max

private val WEEKDAY_CHARS = listOf("一", "二", "三", "四", "五", "六", "日")

@Composable
fun SparkleMark(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    dotColor: Color = MaterialTheme.colorScheme.secondary,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.48f, 0f)
            quadraticTo(w * 0.56f, h * 0.40f, w * 0.92f, h * 0.48f)
            quadraticTo(w * 0.56f, h * 0.56f, w * 0.48f, h)
            quadraticTo(w * 0.40f, h * 0.56f, w * 0.04f, h * 0.48f)
            quadraticTo(w * 0.40f, h * 0.40f, w * 0.48f, 0f)
            close()
        }
        drawPath(path, color)
        drawCircle(dotColor, radius = w * 0.10f, center = Offset(w * 0.88f, h * 0.14f))
    }
}

@Composable
fun PulsingDot(
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 8.dp,
) {
    val transition = rememberInfiniteTransition(label = "runningPulse")
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.32f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 820, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "runningPulseAlpha",
    )
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer { this.alpha = alpha }
            .background(color, CircleShape),
    )
}

@Composable
fun FloatingNavBar(
    selectedTab: AppTab,
    onSelect: (AppTab) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(top = 2.dp, bottom = 10.dp)
            .navigationBarsPadding(),
        shape = RoundedCornerShape(28.dp),
        color = colors.surfaceContainerHigh,
        shadowElevation = 14.dp,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            NavItem(
                selected = selectedTab == AppTab.TODAY,
                icon = AppIcons.Calendar,
                label = "今日",
                onClick = { onSelect(AppTab.TODAY) },
                modifier = Modifier.weight(1f),
            )
            NavItem(
                selected = selectedTab == AppTab.STATS,
                icon = AppIcons.Bars,
                label = "统计",
                onClick = { onSelect(AppTab.STATS) },
                modifier = Modifier.weight(1f),
            )
            NavItem(
                selected = selectedTab == AppTab.SETTINGS,
                icon = AppIcons.Settings,
                label = "设置",
                onClick = { onSelect(AppTab.SETTINGS) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun RowScope.NavItem(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val background by animateColorAsState(
        targetValue = if (selected) colors.primary else Color.Transparent,
        animationSpec = tween(260),
        label = "navBackground",
    )
    val foreground by animateColorAsState(
        targetValue = if (selected) colors.onPrimary else colors.onSurfaceVariant,
        animationSpec = tween(260),
        label = "navForeground",
    )
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxHeight(),
        shape = RoundedCornerShape(22.dp),
        color = background,
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = foreground,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = foreground,
            )
        }
    }
}

/**
 * 通用趋势柱状图：支持日 / 周 / 月分桶，跨度大时自动抽稀 X 轴标签，
 * 包含今天的桶会用主题色高亮并标出时长。
 */
@Composable
fun TrendBarChart(
    buckets: List<TrendBucket>,
    today: LocalDate,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    barAreaHeight: Dp = 132.dp,
) {
    if (buckets.isEmpty()) return
    val colors = MaterialTheme.colorScheme
    val maxValue = buckets.maxOf { it.totalMs }
    var ready by remember(buckets) { mutableStateOf(false) }
    LaunchedEffect(buckets) { ready = true }

    val count = buckets.size
    val labelStep = if (count <= 8) 1 else ceil(count / 6.0).toInt().coerceAtLeast(1)
    val dense = count > 14
    val showValueLabel = count <= 8
    val spacing = if (dense) 2.dp else 4.dp

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing),
    ) {
        buckets.forEachIndexed { index, bucket ->
            val fraction = if (maxValue > 0L) bucket.totalMs.toFloat() / maxValue.toFloat() else 0f
            val animated by animateFloatAsState(
                targetValue = if (ready) fraction else 0f,
                animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
                label = "trendBar",
            )
            val containsToday = !today.isBefore(bucket.start) && !today.isAfter(bucket.end)
            val showLabel = index % labelStep == 0 || index == count - 1
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(barAreaHeight),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        if (containsToday && bucket.totalMs > 0L && showValueLabel) {
                            Text(
                                text = TimeMath.formatShort(bucket.totalMs),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = if (dense) 9.sp else 11.sp),
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                maxLines = 1,
                                softWrap = false,
                            )
                            Spacer(Modifier.height(4.dp))
                        }
                        val barHeight = when {
                            bucket.totalMs <= 0L -> 3.dp
                            else -> max(6f, (barAreaHeight - 26.dp).value * animated.coerceIn(0f, 1f)).dp
                        }
                        val brush = if (containsToday) {
                            Brush.verticalGradient(listOf(accent, accent.copy(alpha = 0.70f)))
                        } else if (bucket.totalMs > 0L) {
                            Brush.verticalGradient(listOf(accent.copy(alpha = 0.46f), accent.copy(alpha = 0.22f)))
                        } else {
                            Brush.verticalGradient(listOf(colors.outlineVariant, colors.outlineVariant))
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(if (dense) 0.68f else 0.56f)
                                .height(barHeight)
                                .clip(RoundedCornerShape(topStart = 9.dp, topEnd = 9.dp, bottomStart = 5.dp, bottomEnd = 5.dp))
                                .background(brush),
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (showLabel) bucketLabel(bucket, containsToday, count) else "",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (dense) 9.sp else 11.sp,
                        letterSpacing = 0.sp,
                    ),
                    fontWeight = if (containsToday) FontWeight.Bold else FontWeight.Medium,
                    color = if (containsToday) colors.onSurface else colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.wrapContentWidth(Alignment.CenterHorizontally, unbounded = true),
                )
            }
        }
    }
}

private fun bucketLabel(bucket: TrendBucket, isCurrent: Boolean, totalCount: Int): String {
    val singleDay = bucket.start == bucket.end
    if (singleDay) {
        if (totalCount <= 8) {
            if (isCurrent) return "今"
            return WEEKDAY_CHARS.getOrNull(bucket.start.dayOfWeek.value - 1).orEmpty()
        }
        return bucket.start.dayOfMonth.toString()
    }
    if (bucket.start.dayOfMonth == 1) return "${bucket.start.monthValue}月"
    return "${bucket.start.monthValue}.${bucket.start.dayOfMonth}"
}

data class DonutSlice(
    val valueMs: Long,
    val color: Color,
)

/** 任务时间占比环形图。 */
@Composable
fun ShareDonutChart(
    slices: List<DonutSlice>,
    centerLabel: String,
    centerValue: String,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 20.dp,
) {
    val colors = MaterialTheme.colorScheme
    val total = slices.sumOf { it.valueMs }
    var ready by remember(slices) { mutableStateOf(false) }
    LaunchedEffect(slices) { ready = true }
    val progress by animateFloatAsState(
        targetValue = if (ready) 1f else 0f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "donutProgress",
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = strokeWidth.toPx()
            val diameter = size.minDimension - stroke
            val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
            val arcSize = Size(diameter, diameter)
            if (total <= 0L) {
                drawArc(
                    color = colors.outlineVariant,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke),
                )
                return@Canvas
            }
            val gap = if (slices.size > 1) 2.4f else 0f
            var start = -90f
            for (slice in slices) {
                val sweep = slice.valueMs.toFloat() / total.toFloat() * 360f * progress
                if (sweep <= 0f) continue
                drawArc(
                    color = slice.color,
                    startAngle = start,
                    sweepAngle = (sweep - gap).coerceAtLeast(0.6f),
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke),
                )
                start += sweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerLabel,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = centerValue,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.onSurface,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}
