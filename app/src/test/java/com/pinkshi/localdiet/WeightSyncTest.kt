package com.pinkshi.localdiet

import com.pinkshi.localdiet.data.model.WeightRecord
import com.pinkshi.localdiet.data.repository.WeightSync
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeightSyncTest {

    private fun w(kg: Double, at: Long) = WeightRecord(weightKg = kg, recordedAt = at)

    @Test
    fun deleting_latest_weight_falls_back_to_previous() {
        val older = w(58.5, 1000L)
        val newer = w(57.5, 2000L)
        // 删掉 newer 后只剩 older
        assertEquals(58.5, WeightSync.currentAfterDelete(listOf(older), 57.5), 0.001)
    }

    @Test
    fun deleting_when_multiple_remain_picks_the_latest() {
        val records = listOf(w(59.0, 1000L), w(58.5, 2000L), w(58.0, 3000L))
        assertEquals(58.0, WeightSync.currentAfterDelete(records, 58.0), 0.001)
    }

    @Test
    fun deleting_the_only_weight_keeps_the_fallback_unchanged() {
        assertEquals(60.0, WeightSync.currentAfterDelete(emptyList(), 60.0), 0.001)
    }

    @Test
    fun adding_a_new_latest_weight_should_sync() {
        val existing = listOf(w(58.5, 1000L), w(58.0, 2000L))
        assertTrue(WeightSync.shouldSyncOnAdd(existing, 3000L))
    }

    @Test
    fun backfilling_an_old_weight_should_not_sync() {
        val existing = listOf(w(58.5, 1000L), w(58.0, 2000L))
        assertFalse(WeightSync.shouldSyncOnAdd(existing, 500L))
    }

    @Test
    fun adding_when_empty_should_sync() {
        assertTrue(WeightSync.shouldSyncOnAdd(emptyList(), System.currentTimeMillis()))
    }
}
