package com.pinkshi.localdiet.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "foods", indices = [Index(value = ["name"], unique = true)])
data class Food(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val caloriesPer100g: Double,
    val proteinPer100g: Double,
    val carbsPer100g: Double,
    val fatPer100g: Double,
    val isCustom: Boolean = false,
    /**
     * 每 100g 的酒精（乙醇）克数。啤酒、红酒等酒类的热量有相当一部分来自酒精，
     * 乙醇 7 kcal/g，不属于蛋白质/碳水/脂肪任何一类，所以单独存。
     * 0 表示不含酒精。
     */
    val alcoholPer100g: Double = 0.0
)
