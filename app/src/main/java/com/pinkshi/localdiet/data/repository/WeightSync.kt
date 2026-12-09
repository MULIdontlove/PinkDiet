package com.pinkshi.localdiet.data.repository

import com.pinkshi.localdiet.data.model.WeightRecord

/** 体重档案同步的纯规则，便于单元测试锁定「删除后回退」的行为。 */
object WeightSync {

    /**
     * 删除某条体重后，档案当前体重应该变成的值。
     *
     * @param remaining 删除后剩下的体重记录
     * @param fallback 没有剩余记录时保留的原值
     * @return 剩余记录里 recordedAt 最大的那条；没有则返回 fallback
     */
    fun currentAfterDelete(remaining: List<WeightRecord>, fallback: Double): Double =
        remaining.maxByOrNull { it.recordedAt }?.weightKg ?: fallback

    /**
     * 补录一条体重时，是否应该同步档案。
     * 只有新记录确实是最新的一条（或库原本为空）时才同步，
     * 避免补录旧数据把当前体重改回过去。
     */
    fun shouldSyncOnAdd(existing: List<WeightRecord>, newRecordedAt: Long): Boolean =
        existing.isEmpty() || existing.maxOf { it.recordedAt } <= newRecordedAt
}
