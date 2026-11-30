package com.huang1988pioneer.batterymobile

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.huang1988pioneer.batterymobile.ui.BatteryApp
import com.huang1988pioneer.batterymobile.ui.BatteryViewModel
import com.huang1988pioneer.batterymobile.ui.BatteryViewModelFactory
import com.huang1988pioneer.batterymobile.ui.theme.BatteryMobileTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            val app = application as BatteryMobileApplication
            val model: BatteryViewModel = viewModel(
                factory = BatteryViewModelFactory(
                    app,
                    app.database.chargingSessionDao(),
                    app.chargingSessionRecorder,
                ),
            )
            BatteryMobileTheme { BatteryApp(model) }
        }
    }
}

