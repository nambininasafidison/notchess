package app.notchess.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** The app's icons, drawn on a 24 grid and tinted when displayed. */
object AppIcons {
    val Map by lazy { stroke("map", "M9 4L3 6v14l6-2 6 2 6-2V4l-6 2z", "M9 4v14M15 6v14") }
    val Board by lazy { stroke("board", rect(3f, 3f, 18f, 18f, 2f), "M3 9h18M3 15h18M9 3v18M15 3v18") }
    val Review by lazy { stroke("review", "M3 12a9 9 0 1 0 3-6.7L3 8", "M3 3v5h5") }
    val Trend by lazy { stroke("trend", "M3 17l6-6 4 4 8-8", "M15 7h6v6") }
    val Check by lazy { stroke("check", "M5 12.5l4.5 4.5L19 7.5", width = 3f) }
    val Bell by lazy { stroke("bell", "M6 9.5a6 6 0 0 1 12 0c0 5.5 2.2 7 2.2 7H3.8S6 15 6 9.5z", "M10 20.2a2.2 2.2 0 0 0 4 0", width = 2.2f) }
    val Book by lazy {
        stroke(
            "book",
            "M2 4h6a4 4 0 0 1 4 4v13a3 3 0 0 0-3-3H2z",
            "M22 4h-6a4 4 0 0 0-4 4v13a3 3 0 0 1 3-3h7z",
            width = 2.2f,
        )
    }
    val Target by lazy { stroke("target", circle(12f, 12f, 9f), circle(12f, 12f, 5f), circle(12f, 12f, 1f), width = 2.2f) }
    val Crown by lazy { stroke("crown", "M3 8l4.5 4L12 5l4.5 7L21 8l-2 11H5z") }
    val Back by lazy { stroke("back", "M15 6l-6 6 6 6", width = 2.4f) }
    val ChevronRight by lazy { stroke("chevron", "M9 6l6 6-6 6", width = 2.4f) }
    val ArrowRight by lazy { stroke("arrow", "M5 12h14M13 6l6 6-6 6", width = 2.6f) }
    val Undo by lazy { stroke("undo", "M9 14L4 9l5-5", "M4 9h10a6 6 0 0 1 0 12h-3") }
    val Flip by lazy { stroke("flip", "M7 4v16M7 20l-3-3M7 20l3-3M17 20V4M17 4l-3 3M17 4l3 3") }
    val Flag by lazy { stroke("flag", "M5 21V4h11l-2 4 2 4H5") }
    val Bulb by lazy {
        stroke("bulb", "M9 18h6M10 21h4", "M12 3a6 6 0 0 0-4 10.5c.8.8 1 1.5 1 2.5h6c0-1 .2-1.7 1-2.5A6 6 0 0 0 12 3z")
    }
    val Engine by lazy {
        stroke("engine", rect(6f, 6f, 12f, 12f, 2f), "M9 2v4M15 2v4M9 18v4M15 18v4M2 9h4M2 15h4M18 9h4M18 15h4")
    }
    val Close by lazy { stroke("close", "M6 6l12 12M18 6L6 18", width = 2.4f) }
    val Search by lazy { stroke("search", circle(11f, 11f, 7f), "M20.5 20.5l-4.5-4.5", width = 2.2f) }
    val Lock by lazy { stroke("lock", rect(5f, 11f, 14f, 10f, 2f), "M8 11V7a4 4 0 0 1 8 0v4") }
    val Download by lazy { stroke("download", "M12 3.5v11", "M7 10l5 5 5-5", "M4.5 19.5h15", width = 2.2f) }
    val Restart by lazy { stroke("restart", "M21 12a9 9 0 1 1-3-6.7L21 8", "M21 3v5h-5") }
    val Calendar by lazy { stroke("calendar", rect(3f, 5f, 18f, 16f, 2f), "M3 10h18M8 3v4M16 3v4") }
    val Users by lazy {
        stroke("users", circle(9f, 8f, 4f), "M2 21v-1a6 6 0 0 1 6-6h2a6 6 0 0 1 6 6v1", "M16 4.5a4 4 0 0 1 0 7M19 14.5a6 6 0 0 1 3 5.5v1")
    }

    val Settings by lazy {
        stroke("settings", "M4 6h4M12 6h8M4 12h10M18 12h2M4 18h2M10 18h10", circle(10f, 6f, 2f), circle(16f, 12f, 2f), circle(8f, 18f, 2f))
    }

    val Play by lazy { filled("play", "M8 5l12 7-12 7z") }
    val Pause by lazy { filled("pause", rect(6f, 5f, 4f, 14f, 1f) + rect(14f, 5f, 4f, 14f, 1f)) }
    val First by lazy { stroke("first", "M7 6v12", "M17 6l-6 6 6 6", width = 2.4f) }
    val Last by lazy { stroke("last", "M17 6v12", "M7 6l6 6-6 6", width = 2.4f) }
    val Eye by lazy { stroke("eye", "M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7S2 12 2 12z", circle(12f, 12f, 3f)) }
    val Help by lazy { stroke("help", circle(12f, 12f, 9f), "M9.4 9.3a2.7 2.7 0 0 1 5.2 1c0 1.8-2.6 2.3-2.6 4", "M12 17.6v.1", width = 2.1f) }
    val Menu by lazy { stroke("menu", "M4 7h16M4 12h16M4 17h16", width = 2.2f) }
    val Heart by lazy { filled("heart", "M12 20.5s-8-5-8-10.8A4.6 4.6 0 0 1 12 6.9a4.6 4.6 0 0 1 8 2.8c0 5.8-8 10.8-8 10.8z") }
    val Timer by lazy { stroke("timer", circle(12f, 13.5f, 8f), "M12 9.5v4l2.6 2.2", "M9.5 2.5h5", width = 2.2f) }
    val Themes by lazy { stroke("themes", rect(3.5f, 3.5f, 7f, 7f, 2f), rect(13.5f, 3.5f, 7f, 7f, 2f), rect(3.5f, 13.5f, 7f, 7f, 2f), rect(13.5f, 13.5f, 7f, 7f, 2f)) }
    val Star by lazy {
        filled("star", "M12 2.5l2.9 6 6.6.9-4.8 4.6 1.2 6.5L12 17.4l-5.9 3.1 1.2-6.5L2.5 9.4l6.6-.9z")
    }

    private fun builder(name: String) = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    )

    private fun stroke(name: String, vararg paths: String, width: Float = 2f): ImageVector =
        builder(name).apply {
            for (d in paths) {
                addPath(
                    pathData = addPathNodes(d),
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = width,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()

    private fun filled(name: String, d: String): ImageVector =
        builder(name).apply { addPath(pathData = addPathNodes(d), fill = SolidColor(Color.Black)) }.build()

    private fun rect(x: Float, y: Float, w: Float, h: Float, r: Float): String =
        "M${x + r} ${y}h${w - 2 * r}a$r $r 0 0 1 $r ${r}v${h - 2 * r}a$r $r 0 0 1 -$r ${r}h${-(w - 2 * r)}" +
            "a$r $r 0 0 1 -$r -${r}v${-(h - 2 * r)}a$r $r 0 0 1 $r -${r}z"

    private fun circle(cx: Float, cy: Float, r: Float): String =
        "M${cx - r} ${cy}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0z"
}
