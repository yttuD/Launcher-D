package dev.launcherd.experimental

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import android.widget.RemoteViews
import dev.launcherd.R

class SyntheticTestWidgetProvider : AppWidgetProvider() {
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
            val minW = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 180) ?: 180
            val minH = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 60) ?: 60
            val views = RemoteViews(context.packageName, R.layout.synthetic_widget)
            views.setTextViewText(R.id.syn_sub, "ID #$id · ${minW}×${minH}dp")
            manager.updateAppWidget(id, views)
        }
    }
}
