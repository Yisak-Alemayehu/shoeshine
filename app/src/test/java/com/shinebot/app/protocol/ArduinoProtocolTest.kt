package com.shinebot.app.protocol

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ArduinoProtocolTest {

    @Test
    fun parsesReadyBanner() {
        val parsed = ArduinoProtocol.parseLine("Auto Shoe Shine Machine READY! Send ? to check sensors.")
        assertThat(parsed.message).isEqualTo(ArduinoMessage.ReadyBanner)
    }

    @Test
    fun parsesShoeDetected() {
        val parsed = ArduinoProtocol.parseLine("Shoe detected! Choose mode (A/B/C/D or 1/2/3) & press * or S.")
        assertThat(parsed.message).isEqualTo(ArduinoMessage.ShoeDetected)
    }

    @Test
    fun parsesModeSelectedVariants() {
        assertThat(ArduinoProtocol.parseLine("Mode selected: Quick (15s)").message)
            .isEqualTo(ArduinoMessage.ModeSelected(ShineMode.QUICK, 15))
        assertThat(ArduinoProtocol.parseLine("Mode selected: Normal (30s)").message)
            .isEqualTo(ArduinoMessage.ModeSelected(ShineMode.NORMAL, 30))
        assertThat(ArduinoProtocol.parseLine("Mode selected: Deep (45s)").message)
            .isEqualTo(ArduinoMessage.ModeSelected(ShineMode.DEEP, 45))
        assertThat(ArduinoProtocol.parseLine("Mode selected: Custom (60s)").message)
            .isEqualTo(ArduinoMessage.ModeSelected(ShineMode.CUSTOM, 60))
    }

    @Test
    fun parsesShiningStartedAndRemaining() {
        assertThat(ArduinoProtocol.parseLine("Shining started: Normal").message)
            .isEqualTo(ArduinoMessage.ShiningStarted("Normal"))
        assertThat(ArduinoProtocol.parseLine("Remaining: 18s").message)
            .isEqualTo(ArduinoMessage.Remaining(18))
        assertThat(ArduinoProtocol.parseLine("Remaining: 1s").message)
            .isEqualTo(ArduinoMessage.Remaining(1))
    }

    @Test
    fun parsesStopDoneAndGuards() {
        assertThat(ArduinoProtocol.parseLine("STOPPED: Shoe lifted!").message)
            .isEqualTo(ArduinoMessage.Stopped("Shoe lifted!"))
        assertThat(ArduinoProtocol.parseLine("STOPPED: Stopped from phone").message)
            .isEqualTo(ArduinoMessage.Stopped("Stopped from phone"))
        assertThat(ArduinoProtocol.parseLine("STOPPED: User pressed #").message)
            .isEqualTo(ArduinoMessage.Stopped("User pressed #"))
        assertThat(ArduinoProtocol.parseLine("DONE! Remove your shoe.").message)
            .isEqualTo(ArduinoMessage.Done)
        assertThat(ArduinoProtocol.parseLine("Place a shoe on the platform first!").message)
            .isEqualTo(ArduinoMessage.PlaceShoeFirst)
        assertThat(ArduinoProtocol.parseLine("Shoe removed. Back to IDLE.").message)
            .isEqualTo(ArduinoMessage.ShoeRemovedIdle)
    }

    @Test
    fun parsesStatusLine() {
        val message = ArduinoProtocol.parseLine(
            "Status: SHINING | Mode: Normal | Switch: PRESSED | Dist: 8cm",
        ).message as ArduinoMessage.Status
        assertThat(message.state).isEqualTo(MachineState.SHINING)
        assertThat(message.mode).isEqualTo(ShineMode.NORMAL)
        assertThat(message.limitSwitch).isEqualTo(LimitSwitch.PRESSED)
        assertThat(message.distanceCm).isEqualTo(8)
    }

    @Test
    fun parsesIdleStatus() {
        val message = ArduinoProtocol.parseLine(
            "Status: IDLE | Mode: None | Switch: OPEN | Dist: 42cm",
        ).message as ArduinoMessage.Status
        assertThat(message.state).isEqualTo(MachineState.IDLE)
        assertThat(message.limitSwitch).isEqualTo(LimitSwitch.OPEN)
        assertThat(message.distanceCm).isEqualTo(42)
    }

    @Test
    fun ignoresCarriageReturnAndWhitespace() {
        val parsed = ArduinoProtocol.parseLine("  Remaining: 12s\r")
        assertThat(parsed.message).isEqualTo(ArduinoMessage.Remaining(12))
    }

    @Test
    fun unknownLinesStayUnknown() {
        val parsed = ArduinoProtocol.parseLine("debug: motor pwm 180")
        assertThat(parsed.message).isInstanceOf(ArduinoMessage.Unknown::class.java)
    }

    @Test
    fun splitsBufferedSerialChunks() {
        val (lines, rest) = ArduinoProtocol.splitIncoming("Remaining: 9s\nRemaining: 8s\nRem")
        assertThat(lines).containsExactly("Remaining: 9s", "Remaining: 8s").inOrder()
        assertThat(rest).isEqualTo("Rem")
    }

    @Test
    fun commandBytesMatchProtocol() {
        assertThat(ArduinoCommands.QUICK).isEqualTo("1")
        assertThat(ArduinoCommands.NORMAL).isEqualTo("2")
        assertThat(ArduinoCommands.DEEP).isEqualTo("3")
        assertThat(ArduinoCommands.START).isEqualTo("S")
        assertThat(ArduinoCommands.STOP).isEqualTo("X")
        assertThat(ArduinoCommands.STATUS).isEqualTo("?")
        assertThat(ArduinoCommands.forMode(ShineMode.QUICK)).isEqualTo("1")
        assertThat(ArduinoCommands.forMode(ShineMode.CUSTOM)).isNull()
    }
}
