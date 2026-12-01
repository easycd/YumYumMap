package com.easycd.nyamnyam.feature.widget

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import androidx.annotation.ColorRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider as GlanceColor

/** 위젯이 여는 주소. app의 MainActivity가 이 주소를 받아 추가 화면을 바로 연다. */
private const val ADD_URI = "nyamnyam://add"

private fun addIntent(context: Context): Intent =
    Intent(
        Intent.ACTION_VIEW,
        ADD_URI.toUri(),
    ).setPackage(context.packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

/**
 * 글자색을 화이트·블랙 모드 둘 다 정해 둔다. 위젯은 홈 화면이 그리므로,
 * 지금 모드 한 가지만 넘기면 모드를 바꿨을 때 색이 안 바뀐다.
 */
private fun dayNight(
    context: Context,
    @ColorRes id: Int,
): GlanceColor {
    fun colorIn(nightMode: Int): Color {
        val config =
            Configuration(context.resources.configuration).apply {
                uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or nightMode
            }
        return Color(context.createConfigurationContext(config).getColor(id))
    }
    return ColorProvider(
        day = colorIn(Configuration.UI_MODE_NIGHT_NO),
        night = colorIn(Configuration.UI_MODE_NIGHT_YES),
    )
}

/** S07 큰 위젯(4×1). 누르면 추가 화면(S02)이 열리고 현재 위치 주소가 채워진다. */
class AddPlaceWideWidget : GlanceAppWidget() {
    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        provideContent { WideContent() }
    }
}

/** S07 작은 위젯(1×1). 같은 동작, 아이콘 한 칸 크기. */
class AddPlaceSmallWidget : GlanceAppWidget() {
    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        provideContent { SmallContent() }
    }
}

class AddPlaceWideWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AddPlaceWideWidget()
}

class AddPlaceSmallWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AddPlaceSmallWidget()
}

@Composable
private fun WideContent() {
    val context = LocalContext.current
    Row(
        modifier =
            GlanceModifier
                .fillMaxSize()
                .background(ImageProvider(R.drawable.widget_glass))
                .padding(horizontal = 10.dp)
                .clickable(actionStartActivity(addIntent(context))),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = GlanceModifier.size(52.dp).background(ImageProvider(R.drawable.widget_circle)),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                ImageProvider(R.drawable.widget_plus),
                contentDescription = null,
                modifier = GlanceModifier.size(26.dp),
            )
        }
        Spacer(GlanceModifier.width(12.dp))
        Column {
            Text(
                context.getString(R.string.widget_title),
                style =
                    TextStyle(
                        color = dayNight(context, R.color.widget_ink),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    ),
            )
            Text(
                context.getString(R.string.widget_subtitle),
                style = TextStyle(color = dayNight(context, R.color.widget_ink2), fontSize = 12.sp),
            )
        }
    }
}

@Composable
private fun SmallContent() {
    val context = LocalContext.current
    Box(
        modifier =
            GlanceModifier
                .fillMaxSize()
                .background(ImageProvider(R.drawable.widget_small_bg))
                .clickable(actionStartActivity(addIntent(context))),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            ImageProvider(R.drawable.widget_plus),
            contentDescription = context.getString(R.string.widget_title),
            modifier = GlanceModifier.size(26.dp),
        )
    }
}
