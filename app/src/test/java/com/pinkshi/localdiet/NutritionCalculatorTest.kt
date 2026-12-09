package com.pinkshi.localdiet

import com.pinkshi.localdiet.data.model.ActivityLevel
import com.pinkshi.localdiet.data.model.Gender
import com.pinkshi.localdiet.data.model.UserProfile
import com.pinkshi.localdiet.util.NutritionCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NutritionCalculatorTest {
    private fun profile(
        gender: Gender = Gender.FEMALE,
        weight: Double = 60.0,
        target: Double = 55.0,
        height: Double = 165.0,
        age: Int = 28
    ) = UserProfile(
        age = age,
        gender = gender,
        heightCm = height,
        currentWeightKg = weight,
        targetWeightKg = target,
        activityLevel = ActivityLevel.LIGHT,
        dislikes = ""
    )

    @Test
    fun mifflinStJeor_and_tdee_are_calculated() {
        val plan = NutritionCalculator.calculate(profile())
        assertEquals(1330.25, plan.bmr, 0.01)
        assertEquals(1829.09375, plan.tdee, 0.01)
        assertTrue(plan.targetCalories < plan.tdee)
        assertTrue(plan.targetCalories >= plan.bmr)
    }

    @Test
    fun underweight_user_does_not_get_deficit() {
        val plan = NutritionCalculator.calculate(profile(weight = 48.0, target = 45.0))
        assertEquals(plan.tdee, plan.targetCalories, 0.01)
        assertTrue(!plan.isSafeDeficit)
    }

    @Test
    fun female_target_never_below_1200() {
        val plan = NutritionCalculator.calculate(profile(weight = 45.0, target = 40.0, height = 155.0, age = 45))
        assertTrue(plan.targetCalories >= 1200.0)
    }

    @Test
    fun meal_ratios_add_to_target() {
        val plan = NutritionCalculator.calculate(profile())
        val sum = plan.breakfastCalories + plan.lunchCalories + plan.dinnerCalories + plan.snackCalories
        assertEquals(plan.targetCalories, sum, 0.01)
    }
}
