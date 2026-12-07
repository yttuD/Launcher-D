package dev.launcherd.experimental

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class SyntheticWidgetConfigActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        val id = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
            setBackgroundColor(0xFF0A0F0A.toInt())
        }
        root.addView(TextView(this).apply {
            text = "Configurar Widget Sintético #$id"
            setTextColor(0xFF66FF00.toInt())
            textSize = 18f
        })
        root.addView(Button(this).apply {
            text = "Confirmar"
            setOnClickListener {
                val mgr = AppWidgetManager.getInstance(this@SyntheticWidgetConfigActivity)
                SyntheticTestWidgetProvider.updateWidget(this@SyntheticWidgetConfigActivity, mgr, id, mgr.getAppWidgetOptions(id))
                setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
                finish()
            }
        })
        root.addView(Button(this).apply {
            text = "Cancelar"
            setOnClickListener { finish() }
        })
        setContentView(root)
    }
}
