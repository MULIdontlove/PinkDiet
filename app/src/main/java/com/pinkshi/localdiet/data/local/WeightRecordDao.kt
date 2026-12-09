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

    @Insert
    suspend fun insert(record: WeightRecord): Long
}
