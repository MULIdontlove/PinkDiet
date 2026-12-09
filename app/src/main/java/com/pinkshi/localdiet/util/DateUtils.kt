package com.pinkshi.localdiet.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    private val dayKeyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.CHINA)
    private val monthDayFormat = SimpleDateFormat("M月d日", Locale.CHINA)
    private val weekdayFormat = SimpleDateFormat("E", Locale.CHINA)
    private val fullFormat = SimpleDateFormat("M月d日 · EEEE", Locale.CHINA)

    fun startOfDay(time: Long): Long = Calendar.getInstance().run {
        timeInMillis = time
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        timeInMillis
    }

    fun endOfDay(time: Long): Long = Calendar.getInstance().run {
        timeInMillis = time
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
        timeInMillis
    }

    fun daysAgo(days: Int): Long = Calendar.getInstance().run {
        add(Calendar.DAY_OF_YEAR, -days)
        timeInMillis
    }

    /** 在给定时间上增减天数，保留时分秒。 */
    fun addDays(time: Long, days: Int): Long = Calendar.getInstance().run {
        timeInMillis = time
        add(Calendar.DAY_OF_YEAR, days)
        timeInMillis
    }

    fun dayKey(time: Long): String = dayKeyFormat.format(Date(time))

    fun monthDay(time: Long): String = monthDayFormat.format(Date(time))

    fun weekday(time: Long): String = weekdayFormat.format(Date(time))

    fun fullDate(time: Long): String = fullFormat.format(Date(time))

    fun isSameDay(a: Long, b: Long): Boolean = dayKey(a) == dayKey(b)

    fun isToday(time: Long): Boolean = isSameDay(time, System.currentTimeMillis())

    /** 把 time 的日期换成 date 的日期，保留 time 的时分秒。 */
    fun withDateOf(date: Long, time: Long): Long = Calendar.getInstance().run {
        timeInMillis = date
        val clock = Calendar.getInstance().apply { timeInMillis = time }
        set(Calendar.HOUR_OF_DAY, clock.get(Calendar.HOUR_OF_DAY))
        set(Calendar.MINUTE, clock.get(Calendar.MINUTE))
        set(Calendar.SECOND, clock.get(Calendar.SECOND))
        set(Calendar.MILLISECOND, 0)
        timeInMillis
    }

    /** 相对今天的自然描述：今天 / 昨天 / 前天 / 具体日期。 */
    fun relativeLabel(time: Long): String {
        val today = startOfDay(System.currentTimeMillis())
        return when (startOfDay(time)) {
            today -> "今天"
            addDays(today, -1) -> "昨天"
            addDays(today, -2) -> "前天"
            else -> monthDay(time)
        }
    }
}
