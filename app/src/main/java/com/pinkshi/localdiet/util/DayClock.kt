package com.pinkshi.localdiet.util

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

/**
 * 「今天」的时间边界流。
 *
 * 每 [intervalMillis] 重新读一次系统时间，只有自然日真正变化时才发射新值。
 * 用它和 Room 的 Flow 通过 flatMapLatest 拼接，跨零点、改时区、手动改时间
 * 都能让「今日」自动翻页，不需要重启 App。
 *
 * 之所以不做成死循环里 emitAll，是因为 emitAll 会一直收集下游 Flow，
 * 永远轮不到 delay，边界就再也不会重算。
 */
fun dayStartFlow(intervalMillis: Long = 30_000L): Flow<Long> = flow {
    while (true) {
        emit(DateUtils.startOfDay(System.currentTimeMillis()))
        delay(intervalMillis)
    }
}.distinctUntilChanged()

/** 今天（含）往前 [days] 天窗口的起点，同样跟随系统时间。 */
fun windowStartFlow(days: Int, intervalMillis: Long = 60_000L): Flow<Long> =
    dayStartFlow(intervalMillis).map { today -> DateUtils.addDays(today, -(days - 1)) }
        .distinctUntilChanged()
