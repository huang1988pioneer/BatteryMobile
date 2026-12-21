package com.huang1988pioneer.batterymobile.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class DurationFormatterTest {
    @Test fun formatsMinutes() = assertEquals("42 分鐘", formatDuration(42 * 60_000L))
    @Test fun formatsHoursAndMinutes() = assertEquals("1 小時 37 分", formatDuration(97 * 60_000L))
    @Test fun clampsNegativeDurations() = assertEquals("0 分鐘", formatDuration(-1))
    @Test fun distinguishesShortSessionsFromZero() {
        assertEquals("0 分鐘", formatDuration(0))
        assertEquals("不到 1 分鐘", formatDuration(1))
        assertEquals("不到 1 分鐘", formatDuration(59_999))
        assertEquals("1 分鐘", formatDuration(60_000))
    }

    @Test fun hidesUnavailableEstimates() {
        assertEquals(null, chargeEstimate(null))
        assertEquals(null, chargeEstimate(-1))
        assertEquals(null, chargeEstimate(0))
    }

    @Test fun formatsTimeToFullAtMinuteBoundary() {
        assertEquals("預計 1 分鐘內充滿", chargeEstimate(59_999))
        assertEquals("約 1 分鐘充滿", chargeEstimate(60_000))
        assertEquals("約 1 小時 37 分充滿", chargeEstimate(97 * 60_000L))
    }
}
