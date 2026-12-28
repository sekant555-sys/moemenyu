package ru.moemenyu.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.moemenyu.app.domain.CookingSteps
import ru.moemenyu.app.domain.StepTimer

class CookingStepsTest {

    @Test
    fun parsesMinutesRangesHoursAndSeconds() {
        assertEquals(listOf(StepTimer("15 мин", 15 * 60)), CookingSteps.timers("Варите на маленьком огне 15 минут под крышкой."))
        assertEquals(listOf(StepTimer("8 мин", 8 * 60)), CookingSteps.timers("Запекайте 7–8 минут при 200 °C."))
        assertEquals(listOf(StepTimer("40 сек", 40)), CookingSteps.timers("Взбейте до однородности 30–40 секунд."))
        assertEquals(listOf(StepTimer("1 ч", 3600)), CookingSteps.timers("Тушите 1 час под крышкой."))
    }

    @Test
    fun parsesSeveralTimersAndDeduplicates() {
        val timers = CookingSteps.timers("Варите 6–7 минут на плите или 3 минуты в микроволновке.")
        assertEquals(listOf(StepTimer("7 мин", 7 * 60), StepTimer("3 мин", 3 * 60)), timers)
        assertEquals(listOf(StepTimer("5 мин", 300)), CookingSteps.timers("Дайте постоять 5 минут, затем ещё 5 минут."))
    }

    @Test
    fun ignoresTemperatureAndStepsWithoutTime() {
        assertTrue(CookingSteps.timers("Разогрейте духовку до 180 °C.").isEmpty())
        assertTrue(CookingSteps.timers("Намажьте хлеб сливочным маслом.").isEmpty())
        assertTrue(CookingSteps.timers("").isEmpty())
    }
}
