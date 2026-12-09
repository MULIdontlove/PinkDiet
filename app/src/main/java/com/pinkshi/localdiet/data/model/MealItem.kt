package com.pinkshi.localdiet.data.model

import kotlinx.serialization.Serializable

@Serializable
data class MealItem(
    val foodId: Long? = null,
    val name: String,
    val grams: Double,
    val calories: Double,
    val protein: Double,
    val carbs: Double,
    val fat: Double
)
