package com.shinebot.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.shinebot.app.bluetooth.BluetoothGateway
import com.shinebot.app.bluetooth.BondedDevice
import com.shinebot.app.bluetooth.ConnectionStatus
import com.shinebot.app.bluetooth.ShineTransport
import com.shinebot.app.data.HistoryRepository
import com.shinebot.app.data.SettingsStore
import com.shinebot.app.data.ShineSession
import com.shinebot.app.data.ThemePreference
import com.shinebot.app.data.UserSettings
import com.shinebot.app.data.WeekSummary
import com.shinebot.app.protocol.ArduinoCommands
import com.shinebot.app.protocol.ArduinoMessage
import com.shinebot.app.protocol.ArduinoProtocol
import com.shinebot.app.protocol.LimitSwitch
import com.shinebot.app.protocol.MachineState
import com.shinebot.app.protocol.ShineMode
import com.shinebot.app.sim.ShineSimulator
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class AppRoute {
    SPLASH,
    ONBOARDING,
    CONNECT,
    HOME,
    SHINING,
    DONE,
    HISTORY,
    SETTINGS,
}

enum class OverlayDialog {
    NONE,
    NO_SHOE,
    SHOE_REMOVED,
    BLUETOOTH_LOST,
    ABOUT,
}

data class SerialLogEntry(
    val timestampMs: Long,
    val direction: String,
    val text: String,
)

data class ShineUiState(
    val route: AppRoute = AppRoute.SPLASH,
    val onboardingStep: Int = 0,
    val settings: UserSettings = UserSettings(),
    val bluetoothSupported: Boolean = true,
    val bluetoothEnabled: Boolean = true,
    val permissionsGranted: Boolean = false,
    val devices: List<BondedDevice> = emptyList(),
    val selectedAddress: String? = null,
    val connection: ConnectionStatus = ConnectionStatus.DISCONNECTED,
    val connectionError: String? = null,
    val connectedName: String? = null,
    val machineState: MachineState = MachineState.UNKNOWN,
    val selectedMode: ShineMode = ShineMode.NORMAL,
    val customSeconds: Int = 45,
    val activeMode: ShineMode = ShineMode.NONE,
    val modeSeconds: Int = 30,
    val remainingSeconds: Int = 0,
    val limitSwitch: LimitSwitch = LimitSwitch.UNKNOWN,
    val distanceCm: Int? = null,
    val lastStatusMessage: String = "",
    val serialLog: List<SerialLogEntry> = emptyList(),
    val serialLogExpanded: Boolean = false,
    val overlay: OverlayDialog = OverlayDialog.NONE,
    val lastSession: ShineSession? = null,
    val history: List<ShineSession> = emptyList(),
    val week: WeekSummary? = null,
    val demoShoePresent: Boolean = false,
    val searching: Boolean = false,
) {
    val shoeReady: Boolean
        get() = machineState == MachineState.READY ||
            (limitSwitch == LimitSwitch.PRESSED && machineState != MachineState.SHINING)

    val connected: Boolean
        get() = connection == ConnectionStatus.CONNECTED

    val selectedSeconds: Int
        get() = if (selectedMode == ShineMode.CUSTOM) customSeconds else (selectedMode.defaultSeconds ?: 30)
}

class ShineViewModel(
    private val bluetoothGateway: BluetoothGateway,
    private val hardwareTransport: ShineTransport,
    private val simulator: ShineSimulator,
    private val settingsStore: SettingsStore,
    private val historyRepository: HistoryRepository,
    private val clock: () -> Long = { System.currentTimeMillis() },
) : ViewModel() {

    private val _ui = MutableStateFlow(
        ShineUiState(
            settings = settingsStore.load(),
            selectedMode = settingsStore.load().defaultMode.let {
                if (it == ShineMode.NONE) ShineMode.NORMAL else it
            },
            customSeconds = settingsStore.load().customSeconds,
            history = historyRepository.all(),
            week = historyRepository.thisWeek(),
        ),
    )
    val ui: StateFlow<ShineUiState> = _ui.asStateFlow()

    private var transport: ShineTransport = hardwareTransport
    private var lineJob: Job? = null
    private var statusJob: Job? = null
    private var connectionJob: Job? = null

    init {
        observeTransport(hardwareTransport)
        refreshBluetooth()
    }

    fun onSplashFinished() {
        val settings = _ui.value.settings
        _ui.update {
            it.copy(route = if (settings.onboardingComplete) AppRoute.CONNECT else AppRoute.ONBOARDING)
        }
    }

    fun onboardingNext() {
        val step = _ui.value.onboardingStep
        if (step >= 2) {
            completeOnboarding()
        } else {
            _ui.update { it.copy(onboardingStep = step + 1) }
        }
    }

    fun skipOnboarding() = completeOnboarding()

    fun openOnboarding() {
        _ui.update { it.copy(route = AppRoute.ONBOARDING, onboardingStep = 0, overlay = OverlayDialog.NONE) }
    }

    private fun completeOnboarding() {
        persist(_ui.value.settings.copy(onboardingComplete = true))
        _ui.update { it.copy(route = AppRoute.CONNECT, onboardingStep = 0) }
        refreshBluetooth()
    }

    fun refreshBluetooth() {
        val demo = _ui.value.settings.demoMode
        val enabled = demo || bluetoothGateway.isBluetoothEnabled()
        val devices = if (demo) demoDevices() else bluetoothGateway.bondedDevices()
        val selected = _ui.value.selectedAddress
            ?: devices.firstOrNull { it.isShineBotModule }?.address
            ?: devices.firstOrNull()?.address
        _ui.update {
            it.copy(
                bluetoothSupported = demo || bluetoothGateway.isBluetoothSupported(),
                bluetoothEnabled = enabled,
                devices = devices,
                selectedAddress = selected,
                searching = enabled && devices.isNotEmpty() && it.connection != ConnectionStatus.CONNECTED,
            )
        }
    }

    fun setPermissionsGranted(granted: Boolean) {
        _ui.update { it.copy(permissionsGranted = granted) }
        if (granted) refreshBluetooth()
    }

    fun selectDevice(address: String) {
        _ui.update { it.copy(selectedAddress = address, connectionError = null) }
    }

    fun connectSelected() {
        val state = _ui.value
        val device = state.devices.firstOrNull { it.address == state.selectedAddress } ?: return
        viewModelScope.launch {
            _ui.update {
                it.copy(
                    connection = ConnectionStatus.CONNECTING,
                    connectionError = null,
                    searching = false,
                )
            }
            transport.connect(device.address, device.name)
            val status = transport.connectionStatus.value
            if (status == ConnectionStatus.CONNECTED) {
                persist(
                    _ui.value.settings.copy(
                        lastDeviceAddress = device.address,
                        lastDeviceName = device.name,
                    ),
                )
                _ui.update {
                    it.copy(
                        connection = ConnectionStatus.CONNECTED,
                        connectedName = device.name,
                        route = AppRoute.HOME,
                        machineState = MachineState.IDLE,
                        overlay = OverlayDialog.NONE,
                    )
                }
                send(ArduinoCommands.STATUS)
                startStatusPolling()
            } else {
                _ui.update {
                    it.copy(
                        connection = ConnectionStatus.FAILED,
                        connectionError = transport.lastError.value ?: "We couldn't reach ${device.name}.",
                    )
                }
            }
        }
    }

    fun retryConnect() {
        _ui.update { it.copy(connection = ConnectionStatus.DISCONNECTED, connectionError = null) }
        connectSelected()
    }

    fun chooseAnotherDevice() {
        _ui.update {
            it.copy(
                connection = ConnectionStatus.DISCONNECTED,
                connectionError = null,
                route = AppRoute.CONNECT,
            )
        }
        refreshBluetooth()
    }

    fun disconnect() {
        viewModelScope.launch {
            statusJob?.cancel()
            transport.disconnect()
            _ui.update {
                it.copy(
                    connection = ConnectionStatus.DISCONNECTED,
                    connectedName = null,
                    machineState = MachineState.UNKNOWN,
                    route = AppRoute.CONNECT,
                    overlay = OverlayDialog.NONE,
                )
            }
            refreshBluetooth()
        }
    }

    fun selectMode(mode: ShineMode) {
        if (_ui.value.machineState == MachineState.SHINING) return
        _ui.update { it.copy(selectedMode = mode) }
        val command = ArduinoCommands.forMode(mode)
        if (command != null) {
            send(command)
        } else if (mode == ShineMode.CUSTOM && _ui.value.settings.demoMode) {
            send("C${_ui.value.customSeconds}")
        }
    }

    fun setCustomSeconds(seconds: Int) {
        val clamped = seconds.coerceIn(5, 90)
        _ui.update { it.copy(customSeconds = clamped, selectedMode = ShineMode.CUSTOM) }
        persist(_ui.value.settings.copy(customSeconds = clamped))
        if (_ui.value.settings.demoMode) {
            send("C$clamped")
        }
    }

    fun startShining() {
        val state = _ui.value
        if (!state.connected) {
            _ui.update { it.copy(overlay = OverlayDialog.BLUETOOTH_LOST) }
            return
        }
        if (!state.shoeReady && state.machineState != MachineState.READY) {
            send(ArduinoCommands.START)
            _ui.update { it.copy(overlay = OverlayDialog.NO_SHOE) }
            return
        }
        if (state.selectedMode != ShineMode.CUSTOM) {
            ArduinoCommands.forMode(state.selectedMode)?.let { send(it) }
        } else if (state.settings.demoMode) {
            send("C${state.customSeconds}")
        }
        send(ArduinoCommands.START)
        _ui.update {
            it.copy(
                route = AppRoute.SHINING,
                remainingSeconds = it.selectedSeconds,
                modeSeconds = it.selectedSeconds,
                activeMode = it.selectedMode,
                overlay = OverlayDialog.NONE,
            )
        }
    }

    fun emergencyStop() {
        send(ArduinoCommands.STOP)
        _ui.update {
            it.copy(
                route = AppRoute.HOME,
                machineState = if (it.shoeReady) MachineState.READY else MachineState.IDLE,
                remainingSeconds = 0,
                overlay = OverlayDialog.NONE,
            )
        }
    }

    fun shineAgain() {
        _ui.update { it.copy(route = AppRoute.HOME, overlay = OverlayDialog.NONE) }
        startShining()
    }

    fun goHome() {
        _ui.update { it.copy(route = AppRoute.HOME, overlay = OverlayDialog.NONE) }
    }

    fun goHistory() {
        _ui.update {
            it.copy(
                route = AppRoute.HISTORY,
                history = historyRepository.all(),
                week = historyRepository.thisWeek(),
            )
        }
    }

    fun goSettings() {
        _ui.update { it.copy(route = AppRoute.SETTINGS) }
    }

    fun goConnect() {
        _ui.update { it.copy(route = AppRoute.CONNECT, overlay = OverlayDialog.NONE) }
        refreshBluetooth()
    }

    fun dismissOverlay() {
        _ui.update { it.copy(overlay = OverlayDialog.NONE) }
    }

    fun reconnectFromOverlay() {
        _ui.update { it.copy(overlay = OverlayDialog.NONE, route = AppRoute.CONNECT) }
        refreshBluetooth()
    }

    fun toggleSerialLog() {
        _ui.update { it.copy(serialLogExpanded = !it.serialLogExpanded) }
    }

    fun setDemoMode(enabled: Boolean) {
        viewModelScope.launch {
            if (_ui.value.connected) {
                transport.disconnect()
            }
            persist(_ui.value.settings.copy(demoMode = enabled))
            transport = if (enabled) simulator else hardwareTransport
            observeTransport(transport)
            _ui.update {
                it.copy(
                    connection = ConnectionStatus.DISCONNECTED,
                    connectedName = null,
                    machineState = MachineState.UNKNOWN,
                    demoShoePresent = false,
                    route = if (it.route == AppRoute.SPLASH || it.route == AppRoute.ONBOARDING) it.route else AppRoute.CONNECT,
                )
            }
            refreshBluetooth()
        }
    }

    fun demoPlaceShoe() {
        if (!_ui.value.settings.demoMode) return
        viewModelScope.launch {
            simulator.placeShoe()
            _ui.update { it.copy(demoShoePresent = true) }
        }
    }

    fun demoLiftShoe() {
        if (!_ui.value.settings.demoMode) return
        viewModelScope.launch {
            simulator.liftShoe()
            _ui.update { it.copy(demoShoePresent = false) }
        }
    }

    fun demoDropLink() {
        if (!_ui.value.settings.demoMode) return
        viewModelScope.launch { simulator.simulateDrop() }
    }

    fun setDefaultMode(mode: ShineMode) {
        persist(_ui.value.settings.copy(defaultMode = mode))
        _ui.update { it.copy(selectedMode = mode) }
    }

    fun setSound(enabled: Boolean) = persist(_ui.value.settings.copy(soundEnabled = enabled))
    fun setVibration(enabled: Boolean) = persist(_ui.value.settings.copy(vibrationEnabled = enabled))
    fun setTheme(theme: ThemePreference) = persist(_ui.value.settings.copy(theme = theme))

    fun showAbout() {
        _ui.update { it.copy(overlay = OverlayDialog.ABOUT) }
    }

    fun rateLastSession(rating: Int) {
        val session = _ui.value.lastSession ?: return
        historyRepository.rate(session.id, rating)
        _ui.update {
            it.copy(
                lastSession = session.copy(rating = rating),
                history = historyRepository.all(),
            )
        }
    }

    fun requestStatus() = send(ArduinoCommands.STATUS)

    fun dispose() {
        lineJob?.cancel()
        connectionJob?.cancel()
        statusJob?.cancel()
    }

    override fun onCleared() {
        dispose()
        super.onCleared()
    }

    internal fun handleIncomingLine(line: String) {
        val parsed = ArduinoProtocol.parseLine(line)
        appendLog("RX", parsed.raw)
        _ui.update { it.copy(lastStatusMessage = parsed.raw) }
        when (val message = parsed.message) {
            ArduinoMessage.ReadyBanner -> {
                _ui.update { it.copy(machineState = MachineState.IDLE) }
            }
            ArduinoMessage.ShoeDetected -> {
                _ui.update {
                    it.copy(
                        machineState = MachineState.READY,
                        limitSwitch = LimitSwitch.PRESSED,
                        overlay = if (it.overlay == OverlayDialog.NO_SHOE) OverlayDialog.NONE else it.overlay,
                    )
                }
            }
            is ArduinoMessage.ModeSelected -> {
                _ui.update {
                    it.copy(
                        activeMode = message.mode,
                        selectedMode = if (message.mode != ShineMode.NONE) message.mode else it.selectedMode,
                        modeSeconds = message.seconds ?: it.modeSeconds,
                        customSeconds = if (message.mode == ShineMode.CUSTOM) {
                            message.seconds ?: it.customSeconds
                        } else {
                            it.customSeconds
                        },
                    )
                }
            }
            is ArduinoMessage.ShiningStarted -> {
                val mode = ShineMode.fromLabel(message.modeLabel)
                _ui.update {
                    it.copy(
                        machineState = MachineState.SHINING,
                        activeMode = if (mode != ShineMode.NONE) mode else it.selectedMode,
                        route = AppRoute.SHINING,
                        remainingSeconds = if (it.remainingSeconds > 0) it.remainingSeconds else it.selectedSeconds,
                    )
                }
            }
            is ArduinoMessage.Remaining -> {
                _ui.update {
                    it.copy(
                        remainingSeconds = message.seconds,
                        machineState = MachineState.SHINING,
                        route = if (it.route == AppRoute.HOME || it.route == AppRoute.SHINING) {
                            AppRoute.SHINING
                        } else {
                            it.route
                        },
                    )
                }
            }
            is ArduinoMessage.Stopped -> {
                val lifted = message.reason.contains("lift", ignoreCase = true) ||
                    message.reason.contains("removed", ignoreCase = true)
                _ui.update {
                    it.copy(
                        machineState = MachineState.STOPPED,
                        remainingSeconds = 0,
                        route = AppRoute.HOME,
                        overlay = if (lifted) OverlayDialog.SHOE_REMOVED else OverlayDialog.NONE,
                    )
                }
            }
            ArduinoMessage.Done -> {
                val session = ShineSession(
                    mode = _ui.value.activeMode.takeIf { it != ShineMode.NONE } ?: _ui.value.selectedMode,
                    seconds = _ui.value.modeSeconds,
                    finishedAtEpochMs = clock(),
                    completed = true,
                )
                historyRepository.add(session)
                _ui.update {
                    it.copy(
                        machineState = MachineState.DONE,
                        remainingSeconds = 0,
                        route = AppRoute.DONE,
                        lastSession = session,
                        history = historyRepository.all(),
                        week = historyRepository.thisWeek(),
                    )
                }
            }
            ArduinoMessage.PlaceShoeFirst -> {
                _ui.update {
                    it.copy(
                        machineState = MachineState.IDLE,
                        overlay = OverlayDialog.NO_SHOE,
                        route = if (it.route == AppRoute.SHINING) AppRoute.HOME else it.route,
                    )
                }
            }
            ArduinoMessage.ShoeRemovedIdle -> {
                _ui.update {
                    it.copy(
                        machineState = MachineState.IDLE,
                        limitSwitch = LimitSwitch.OPEN,
                    )
                }
            }
            is ArduinoMessage.Status -> {
                _ui.update {
                    val nextRoute = when {
                        message.state == MachineState.SHINING &&
                            (it.route == AppRoute.HOME || it.route == AppRoute.SHINING) -> AppRoute.SHINING
                        else -> it.route
                    }
                    it.copy(
                        machineState = message.state,
                        activeMode = if (message.mode != ShineMode.NONE) message.mode else it.activeMode,
                        limitSwitch = message.limitSwitch,
                        distanceCm = message.distanceCm,
                        route = nextRoute,
                    )
                }
            }
            is ArduinoMessage.Unknown, is ArduinoMessage.Raw -> Unit
        }
    }

    private fun send(command: String) {
        viewModelScope.launch {
            try {
                appendLog("TX", command)
                transport.send(command)
            } catch (error: Exception) {
                _ui.update {
                    it.copy(
                        connectionError = error.message,
                        overlay = OverlayDialog.BLUETOOTH_LOST,
                        connection = ConnectionStatus.DISCONNECTED,
                    )
                }
            }
        }
    }

    private fun observeTransport(next: ShineTransport) {
        lineJob?.cancel()
        connectionJob?.cancel()
        lineJob = viewModelScope.launch {
            next.incomingLines.collect { handleIncomingLine(it) }
        }
        connectionJob = viewModelScope.launch {
            next.connectionStatus.collect { status ->
                val previous = _ui.value.connection
                _ui.update {
                    it.copy(
                        connection = status,
                        connectedName = next.connectedDeviceName.value,
                        connectionError = next.lastError.value ?: it.connectionError,
                    )
                }
                if (previous == ConnectionStatus.CONNECTED &&
                    status == ConnectionStatus.DISCONNECTED &&
                    _ui.value.route != AppRoute.CONNECT &&
                    _ui.value.route != AppRoute.SPLASH &&
                    _ui.value.route != AppRoute.ONBOARDING
                ) {
                    statusJob?.cancel()
                    _ui.update {
                        it.copy(
                            overlay = OverlayDialog.BLUETOOTH_LOST,
                            machineState = MachineState.UNKNOWN,
                        )
                    }
                }
            }
        }
    }

    private fun startStatusPolling() {
        statusJob?.cancel()
        statusJob = viewModelScope.launch {
            while (isActive && _ui.value.connected) {
                delay(2000)
                if (_ui.value.connected) {
                    try {
                        transport.send(ArduinoCommands.STATUS)
                    } catch (_: Exception) {
                    }
                }
            }
        }
    }

    private fun persist(settings: UserSettings) {
        settingsStore.save(settings)
        _ui.update { it.copy(settings = settings) }
    }

    private fun appendLog(direction: String, text: String) {
        val entry = SerialLogEntry(clock(), direction, text)
        _ui.update { state ->
            state.copy(serialLog = (state.serialLog + entry).takeLast(80))
        }
    }

    private fun demoDevices(): List<BondedDevice> = listOf(
        BondedDevice("HC-05", ShineSimulator.DEMO_ADDRESS, true, "ShineBot · strong signal"),
        BondedDevice("HC-06", "00:11:22:33:44:66", true, "Paired · weak signal"),
        BondedDevice("Headphones", "00:11:22:33:44:77", false, "Paired · not a ShineBot"),
    )

    class Factory(
        private val bluetoothGateway: BluetoothGateway,
        private val hardwareTransport: ShineTransport,
        private val simulator: ShineSimulator,
        private val settingsStore: SettingsStore,
        private val historyRepository: HistoryRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ShineViewModel(
                bluetoothGateway,
                hardwareTransport,
                simulator,
                settingsStore,
                historyRepository,
            ) as T
        }
    }
}
