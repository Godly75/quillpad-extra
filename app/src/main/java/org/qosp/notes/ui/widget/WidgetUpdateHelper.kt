package org.qosp.notes.ui.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.util.Log

object WidgetUpdateHelper {
    fun updateAllWidgets(context: Context) {
        try {
            val manager = AppWidgetManager.getInstance(context)
            val providers = listOf(
                NotesWidgetProvider::class.java to false,
                NotesGridWidgetProvider::class.java to true,
            )
            for ((provider, grid) in providers) {
                val ids = manager.getAppWidgetIds(ComponentName(context, provider))
                for (id in ids) {
                    NotesWidgetProvider.updateAppWidget(context, manager, id, grid)
                }
            }
        } catch (e: Exception) {
            Log.e("WidgetUpdateHelper", "Error updating widgets", e)
        }
    }
}