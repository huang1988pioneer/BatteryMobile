package com.huang1988pioneer.batterymobile.battery

import kotlinx.coroutines.flow.*
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Test

class ReadingsTest {
    @Test fun scalesAndRejectsInvalidLevels() {
        assertEquals(0, percentage(0, 200))
        assertEquals(38, percentage(75, 200))
        assertEquals(100, percentage(200, 200))
        assertNull(percentage(-1, 100))
        assertNull(percentage(101, 100))
        assertNull(percentage(0, 0))
    }

    @Test fun reservesFullForTheActualMaximum() {
        assertEquals(99, percentage(199, 200))
        assertEquals(99, percentage(Int.MAX_VALUE - 1, Int.MAX_VALUE))
        assertEquals(100, percentage(Int.MAX_VALUE, Int.MAX_VALUE))
    }

    @Test fun reservesEmptyForZeroCharge() {
        assertEquals(1, percentage(1, 1000))
        assertEquals(0, percentage(0, 1000))
    }

    @Test fun distinguishesMissingSensorsFromFreezing() {
        assertNull(temperature(Int.MIN_VALUE))
        assertNull(voltage(0))
        assertEquals(0f, temperature(0))
        assertEquals(-1.5f, temperature(-15))
        assertEquals(4.2f, voltage(4200))
    }

    @Test fun refreshesWithoutAnotherBroadcast() = runBlocking {
        var reads = 0
        val results = withTimeout(2000) {
            flowOf(Unit).refreshReadings(5) { ++reads }.take(3).toList()
        }
        assertEquals(listOf(1, 2, 3), results)
    }

    @Test fun stopsAndResetsWhenScreenLeaves() = runBlocking {
        val subscribers = MutableStateFlow(1)
        val commands = withTimeout(2000) {
            batterySharing.command(subscribers).onEach {
                subscribers.value = if (it == SharingCommand.START) 0 else 1
            }.take(3).toList()
        }
        assertEquals(listOf(SharingCommand.START, SharingCommand.STOP_AND_RESET_REPLAY_CACHE,
            SharingCommand.START), commands)
    }
}
