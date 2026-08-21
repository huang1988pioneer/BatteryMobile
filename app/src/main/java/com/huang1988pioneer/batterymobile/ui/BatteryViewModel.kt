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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BatteryViewModel(application: Application, private val dao: ChargingSessionDao) : AndroidViewModel(application) {
    private val monitor = BatteryMonitor(application)
    private val recorder = ChargingSessionRecorder(dao)
    private val _battery = MutableStateFlow(BatterySnapshot())
    val battery: StateFlow<BatterySnapshot> = _battery
    val sessions: StateFlow<List<ChargingSessionEntity>> = dao.observeAll().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )
    val cycleCount: StateFlow<Int> = dao.observeCycleCount().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        0,
    )

    init {
        viewModelScope.launch {
            monitor.snapshots.collect { snapshot ->
                _battery.value = snapshot
                recorder.record(snapshot)
            }
        }
    }

    fun clearHistory() {
        viewModelScope.launch { dao.deleteAll() }
    }
}

class BatteryViewModelFactory(
    private val application: Application,
    private val dao: ChargingSessionDao,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = BatteryViewModel(application, dao) as T
}

