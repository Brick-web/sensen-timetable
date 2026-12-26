package ren.hieu.sensenapp.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class Countdown(val name: String, val date: LocalDate) {
    fun remaining(today: LocalDate): String {
        val days = ChronoUnit.DAYS.between(today, date)
        return when {
            days > 0 -> "还有 $days 天"
            days == 0L -> "就是今天"
            else -> "已过 ${-days} 天"
        }
    }
    fun encode() = "$date|${name.trim()}"

    companion object {
        fun decode(raw: String): Countdown? = runCatching {
            val name = raw.substringAfter('|', "").trim()
            require(name.isNotBlank())
            Countdown(name, LocalDate.parse(raw.substringBefore('|')))
        }.getOrNull()

        fun upcoming(events: List<Countdown>, today: LocalDate): List<Countdown> =
            events.sortedBy { it.date }.filter { it.date >= today }
    }
}
