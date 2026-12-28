package com.example.focusdesk.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import com.example.focusdesk.ui.theme.FdColors

object FocusIcons {
    private fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()
    }

    private val stroke = SolidColor(Color.White)

    val Home: ImageVector by lazy {
        icon("Home") {
            path(stroke = stroke, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 10.5f); lineTo(12f, 3f); lineTo(21f, 10.5f)
                moveTo(5f, 9.5f); lineTo(5f, 20f); lineTo(19f, 20f); lineTo(19f, 9.5f)
                moveTo(9f, 20f); lineTo(9f, 14f); lineTo(15f, 14f); lineTo(15f, 20f)
            }
        }
    }

    val BarChart: ImageVector by lazy {
        icon("BarChart") {
            path(stroke = stroke, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 20f); lineTo(20f, 20f)
                moveTo(7f, 20f); lineTo(7f, 13f)
                moveTo(12f, 20f); lineTo(12f, 6f)
                moveTo(17f, 20f); lineTo(17f, 10f)
            }
        }
    }

    val Wrench: ImageVector by lazy {
        icon("Wrench") {
            path(stroke = stroke, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(14.7f, 6.3f)
                arcTo(4.5f, 4.5f, 0f, isMoreThanHalf = false, isPositiveArc = false, 9.1f, 12.2f)
                lineTo(4f, 17.3f); lineTo(6.7f, 20f); lineTo(11.8f, 14.9f)
                arcTo(4.5f, 4.5f, 0f, isMoreThanHalf = false, isPositiveArc = false, 17.7f, 9.3f)
                lineTo(14.9f, 12.1f); lineTo(11.9f, 9.1f); close()
            }
        }
    }

    val Nfc: ImageVector by lazy {
        icon("Nfc") {
            path(stroke = stroke, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 8.3f)
                arcTo(7f, 7f, 0f, isMoreThanHalf = false, isPositiveArc = true, 6f, 15.7f)
                moveTo(9.5f, 6.5f)
                arcTo(9f, 9f, 0f, isMoreThanHalf = false, isPositiveArc = true, 9.5f, 17.5f)
                moveTo(13f, 4.5f)
                arcTo(12f, 12f, 0f, isMoreThanHalf = false, isPositiveArc = true, 13f, 19.5f)
                moveTo(16.5f, 3f)
                lineTo(20f, 3f); lineTo(20f, 21f); lineTo(16.5f, 21f)
            }
        }
    }

    val Watch: ImageVector by lazy {
        icon("Watch") {
            path(stroke = stroke, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9f, 6f); lineTo(10f, 2.5f); lineTo(14f, 2.5f); lineTo(15f, 6f)
                moveTo(9f, 18f); lineTo(10f, 21.5f); lineTo(14f, 21.5f); lineTo(15f, 18f)
                moveTo(18f, 12f)
                arcTo(6f, 6f, 0f, isMoreThanHalf = true, isPositiveArc = true, 6f, 12f)
                arcTo(6f, 6f, 0f, isMoreThanHalf = true, isPositiveArc = true, 18f, 12f)
                moveTo(12f, 9f); lineTo(12f, 12f); lineTo(14f, 13.5f)
            }
        }
    }

    val Pencil: ImageVector by lazy {
        icon("Pencil") {
            path(stroke = stroke, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(16.5f, 3.5f); lineTo(20.5f, 7.5f); lineTo(8f, 20f); lineTo(4f, 20f); lineTo(4f, 16f); close()
                moveTo(14f, 6f); lineTo(18f, 10f)
            }
        }
    }

    val Trash: ImageVector by lazy {
        icon("Trash") {
            path(stroke = stroke, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 7f); lineTo(20f, 7f)
                moveTo(9f, 7f); lineTo(9f, 4f); lineTo(15f, 4f); lineTo(15f, 7f)
                moveTo(6f, 7f); lineTo(7f, 20f); lineTo(17f, 20f); lineTo(18f, 7f)
                moveTo(10f, 11f); lineTo(10f, 16f)
                moveTo(14f, 11f); lineTo(14f, 16f)
            }
        }
    }

    val AlertTriangle: ImageVector by lazy {
        icon("AlertTriangle") {
            path(stroke = stroke, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3f); lineTo(21.5f, 20f); lineTo(2.5f, 20f); close()
                moveTo(12f, 9f); lineTo(12f, 13.5f)
                moveTo(12f, 16.5f); lineTo(12f, 17f)
            }
        }
    }

    val CheckCircle: ImageVector by lazy {
        icon("CheckCircle") {
            path(stroke = stroke, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(21f, 12f)
                arcTo(9f, 9f, 0f, isMoreThanHalf = true, isPositiveArc = true, 3f, 12f)
                arcTo(9f, 9f, 0f, isMoreThanHalf = true, isPositiveArc = true, 21f, 12f)
                moveTo(8f, 12.5f); lineTo(10.8f, 15.2f); lineTo(16f, 9.5f)
            }
        }
    }

    val ShieldCheck: ImageVector by lazy {
        icon("ShieldCheck") {
            path(stroke = stroke, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3f); lineTo(19f, 6f); lineTo(19f, 12f)
                curveTo(19f, 16.5f, 15.8f, 19.8f, 12f, 21f)
                curveTo(8.2f, 19.8f, 5f, 16.5f, 5f, 12f)
                lineTo(5f, 6f); close()
                moveTo(9f, 12f); lineTo(11f, 14f); lineTo(15f, 10f)
            }
        }
    }

    val Shield: ImageVector by lazy {
        icon("Shield") {
            path(stroke = stroke, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3f); lineTo(19f, 6f); lineTo(19f, 12f)
                curveTo(19f, 16.5f, 15.8f, 19.8f, 12f, 21f)
                curveTo(8.2f, 19.8f, 5f, 16.5f, 5f, 12f)
                lineTo(5f, 6f); close()
            }
        }
    }

    val Monitor: ImageVector by lazy {
        icon("Monitor") {
            path(stroke = stroke, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 4f); lineTo(21f, 4f); lineTo(21f, 16f); lineTo(3f, 16f); close()
                moveTo(9f, 20f); lineTo(15f, 20f)
                moveTo(12f, 16f); lineTo(12f, 20f)
            }
        }
    }

    val Target: ImageVector by lazy {
        icon("Target") {
            path(stroke = stroke, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(21f, 12f)
                arcTo(9f, 9f, 0f, isMoreThanHalf = true, isPositiveArc = true, 3f, 12f)
                arcTo(9f, 9f, 0f, isMoreThanHalf = true, isPositiveArc = true, 21f, 12f)
                moveTo(17f, 12f)
                arcTo(5f, 5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 7f, 12f)
                arcTo(5f, 5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 17f, 12f)
                moveTo(13f, 12f)
                arcTo(1f, 1f, 0f, isMoreThanHalf = true, isPositiveArc = true, 11f, 12f)
                arcTo(1f, 1f, 0f, isMoreThanHalf = true, isPositiveArc = true, 13f, 12f)
            }
        }
    }

    val Flame: ImageVector by lazy {
        icon("Flame") {
            path(stroke = stroke, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3f)
                curveTo(14f, 6.5f, 18f, 8.5f, 18f, 14f)
                arcTo(6f, 6f, 0f, isMoreThanHalf = true, isPositiveArc = true, 6f, 14f)
                curveTo(6f, 11f, 7.5f, 9f, 9f, 7.5f)
                curveTo(9f, 10f, 10.5f, 11f, 11.5f, 10.5f)
                curveTo(11f, 8f, 11.5f, 5.5f, 12f, 3f)
            }
        }
    }

    val TrendingUp: ImageVector by lazy {
        icon("TrendingUp") {
            path(stroke = stroke, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 17f); lineTo(9f, 11f); lineTo(13f, 15f); lineTo(21f, 7f)
                moveTo(15f, 7f); lineTo(21f, 7f); lineTo(21f, 13f)
            }
        }
    }

    val Vibrate: ImageVector by lazy {
        icon("Vibrate") {
            path(stroke = stroke, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(8f, 5f); lineTo(16f, 5f); lineTo(16f, 19f); lineTo(8f, 19f); close()
                moveTo(4f, 9f); lineTo(4f, 15f)
                moveTo(20f, 9f); lineTo(20f, 15f)
                moveTo(2f, 11f); lineTo(2f, 13f)
                moveTo(22f, 11f); lineTo(22f, 13f)
            }
        }
    }

    val AlarmClock: ImageVector by lazy {
        icon("AlarmClock") {
            path(stroke = stroke, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(19f, 13f)
                arcTo(7f, 7f, 0f, isMoreThanHalf = true, isPositiveArc = true, 5f, 13f)
                arcTo(7f, 7f, 0f, isMoreThanHalf = true, isPositiveArc = true, 19f, 13f)
                moveTo(12f, 9f); lineTo(12f, 13f); lineTo(15f, 15f)
                moveTo(4f, 5f); lineTo(7f, 3f)
                moveTo(20f, 5f); lineTo(17f, 3f)
            }
        }
    }

    val Download: ImageVector by lazy {
        icon("Download") {
            path(stroke = stroke, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 4f); lineTo(12f, 15f)
                moveTo(7.5f, 11f); lineTo(12f, 15.5f); lineTo(16.5f, 11f)
                moveTo(4f, 19.5f); lineTo(20f, 19.5f)
            }
        }
    }

    val FileSpreadsheet: ImageVector by lazy {
        icon("FileSpreadsheet") {
            path(stroke = stroke, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 3f); lineTo(14f, 3f); lineTo(19f, 8f); lineTo(19f, 21f); lineTo(6f, 21f); close()
                moveTo(14f, 3f); lineTo(14f, 8f); lineTo(19f, 8f)
                moveTo(9f, 13f); lineTo(16f, 13f)
                moveTo(9f, 17f); lineTo(16f, 17f)
                moveTo(12f, 11f); lineTo(12f, 19f)
            }
        }
    }

    val Close: ImageVector by lazy {
        icon("Close") {
            path(stroke = stroke, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round) {
                moveTo(6f, 6f); lineTo(18f, 18f)
                moveTo(18f, 6f); lineTo(6f, 18f)
            }
        }
    }

    val Minus: ImageVector by lazy {
        icon("Minus") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round) {
                moveTo(5f, 12f); lineTo(19f, 12f)
            }
        }
    }

    val Plus: ImageVector by lazy {
        icon("Plus") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 5f); lineTo(12f, 19f)
                moveTo(5f, 12f); lineTo(19f, 12f)
            }
        }
    }

    val ChevronDown: ImageVector by lazy {
        icon("ChevronDown") {
            path(stroke = stroke, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 9f); lineTo(12f, 15f); lineTo(18f, 9f)
            }
        }
    }

    val ChevronUp: ImageVector by lazy {
        icon("ChevronUp") {
            path(stroke = stroke, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 15f); lineTo(12f, 9f); lineTo(18f, 15f)
            }
        }
    }

    val ChevronLeft: ImageVector by lazy {
        icon("ChevronLeft") {
            path(stroke = stroke, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(15f, 6f); lineTo(9f, 12f); lineTo(15f, 18f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        icon("ChevronRight") {
            path(stroke = stroke, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9f, 6f); lineTo(15f, 12f); lineTo(9f, 18f)
            }
        }
    }

    val Sliders: ImageVector by lazy {
        icon("Sliders") {
            path(stroke = stroke, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round) {
                moveTo(4f, 6f); lineTo(10f, 6f)
                moveTo(14f, 6f); lineTo(20f, 6f)
                moveTo(12f, 4f); lineTo(12f, 8f)
                moveTo(4f, 12f); lineTo(7f, 12f)
                moveTo(11f, 12f); lineTo(20f, 12f)
                moveTo(9f, 10f); lineTo(9f, 14f)
                moveTo(4f, 18f); lineTo(14f, 18f)
                moveTo(18f, 18f); lineTo(20f, 18f)
                moveTo(16f, 16f); lineTo(16f, 20f)
            }
        }
    }

    val Calendar: ImageVector by lazy {
        icon("Calendar") {
            path(stroke = stroke, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 6f); lineTo(20f, 6f); lineTo(20f, 20f); lineTo(4f, 20f); close()
                moveTo(4f, 10f); lineTo(20f, 10f)
                moveTo(8f, 3.5f); lineTo(8f, 7f)
                moveTo(16f, 3.5f); lineTo(16f, 7f)
            }
        }
    }

    val Database: ImageVector by lazy {
        icon("Database") {
            path(stroke = stroke, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 6f); lineTo(5f, 18f)
                curveTo(5f, 20f, 19f, 20f, 19f, 18f); lineTo(19f, 6f)
                curveTo(19f, 4f, 5f, 4f, 5f, 6f)
                moveTo(5f, 6f); curveTo(5f, 8f, 19f, 8f, 19f, 6f)
                moveTo(5f, 12f); curveTo(5f, 14f, 19f, 14f, 19f, 12f)
            }
        }
    }

    val AlertOctagon: ImageVector by lazy {
        icon("AlertOctagon") {
            path(stroke = stroke, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(8f, 3f); lineTo(16f, 3f); lineTo(21f, 8f); lineTo(21f, 16f)
                lineTo(16f, 21f); lineTo(8f, 21f); lineTo(3f, 16f); lineTo(3f, 8f); close()
                moveTo(12f, 8f); lineTo(12f, 13f)
                moveTo(12f, 16.5f); lineTo(12f, 17f)
            }
        }
    }

    val BookOpen: ImageVector by lazy {
        icon("BookOpen") {
            path(stroke = stroke, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(2f, 3f); lineTo(8f, 3f)
                arcTo(4f, 4f, 0f, isMoreThanHalf = false, isPositiveArc = true, 12f, 7f)
                lineTo(12f, 21f)
                arcTo(3f, 3f, 0f, isMoreThanHalf = false, isPositiveArc = false, 9f, 18f)
                lineTo(2f, 18f); close()
                moveTo(22f, 3f); lineTo(16f, 3f)
                arcTo(4f, 4f, 0f, isMoreThanHalf = false, isPositiveArc = false, 12f, 7f)
                lineTo(12f, 21f)
                arcTo(3f, 3f, 0f, isMoreThanHalf = false, isPositiveArc = true, 15f, 18f)
                lineTo(22f, 18f); close()
            }
        }
    }

    val Briefcase: ImageVector by lazy {
        icon("Briefcase") {
            path(stroke = stroke, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(2f, 7f); lineTo(22f, 7f); lineTo(22f, 20f); lineTo(2f, 20f); close()
                moveTo(16f, 20f); lineTo(16f, 5f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 14f, 3f)
                lineTo(10f, 3f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 8f, 5f)
                lineTo(8f, 20f)
            }
        }
    }

    val Footprints: ImageVector by lazy {
        icon("Footprints") {
            path(stroke = stroke, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 16f)
                curveTo(4f, 12f, 6f, 8f, 8.5f, 8f)
                curveTo(10f, 8f, 10.5f, 9.5f, 10.5f, 11f)
                curveTo(10.5f, 13f, 9.5f, 15f, 8f, 16f)
                close()
                moveTo(4f, 19.5f)
                curveTo(4f, 18.5f, 5f, 18f, 6.2f, 18f)
                curveTo(7.4f, 18f, 8.2f, 18.6f, 8.2f, 19.6f)
                curveTo(8.2f, 20.6f, 7.2f, 21.2f, 6f, 21.2f)
                curveTo(4.8f, 21.2f, 4f, 20.5f, 4f, 19.5f)
                close()
                moveTo(20f, 11f)
                curveTo(20f, 7f, 18f, 3f, 15.5f, 3f)
                curveTo(14f, 3f, 13.5f, 4.5f, 13.5f, 6f)
                curveTo(13.5f, 8f, 14.5f, 10f, 16f, 11f)
                close()
                moveTo(20f, 14.5f)
                curveTo(20f, 13.5f, 19f, 13f, 17.8f, 13f)
                curveTo(16.6f, 13f, 15.8f, 13.6f, 15.8f, 14.6f)
                curveTo(15.8f, 15.6f, 16.8f, 16.2f, 18f, 16.2f)
                curveTo(19.2f, 16.2f, 20f, 15.5f, 20f, 14.5f)
                close()
            }
        }
    }

    val Droplets: ImageVector by lazy {
        icon("Droplets") {
            path(stroke = stroke, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(15f, 5f)
                curveTo(18f, 9f, 20f, 11.5f, 20f, 14.5f)
                arcTo(5f, 5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 10f, 14.5f)
                curveTo(10f, 11.5f, 12f, 9f, 15f, 5f)
                close()
                moveTo(7f, 3f)
                curveTo(8.5f, 5.2f, 9.5f, 6.6f, 9.5f, 8f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 4.5f, 8f)
                curveTo(4.5f, 6.6f, 5.5f, 5.2f, 7f, 3f)
                close()
            }
        }
    }

    val Timer: ImageVector by lazy {
        icon("Timer") {
            path(stroke = stroke, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(10f, 2f); lineTo(14f, 2f)
                moveTo(12f, 14f); lineTo(15f, 11f)
                moveTo(20f, 14f)
                arcTo(8f, 8f, 0f, isMoreThanHalf = true, isPositiveArc = true, 4f, 14f)
                arcTo(8f, 8f, 0f, isMoreThanHalf = true, isPositiveArc = true, 20f, 14f)
            }
        }
    }

    val Play: ImageVector by lazy {
        icon("Play") {
            path(stroke = stroke, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 4f); lineTo(20f, 12f); lineTo(6f, 20f); close()
            }
        }
    }

    val Pause: ImageVector by lazy {
        icon("Pause") {
            path(stroke = stroke, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 4f); lineTo(10f, 4f); lineTo(10f, 20f); lineTo(6f, 20f); close()
                moveTo(14f, 4f); lineTo(18f, 4f); lineTo(18f, 20f); lineTo(14f, 20f); close()
            }
        }
    }

    val RotateCcw: ImageVector by lazy {
        icon("RotateCcw") {
            path(stroke = stroke, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 12f)
                arcTo(9f, 9f, 0f, isMoreThanHalf = true, isPositiveArc = false, 6f, 5.3f)
                lineTo(3f, 8f)
                moveTo(3f, 3f); lineTo(3f, 8f); lineTo(8f, 8f)
            }
        }
    }

    val Lock: ImageVector by lazy {
        icon("Lock") {
            path(stroke = stroke, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 11f); lineTo(19f, 11f); lineTo(19f, 21f); lineTo(5f, 21f); close()
                moveTo(7f, 11f); lineTo(7f, 7f)
                arcTo(5f, 5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 17f, 7f)
                lineTo(17f, 11f)
            }
        }
    }

    fun locationIcon(iconKey: String): ImageVector = when (iconKey) {
        "biurko" -> Monitor
        "biblioteka" -> BookOpen
        "biuro" -> Briefcase
        "dom" -> Home
        else -> Monitor
    }
}

fun parseAccentColor(hex: String): Color {
    return runCatching { Color(android.graphics.Color.parseColor(hex)) }
        .getOrDefault(FdColors.Sky)
}
