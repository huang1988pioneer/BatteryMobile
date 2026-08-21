package com.huang1988pioneer.batterymobile.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class DurationFormatterTest {
    @Test fun formatsMinutes() = assertEquals("42 分鐘", formatDuration(42 * 60_000L))
    @Test fun formatsHoursAndMinutes() = assertEquals("1 小時 37 分", formatDuration(97 * 60_000L))
    @Test fun clampsNegativeDurations() = assertEquals("0 分鐘", formatDuration(-1))
}

