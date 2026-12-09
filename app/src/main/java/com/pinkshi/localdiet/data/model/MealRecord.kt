package com.pinkshi.localdiet.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "meal_records")
data class MealRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mealType: MealType,
    val totalCalories: Double,
    val totalProtein: Double,
    val totalCarbs: Double,
    val totalFat: Double,
    val imagePath: String?,
    val recordedAt: Long,
    val itemsJson: String
)

/**
 * 记录类型。Room 按枚举名存库，新增值不影响已有数据。
 * 顺序即界面展示顺序，也用于「三餐 + 零食 + 饮料」的默认排序。
 */
enum class MealType(val label: String) {
    BREAKFAST("早餐"),
    LUNCH("午餐"),
    DINNER("晚餐"),
    SNACK("零食"),
    DRINK("饮料")
}
