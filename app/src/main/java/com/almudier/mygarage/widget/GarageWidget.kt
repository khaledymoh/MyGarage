package com.almudier.mygarage.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent

/**
 * Home-screen widget: total spent and the most urgent services of the picked car. One resizable
 * widget whose layout follows its size: small (2x2), medium (4x2) and large (4x4).
 */
class GarageWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val state = loadGarageWidgetState(context)
        provideContent { GarageWidgetContent(state) }
    }
}

class GarageWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = GarageWidget()
}
