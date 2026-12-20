package com.shinebot.app.data

import android.content.Context
import com.shinebot.app.protocol.ShineMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

data class ShineSession(
    val id: String = UUID.randomUUID().toString(),
    val mode: ShineMode,
    val seconds: Int,
    val finishedAtEpochMs: Long,
    val rating: Int? = null,
    val completed: Boolean = true,
)

interface HistoryStore {
    fun load(): List<ShineSession>
    fun save(sessions: List<ShineSession>)
}

class HistoryRepository(private val store: HistoryStore) {
    fun all(): List<ShineSession> = store.load().sortedByDescending { it.finishedAtEpochMs }

    fun add(session: ShineSession) {
        store.save(listOf(session) + store.load())
    }

    fun rate(id: String, rating: Int) {
        store.save(store.load().map { if (it.id == id) it.copy(rating = rating.coerceIn(1, 5)) else it })
    }

    fun thisWeek(zone: ZoneId = ZoneId.systemDefault(), today: LocalDate = LocalDate.now(zone)): WeekSummary {
        val start = today.minusDays(((today.dayOfWeek.value + 6) % 7).toLong())
        val end = start.plusDays(6)
        val counts = IntArray(7)
        all().filter { it.completed }.forEach { session ->
            val date = Instant.ofEpochMilli(session.finishedAtEpochMs).atZone(zone).toLocalDate()
            if (!date.isBefore(start) && !date.isAfter(end)) {
                counts[date.dayOfWeek.value - 1] += 1
            }
        }
        val formatter = DateTimeFormatter.ofPattern("d MMM")
        return WeekSummary(
            total = counts.sum(),
            countsByDay = counts.toList(),
            rangeLabel = "${start.format(formatter)} – ${end.format(formatter)}",
            todayIndex = today.dayOfWeek.value - 1,
        )
    }
}

data class WeekSummary(
    val total: Int,
    val countsByDay: List<Int>,
    val rangeLabel: String,
    val todayIndex: Int,
)

class FileHistoryStore(context: Context) : HistoryStore {
    private val file = context.filesDir.resolve("shine_history.txt")

    override fun load(): List<ShineSession> {
        if (!file.exists()) return emptyList()
        return file.readLines().mapNotNull { line ->
            val parts = line.split('|')
            if (parts.size < 6) return@mapNotNull null
            runCatching {
                ShineSession(
                    id = parts[0],
                    mode = ShineMode.valueOf(parts[1]),
                    seconds = parts[2].toInt(),
                    finishedAtEpochMs = parts[3].toLong(),
                    rating = parts[4].toIntOrNull(),
                    completed = parts[5].toBoolean(),
                )
            }.getOrNull()
        }
    }

    override fun save(sessions: List<ShineSession>) {
        file.writeText(
            sessions.joinToString("\n") { session ->
                listOf(
                    session.id,
                    session.mode.name,
                    session.seconds.toString(),
                    session.finishedAtEpochMs.toString(),
                    session.rating?.toString() ?: "",
                    session.completed.toString(),
                ).joinToString("|")
            },
        )
    }
}

class InMemoryHistoryStore(initial: List<ShineSession> = emptyList()) : HistoryStore {
    private var sessions = initial
    override fun load(): List<ShineSession> = sessions
    override fun save(sessions: List<ShineSession>) {
        this.sessions = sessions
    }
}
