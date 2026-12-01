package com.easycd.nyamnyam.core.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * 앱의 선 아이콘. 선 굵기가 같은 한 종류만 쓴다(화면설계서 '지키는 기준'). 이모지는 쓰지 않는다.
 * 그림은 화면설계서의 아이콘과 같은 24칸 좌표다.
 */
object NyamIcons {
    val Plus = stroke("plus", "M12 5v14M5 12h14")
    val List = stroke("list", "M9 6h11M9 12h11M9 18h11M4.5 6h.01M4.5 12h.01M4.5 18h.01")
    val Map = stroke("map", "M9 4 3 6v14l6-2 6 2 6-2V4l-6 2-6-2zM9 4v14M15 6v14")
    val Share = stroke("share", "M12 15V3M8 7l4-4 4 4M5 12v7h14v-7")
    val Sliders = stroke("sliders", "M4 7h9M19 7h1M4 17h1M11 17h9", circle(16f, 7f, 2.5f), circle(8f, 17f, 2.5f))
    val Back = stroke("back", "M15 5l-7 7 7 7")
    val Close = stroke("close", "M6 6l12 12M18 6 6 18")
    val Pin = stroke("pin", "M12 21s7-6.2 7-11a7 7 0 1 0-14 0c0 4.8 7 11 7 11z", circle(12f, 10f, 2.5f))
    val Gps = stroke("gps", circle(12f, 12f, 3f), circle(12f, 12f, 7f), "M12 2v3M12 19v3M2 12h3M19 12h3")
    val Camera = stroke("camera", "M4 8h3l2-3h6l2 3h3v11H4z", circle(12f, 13f, 3.5f))
    val Search = stroke("search", circle(11f, 11f, 6f), "M20 20l-4.5-4.5")
    val Edit = stroke("edit", "M4 20h4L19 9l-4-4L4 16v4z")
    val Trash = stroke("trash", "M5 7h14M10 7V4h4v3M7 7l1 13h8l1-13")
    val Check = stroke("check", "M5 12l5 5 9-10")
    val Alert = stroke("alert", circle(12f, 12f, 9f), "M12 7v6M12 16.5v.5")
    val Down = stroke("down", "M12 4v11M7 11l5 5 5-5M5 20h14")
    val Up = stroke("up", "M12 16V5M7 9l5-5 5 5M5 20h14")
    val Swap = stroke("swap", "M7 4v16M4 17l3 3 3-3M17 20V4M14 7l3-3 3 3")
    val Text = stroke("text", "M5 6h14M5 11h14M5 16h9")
    val Image = stroke("image", rect(4f, 5f, 16f, 14f, 2.5f), "M4 16l5-5 4 4 3-3 4 4", circle(9f, 9f, 1.3f))
    val Chat = stroke("chat", "M4 5h16v11H9l-5 4z")
    val Next = stroke("next", "M9 5l7 7-7 7")
    val Copy = stroke("copy", rect(9f, 9f, 11f, 11f, 2.5f), "M5 15V6.5A2.5 2.5 0 0 1 7.5 4H15")
    val Star = fill("star", "M12 3.6l2.6 5.3 5.8.8-4.2 4.1 1 5.8L12 16.9 6.8 19.6l1-5.8L3.6 9.7l5.8-.8z")
}

private fun circle(
    cx: Float,
    cy: Float,
    r: Float,
) = "M${cx - r} ${cy}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0z"

private fun rect(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    r: Float,
) = "M${x + r} ${y}h${w - 2 * r}a$r $r 0 0 1 $r ${r}v${h - 2 * r}a$r $r 0 0 1 ${-r} ${r}h${-(w - 2 * r)}" +
    "a$r $r 0 0 1 ${-r} ${-r}v${-(h - 2 * r)}a$r $r 0 0 1 $r ${-r}z"

private fun stroke(
    name: String,
    vararg paths: String,
): ImageVector =
    ImageVector
        .Builder(name, 24.dp, 24.dp, 24f, 24f)
        .apply {
            paths.forEach { d ->
                addPath(
                    pathData = PathParser().parsePathString(d).toNodes(),
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 1.9f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()

private fun fill(
    name: String,
    d: String,
): ImageVector =
    ImageVector
        .Builder(name, 24.dp, 24.dp, 24f, 24f)
        .addPath(pathData = PathParser().parsePathString(d).toNodes(), fill = SolidColor(Color.Black))
        .build()
