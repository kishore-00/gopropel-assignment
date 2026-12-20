package com.tiffin.app

import android.util.Log

interface Analytics {
    fun track(event: String, properties: Map<String, String> = emptyMap())
}

internal object LogcatAnalytics : Analytics {
    override fun track(event: String, properties: Map<String, String>) {
        Log.i("TiffinAnalytics", if (properties.isEmpty()) event else "$event $properties")
    }
}
