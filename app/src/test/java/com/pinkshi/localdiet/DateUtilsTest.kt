package com.pinkshi.localdiet

import com.pinkshi.localdiet.util.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class DateUtilsTest {

    @Test
    fun startOfDay_is_idempotent_and_zeroes_clock() {
        val now = System.currentTimeMillis()
        val start = DateUtils.startOfDay(now)
        assertEquals(start, DateUtils.startOfDay(start))
        val cal = Calendar.getInstance().apply { timeInMillis = start }
        assertEquals(0, cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, cal.get(Calendar.MINUTE))
        assertEquals(0, cal.get(Calendar.SECOND))
        assertEquals(0, cal.get(Calendar.MILLISECOND))
    }

    @Test
    fun addDays_moves_by_whole_days_and_round_trips() {
        val today = DateUtils.startOfDay(System.currentTimeMillis())
        val threeDaysAgo = DateUtils.addDays(today, -3)

        // 按本地日历日比较：夏令时切换那天不是 24 小时，所以不能除以 86_400_000
        val cal = Calendar.getInstance().apply { timeInMillis = threeDaysAgo }
        val expected = Calendar.getInstance().apply {
            timeInMillis = today
            add(Calendar.DAY_OF_YEAR, -3)
        }
        assertEquals(expected.get(Calendar.DAY_OF_YEAR), cal.get(Calendar.DAY_OF_YEAR))
        assertEquals(expected.get(Calendar.MONTH), cal.get(Calendar.MONTH))
        assertEquals(expected.get(Calendar.YEAR), cal.get(Calendar.YEAR))

        // 往返必须精确还原
        assertEquals(today, DateUtils.addDays(threeDaysAgo, 3))
        // 且确实早于今天
        assertTrue(threeDaysAgo < today)
    }

    @Test
    fun dayKey_is_stable_within_a_day_and_differs_across_days() {
        val today = DateUtils.startOfDay(System.currentTimeMillis())
        assertEquals(DateUtils.dayKey(today), DateUtils.dayKey(DateUtils.endOfDay(today)))
        assertTrue(DateUtils.dayKey(today) != DateUtils.dayKey(DateUtils.addDays(today, -1)))
    }

    @Test
    fun isToday_only_matches_the_current_day() {
        assertTrue(DateUtils.isToday(System.currentTimeMillis()))
        assertFalse(DateUtils.isToday(DateUtils.daysAgo(1)))
        assertFalse(DateUtils.isToday(DateUtils.daysAgo(7)))
    }

    @Test
    fun withDateOf_keeps_clock_and_replaces_date() {
        val targetDay = DateUtils.startOfDay(DateUtils.daysAgo(3))
        val source = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 19)
            set(Calendar.MINUTE, 42)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val combined = DateUtils.withDateOf(targetDay, source)
        val cal = Calendar.getInstance().apply { timeInMillis = combined }

        assertEquals(19, cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(42, cal.get(Calendar.MINUTE))
        assertEquals(DateUtils.dayKey(targetDay), DateUtils.dayKey(combined))
    }

    @Test
    fun relativeLabel_distinguishes_recent_days() {
        val today = DateUtils.startOfDay(System.currentTimeMillis())
        assertEquals("今天", DateUtils.relativeLabel(today))
        assertEquals("昨天", DateUtils.relativeLabel(DateUtils.addDays(today, -1)))
        assertEquals("前天", DateUtils.relativeLabel(DateUtils.addDays(today, -2)))
        // 三天前开始返回具体日期，不再用相对说法
        assertFalse(DateUtils.relativeLabel(DateUtils.addDays(today, -3)) in listOf("今天", "昨天", "前天"))
    }
}
