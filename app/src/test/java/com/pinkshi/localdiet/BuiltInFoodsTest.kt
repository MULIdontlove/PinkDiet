package com.pinkshi.localdiet

import com.pinkshi.localdiet.data.seed.BuiltInFoods
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BuiltInFoodsTest {
    @Test
    fun contains_at_least_30_unique_common_foods() {
        assertTrue(BuiltInFoods.foods.size >= 30)
        assertEquals(BuiltInFoods.foods.size, BuiltInFoods.foods.map { it.name }.toSet().size)
    }

    @Test
    fun nutrition_values_are_non_negative_and_calories_match_macros_approximately() {
        BuiltInFoods.foods.forEach { food ->
            assertTrue(food.caloriesPer100g >= 0)
            assertTrue(food.proteinPer100g >= 0)
            assertTrue(food.carbsPer100g >= 0)
            assertTrue(food.fatPer100g >= 0)
            val macroCalories = food.proteinPer100g * 4 + food.carbsPer100g * 4 + food.fatPer100g * 9
            assertTrue(food.caloriesPer100g in macroCalories * 0.8..macroCalories * 1.2)
        }
    }
}
