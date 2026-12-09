package com.pinkshi.localdiet.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import com.pinkshi.localdiet.data.model.MealRecord
import kotlinx.coroutines.flow.Flow

@Dao
interface MealRecordDao {
    @Query("SELECT * FROM meal_records WHERE recordedAt BETWEEN :start AND :end ORDER BY recordedAt DESC")
    fun observeMealsBetween(start: Long, end: Long): Flow<List<MealRecord>>

    @Query("SELECT * FROM meal_records ORDER BY recordedAt DESC LIMIT 100")
    fun observeRecentMeals(): Flow<List<MealRecord>>

    @Insert
    suspend fun insert(record: MealRecord): Long

    @Delete
    suspend fun delete(record: MealRecord)
}
