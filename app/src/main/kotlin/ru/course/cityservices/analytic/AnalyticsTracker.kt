package ru.course.cityservices.analytic

import android.util.Log
import ru.course.cityservices.domain.Analytics

class AnalyticsTracker(private val log: (String) -> Unit = { Log.d("CityAnalytics", it) }) : Analytics {

    private val buffer = mutableListOf<Pair<String, Long>>()

    override fun track(event: String, params: Map<String, String>) {
        log("$event $params")

        buffer += event to System.currentTimeMillis()
    }

    fun recentEvents(): List<Pair<String, Long>> = buffer.toList()

    private companion object {

        const val TAG = "CityAnalytics"
    }
}
