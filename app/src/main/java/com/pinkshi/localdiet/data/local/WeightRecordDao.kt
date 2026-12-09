package com.pinkshi.localdiet.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.pinkshi.localdiet.data.model.WeightRecord
import kotlinx.coroutines.flow.Flow

@Dao
interface WeightRecordDao {
    @Query("SELECT * FROM weight_records ORDER BY recordedAt DESC")
    fun observeWeights(): Flow<List<WeightRecord>>

    @Query("SELECT * FROM weight_records ORDER BY recordedAt DESC LIMIT 1")
    fun observeLatestWeight(): Flow<WeightRecord?>

    @Query("SELECT * FROM weight_records WHERE recordedAt BETWEEN :start AND :end ORDER BY recordedAt ASC")
    fun observeWeightsBetween(start: Long, end: Long): Flow<List<WeightRecord>>

    @Query("SELECT * FROM weight_records WHERE recordedAt BETWEEN :start AND :end ORDER BY recordedAt ASC")
    suspend fun weightsBetween(start: Long, end: Long): List<WeightRecord>

    @Query("SELECT * FROM weight_records WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): WeightRecord?

    @Insert
    suspend fun insert(record: WeightRecord): Long

    /** 撤销删除时用 REPLACE 把原记录（含 id）原样插回。 */
    @Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
    suspend fun restore(record: WeightRecord)

    @Query("DELETE FROM weight_records WHERE id = :id")
    suspend fun deleteById(id: Long)
}
