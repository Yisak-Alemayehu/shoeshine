package com.shinebot.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import com.shinebot.app.bluetooth.AndroidBluetoothGateway
import com.shinebot.app.bluetooth.BluetoothSppManager
import com.shinebot.app.data.AppPreferences
import com.shinebot.app.data.FileHistoryStore
import com.shinebot.app.data.HistoryRepository
import com.shinebot.app.sim.ShineSimulator
import com.shinebot.app.ui.ShineBotRoot
import com.shinebot.app.ui.ShineViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: ShineViewModel by viewModels {
        val simulator = ShineSimulator(lifecycleScope)
        ShineViewModel.Factory(
            bluetoothGateway = AndroidBluetoothGateway(applicationContext),
            hardwareTransport = BluetoothSppManager(applicationContext, lifecycleScope),
            simulator = simulator,
            settingsStore = AppPreferences(applicationContext),
            historyRepository = HistoryRepository(FileHistoryStore(applicationContext)),
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { ShineBotRoot(viewModel) }
    }
}
