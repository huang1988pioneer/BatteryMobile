package com.huang1988pioneer.batterymobile

import android.app.Application
import androidx.room.Room
import com.huang1988pioneer.batterymobile.battery.ChargingSessionRecorder
import com.huang1988pioneer.batterymobile.data.BatteryDatabase

class BatteryMobileApplication : Application() {
    val database: BatteryDatabase by lazy {
        Room.databaseBuilder(this, BatteryDatabase::class.java, "battery-mobile.db")
            .fallbackToDestructiveMigration()
            .build()
    }

    /** One process-wide recorder prevents the UI and power receiver racing each other. */
    val chargingSessionRecorder: ChargingSessionRecorder by lazy {
        ChargingSessionRecorder(database.chargingSessionDao())
    }
}

