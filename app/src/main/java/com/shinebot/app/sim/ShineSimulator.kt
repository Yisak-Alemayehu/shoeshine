package com.shinebot.app.sim

import com.shinebot.app.bluetooth.ConnectionStatus
import com.shinebot.app.bluetooth.ShineTransport
import com.shinebot.app.protocol.ArduinoCommands
import com.shinebot.app.protocol.LimitSwitch
import com.shinebot.app.protocol.MachineState
import com.shinebot.app.protocol.ShineMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Software stand-in for the Arduino firmware. Emits the exact same newline
 * protocol lines so the app parser and UI can be demonstrated without hardware.
 */
class ShineSimulator(
    private val scope: CoroutineScope,
    private val tickMs: Long = 1000L,
) : ShineTransport {

    private val mutex = Mutex()
    private val _connectionStatus = MutableStateFlow(ConnectionStatus.DISCONNECTED)
    private val _lastError = MutableStateFlow<String?>(null)
    private val _connectedDeviceName = MutableStateFlow<String?>(null)
    private val _lines = MutableSharedFlow<String>(extraBufferCapacity = 64)

    override val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()
    override val incomingLines: Flow<String> = _lines.asSharedFlow()
    override val lastError: StateFlow<String?> = _lastError.asStateFlow()
    override val connectedDeviceName: StateFlow<String?> = _connectedDeviceName.asStateFlow()

    var shoePresent: Boolean = false
        private set
    var machineState: MachineState = MachineState.IDLE
        private set
    var mode: ShineMode = ShineMode.NONE
        private set
    var modeSeconds: Int = 30
        private set
    var remainingSeconds: Int = 0
        private set
    var distanceCm: Int = 42
        private set

    private var countdownJob: Job? = null

    override suspend fun connect(address: String, name: String) {
        mutex.withLock {
            _connectionStatus.value = ConnectionStatus.CONNECTING
            _lastError.value = null
        }
        delay(350)
        mutex.withLock {
            _connectionStatus.value = ConnectionStatus.CONNECTED
            _connectedDeviceName.value = name.ifBlank { "HC-05 Simulator" }
            shoePresent = false
            machineState = MachineState.IDLE
            mode = ShineMode.NONE
            remainingSeconds = 0
            distanceCm = 42
        }
        emit("Auto Shoe Shine Machine READY! Send ? to check sensors.")
        emitStatus()
    }

    override suspend fun disconnect() {
        countdownJob?.cancel()
        countdownJob = null
        mutex.withLock {
            _connectionStatus.value = ConnectionStatus.DISCONNECTED
            _connectedDeviceName.value = null
            machineState = MachineState.IDLE
        }
    }

    override suspend fun send(command: String) {
        if (_connectionStatus.value != ConnectionStatus.CONNECTED) return
        val trimmed = command.trim()
        if (trimmed.isEmpty()) return

        // Custom demo extension: "C45" sets a custom duration. Hardware firmware
        // uses the documented single-character commands only.
        if (trimmed.startsWith("C", ignoreCase = true) && trimmed.length > 1) {
            val seconds = trimmed.drop(1).toIntOrNull()?.coerceIn(5, 90) ?: return
            mutex.withLock {
                mode = ShineMode.CUSTOM
                modeSeconds = seconds
            }
            emit("Mode selected: Custom (${seconds}s)")
            return
        }

        when (trimmed.first().uppercaseChar()) {
            '1' -> selectMode(ShineMode.QUICK, 15)
            '2' -> selectMode(ShineMode.NORMAL, 30)
            '3' -> selectMode(ShineMode.DEEP, 45)
            'S' -> startShining()
            'X' -> stop("Stopped from phone")
            '?' -> emitStatus()
        }
    }

    suspend fun placeShoe() {
        mutex.withLock {
            shoePresent = true
            distanceCm = 8
            if (machineState != MachineState.SHINING) {
                machineState = MachineState.READY
            }
        }
        emit("Shoe detected! Choose mode (A/B/C/D or 1/2/3) & press * or S.")
        emitStatus()
    }

    suspend fun liftShoe() {
        val shining = mutex.withLock { machineState == MachineState.SHINING }
        if (shining) {
            stop("Shoe lifted!")
        }
        mutex.withLock {
            shoePresent = false
            distanceCm = 42
            if (machineState != MachineState.SHINING) {
                machineState = MachineState.IDLE
            }
        }
        emit("Shoe removed. Back to IDLE.")
        emitStatus()
    }

    suspend fun simulateDrop() {
        countdownJob?.cancel()
        mutex.withLock {
            _connectionStatus.value = ConnectionStatus.DISCONNECTED
            _connectedDeviceName.value = null
            _lastError.value = "Bluetooth link lost"
        }
    }

    private suspend fun selectMode(selected: ShineMode, seconds: Int) {
        mutex.withLock {
            mode = selected
            modeSeconds = seconds
        }
        emit("Mode selected: ${selected.label} (${seconds}s)")
    }

    private suspend fun startShining() {
        val canStart = mutex.withLock { shoePresent && machineState != MachineState.SHINING }
        if (!canStart) {
            emit("Place a shoe on the platform first!")
            return
        }
        val label = mutex.withLock {
            if (mode == ShineMode.NONE) {
                mode = ShineMode.NORMAL
                modeSeconds = 30
            }
            machineState = MachineState.SHINING
            remainingSeconds = modeSeconds
            if (mode == ShineMode.CUSTOM) "Custom" else mode.label
        }
        emit("Shining started: $label")
        emit("Remaining: ${modeSeconds}s")
        countdownJob?.cancel()
        countdownJob = scope.launch { runCountdown() }
    }

    private suspend fun runCountdown() {
        while (true) {
            delay(tickMs)
            val next = mutex.withLock {
                if (machineState != MachineState.SHINING) return
                remainingSeconds = (remainingSeconds - 1).coerceAtLeast(0)
                remainingSeconds
            }
            if (next > 0) {
                emit("Remaining: ${next}s")
            } else {
                mutex.withLock {
                    machineState = MachineState.DONE
                    remainingSeconds = 0
                }
                emit("DONE! Remove your shoe.")
                emitStatus()
                return
            }
        }
    }

    private suspend fun stop(reason: String) {
        countdownJob?.cancel()
        countdownJob = null
        val wasActive = mutex.withLock {
            val active = machineState == MachineState.SHINING
            machineState = if (shoePresent) MachineState.READY else MachineState.IDLE
            remainingSeconds = 0
            active
        }
        if (wasActive || reason.isNotBlank()) {
            emit("STOPPED: $reason")
            emitStatus()
        }
    }

    private suspend fun emitStatus() {
        val line = mutex.withLock {
            val state = when {
                machineState == MachineState.SHINING -> "SHINING"
                shoePresent -> "READY"
                else -> "IDLE"
            }
            val modeLabel = if (mode == ShineMode.NONE) "None" else mode.label
            val switch = if (shoePresent) LimitSwitch.PRESSED else LimitSwitch.OPEN
            "Status: $state | Mode: $modeLabel | Switch: ${switch.name} | Dist: ${distanceCm}cm"
        }
        emit(line)
    }

    private suspend fun emit(line: String) {
        _lines.emit(line)
    }

    companion object {
        const val DEMO_ADDRESS = "00:11:22:33:44:55"
        const val DEMO_NAME = "HC-05"
        val documentedCommands = listOf(
            ArduinoCommands.QUICK,
            ArduinoCommands.NORMAL,
            ArduinoCommands.DEEP,
            ArduinoCommands.START,
            ArduinoCommands.STOP,
            ArduinoCommands.STATUS,
        )
    }
}
