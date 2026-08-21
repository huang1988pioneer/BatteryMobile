package com.huang1988pioneer.batterymobile

import android.app.Application
import androidx.room.Room
import com.huang1988pioneer.batterymobile.data.BatteryDatabase

class BatteryMobileApplication : Application() {
    val database: BatteryDatabase by lazy {
        Room.databaseBuilder(this, BatteryDatabase::class.java, "battery-mobile.db")
            .fallbackToDestructiveMigration()
            .build()
    }
}

