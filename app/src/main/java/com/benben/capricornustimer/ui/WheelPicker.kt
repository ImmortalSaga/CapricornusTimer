package com.benben.capricornustimer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.benben.capricornustimer.common.formatResetTime
import kotlin.math.roundToInt

private const val WHEEL_ITEM_HEIGHT_DP = 44
private const val WHEEL_VISIBLE_ITEMS = 5
private const val WHEEL_VIEWPORT_DP = WHEEL_ITEM_HEIGHT_DP * WHEEL_VISIBLE_ITEMS // 220

/**
 * iOS / 小米风格的滚动拨盘：中间高亮选中行，上下渐变淡出，精确到 1 分钟。
 *
 * 用 [LazyColumn] + 上下等距 contentPadding 让首尾项也能滚到中心；
 * 选中项 = 视觉中心项，由 firstVisibleItemIndex + scrollOffset 精确推导。
 */
@Composable
fun WheelColumn(
    itemCount: Int,
    initialIndex: Int,
    label: (Int) -> String,
    onIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    itemHeight: Dp = WHEEL_ITEM_HEIGHT_DP.dp,
) {
    val colors = MaterialTheme.colorScheme
    val itemHeightPx = with(androidx.compose.ui.platform.LocalDensity.current) { itemHeight.toPx() }
    val halfVisible = (WHEEL_VISIBLE_ITEMS - 1) / 2 // 2
    val listState = rememberLazyListState()

    // 初始定位：数据项 initialIndex 的 LazyColumn index = initialIndex + halfVisible，
    // 让它成为视觉中心（第 halfVisible 行），即 firstVisibleItemIndex = initialIndex。
    LaunchedEffect(itemCount, initialIndex) {
        listState.scrollToItem(initialIndex.coerceAtLeast(0), 0)
    }

    // 视觉中心项（数据项 index）：中心行 = firstVisible + halfVisible，换算成数据项需减 halfVisible。
    val selectedIndex by remember(listState, itemCount) {
        derivedStateOf {
            if (itemCount == 0) return@derivedStateOf 0
            val raw = listState.firstVisibleItemIndex +
                (listState.firstVisibleItemScrollOffset / itemHeightPx).roundToInt()
            raw.coerceIn(0, itemCount - 1)
        }
    }

    LaunchedEffect(selectedIndex) {
        onIndexChange(selectedIndex)
    }

    Box(
        modifier = modifier
            .clipToBounds()
            .height(WHEEL_VIEWPORT_DP.dp),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxWidth(),
        ) {
            // 顶部留白空项，让首项也能滚到中心
            items(halfVisible) {
                Spacer(Modifier.height(itemHeight))
            }
            items(itemCount) { i ->
                val isSelected = i == selectedIndex
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(itemHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label(i),
                        fontSize = 22.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        color = if (isSelected) {
                            colors.onSurface
                        } else {
                            colors.onSurfaceVariant.copy(alpha = 0.5f)
                        },
                    )
                }
            }
            // 底部留白空项
            items(halfVisible) {
                Spacer(Modifier.height(itemHeight))
            }
        }

        // 顶部渐变遮罩
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        0f to colors.surfaceContainerHigh,
                        1f to Color.Transparent,
                    )
                ),
        )
        // 底部渐变遮罩
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        1f to colors.surfaceContainerHigh,
                    )
                ),
        )
    }
}

/** 小时 + 分钟两列滚轮，中间用冒号分隔。 */
@Composable
fun HourMinuteWheels(
    initialMinute: Int,
    onMinuteChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val initialHour = (initialMinute / 60).coerceIn(0, 23)
    val initialMin = (initialMinute % 60).coerceIn(0, 59)
    var hour by remember { mutableIntStateOf(initialHour) }
    var minute by remember { mutableIntStateOf(initialMin) }

    fun emit() {
        onMinuteChange(hour * 60 + minute)
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WheelColumn(
            itemCount = 24,
            initialIndex = initialHour,
            label = { "%02d".format(it) },
            onIndexChange = { hour = it; emit() },
            modifier = Modifier.weight(1f),
        )
        Text(
            text = ":",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        WheelColumn(
            itemCount = 60,
            initialIndex = initialMin,
            label = { "%02d".format(it) },
            onIndexChange = { minute = it; emit() },
            modifier = Modifier.weight(1f),
        )
    }
}

/** 重置时间滚轮对话框：标题 + 两列滚轮 + 底部说明 + 确定/取消。 */
@Composable
fun ResetTimeWheelDialog(
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var currentMinute by remember { mutableIntStateOf(initialMinute) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceContainerHigh,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = "选择每日重置时间",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.onSurface,
            )
        },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = formatResetTime(currentMinute),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.primary,
                )
                Spacer(Modifier.height(4.dp))
                HourMinuteWheels(
                    initialMinute = initialMinute,
                    onMinuteChange = { currentMinute = it },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "每天 ${formatResetTime(currentMinute)} 开始新的一天",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(currentMinute) }) {
                Text("确定", color = colors.primary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", color = colors.onSurfaceVariant)
            }
        },
    )
}
