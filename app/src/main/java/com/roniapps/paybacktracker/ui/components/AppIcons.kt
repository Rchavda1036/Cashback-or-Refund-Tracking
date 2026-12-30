package com.roniapps.paybacktracker.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Lightweight, stroke-based vector icons so the APK stays tiny without material-icons-extended.
 */
object AppIcons {
    private fun strokeIcon(
        name: String,
        block: ImageVector.Builder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply(block).build()

    private val stroke = SolidColor(Color.Black)

    val Table: ImageVector by lazy {
        strokeIcon("Table") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 5f); lineTo(21f, 5f); lineTo(21f, 19f); lineTo(3f, 19f); close()
                moveTo(3f, 10f); lineTo(21f, 10f)
                moveTo(9f, 5f); lineTo(9f, 19f)
                moveTo(3f, 14.5f); lineTo(21f, 14.5f)
            }
        }
    }

    val Cards: ImageVector by lazy {
        strokeIcon("Cards") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 4f); lineTo(20f, 4f); lineTo(20f, 10f); lineTo(4f, 10f); close()
                moveTo(4f, 14f); lineTo(20f, 14f); lineTo(20f, 20f); lineTo(4f, 20f); close()
            }
        }
    }

    val SmsCheck: ImageVector by lazy {
        strokeIcon("SmsCheck") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 5f); lineTo(20f, 5f); lineTo(20f, 15f); lineTo(9f, 15f); lineTo(4f, 19f); close()
                moveTo(9f, 10f); lineTo(11.2f, 12.2f); lineTo(15.5f, 8f)
            }
        }
    }

    val Wallet: ImageVector by lazy {
        strokeIcon("Wallet") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 6f); lineTo(21f, 6f); lineTo(21f, 18f); lineTo(3f, 18f); close()
                moveTo(3f, 10f); lineTo(21f, 10f)
                moveTo(15f, 14f); lineTo(18f, 14f)
            }
        }
    }

    val Shield: ImageVector by lazy {
        strokeIcon("Shield") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3f); lineTo(19f, 6f); lineTo(19f, 11.5f)
                curveTo(19f, 16f, 15.8f, 19.6f, 12f, 21f)
                curveTo(8.2f, 19.6f, 5f, 16f, 5f, 11.5f)
                lineTo(5f, 6f); close()
                moveTo(9.5f, 12f); lineTo(11.3f, 13.8f); lineTo(15f, 10f)
            }
        }
    }

    val Lock: ImageVector by lazy {
        strokeIcon("Lock") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 11f); lineTo(19f, 11f); lineTo(19f, 20f); lineTo(5f, 20f); close()
                moveTo(8f, 11f); lineTo(8f, 8f)
                curveTo(8f, 5.8f, 9.8f, 4f, 12f, 4f)
                curveTo(14.2f, 4f, 16f, 5.8f, 16f, 8f)
                lineTo(16f, 11f)
            }
        }
    }

    val Paperclip: ImageVector by lazy {
        strokeIcon("Paperclip") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(16.5f, 6.5f); lineTo(8.8f, 14.2f)
                curveTo(7.8f, 15.2f, 7.8f, 16.8f, 8.8f, 17.8f)
                curveTo(9.8f, 18.8f, 11.4f, 18.8f, 12.4f, 17.8f)
                lineTo(18.8f, 11.4f)
                curveTo(20.6f, 9.6f, 20.6f, 6.7f, 18.8f, 4.9f)
                curveTo(17f, 3.1f, 14.1f, 3.1f, 12.3f, 4.9f)
                lineTo(5.6f, 11.6f)
            }
        }
    }

    val Download: ImageVector by lazy {
        strokeIcon("Download") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 4f); lineTo(12f, 15f)
                moveTo(7.5f, 11f); lineTo(12f, 15.5f); lineTo(16.5f, 11f)
                moveTo(5f, 19f); lineTo(19f, 19f)
            }
        }
    }

    val Upload: ImageVector by lazy {
        strokeIcon("Upload") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 15.5f); lineTo(12f, 4.5f)
                moveTo(7.5f, 8.5f); lineTo(12f, 4f); lineTo(16.5f, 8.5f)
                moveTo(5f, 19f); lineTo(19f, 19f)
            }
        }
    }

    val Calendar: ImageVector by lazy {
        strokeIcon("Calendar") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 6f); lineTo(20f, 6f); lineTo(20f, 20f); lineTo(4f, 20f); close()
                moveTo(4f, 10.5f); lineTo(20f, 10.5f)
                moveTo(8f, 3.5f); lineTo(8f, 7f)
                moveTo(16f, 3.5f); lineTo(16f, 7f)
            }
        }
    }

    val PersonAdd: ImageVector by lazy {
        strokeIcon("PersonAdd") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 11f)
                curveTo(14.2f, 11f, 16f, 9.2f, 16f, 7f)
                curveTo(16f, 4.8f, 14.2f, 3f, 12f, 3f)
                curveTo(9.8f, 3f, 8f, 4.8f, 8f, 7f)
                curveTo(8f, 9.2f, 9.8f, 11f, 12f, 11f); close()
                moveTo(4f, 20f); curveTo(4f, 16.5f, 7.6f, 14f, 12f, 14f)
                curveTo(16.4f, 14f, 20f, 16.5f, 20f, 20f)
            }
        }
    }

    val Trash: ImageVector by lazy {
        strokeIcon("Trash") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 7f); lineTo(20f, 7f)
                moveTo(9f, 7f); lineTo(9f, 4f); lineTo(15f, 4f); lineTo(15f, 7f)
                moveTo(6.5f, 7f); lineTo(7.5f, 20f); lineTo(16.5f, 20f); lineTo(17.5f, 7f)
            }
        }
    }

    val ChevronUp: ImageVector by lazy {
        strokeIcon("ChevronUp") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 15f); lineTo(12f, 9f); lineTo(18f, 15f)
            }
        }
    }

    val ChevronDown: ImageVector by lazy {
        strokeIcon("ChevronDown") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 9f); lineTo(12f, 15f); lineTo(18f, 9f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        strokeIcon("ChevronRight") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9f, 6f); lineTo(15f, 12f); lineTo(9f, 18f)
            }
        }
    }

    val Sliders: ImageVector by lazy {
        strokeIcon("Sliders") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 7f); lineTo(20f, 7f)
                moveTo(4f, 12f); lineTo(20f, 12f)
                moveTo(4f, 17f); lineTo(20f, 17f)
                moveTo(8f, 5f); lineTo(8f, 9f)
                moveTo(15f, 10f); lineTo(15f, 14f)
                moveTo(10f, 15f); lineTo(10f, 19f)
            }
        }
    }

    val Paste: ImageVector by lazy {
        strokeIcon("Paste") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9f, 5f); lineTo(7f, 5f)
                curveTo(5.9f, 5f, 5f, 5.9f, 5f, 7f)
                lineTo(5f, 19f)
                curveTo(5f, 20.1f, 5.9f, 21f, 7f, 21f)
                lineTo(17f, 21f)
                curveTo(18.1f, 21f, 19f, 20.1f, 19f, 19f)
                lineTo(19f, 7f)
                curveTo(19f, 5.9f, 18.1f, 5f, 17f, 5f)
                lineTo(15f, 5f)
                moveTo(9f, 3f); lineTo(15f, 3f); lineTo(15f, 7f); lineTo(9f, 7f); close()
                moveTo(8.5f, 12f); lineTo(15.5f, 12f)
                moveTo(8.5f, 16f); lineTo(13f, 16f)
            }
        }
    }

    val Dashboard: ImageVector by lazy {
        strokeIcon("Dashboard") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 4f); lineTo(11f, 4f); lineTo(11f, 11f); lineTo(4f, 11f); close()
                moveTo(14f, 4f); lineTo(20f, 4f); lineTo(20f, 9f); lineTo(14f, 9f); close()
                moveTo(14f, 12f); lineTo(20f, 12f); lineTo(20f, 20f); lineTo(14f, 20f); close()
                moveTo(4f, 14f); lineTo(11f, 14f); lineTo(11f, 20f); lineTo(4f, 20f); close()
            }
        }
    }

    val Clock: ImageVector by lazy {
        strokeIcon("Clock") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3.5f)
                curveTo(16.7f, 3.5f, 20.5f, 7.3f, 20.5f, 12f)
                curveTo(20.5f, 16.7f, 16.7f, 20.5f, 12f, 20.5f)
                curveTo(7.3f, 20.5f, 3.5f, 16.7f, 3.5f, 12f)
                curveTo(3.5f, 7.3f, 7.3f, 3.5f, 12f, 3.5f); close()
                moveTo(12f, 7.5f); lineTo(12f, 12f); lineTo(15f, 14f)
            }
        }
    }

    val AlertCircle: ImageVector by lazy {
        strokeIcon("AlertCircle") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3.5f)
                curveTo(16.7f, 3.5f, 20.5f, 7.3f, 20.5f, 12f)
                curveTo(20.5f, 16.7f, 16.7f, 20.5f, 12f, 20.5f)
                curveTo(7.3f, 20.5f, 3.5f, 16.7f, 3.5f, 12f)
                curveTo(3.5f, 7.3f, 7.3f, 3.5f, 12f, 3.5f); close()
                moveTo(12f, 8f); lineTo(12f, 12.5f)
                moveTo(12f, 16f); lineTo(12.01f, 16f)
            }
        }
    }

    val CheckCircle: ImageVector by lazy {
        strokeIcon("CheckCircle") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3.5f)
                curveTo(16.7f, 3.5f, 20.5f, 7.3f, 20.5f, 12f)
                curveTo(20.5f, 16.7f, 16.7f, 20.5f, 12f, 20.5f)
                curveTo(7.3f, 20.5f, 3.5f, 16.7f, 3.5f, 12f)
                curveTo(3.5f, 7.3f, 7.3f, 3.5f, 12f, 3.5f); close()
                moveTo(8.5f, 12f); lineTo(11f, 14.5f); lineTo(15.5f, 9.5f)
            }
        }
    }

    val RefreshArrow: ImageVector by lazy {
        strokeIcon("RefreshArrow") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(19f, 12f)
                curveTo(19f, 15.9f, 15.9f, 19f, 12f, 19f)
                curveTo(8.1f, 19f, 5f, 15.9f, 5f, 12f)
                curveTo(5f, 8.1f, 8.1f, 5f, 12f, 5f)
                curveTo(14.5f, 5f, 16.7f, 6.3f, 18f, 8.2f)
                moveTo(18f, 4.5f); lineTo(18f, 8.5f); lineTo(14f, 8.5f)
            }
        }
    }

    val Check: ImageVector by lazy {
        strokeIcon("Check") {
            path(stroke = stroke, strokeLineWidth = 2.4f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 12.5f); lineTo(10f, 17.5f); lineTo(19f, 7.5f)
            }
        }
    }

    val PartialCircle: ImageVector by lazy {
        strokeIcon("PartialCircle") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3.5f)
                curveTo(16.7f, 3.5f, 20.5f, 7.3f, 20.5f, 12f)
                curveTo(20.5f, 16.7f, 16.7f, 20.5f, 12f, 20.5f)
                curveTo(7.3f, 20.5f, 3.5f, 16.7f, 3.5f, 12f)
                curveTo(3.5f, 7.3f, 7.3f, 3.5f, 12f, 3.5f); close()
                moveTo(12f, 4f); lineTo(12f, 20f)
                moveTo(12f, 8f); lineTo(17.5f, 8f)
                moveTo(12f, 12f); lineTo(19.5f, 12f)
                moveTo(12f, 16f); lineTo(17.5f, 16f)
            }
        }
    }

    val XCircle: ImageVector by lazy {
        strokeIcon("XCircle") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3.5f)
                curveTo(16.7f, 3.5f, 20.5f, 7.3f, 20.5f, 12f)
                curveTo(20.5f, 16.7f, 16.7f, 20.5f, 12f, 20.5f)
                curveTo(7.3f, 20.5f, 3.5f, 16.7f, 3.5f, 12f)
                curveTo(3.5f, 7.3f, 7.3f, 3.5f, 12f, 3.5f); close()
                moveTo(9f, 9f); lineTo(15f, 15f)
                moveTo(15f, 9f); lineTo(9f, 15f)
            }
        }
    }
}
