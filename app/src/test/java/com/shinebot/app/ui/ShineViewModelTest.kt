package com.shinebot.app.ui

import com.google.common.truth.Truth.assertThat
import com.shinebot.app.bluetooth.BluetoothGateway
import com.shinebot.app.bluetooth.BondedDevice
import com.shinebot.app.bluetooth.ConnectionStatus
import com.shinebot.app.data.HistoryRepository
import com.shinebot.app.data.InMemoryHistoryStore
import com.shinebot.app.data.InMemorySettingsStore
import com.shinebot.app.data.UserSettings
import com.shinebot.app.protocol.LimitSwitch
import com.shinebot.app.protocol.MachineState
import com.shinebot.app.protocol.ShineMode
import com.shinebot.app.sim.ShineSimulator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ShineViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun splashGoesToOnboardingOnFirstRun() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onSplashFinished()
        assertThat(vm.ui.value.route).isEqualTo(AppRoute.ONBOARDING)
        vm.dispose()
    }

    @Test
    fun demoConnectPlaceShoeSelectModeAndCountdown() = runTest(dispatcher) {
        val vm = viewModel(demo = true)
        vm.onSplashFinished()
        vm.skipOnboarding()
        vm.refreshBluetooth()
        vm.connectSelected()
        settle()

        assertThat(vm.ui.value.connection).isEqualTo(ConnectionStatus.CONNECTED)
        assertThat(vm.ui.value.route).isEqualTo(AppRoute.HOME)
        assertThat(vm.ui.value.machineState).isEqualTo(MachineState.IDLE)

        vm.demoPlaceShoe()
        settle()
        assertThat(vm.ui.value.machineState).isEqualTo(MachineState.READY)
        assertThat(vm.ui.value.limitSwitch).isEqualTo(LimitSwitch.PRESSED)

        vm.selectMode(ShineMode.QUICK)
        settle()
        assertThat(vm.ui.value.selectedMode).isEqualTo(ShineMode.QUICK)

        vm.startShining()
        settle()
        assertThat(vm.ui.value.route).isEqualTo(AppRoute.SHINING)
        assertThat(vm.ui.value.machineState).isEqualTo(MachineState.SHINING)
        assertThat(vm.ui.value.remainingSeconds).isEqualTo(15)

        advanceTimeBy(1000)
        runCurrent()
        assertThat(vm.ui.value.remainingSeconds).isEqualTo(14)
        vm.dispose()
    }

    @Test
    fun startWithoutShoeShowsNoShoeDialog() = runTest(dispatcher) {
        val vm = connectedDemo()
        vm.startShining()
        settle()
        assertThat(vm.ui.value.overlay).isEqualTo(OverlayDialog.NO_SHOE)
        assertThat(vm.ui.value.route).isEqualTo(AppRoute.HOME)
        vm.dispose()
    }

    @Test
    fun emergencyStopReturnsHome() = runTest(dispatcher) {
        val vm = connectedDemo()
        vm.demoPlaceShoe()
        settle()
        vm.selectMode(ShineMode.NORMAL)
        vm.startShining()
        settle()
        vm.emergencyStop()
        settle()
        assertThat(vm.ui.value.route).isEqualTo(AppRoute.HOME)
        assertThat(vm.ui.value.remainingSeconds).isEqualTo(0)
        vm.dispose()
    }

    @Test
    fun liftingShoeDuringShineShowsSafetyDialog() = runTest(dispatcher) {
        val vm = connectedDemo()
        vm.demoPlaceShoe()
        settle()
        vm.startShining()
        settle()
        vm.demoLiftShoe()
        settle()
        assertThat(vm.ui.value.overlay).isEqualTo(OverlayDialog.SHOE_REMOVED)
        assertThat(vm.ui.value.route).isEqualTo(AppRoute.HOME)
        vm.dispose()
    }

    @Test
    fun completedCycleWritesHistoryAndOpensDone() = runTest(dispatcher) {
        val history = HistoryRepository(InMemoryHistoryStore())
        val vm = viewModel(demo = true, history = history)
        vm.onSplashFinished()
        vm.skipOnboarding()
        vm.refreshBluetooth()
        vm.connectSelected()
        settle()
        vm.demoPlaceShoe()
        settle()
        vm.selectMode(ShineMode.QUICK)
        vm.startShining()
        settle()
        advanceTimeBy(16_000)
        runCurrent()
        assertThat(vm.ui.value.route).isEqualTo(AppRoute.DONE)
        assertThat(history.all()).hasSize(1)
        assertThat(history.all().first().mode).isEqualTo(ShineMode.QUICK)
        vm.rateLastSession(5)
        assertThat(history.all().first().rating).isEqualTo(5)
        vm.dispose()
    }

    @Test
    fun parserUpdatesLiveStatusFromHardwareLines() = runTest(dispatcher) {
        val vm = viewModel()
        vm.handleIncomingLine("Status: READY | Mode: Deep | Switch: PRESSED | Dist: 7cm")
        assertThat(vm.ui.value.machineState).isEqualTo(MachineState.READY)
        assertThat(vm.ui.value.activeMode).isEqualTo(ShineMode.DEEP)
        assertThat(vm.ui.value.distanceCm).isEqualTo(7)
        vm.handleIncomingLine("Remaining: 21s")
        assertThat(vm.ui.value.remainingSeconds).isEqualTo(21)
        assertThat(vm.ui.value.machineState).isEqualTo(MachineState.SHINING)
        vm.dispose()
    }

    @Test
    fun bluetoothDropRaisesReconnectOverlay() = runTest(dispatcher) {
        val vm = connectedDemo()
        vm.demoDropLink()
        settle()
        assertThat(vm.ui.value.overlay).isEqualTo(OverlayDialog.BLUETOOTH_LOST)
        assertThat(vm.ui.value.connection).isEqualTo(ConnectionStatus.DISCONNECTED)
        vm.dispose()
    }

    private suspend fun kotlinx.coroutines.test.TestScope.connectedDemo(): ShineViewModel {
        val vm = viewModel(demo = true)
        vm.onSplashFinished()
        vm.skipOnboarding()
        vm.refreshBluetooth()
        vm.connectSelected()
        settle()
        return vm
    }

    private fun kotlinx.coroutines.test.TestScope.settle() {
        advanceTimeBy(500)
        runCurrent()
    }

    private fun viewModel(
        demo: Boolean = false,
        history: HistoryRepository = HistoryRepository(InMemoryHistoryStore()),
    ): ShineViewModel {
        val simulator = ShineSimulator(kotlinx.coroutines.CoroutineScope(dispatcher), tickMs = 1000L)
        return ShineViewModel(
            bluetoothGateway = FakeGateway(),
            hardwareTransport = simulator,
            simulator = simulator,
            settingsStore = InMemorySettingsStore(
                UserSettings(onboardingComplete = false, demoMode = demo, defaultMode = ShineMode.NORMAL),
            ),
            historyRepository = history,
            clock = { 1_735_000_000_000L },
        )
    }

    private class FakeGateway : BluetoothGateway {
        override fun isBluetoothSupported(): Boolean = true
        override fun isBluetoothEnabled(): Boolean = true
        override fun bondedDevices(): List<BondedDevice> = listOf(
            BondedDevice("HC-05", "AA:BB:CC:DD:EE:FF", true, "Paired"),
        )
    }
}
