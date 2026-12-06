package dev.launcherd.l01.compose

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import android.widget.RemoteViews

class L01TestWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        for (id in ids) updateWidget(context, manager, id, manager.getAppWidgetOptions(id))
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        updateWidget(context, manager, appWidgetId, newOptions)
    }

    companion object {
        fun updateWidget(context: Context, manager: AppWidgetManager, id: Int, options: Bundle?) {
            val minH = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 60) ?: 60
            val maxH = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 120) ?: 120
            val views = RemoteViews(context.packageName, R.layout.l01_widget)
            views.setTextViewText(R.id.widget_subtitle, "ID #$id | H=${minH}-${maxH}dp")
            manager.updateAppWidget(id, views)
        }
    }
}
