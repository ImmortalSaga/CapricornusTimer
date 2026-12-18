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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.benben.capricornustimer.AppTab
import com.benben.capricornustimer.domain.TimeMath
import java.time.LocalDate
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
 * 近 7 天柱状图：最右侧固定代表今天，用主题色高亮，并在柱顶标出今日时长。
 */
@Composable
fun WeekBarChart(
    values: List<Long>,
    days: List<LocalDate>,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    barAreaHeight: Dp = 124.dp,
) {
    val colors = MaterialTheme.colorScheme
    val maxValue = values.maxOrNull() ?: 0L
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { ready = true }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        values.forEachIndexed { index, value ->
            val fraction = if (maxValue > 0L) value.toFloat() / maxValue.toFloat() else 0f
            val animated by animateFloatAsState(
                targetValue = if (ready) fraction else 0f,
                animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
                label = "weekBar",
            )
            val isToday = index == values.lastIndex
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
                        if (isToday && value > 0L) {
                            Text(
                                text = TimeMath.formatShort(value),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                maxLines = 1,
                                softWrap = false,
                            )
                            Spacer(Modifier.height(4.dp))
                        }
                        val barHeight = when {
                            value <= 0L -> 3.dp
                            else -> max(6f, (barAreaHeight - 24.dp).value * animated.coerceIn(0f, 1f)).dp
                        }
                        val brush = if (isToday) {
                            Brush.verticalGradient(listOf(accent, accent.copy(alpha = 0.70f)))
                        } else if (value > 0L) {
                            Brush.verticalGradient(listOf(accent.copy(alpha = 0.42f), accent.copy(alpha = 0.20f)))
                        } else {
                            Brush.verticalGradient(listOf(colors.outlineVariant, colors.outlineVariant))
                        }
                        Box(
                            modifier = Modifier
                                .width(if (isToday) 24.dp else 20.dp)
                                .height(barHeight)
                                .clip(RoundedCornerShape(topStart = 9.dp, topEnd = 9.dp, bottomStart = 5.dp, bottomEnd = 5.dp))
                                .background(brush),
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                val weekdayLabel = days.getOrNull(index)?.dayOfWeek?.value
                    ?.minus(1)
                    ?.let { WEEKDAY_CHARS.getOrNull(it) }
                    .orEmpty()
                Text(
                    text = if (isToday) "今" else weekdayLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                    color = if (isToday) colors.onSurface else colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
