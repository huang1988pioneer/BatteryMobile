package com.huang1988pioneer.batterymobile.battery

import android.os.BatteryManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChargingStatusTest {
    @Test
    fun chargingStatusIsChargingWithPowerSource() {
        assertTrue(isChargingStatus(BatteryManager.BATTERY_STATUS_CHARGING, BatteryManager.BATTERY_PLUGGED_USB))
    }

    @Test
    fun fullBatteryWithPowerSourceIsStillAChargingSession() {
        assertTrue(isChargingStatus(BatteryManager.BATTERY_STATUS_FULL, BatteryManager.BATTERY_PLUGGED_AC))
    }

    @Test
    fun fullBatteryAfterUnpluggingIsNotCharging() {
        assertFalse(isChargingStatus(BatteryManager.BATTERY_STATUS_FULL, 0))
    }
}
