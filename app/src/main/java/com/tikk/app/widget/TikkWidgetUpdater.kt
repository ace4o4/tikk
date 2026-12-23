package com.tikk.app.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object TikkWidgetUpdater {
    fun requestUpdate(context: Context) {
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                TikkWidget().updateAll(context.applicationContext)
                ProgressOrbWidget().updateAll(context.applicationContext)
            }
        }
    }
}

