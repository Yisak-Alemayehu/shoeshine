package com.shinebot.app.sim

import com.google.common.truth.Truth.assertThat
import com.shinebot.app.protocol.ArduinoProtocol
import com.shinebot.app.protocol.ArduinoMessage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ShineSimulatorTest {

    @Test
    fun emitsReadyBannerAndHonoursQuickCycle() = runTest {
        val lines = mutableListOf<String>()
        val simulator = ShineSimulator(this, tickMs = 1000L)
        val job = launch { simulator.incomingLines.collect { lines += it } }
        simulator.connect(ShineSimulator.DEMO_ADDRESS, "HC-05")
        advanceTimeBy(400)
        runCurrent()
        assertThat(lines.first()).contains("READY")

        simulator.placeShoe()
        simulator.send("1")
        simulator.send("S")
        runCurrent()
        assertThat(lines.any { it.startsWith("Shining started") }).isTrue()
        assertThat(lines.any { it == "Remaining: 15s" }).isTrue()

        advanceTimeBy(15_000)
        runCurrent()
        assertThat(lines.any { ArduinoProtocol.parseLine(it).message == ArduinoMessage.Done }).isTrue()
        job.cancel()
    }

    @Test
    fun startWithoutShoeAsksToPlaceOne() = runTest {
        val lines = mutableListOf<String>()
        val simulator = ShineSimulator(this, tickMs = 1000L)
        val job = launch { simulator.incomingLines.collect { lines += it } }
        simulator.connect(ShineSimulator.DEMO_ADDRESS, "HC-05")
        advanceTimeBy(400)
        runCurrent()
        simulator.send("S")
        runCurrent()
        assertThat(lines).contains("Place a shoe on the platform first!")
        job.cancel()
    }
}
