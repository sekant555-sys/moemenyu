package ru.moemenyu.app.domain

/** A timer suggestion extracted from a recipe step's text. */
data class StepTimer(val label: String, val seconds: Int)

/** Pure parser of time mentions ("15 минут", "7–8 минут", "30–40 секунд", "1 час") in recipe steps. */
object CookingSteps {
    private val TIMER_RE = Regex(
        """(\d+)\s*(?:[–—-]\s*(\d+))?\s*(минут[а-яё]*|мин[а-яё]*|ч(?:ас[а-яё]*)?|секунд[а-яё]*|сек[а-яё]*)(?![а-яё])""",
        RegexOption.IGNORE_CASE,
    )

    fun timers(step: String): List<StepTimer> {
        if (step.isBlank()) return emptyList()
        val result = LinkedHashMap<Int, StepTimer>()
        for (match in TIMER_RE.findAll(step)) {
            val upper = (match.groupValues[2].takeIf { it.isNotEmpty() } ?: match.groupValues[1]).toIntOrNull() ?: continue
            val unit = match.groupValues[3].lowercase()
            val multiplier = when {
                unit.startsWith("мин") -> 60
                unit.startsWith("ч") -> 3600
                unit.startsWith("сек") -> 1
                else -> continue
            }
            val seconds = upper * multiplier
            if (seconds <= 0) continue
            result.putIfAbsent(seconds, StepTimer(formatLabel(seconds), seconds))
        }
        return result.values.toList()
    }

    private fun formatLabel(seconds: Int): String = when {
        seconds >= 3600 && seconds % 3600 == 0 -> "${seconds / 3600} ч"
        seconds % 60 == 0 -> "${seconds / 60} мин"
        else -> "$seconds сек"
    }
}
