package com.pinkshi.localdiet.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.pinkshi.localdiet.data.model.Food
import com.pinkshi.localdiet.data.model.MealRecord
import com.pinkshi.localdiet.data.model.UserProfile
import com.pinkshi.localdiet.data.model.WeightRecord

@Database(
    entities = [UserProfile::class, Food::class, MealRecord::class, WeightRecord::class],
    version = 2,
    exportSchema = false
)
abstract class PinkDietDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun foodDao(): FoodDao
    abstract fun mealRecordDao(): MealRecordDao
    abstract fun weightRecordDao(): WeightRecordDao

    companion object {
        /**
         * v1 → v2：foods 表新增 alcoholPer100g（酒类热量来自乙醇，不属于三大营养素）。
         * 已有数据全部保留，新列默认 0。
         */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE foods ADD COLUMN alcoholPer100g REAL NOT NULL DEFAULT 0")
            }
        }

        @Volatile
        private var instance: PinkDietDatabase? = null

        fun get(context: Context): PinkDietDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                PinkDietDatabase::class.java,
                "pink_diet.db"
            )
                .addMigrations(MIGRATION_1_2)
                .build()
                .also { instance = it }
        }
    }
}
