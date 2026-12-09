package com.pinkshi.localdiet

import com.pinkshi.localdiet.util.DateUtils
import com.pinkshi.localdiet.util.resolveRecordedAt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordTimeResolverTest {

    @Test
    fun editing_without_date_change_keeps_exact_original_timestamp() {
        // 核心回归：编辑一条旧记录、不动日期，时分秒必须原样保留
        val original = DateUtils.startOfDay(DateUtils.daysAgo(3)) + 12 * 3_600_000L + 30 * 60_000L
        val now = System.currentTimeMillis()
        val selectedDay = DateUtils.startOfDay(original)

        val result = resolveRecordedAt(original, dateChanged = false, selectedDay, now)

        assertEquals("编辑不动日期时时间绝不能漂移", original, result)
    }

    @Test
    fun editing_today_without_date_change_keeps_original() {
        val original = DateUtils.startOfDay(System.currentTimeMillis()) + 8 * 3_600_000L
        val now = System.currentTimeMillis()
        val result = resolveRecordedAt(original, dateChanged = false, DateUtils.startOfDay(original), now)
        assertEquals(original, result)
    }

    @Test
    fun editing_with_date_change_uses_current_time_for_today() {
        val original = DateUtils.startOfDay(DateUtils.daysAgo(3)) + 12 * 3_600_000L
        val now = System.currentTimeMillis()
        val today = DateUtils.startOfDay(now)

        val result = resolveRecordedAt(original, dateChanged = true, today, now)

        assertEquals(now, result)
    }

    @Test
    fun editing_with_date_change_to_past_keeps_current_clock_time() {
        val original = DateUtils.startOfDay(DateUtils.daysAgo(3)) + 12 * 3_600_000L
        val now = System.currentTimeMillis()
        val targetDay = DateUtils.startOfDay(DateUtils.daysAgo(5))

        val result = resolveRecordedAt(original, dateChanged = true, targetDay, now)

        // 日期换成目标过去某天，但时分秒沿用「现在」
        assertEquals(targetDay, DateUtils.startOfDay(result))
        assertEquals(DateUtils.withDateOf(targetDay, now), result)
        assertTrue(result < now)
    }

    @Test
    fun new_record_today_uses_now() {
        val now = System.currentTimeMillis()
        val result = resolveRecordedAt(null, dateChanged = false, DateUtils.startOfDay(now), now)
        assertEquals(now, result)
    }

    @Test
    fun new_record_for_past_day_lands_on_that_day() {
        val now = System.currentTimeMillis()
        val pastDay = DateUtils.startOfDay(DateUtils.daysAgo(2))
        val result = resolveRecordedAt(null, dateChanged = false, pastDay, now)

        assertEquals(pastDay, DateUtils.startOfDay(result))
        assertTrue(result < now)
    }
}
