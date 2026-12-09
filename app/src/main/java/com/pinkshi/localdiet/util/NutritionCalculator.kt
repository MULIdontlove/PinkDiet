package com.pinkshi.localdiet.util

import com.pinkshi.localdiet.data.model.ActivityLevel
import com.pinkshi.localdiet.data.model.Gender
import com.pinkshi.localdiet.data.model.NutritionPlan
import com.pinkshi.localdiet.data.model.UserProfile
import kotlin.math.roundToInt

object NutritionCalculator {
    fun calculate(profile: UserProfile): NutritionPlan {
        val genderOffset = when (profile.gender) {
            Gender.MALE -> 5.0
            Gender.FEMALE -> -161.0
        }
        val bmr = 10 * profile.currentWeightKg + 6.25 * profile.heightCm - 5 * profile.age + genderOffset
        val tdee = bmr * profile.activityLevel.factor
        val bmi = profile.currentWeightKg / ((profile.heightCm / 100) * (profile.heightCm / 100))
        val needsLoss = profile.currentWeightKg > profile.targetWeightKg
        val safeDeficit = needsLoss && bmi >= 18.5
        val mildTarget = tdee * 0.85
        val femaleFloor = if (profile.gender == Gender.FEMALE) 1200.0 else bmr
        val calorieFloor = maxOf(bmr, femaleFloor)
        val targetCalories = if (safeDeficit) maxOf(mildTarget, calorieFloor) else tdee
        val proteinFactor = if (profile.activityLevel == ActivityLevel.HIGH) 1.6 else 1.2
        val proteinTarget = profile.currentWeightKg * proteinFactor
        return NutritionPlan(
            bmr = bmr,
            tdee = tdee,
            targetCalories = targetCalories,
            proteinTarget = proteinTarget,
            breakfastCalories = targetCalories * 0.25,
            lunchCalories = targetCalories * 0.35,
            dinnerCalories = targetCalories * 0.30,
            snackCalories = targetCalories * 0.10,
            isSafeDeficit = safeDeficit
        )
    }

    fun stageProgress(current: Double, start: Double, target: Double): Float {
        if (current == target) return 1f
        val total = start - target
        if (total == 0.0) return 0f
        return ((start - current) / total).toFloat().coerceIn(0f, 1f)
    }

    fun rounded(value: Double): Int = value.roundToInt()
}
