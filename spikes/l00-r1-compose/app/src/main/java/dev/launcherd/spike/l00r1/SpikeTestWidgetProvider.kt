package dev.launcherd.spike.l00r1

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews

class SpikeTestWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (id in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.spike_test_widget)
            views.setTextViewText(R.id.spike_widget_status, "Widget ID #$id active")
            appWidgetManager.updateAppWidget(id, views)
        }
    }
}
