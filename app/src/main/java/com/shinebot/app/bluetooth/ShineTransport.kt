package com.shinebot.app.bluetooth

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

enum class ConnectionStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    FAILED,
}

data class BondedDevice(
    val name: String,
    val address: String,
    val isShineBotModule: Boolean,
    val signalHint: String,
)

interface ShineTransport {
    val connectionStatus: StateFlow<ConnectionStatus>
    val incomingLines: Flow<String>
    val lastError: StateFlow<String?>
    val connectedDeviceName: StateFlow<String?>

    suspend fun connect(address: String, name: String)
    suspend fun disconnect()
    suspend fun send(command: String)
}

interface BluetoothGateway {
    fun isBluetoothSupported(): Boolean
    fun isBluetoothEnabled(): Boolean
    fun bondedDevices(): List<BondedDevice>
}
