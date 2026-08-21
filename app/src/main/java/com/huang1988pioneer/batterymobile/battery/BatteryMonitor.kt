package com.huang1988pioneer.batterymobile.battery

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.huang1988pioneer.batterymobile.BatteryMobileApplication
import com.huang1988pioneer.batterymobile.data.ChargingSessionDao
import com.huang1988pioneer.batterymobile.data.ChargingSessionEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class BatterySnapshot(
    val level: Int = 0,
    val isCharging: Boolean = false,
    val statusLabel: String = "讀取中",
    val currentMilliamp: Int? = null,
    val voltageVolt: Float = 0f,
    val temperatureCelsius: Float = 0f,
    val healthLabel: String = "未知",
    val chargerType: String = "未連接",
    val technology: String = "—",
    val chargeTimeRemainingMillis: Long? = null,
    /** 硬體電池循環次數；null 表示裝置不支援 */
    val cycleCount: Int? = null,
)

class BatteryMonitor(private val context: Context) {
    private val batteryManager = context.getSystemService(BatteryManager::class.java)

    val snapshots: Flow<BatterySnapshot> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent != null) trySend(snapshotFrom(intent))
            }
        }
        val initial = context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        if (initial != null) trySend(snapshotFrom(initial))
        awaitClose { context.unregisterReceiver(receiver) }
    }

    fun currentSnapshot(): BatterySnapshot? =
        context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))?.let(::snapshotFrom)

    private fun snapshotFrom(intent: Intent): BatterySnapshot {
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val currentMicroamp = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        val chargeRemaining = if (android.os.Build.VERSION.SDK_INT >= 28) {
            batteryManager.computeChargeTimeRemaining().takeIf { it >= 0 }
        } else null
        val cycleCount = readCycleCount(intent)
        return BatterySnapshot(
            level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, 0),
            isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL,
            statusLabel = when (status) {
                BatteryManager.BATTERY_STATUS_CHARGING -> "充電中"
                BatteryManager.BATTERY_STATUS_FULL -> "已充滿"
                BatteryManager.BATTERY_STATUS_DISCHARGING -> "使用電池"
                BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "未充電"
                else -> "狀態未知"
            },
            currentMilliamp = currentMicroamp.takeUnless { it == Int.MIN_VALUE }?.div(1_000),
            voltageVolt = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) / 1_000f,
            temperatureCelsius = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f,
            healthLabel = healthLabel(intent.getIntExtra(BatteryManager.EXTRA_HEALTH, 0)),
            chargerType = chargerLabel(plugged),
            technology = intent.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY) ?: "—",
            chargeTimeRemainingMillis = chargeRemaining,
            cycleCount = cycleCount,
        )
    }

    private fun healthLabel(health: Int) = when (health) {
        BatteryManager.BATTERY_HEALTH_GOOD -> "良好"
        BatteryManager.BATTERY_HEALTH_OVERHEAT -> "過熱"
        BatteryManager.BATTERY_HEALTH_DEAD -> "需更換"
        BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "電壓過高"
        BatteryManager.BATTERY_HEALTH_COLD -> "溫度過低"
        else -> "未知"
    }

    private fun chargerLabel(plugged: Int) = when (plugged) {
        BatteryManager.BATTERY_PLUGGED_AC -> "AC 充電器"
        BatteryManager.BATTERY_PLUGGED_USB -> "USB"
        BatteryManager.BATTERY_PLUGGED_WIRELESS -> "無線充電"
        else -> "未連接"
    }

    /**
     * 取得電池循環次數，依優先順序嘗試：
     * 1. Android 15+ 標準 API（EXTRA_CYCLE_COUNT）
     * 2. sysfs 節點（Samsung 及多數 OEM 裝置，不需 root）
     */
    private fun readCycleCount(intent: Intent): Int? {
        // 1. Android 15+ 標準 API
        if (android.os.Build.VERSION.SDK_INT >= 35) {
            val fromIntent = intent.getIntExtra(BatteryManager.EXTRA_CYCLE_COUNT, -1)
            if (fromIntent > 0) return fromIntent
        }
        // 2. sysfs fallback（Samsung / 多數 OEM）
        return try {
            val raw = java.io.File("/sys/class/power_supply/battery/cycle_count").readText().trim().toInt()
            raw.takeIf { it > 0 }
        } catch (_: Exception) {
            null
        }
    }
}

class ChargingSessionRecorder(private val dao: ChargingSessionDao) {
    private val mutex = Mutex()

    suspend fun record(snapshot: BatterySnapshot, now: Long = System.currentTimeMillis()) = mutex.withLock {
        val active = dao.activeSession()
        if (snapshot.isCharging && active == null) {
            dao.insert(
                ChargingSessionEntity(
                    startTime = now,
                    startLevel = snapshot.level,
                    maxTemperatureCelsius = snapshot.temperatureCelsius,
                    chargerType = snapshot.chargerType,
                ),
            )
        } else if (snapshot.isCharging && active != null && snapshot.temperatureCelsius > active.maxTemperatureCelsius) {
            dao.update(active.copy(maxTemperatureCelsius = snapshot.temperatureCelsius))
        } else if (!snapshot.isCharging && active != null) {
            dao.update(active.copy(endTime = now, endLevel = snapshot.level))
        }
    }
}

class ChargingStateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val app = context.applicationContext as BatteryMobileApplication
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                BatteryMonitor(app).currentSnapshot()?.let { snapshot ->
                    ChargingSessionRecorder(app.database.chargingSessionDao()).record(snapshot)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

