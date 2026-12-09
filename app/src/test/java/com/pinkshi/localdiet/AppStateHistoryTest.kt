package com.pinkshi.localdiet

import com.pinkshi.localdiet.data.model.MealRecord
import com.pinkshi.localdiet.data.model.MealType
import com.pinkshi.localdiet.data.model.WeightRecord
import com.pinkshi.localdiet.ui.AppState
import com.pinkshi.localdiet.util.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppStateHistoryTest {

    private fun meal(
        type: MealType,
        daysAgo: Int,
        calories: Double,
        protein: Double = 0.0,
        carbs: Double = 0.0,
        fat: Double = 0.0
    ) = MealRecord(
        mealType = type,
        totalCalories = calories,
        totalProtein = protein,
        totalCarbs = carbs,
        totalFat = fat,
        imagePath = null,
        recordedAt = DateUtils.startOfDay(DateUtils.daysAgo(daysAgo)) + 12 * 3_600_000L,
        itemsJson = "[]"
    )

    @Test
    fun mealsOf_groups_records_by_calendar_day() {
        val state = AppState(
            recentMeals = listOf(
                meal(MealType.BREAKFAST, 0, 300.0),
                meal(MealType.SNACK, 0, 150.0),
                meal(MealType.DRINK, 0, 90.0),
                meal(MealType.DINNER, 1, 600.0)
            )
        )

        val today = DateUtils.startOfDay(System.currentTimeMillis())
        val yesterday = DateUtils.addDays(today, -1)

        assertEquals(3, state.mealsOf(today).size)
        assertEquals(1, state.mealsOf(yesterday).size)
        assertEquals(540.0, state.caloriesOf(today), 0.001)
        assertEquals(600.0, state.caloriesOf(yesterday), 0.001)
    }

    @Test
    fun caloriesOf_is_zero_for_a_day_without_records() {
        val state = AppState(recentMeals = listOf(meal(MealType.LUNCH, 0, 500.0)))
        val tenDaysAgo = DateUtils.daysAgo(10)
        assertEquals(0.0, state.caloriesOf(tenDaysAgo), 0.001)
        assertTrue(state.mealsOf(tenDaysAgo).isEmpty())
    }

    @Test
    fun snacks_and_drinks_are_separate_meal_types() {
        val state = AppState(
            recentMeals = listOf(
                meal(MealType.SNACK, 0, 200.0),
                meal(MealType.DRINK, 0, 120.0)
            )
        )
        val today = DateUtils.startOfDay(System.currentTimeMillis())
        val snacks = state.mealsOf(today).filter { it.mealType == MealType.SNACK }
        val drinks = state.mealsOf(today).filter { it.mealType == MealType.DRINK }

        assertEquals(1, snacks.size)
        assertEquals(1, drinks.size)
        assertEquals("零食", MealType.SNACK.label)
        assertEquals("饮料", MealType.DRINK.label)
    }

    @Test
    fun recordedDays_lists_days_with_meals_or_weights_newest_first() {
        val state = AppState(
            recentMeals = listOf(
                meal(MealType.LUNCH, 0, 500.0),
                meal(MealType.LUNCH, 2, 500.0),
                meal(MealType.LUNCH, 5, 500.0)
            ),
            weights = listOf(
                WeightRecord(weightKg = 58.5, recordedAt = DateUtils.startOfDay(DateUtils.daysAgo(1)))
            )
        )

        val days = state.recordedDays
        // 今天、昨天（仅体重）、2 天前、5 天前，共 4 个不同日期
        assertEquals(4, days.size)
        // 倒序：最新的在最前
        assertEquals(DateUtils.startOfDay(System.currentTimeMillis()), days.first())
        assertEquals(days, days.sortedDescending())
    }

    @Test
    fun weightsOf_only_returns_records_of_that_day() {
        val today = DateUtils.startOfDay(System.currentTimeMillis())
        val state = AppState(
            weights = listOf(
                WeightRecord(weightKg = 58.0, recordedAt = today + 3_600_000L),
                WeightRecord(weightKg = 59.0, recordedAt = DateUtils.addDays(today, -2))
            )
        )
        assertEquals(1, state.weightsOf(today).size)
        assertEquals(58.0, state.weightsOf(today).first().weightKg, 0.001)
    }
}
