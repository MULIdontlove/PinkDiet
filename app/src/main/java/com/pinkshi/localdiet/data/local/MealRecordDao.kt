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

    /** 所有记录引用的图片路径，用于启动时清理孤儿文件。 */
    @Query("SELECT imagePath FROM meal_records WHERE imagePath IS NOT NULL")
    suspend fun allImagePaths(): List<String>

    /** 全量记录流：历史页需要不限天数地翻看任意日期。个人应用数据量小，全量读取无性能问题。 */
    @Query("SELECT * FROM meal_records ORDER BY recordedAt DESC")
    fun observeAllMeals(): Flow<List<MealRecord>>

    @Insert
    suspend fun insert(record: MealRecord): Long

    /** 撤销删除时用 REPLACE 把原记录（含 id）原样插回。 */
    @Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
    suspend fun restore(record: MealRecord)

    @Update
    suspend fun update(record: MealRecord)

    @Delete
    suspend fun delete(record: MealRecord)

    @Query("DELETE FROM meal_records WHERE id = :id")
    suspend fun deleteById(id: Long)
}
