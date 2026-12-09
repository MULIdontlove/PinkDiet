package com.pinkshi.localdiet.data.model

data class NutritionPlan(
    val bmr: Double,
    val tdee: Double,
    val targetCalories: Double,
    val proteinTarget: Double,
    val breakfastCalories: Double,
    val lunchCalories: Double,
    val dinnerCalories: Double,
    /** 零食 + 饮料合计的每日建议额度（原「加餐」10%）。 */
    val snackCalories: Double,
    val isSafeDeficit: Boolean
) {
    /** 零食额度：占加餐额度的 60%。 */
    val snackOnlyCalories: Double get() = snackCalories * 0.6

    /** 饮料额度：占加餐额度的 40%。 */
    val drinkCalories: Double get() = snackCalories * 0.4
}
