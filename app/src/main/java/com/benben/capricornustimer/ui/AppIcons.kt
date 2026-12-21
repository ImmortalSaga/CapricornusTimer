package com.benben.capricornustimer.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** 工程内置的轻量线性图标，避免引入体积较大的图标依赖。 */
object AppIcons {

    val Calendar: ImageVector = lineIcon("Calendar") {
        stroke(1.8f) {
            moveTo(6f, 5f)
            horizontalLineTo(18f)
            arcToRelative(2f, 2f, 0f, false, true, 2f, 2f)
            verticalLineTo(18f)
            arcToRelative(2f, 2f, 0f, false, true, -2f, 2f)
            horizontalLineTo(6f)
            arcToRelative(2f, 2f, 0f, false, true, -2f, -2f)
            verticalLineTo(7f)
            arcToRelative(2f, 2f, 0f, false, true, 2f, -2f)
            close()
        }
        stroke(1.8f) {
            moveTo(4f, 10f)
            horizontalLineTo(20f)
        }
        stroke(1.8f) {
            moveTo(8f, 3.2f)
            verticalLineTo(6.4f)
            moveTo(16f, 3.2f)
            verticalLineTo(6.4f)
        }
        fill {
            circle(8.2f, 14.2f, 1.25f)
            circle(12f, 14.2f, 1.25f)
            circle(15.8f, 14.2f, 1.25f)
        }
    }

    val Bars: ImageVector = lineIcon("Bars") {
        stroke(2.4f) {
            moveTo(6f, 19.5f)
            verticalLineTo(12.5f)
            moveTo(12f, 19.5f)
            verticalLineTo(5.5f)
            moveTo(18f, 19.5f)
            verticalLineTo(9.5f)
        }
    }

    val Settings: ImageVector = lineIcon("Settings") {
        stroke(1.9f) {
            moveTo(4f, 7f)
            horizontalLineTo(20f)
            moveTo(4f, 12f)
            horizontalLineTo(20f)
            moveTo(4f, 17f)
            horizontalLineTo(20f)
        }
        fill {
            circle(9f, 7f, 2.2f)
            circle(15f, 12f, 2.2f)
            circle(10f, 17f, 2.2f)
        }
    }

    val Play: ImageVector = lineIcon("Play") {
        stroke(2.2f, fill = true) {
            moveTo(8f, 5.2f)
            lineTo(19f, 12f)
            lineTo(8f, 18.8f)
            close()
        }
    }

    val Stop: ImageVector = lineIcon("Stop") {
        fill {
            moveTo(7.5f, 6f)
            horizontalLineTo(16.5f)
            arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, 1.5f)
            verticalLineTo(16.5f)
            arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, 1.5f)
            horizontalLineTo(7.5f)
            arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, -1.5f)
            verticalLineTo(7.5f)
            arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, -1.5f)
            close()
        }
    }

    val Add: ImageVector = lineIcon("Add") {
        stroke(2.1f) {
            moveTo(12f, 5f)
            verticalLineTo(19f)
            moveTo(5f, 12f)
            horizontalLineTo(19f)
        }
    }

    val Close: ImageVector = lineIcon("Close") {
        stroke(2.1f) {
            moveTo(6f, 6f)
            lineTo(18f, 18f)
            moveTo(18f, 6f)
            lineTo(6f, 18f)
        }
    }

    val Check: ImageVector = lineIcon("Check") {
        stroke(2.3f) {
            moveTo(5f, 12.5f)
            lineTo(10f, 17.5f)
            lineTo(19f, 7.5f)
        }
    }

    val More: ImageVector = lineIcon("More") {
        fill {
            circle(5.5f, 12f, 1.65f)
            circle(12f, 12f, 1.65f)
            circle(18.5f, 12f, 1.65f)
        }
    }

    val Edit: ImageVector = lineIcon("Edit") {
        fill {
            moveTo(3f, 17.25f)
            verticalLineTo(21f)
            horizontalLineToRelative(3.75f)
            lineTo(17.81f, 9.94f)
            lineToRelative(-3.75f, -3.75f)
            lineTo(3f, 17.25f)
            close()
            moveTo(20.71f, 7.04f)
            curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0f, -1.41f)
            lineToRelative(-2.34f, -2.34f)
            curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0f)
            lineToRelative(-1.83f, 1.83f)
            lineToRelative(3.75f, 3.75f)
            lineToRelative(1.83f, -1.83f)
            close()
        }
    }

    val Delete: ImageVector = lineIcon("Delete") {
        stroke(1.8f) {
            moveTo(4.5f, 7f)
            horizontalLineTo(19.5f)
            moveTo(9f, 7f)
            verticalLineTo(4.5f)
            horizontalLineTo(15f)
            verticalLineTo(7f)
            moveTo(6.5f, 7f)
            lineTo(7.5f, 20f)
            horizontalLineTo(16.5f)
            lineTo(17.5f, 7f)
            moveTo(10.2f, 11f)
            verticalLineTo(16.2f)
            moveTo(13.8f, 11f)
            verticalLineTo(16.2f)
        }
    }

    val ChevronDown: ImageVector = lineIcon("ChevronDown") {
        stroke(2.1f) {
            moveTo(6f, 9.5f)
            lineTo(12f, 15.5f)
            lineTo(18f, 9.5f)
        }
    }

    val ChevronUp: ImageVector = lineIcon("ChevronUp") {
        stroke(2.1f) {
            moveTo(6f, 14.5f)
            lineTo(12f, 8.5f)
            lineTo(18f, 14.5f)
        }
    }

    val ChevronRight: ImageVector = lineIcon("ChevronRight") {
        stroke(2.1f) {
            moveTo(9.5f, 6f)
            lineTo(15.5f, 12f)
            lineTo(9.5f, 18f)
        }
    }

    val Clock: ImageVector = lineIcon("Clock") {
        stroke(1.9f) {
            moveTo(12f, 6f)
            verticalLineTo(12f)
            lineTo(16f, 14f)
        }
        stroke(1.9f) {
            moveTo(3.1f, 12f)
            arcToRelative(8.9f, 8.9f, 0f, true, false, 17.8f, 0f)
            arcToRelative(8.9f, 8.9f, 0f, true, false, -17.8f, 0f)
        }
    }
}

private fun lineIcon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply(block).build()

private fun ImageVector.Builder.stroke(
    width: Float,
    fill: Boolean = false,
    block: PathBuilder.() -> Unit,
) {
    path(
        fill = if (fill) SolidColor(Color.Black) else null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = width,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
        pathBuilder = block,
    )
}

private fun ImageVector.Builder.fill(block: PathBuilder.() -> Unit) {
    path(fill = SolidColor(Color.Black), pathBuilder = block)
}

private fun PathBuilder.circle(cx: Float, cy: Float, radius: Float) {
    moveTo(cx - radius, cy)
    arcToRelative(radius, radius, 0f, true, true, radius * 2f, 0f)
    arcToRelative(radius, radius, 0f, true, true, -radius * 2f, 0f)
    close()
}
