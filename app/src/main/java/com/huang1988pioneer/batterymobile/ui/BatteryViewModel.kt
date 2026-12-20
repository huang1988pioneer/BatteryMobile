package com.huang1988pioneer.batterymobile.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.huang1988pioneer.batterymobile.battery.BatteryMonitor
import com.huang1988pioneer.batterymobile.battery.BatterySnapshot
import com.huang1988pioneer.batterymobile.battery.ChargingSessionRecorder
import com.huang1988pioneer.batterymobile.data.ChargingSessionDao
import com.huang1988pioneer.batterymobile.data.ChargingSessionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onEach
import com.huang1988pioneer.batterymobile.battery.refreshReadings
import com.huang1988pioneer.batterymobile.battery.batterySharing
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BatteryViewModel(
    application: Application,
    private val dao: ChargingSessionDao,
    private val recorder: ChargingSessionRecorder,
) : AndroidViewModel(application) {
    private val monitor = BatteryMonitor(application)
    val battery = monitor.snapshots
        .onEach { recorder.record(it) }
        .refreshReadings(read = monitor::refreshCurrent)
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, batterySharing, BatterySnapshot())
    val sessions: StateFlow<List<ChargingSessionEntity>> = dao.observeAll().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )

    fun clearHistory() {
        viewModelScope.launch { dao.deleteAll() }
    }
}

class BatteryViewModelFactory(
    private val application: Application,
    private val dao: ChargingSessionDao,
    private val recorder: ChargingSessionRecorder,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = BatteryViewModel(application, dao, recorder) as T
}

