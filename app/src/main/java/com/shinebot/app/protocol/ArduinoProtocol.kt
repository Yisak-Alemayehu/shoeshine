package com.shinebot.app.protocol

/**
 * Classic Bluetooth SPP protocol for the ShineBot Arduino Uno + HC-05/HC-06.
 *
 * App → Arduino (single ASCII characters, 9600 baud on the module UART):
 *   1  Quick (15s)
 *   2  Normal (30s)
 *   3  Deep (45s)
 *   S  Start shining
 *   X  Emergency stop
 *   ?  Request status + live sensor readings
 *
 * Arduino → App: newline-delimited text parsed by [ArduinoProtocol.parseLine].
 */
object ArduinoCommands {
    const val QUICK = "1"
    const val NORMAL = "2"
    const val DEEP = "3"
    const val START = "S"
    const val STOP = "X"
    const val STATUS = "?"

    fun forMode(mode: ShineMode): String? = when (mode) {
        ShineMode.QUICK -> QUICK
        ShineMode.NORMAL -> NORMAL
        ShineMode.DEEP -> DEEP
        ShineMode.CUSTOM, ShineMode.NONE -> null
    }
}

enum class ShineMode(val label: String, val defaultSeconds: Int?) {
    NONE("None", null),
    QUICK("Quick", 15),
    NORMAL("Normal", 30),
    DEEP("Deep", 45),
    CUSTOM("Custom", null);

    companion object {
        fun fromLabel(raw: String): ShineMode {
            val token = raw.trim().substringBefore('(').trim()
            return entries.firstOrNull { it.label.equals(token, ignoreCase = true) }
                ?: when (token.lowercase()) {
                    "1", "a" -> QUICK
                    "2", "b" -> NORMAL
                    "3", "c" -> DEEP
                    "4", "d" -> CUSTOM
                    else -> NONE
                }
        }
    }
}

enum class MachineState {
    UNKNOWN,
    IDLE,
    READY,
    SHINING,
    STOPPED,
    DONE,
}

enum class LimitSwitch {
    UNKNOWN,
    PRESSED,
    OPEN,
}

sealed class ArduinoMessage {
    data class Raw(val line: String) : ArduinoMessage()

    data object ReadyBanner : ArduinoMessage()
    data object ShoeDetected : ArduinoMessage()
    data class ModeSelected(val mode: ShineMode, val seconds: Int?) : ArduinoMessage()
    data class ShiningStarted(val modeLabel: String) : ArduinoMessage()
    data class Remaining(val seconds: Int) : ArduinoMessage()
    data class Stopped(val reason: String) : ArduinoMessage()
    data object Done : ArduinoMessage()
    data object PlaceShoeFirst : ArduinoMessage()
    data object ShoeRemovedIdle : ArduinoMessage()
    data class Status(
        val state: MachineState,
        val mode: ShineMode,
        val limitSwitch: LimitSwitch,
        val distanceCm: Int?,
        val raw: String,
    ) : ArduinoMessage()

    data class Unknown(val line: String) : ArduinoMessage()
}

data class ParsedLine(
    val raw: String,
    val message: ArduinoMessage,
)

object ArduinoProtocol {
    private val remainingRegex = Regex("""^Remaining:\s*(\d+)\s*s$""", RegexOption.IGNORE_CASE)
    private val modeRegex = Regex(
        """^Mode selected:\s*(Quick|Normal|Deep|Custom)\s*(?:\((\d+)\s*s\))?$""",
        RegexOption.IGNORE_CASE,
    )
    private val startedRegex = Regex("""^Shining started:\s*(.+)$""", RegexOption.IGNORE_CASE)
    private val stoppedRegex = Regex("""^STOPPED:\s*(.+)$""", RegexOption.IGNORE_CASE)
    private val statusRegex = Regex(
        """^Status:\s*(IDLE|READY|SHINING)\s*\|\s*Mode:\s*([^|]+)\|\s*Switch:\s*(PRESSED|OPEN)\s*\|\s*Dist:\s*(\d+)\s*cm$""",
        RegexOption.IGNORE_CASE,
    )

    fun parseLine(rawLine: String): ParsedLine {
        val line = rawLine.trim().trimEnd('\r')
        if (line.isEmpty()) {
            return ParsedLine(rawLine, ArduinoMessage.Unknown(line))
        }

        val message = when {
            line.equals("Auto Shoe Shine Machine READY! Send ? to check sensors.", ignoreCase = true) ||
                line.startsWith("Auto Shoe Shine Machine READY", ignoreCase = true) ->
                ArduinoMessage.ReadyBanner

            line.startsWith("Shoe detected", ignoreCase = true) ->
                ArduinoMessage.ShoeDetected

            modeRegex.matches(line) -> {
                val match = modeRegex.matchEntire(line)!!
                val mode = ShineMode.fromLabel(match.groupValues[1])
                val seconds = match.groupValues[2].toIntOrNull() ?: mode.defaultSeconds
                ArduinoMessage.ModeSelected(mode, seconds)
            }

            startedRegex.matches(line) ->
                ArduinoMessage.ShiningStarted(startedRegex.matchEntire(line)!!.groupValues[1].trim())

            remainingRegex.matches(line) ->
                ArduinoMessage.Remaining(remainingRegex.matchEntire(line)!!.groupValues[1].toInt())

            stoppedRegex.matches(line) ->
                ArduinoMessage.Stopped(stoppedRegex.matchEntire(line)!!.groupValues[1].trim())

            line.startsWith("DONE", ignoreCase = true) ->
                ArduinoMessage.Done

            line.startsWith("Place a shoe", ignoreCase = true) ->
                ArduinoMessage.PlaceShoeFirst

            line.startsWith("Shoe removed", ignoreCase = true) ->
                ArduinoMessage.ShoeRemovedIdle

            line.startsWith("Status:", ignoreCase = true) ->
                parseStatus(line)

            else -> ArduinoMessage.Unknown(line)
        }
        return ParsedLine(line, message)
    }

    fun parseStatus(line: String): ArduinoMessage {
        val match = statusRegex.matchEntire(line.trim())
        if (match != null) {
            val state = when (match.groupValues[1].uppercase()) {
                "IDLE" -> MachineState.IDLE
                "READY" -> MachineState.READY
                "SHINING" -> MachineState.SHINING
                else -> MachineState.UNKNOWN
            }
            val mode = ShineMode.fromLabel(match.groupValues[2])
            val limit = when (match.groupValues[3].uppercase()) {
                "PRESSED" -> LimitSwitch.PRESSED
                "OPEN" -> LimitSwitch.OPEN
                else -> LimitSwitch.UNKNOWN
            }
            val dist = match.groupValues[4].toIntOrNull()
            return ArduinoMessage.Status(state, mode, limit, dist, line)
        }

        // Tolerate slightly different spacing while still extracting fields.
        val state = when {
            line.contains("SHINING", ignoreCase = true) -> MachineState.SHINING
            line.contains("READY", ignoreCase = true) -> MachineState.READY
            line.contains("IDLE", ignoreCase = true) -> MachineState.IDLE
            else -> MachineState.UNKNOWN
        }
        val mode = ShineMode.entries.firstOrNull {
            it != ShineMode.NONE && line.contains(it.label, ignoreCase = true)
        } ?: ShineMode.NONE
        val limit = when {
            line.contains("PRESSED", ignoreCase = true) -> LimitSwitch.PRESSED
            line.contains("OPEN", ignoreCase = true) -> LimitSwitch.OPEN
            else -> LimitSwitch.UNKNOWN
        }
        val dist = Regex("""Dist:\s*(\d+)""", RegexOption.IGNORE_CASE)
            .find(line)?.groupValues?.get(1)?.toIntOrNull()
        return ArduinoMessage.Status(state, mode, limit, dist, line)
    }

    fun splitIncoming(buffer: String): Pair<List<String>, String> {
        val normalized = buffer.replace("\r\n", "\n").replace('\r', '\n')
        val parts = normalized.split('\n')
        return if (normalized.endsWith('\n')) {
            parts.filter { it.isNotBlank() } to ""
        } else {
            val complete = parts.dropLast(1).filter { it.isNotBlank() }
            complete to (parts.lastOrNull() ?: "")
        }
    }
}

fun ShineMode.secondsOr(customSeconds: Int): Int = defaultSeconds ?: customSeconds
