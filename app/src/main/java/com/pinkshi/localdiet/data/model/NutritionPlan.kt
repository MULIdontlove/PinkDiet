package com.pinkshi.localdiet.data.model

data class NutritionPlan(
    val bmr: Double,
    val tdee: Double,
    val targetCalories: Double,
    val proteinTarget: Double,
    val breakfastCalories: Double,
    val lunchCalories: Double,
    val dinnerCalories: Double,
    val snackCalories: Double,
    val isSafeDeficit: Boolean
)
