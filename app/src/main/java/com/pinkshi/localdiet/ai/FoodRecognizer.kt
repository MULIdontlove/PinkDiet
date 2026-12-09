package com.pinkshi.localdiet.ai

import java.io.File

data class RecognizedFood(
    val name: String,
    val grams: Double,
    val calories: Double,
    val protein: Double,
    val carbs: Double,
    val fat: Double
)

interface FoodRecognizer {
    suspend fun recognize(imageFile: File, settings: AiSettings): List<RecognizedFood>
}

class FoodRecognitionException(message: String, cause: Throwable? = null) : Exception(message, cause)
