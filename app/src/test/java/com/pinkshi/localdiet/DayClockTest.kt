package com.pinkshi.localdiet

import com.pinkshi.localdiet.util.DateUtils
import com.pinkshi.localdiet.util.dayStartFlow
import com.pinkshi.localdiet.util.windowStartFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DayClockTest {

    @Test
    fun dayStartFlow_emits_todays_start() = runBlocking {
        val first = dayStartFlow(intervalMillis = 50).first()
        assertEquals(DateUtils.startOfDay(System.currentTimeMillis()), first)
    }

    @Test
    fun dayStartFlow_is_distinct_within_the_same_day() = runBlocking {
        // 同一天内反复采样只会发一次：等 400ms 拿不到第二个值，说明 distinctUntilChanged 生效
        val second = withTimeoutOrNull(400L) {
            dayStartFlow(intervalMillis = 20).take(2).toList()
        }
        assertNull("同一天内不应发出第二个值", second)
    }

    @Test
    fun windowStartFlow_points_to_the_first_day_of_the_window() = runBlocking {
        val from = windowStartFlow(days = 7, intervalMillis = 50).first()
        val today = DateUtils.startOfDay(System.currentTimeMillis())
        // 7 天窗口 = 今天往前 6 天
        assertEquals(DateUtils.addDays(today, -6), from)
    }

    @Test
    fun windowStartFlow_handles_single_day_window() = runBlocking {
        val from = windowStartFlow(days = 1, intervalMillis = 50).first()
        assertEquals(DateUtils.startOfDay(System.currentTimeMillis()), from)
    }

    @Test
    fun windowStartFlow_handles_ninety_day_window() = runBlocking {
        val from = windowStartFlow(days = 90, intervalMillis = 50).first()
        val today = DateUtils.startOfDay(System.currentTimeMillis())
        assertEquals(DateUtils.addDays(today, -89), from)
        assertTrue(from < today)
    }

    @Test
    fun dayStartFlow_produces_a_value_quickly() = runBlocking {
        val value = withTimeoutOrNull(2_000L) { dayStartFlow(intervalMillis = 50).first() }
        assertNotNull("首个值必须在 2 秒内到达", value)
        assertEquals(DateUtils.startOfDay(System.currentTimeMillis()), value)
    }
}
