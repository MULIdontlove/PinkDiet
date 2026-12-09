package com.pinkshi.localdiet.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.pinkshi.localdiet.data.model.MealRecord
import kotlinx.coroutines.flow.Flow

@Dao
interface MealRecordDao {
    @Query("SELECT * FROM meal_records WHERE recordedAt BETWEEN :start AND :end ORDER BY recordedAt DESC")
    fun observeMealsBetween(start: Long, end: Long): Flow<List<MealRecord>>

    @Query("SELECT * FROM meal_records WHERE recordedAt BETWEEN :start AND :end ORDER BY recordedAt ASC")
    suspend fun mealsBetween(start: Long, end: Long): List<MealRecord>

    @Query("SELECT * FROM meal_records ORDER BY recordedAt DESC LIMIT 100")
    fun observeRecentMeals(): Flow<List<MealRecord>>

    /** 最近 N 天的全部记录，用于历史回顾与统计。 */
    @Query("SELECT * FROM meal_records WHERE recordedAt >= :from ORDER BY recordedAt DESC")
    fun observeMealsSince(from: Long): Flow<List<MealRecord>>

    @Query("SELECT * FROM meal_records WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): MealRecord?

    @Query("SELECT MIN(recordedAt) FROM meal_records")
    suspend fun earliestRecordedAt(): Long?

    @Insert
    suspend fun insert(record: MealRecord): Long

    @Update
    suspend fun update(record: MealRecord)

    @Delete
    suspend fun delete(record: MealRecord)

    @Query("DELETE FROM meal_records WHERE id = :id")
    suspend fun deleteById(id: Long)
}
