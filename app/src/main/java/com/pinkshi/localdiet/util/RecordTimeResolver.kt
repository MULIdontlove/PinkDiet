package com.pinkshi.localdiet.util

/**
 * 计算一条餐食记录该落到哪个时间点。
 *
 * 抽成纯函数是为了能用单元测试锁死「编辑不漂移」这个行为，
 * 不依赖 Android 的 ViewModel 生命周期。
 *
 * @param editingOriginal 编辑态的原始 recordedAt；新建传 null
 * @param dateChanged 编辑态下用户是否主动改过日期
 * @param selectedDay 当前选中的日期（当天 00:00）
 * @param now 当前系统时间
 */
fun resolveRecordedAt(
    editingOriginal: Long?,
    dateChanged: Boolean,
    selectedDay: Long,
    now: Long
): Long = when {
    editingOriginal != null && !dateChanged -> editingOriginal
    DateUtils.isToday(selectedDay) -> now
    else -> DateUtils.withDateOf(selectedDay, now)
}
