package com.dongyaowei.cardlibrary.domain

object PlayTimeParser {
    private val number = """(\d+(?:\.\d+)?)"""
    private val weekRegex = Regex("$number\\s*(?:周|週|星期|weeks?|w)", RegexOption.IGNORE_CASE)
    private val dayRegex = Regex("$number\\s*(?:日|天|days?|d)", RegexOption.IGNORE_CASE)
    private val hourRegex = Regex(
        "$number\\s*(?:小时|小時|时|時|hours?|hrs?|h)",
        RegexOption.IGNORE_CASE,
    )
    private val minuteRegex = Regex(
        "$number\\s*(?:分钟|分鐘|分|minutes?|mins?|m)",
        RegexOption.IGNORE_CASE,
    )

    fun toHours(raw: String): Double? {
        if (raw.isBlank()) return null
        val weeks = sum(raw, weekRegex)
        val days = sum(raw, dayRegex)
        val hours = sum(raw, hourRegex)
        val minutes = sum(raw, minuteRegex)
        if (weeks == 0.0 && days == 0.0 && hours == 0.0 && minutes == 0.0) return null
        return weeks * 168.0 + days * 24.0 + hours + minutes / 60.0
    }

    fun parseGames(raw: String): Int? =
        raw.replace(",", "").trim().toIntOrNull()

    private fun sum(raw: String, regex: Regex): Double =
        regex.findAll(raw).sumOf { it.groupValues[1].toDouble() }
}
