package com.pinkshi.localdiet.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.pinkshi.localdiet.data.model.Food
import com.pinkshi.localdiet.data.model.MealRecord
import com.pinkshi.localdiet.data.model.UserProfile
import com.pinkshi.localdiet.data.model.WeightRecord

@Database(
    entities = [UserProfile::class, Food::class, MealRecord::class, WeightRecord::class],
    version = 1,
    exportSchema = false
)
abstract class PinkDietDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun foodDao(): FoodDao
    abstract fun mealRecordDao(): MealRecordDao
    abstract fun weightRecordDao(): WeightRecordDao

    companion object {
        @Volatile
        private var instance: PinkDietDatabase? = null

        fun get(context: Context): PinkDietDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                PinkDietDatabase::class.java,
                "pink_diet.db"
            ).build().also { instance = it }
        }
    }
}
