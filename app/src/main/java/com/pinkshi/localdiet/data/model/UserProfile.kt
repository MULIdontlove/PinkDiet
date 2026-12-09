package com.pinkshi.localdiet.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey val id: Int = 1,
    val age: Int,
    val gender: Gender,
    val heightCm: Double,
    val currentWeightKg: Double,
    val targetWeightKg: Double,
    val activityLevel: ActivityLevel,
    val dislikes: String
)

enum class Gender { FEMALE, MALE }

enum class ActivityLevel(val label: String, val factor: Double) {
    SEDENTARY("久坐少动", 1.2),
    LIGHT("轻度活动", 1.375),
    MODERATE("中度活动", 1.55),
    HIGH("高强度活动", 1.725)
}
