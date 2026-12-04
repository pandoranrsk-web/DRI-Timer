package com.dritimer.app.ui

object TimerInputFormatter {

    fun filterMinutes(value: String): String {
        val filtered = value.filter { it.isDigit() }.take(3)
        val num = filtered.toIntOrNull()
        return if (num != null && num > 180) "180" else filtered
    }

    fun filterSeconds(value: String): String {
        val filtered = value.filter { it.isDigit() }.take(2)
        val num = filtered.toIntOrNull() ?: 0
        return if (num > 59) "59" else filtered
    }

    fun filterInterval(value: String): String {
        val filtered = value.filter { it.isDigit() }.take(4)
        val num = filtered.toIntOrNull()
        return if (num != null && num > 999) "999" else filtered
    }

    fun adjustMinutes(currentMinutes: Int, step: Int): String {
        return (currentMinutes + step).coerceIn(0, 180).toString()
    }


    fun adjustSecondsWithMinutes(currentMinutes: Int, currentSeconds: Int, step: Int): Pair<String, String> {
        val currentTotal = (currentMinutes.coerceIn(0, 180) * 60) + currentSeconds.coerceIn(0, 59)
        val newTotal = (currentTotal + step).coerceIn(0, 180 * 60 + 59)
        val newMin = newTotal / 60
        val newSec = newTotal % 60
        return Pair(newMin.toString(), "%02d".format(newSec))
    }

    fun adjustInterval(currentInterval: Int, step: Int): String {
        return (currentInterval + step).coerceIn(1, 999).toString()
    }

    fun formatDisplayTime(totalSeconds: Int): String {
        return com.dritimer.app.model.TimeFormatter.formatDisplayTime(totalSeconds)
    }

    fun formatPresetParams(totalSeconds: Int, intervalSeconds: Int): String {
        return com.dritimer.app.model.TimeFormatter.formatPresetParams(totalSeconds, intervalSeconds)
    }
}
