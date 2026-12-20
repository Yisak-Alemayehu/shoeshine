package com.shinebot.app.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.util.UUID

class AndroidBluetoothGateway(private val context: Context) : BluetoothGateway {
    private val adapter: BluetoothAdapter?
        get() = context.getSystemService(BluetoothManager::class.java)?.adapter

    override fun isBluetoothSupported(): Boolean = adapter != null

    override fun isBluetoothEnabled(): Boolean = adapter?.isEnabled == true

    @SuppressLint("MissingPermission")
    override fun bondedDevices(): List<BondedDevice> {
        if (!hasConnectPermission(context)) return emptyList()
        val bonded = adapter?.bondedDevices.orEmpty()
        return bonded.map { device ->
            val name = device.name?.ifBlank { null } ?: "Unknown device"
            BondedDevice(
                name = name,
                address = device.address ?: "",
                isShineBotModule = isShineBotModule(name),
                signalHint = if (isShineBotModule(name)) "Paired · ShineBot module" else "Paired · not a ShineBot",
            )
        }.sortedWith(
            compareByDescending<BondedDevice> { it.isShineBotModule }.thenBy { it.name },
        )
    }

    companion object {
        fun isShineBotModule(name: String): Boolean {
            val n = name.uppercase()
            return n.contains("HC-05") || n.contains("HC-06") || n.contains("HC05") ||
                n.contains("HC06") || n.contains("SHINEBOT")
        }

        fun hasConnectPermission(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
                    PackageManager.PERMISSION_GRANTED
            } else {
                ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH) ==
                    PackageManager.PERMISSION_GRANTED
            }
        }

        fun requiredPermissions(): Array<String> {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                arrayOf(
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.BLUETOOTH_SCAN,
                )
            } else {
                arrayOf(
                    Manifest.permission.BLUETOOTH,
                    Manifest.permission.BLUETOOTH_ADMIN,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                )
            }
        }
    }
}

/**
 * Classic Bluetooth RFCOMM / SPP client for HC-05 and HC-06 modules.
 * UUID 00001101-0000-1000-8000-00805F9B34FB, module UART typically 9600 baud.
 */
class BluetoothSppManager(
    private val context: Context,
    private val scope: CoroutineScope,
) : ShineTransport {

    private val sppUuid: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    private val _connectionStatus = MutableStateFlow(ConnectionStatus.DISCONNECTED)
    private val _lastError = MutableStateFlow<String?>(null)
    private val _connectedDeviceName = MutableStateFlow<String?>(null)
    private val _lines = MutableSharedFlow<String>(extraBufferCapacity = 64)

    override val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()
    override val incomingLines: Flow<String> = _lines.asSharedFlow()
    override val lastError: StateFlow<String?> = _lastError.asStateFlow()
    override val connectedDeviceName: StateFlow<String?> = _connectedDeviceName.asStateFlow()

    private var socket: BluetoothSocket? = null
    private var readerJob: Job? = null

    @SuppressLint("MissingPermission")
    override suspend fun connect(address: String, name: String) {
        disconnect()
        _connectionStatus.value = ConnectionStatus.CONNECTING
        _lastError.value = null
        try {
            withContext(Dispatchers.IO) {
                val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter
                    ?: throw IOException("This phone does not support Bluetooth.")
                if (!adapter.isEnabled) {
                    throw IOException("Bluetooth is off. Turn it on and try again.")
                }
                if (!AndroidBluetoothGateway.hasConnectPermission(context)) {
                    throw IOException("Bluetooth permission is required to connect.")
                }
                adapter.cancelDiscovery()
                val device: BluetoothDevice = adapter.getRemoteDevice(address)
                val connected = openSocket(device)
                socket = connected
                _connectedDeviceName.value = name.ifBlank { device.name ?: address }
                _connectionStatus.value = ConnectionStatus.CONNECTED
                startReader(connected)
            }
        } catch (error: Exception) {
            closeQuietly()
            _connectionStatus.value = ConnectionStatus.FAILED
            _connectedDeviceName.value = null
            _lastError.value = error.message ?: "Could not reach $name."
        }
    }

    @SuppressLint("MissingPermission")
    private fun openSocket(device: BluetoothDevice): BluetoothSocket {
        val attempts = listOf(
            { device.createRfcommSocketToServiceRecord(sppUuid) },
            { device.createInsecureRfcommSocketToServiceRecord(sppUuid) },
            {
                val method = device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
                method.invoke(device, 1) as BluetoothSocket
            },
        )
        var last: Exception? = null
        for (factory in attempts) {
            var candidate: BluetoothSocket? = null
            try {
                candidate = factory()
                candidate.connect()
                return candidate
            } catch (error: Exception) {
                last = error
                try {
                    candidate?.close()
                } catch (_: Exception) {
                }
            }
        }
        throw IOException(last?.message ?: "RFCOMM connection failed")
    }

    private fun startReader(connected: BluetoothSocket) {
        readerJob?.cancel()
        readerJob = scope.launch(Dispatchers.IO) {
            try {
                val reader = BufferedReader(InputStreamReader(connected.inputStream, Charsets.US_ASCII))
                while (isActive && connected.isConnected) {
                    val line = reader.readLine() ?: break
                    if (line.isNotBlank()) {
                        _lines.emit(line)
                    }
                }
            } catch (_: IOException) {
                // Socket closed or link dropped.
            } finally {
                if (_connectionStatus.value == ConnectionStatus.CONNECTED) {
                    _connectionStatus.value = ConnectionStatus.DISCONNECTED
                    _connectedDeviceName.value = null
                    _lastError.value = "Bluetooth link lost"
                }
            }
        }
    }

    override suspend fun disconnect() {
        readerJob?.cancel()
        readerJob = null
        withContext(Dispatchers.IO) { closeQuietly() }
        _connectionStatus.value = ConnectionStatus.DISCONNECTED
        _connectedDeviceName.value = null
    }

    override suspend fun send(command: String) {
        val current = socket ?: throw IOException("Not connected")
        withContext(Dispatchers.IO) {
            val payload = command.toByteArray(Charsets.US_ASCII)
            current.outputStream.write(payload)
            current.outputStream.flush()
        }
    }

    private fun closeQuietly() {
        try {
            socket?.close()
        } catch (_: Exception) {
        }
        socket = null
    }
}
