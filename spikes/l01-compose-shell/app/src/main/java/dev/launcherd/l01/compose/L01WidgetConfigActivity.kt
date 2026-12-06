package dev.launcherd.l01.compose

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class L01WidgetConfigActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        val appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
            setBackgroundColor(0xFF0A0F0A.toInt())
        }
        val title = TextView(this).apply {
            text = "Configure L01 Synthetic Widget #$appWidgetId"
            setTextColor(0xFF66FF00.toInt())
            textSize = 18f
        }
        val confirmBtn = Button(this).apply {
            text = "Confirm Widget"
            setOnClickListener {
                val mgr = AppWidgetManager.getInstance(this@L01WidgetConfigActivity)
                L01TestWidgetProvider.updateWidget(this@L01WidgetConfigActivity, mgr, appWidgetId, mgr.getAppWidgetOptions(appWidgetId))
                setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))
                finish()
            }
        }
        val cancelBtn = Button(this).apply {
            text = "Cancel"
            setOnClickListener { finish() }
        }
        root.addView(title)
        root.addView(confirmBtn)
        root.addView(cancelBtn)
        setContentView(root)
    }
}
