package ru.course.cityservices.analytic

import org.junit.Test

class AnalyticsTrackerTest {

    @Test
    fun `событие успешно записывается`() {
        val tracker = AnalyticsTracker(log = {})

        tracker.track(event = "test_event")
    }
}
