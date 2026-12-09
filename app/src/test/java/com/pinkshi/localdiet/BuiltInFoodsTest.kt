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
            assertTrue(food.name, food.caloriesPer100g >= 0)
            assertTrue(food.name, food.proteinPer100g >= 0)
            assertTrue(food.name, food.carbsPer100g >= 0)
            assertTrue(food.name, food.fatPer100g >= 0)
            assertTrue(food.name, food.alcoholPer100g >= 0)
            // 乙醇 7 kcal/g：酒类热量有相当一部分来自酒精，不属于三大营养素
            val macroCalories = food.proteinPer100g * 4 +
                food.carbsPer100g * 4 +
                food.fatPer100g * 9 +
                food.alcoholPer100g * 7
            assertTrue(
                "${food.name}: ${food.caloriesPer100g} kcal 与营养素折算 ${macroCalories} kcal 偏差过大",
                food.caloriesPer100g in macroCalories * 0.8..macroCalories * 1.2
            )
        }
    }

    @Test
    fun snacks_and_drinks_are_covered() {
        val names = BuiltInFoods.foods.map { it.name }
        // 零食
        listOf("薯片", "蛋糕（奶油）", "冰淇淋", "牛肉干").forEach {
            assertTrue("缺少零食：$it", names.contains(it))
        }
        // 饮料
        listOf("珍珠奶茶（全糖）", "可乐（含糖）", "拿铁（全脂）", "无糖茶").forEach {
            assertTrue("缺少饮料：$it", names.contains(it))
        }
        // 酒精饮料必须填 alcoholPer100g，否则热量对不上
        listOf("啤酒", "红酒").forEach { name ->
            val food = BuiltInFoods.foods.first { it.name == name }
            assertTrue("$name 缺少酒精数据", food.alcoholPer100g > 0)
        }
    }
}
