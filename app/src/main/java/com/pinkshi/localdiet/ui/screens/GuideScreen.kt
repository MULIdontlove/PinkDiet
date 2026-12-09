package com.pinkshi.localdiet.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.pinkshi.localdiet.data.model.ActivityLevel
import com.pinkshi.localdiet.data.model.Gender
import com.pinkshi.localdiet.ui.AppState
import com.pinkshi.localdiet.ui.components.DashedLine
import com.pinkshi.localdiet.ui.components.LittleFlower
import com.pinkshi.localdiet.ui.components.StickerCard
import com.pinkshi.localdiet.ui.theme.Green
import com.pinkshi.localdiet.ui.theme.Ink
import com.pinkshi.localdiet.ui.theme.Muted
import com.pinkshi.localdiet.ui.theme.Rose
import com.pinkshi.localdiet.ui.theme.RoseDark
import com.pinkshi.localdiet.ui.theme.RoseLight
import com.pinkshi.localdiet.ui.theme.White
import com.pinkshi.localdiet.ui.theme.Yellow
import com.pinkshi.localdiet.util.NutritionCalculator

@Composable
fun GuideScreen(state: AppState) {
    val profile = state.profile
    if (profile == null) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("正在准备今日行动指南…", color = RoseDark)
            Text("若长时间未显示，请重启应用并检查手机存储空间。", color = Muted)
        }
        return
    }
    val plan = remember(profile) { NutritionCalculator.calculate(profile) }
    val bmi = profile.currentWeightKg / ((profile.heightCm / 100) * (profile.heightCm / 100))
    val checked = remember { mutableStateOf(setOf<Int>()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("行动指南", style = MaterialTheme.typography.headlineLarge, color = RoseDark)
                Text("不靠饿肚子，慢慢变轻盈。", style = MaterialTheme.typography.bodyMedium, color = Muted)
            }
            LittleFlower(color = Yellow)
        }

        StickerCard(tapeColor = Yellow) {
            Text("你的今日能量计划", style = MaterialTheme.typography.titleLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Metric("基础代谢 BMR", "${plan.bmr.toInt()}", "kcal", Modifier.weight(1f), RoseLight)
                Metric("每日消耗 TDEE", "${plan.tdee.toInt()}", "kcal", Modifier.weight(1f), Color(0xFFE7E0F4))
                Metric("温和目标", "${plan.targetCalories.toInt()}", "kcal", Modifier.weight(1f), Color(0xFFFBE9B8))
            }
            DashedLine()
            Text(
                if (!plan.isSafeDeficit) {
                    if (bmi < 18.5) "你的 BMI 低于 18.5，当前不做减脂缺口，以规律吃饭和营养恢复为主。" else "当前体重已接近目标，先维持能量平衡，稳稳保持也很好。"
                } else {
                    "目标热量不会低于 BMR${if (profile.gender == Gender.FEMALE) "，且女性默认不低于 1200 kcal" else ""}。每天约 10%–15% 的温和缺口更容易坚持。"
                },
                style = MaterialTheme.typography.bodyLarge,
                color = Ink
            )
        }

        StickerCard(tapeColor = RoseLight) {
            Text("全天小分配", style = MaterialTheme.typography.titleLarge)
            MealRatio("早餐", "25%", plan.breakfastCalories, Rose)
            MealRatio("午餐", "35%", plan.lunchCalories, Yellow)
            MealRatio("晚餐", "30%", plan.dinnerCalories, Color(0xFFC7A6D8))
            MealRatio("零食", "6%", plan.snackOnlyCalories, Green)
            MealRatio("饮料", "4%", plan.drinkCalories, Color(0xFF8FC9B4))
            DashedLine()
            Text(
                "零食和饮料合计约 ${plan.snackCalories.toInt()} kcal。一杯全糖奶茶大约 450 kcal，" +
                    "相当于今天剩余的零嘴额度——想喝就喝，把正餐的主食减一点，比硬撑着更可持续。",
                style = MaterialTheme.typography.bodyLarge,
                color = Ink
            )
            Text(
                "蛋白质目标约 ${plan.proteinTarget.toInt()} g。可以把蛋白质分到 3–4 餐，每餐先吃一掌大小的鱼、肉、蛋或豆制品。",
                style = MaterialTheme.typography.bodyLarge
            )
        }

        val tips = listOf(
            "每餐先吃蔬菜和蛋白质，再吃主食，饱腹感更稳定。" to "用餐顺序",
            "喝水 1500–2000 ml，慢慢喝，不等口渴才想起。" to "温柔补水",
            "每周记录 3–5 次体重，看 7 日平均，不被单日波动影响。" to "看趋势",
            "零食和饮料也记下来，看见它才谈得上调整。" to "先记录再判断",
            "饭后散步 10–15 分钟，能走就算数，不追求一次练狠。" to "轻松活动",
            "睡眠尽量保持 7 小时以上，压力大时先照顾自己。" to "好好睡觉"
        )
        StickerCard(tapeColor = Yellow) {
            Text("今天可以做的 ${tips.size} 件小事", style = MaterialTheme.typography.titleLarge)
            tips.forEachIndexed { index, (tip, title) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        checked.value = if (index in checked.value) checked.value - index else checked.value + index
                    }) {
                        Icon(
                            if (index in checked.value) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (index in checked.value) Green else RoseLight
                        )
                    }
                    Column {
                        Text(title, style = MaterialTheme.typography.titleMedium)
                        Text(tip, style = MaterialTheme.typography.bodyMedium, color = Muted)
                    }
                }
            }
        }

        if (profile.dislikes.isNotBlank()) {
            Surface(color = White, shape = MaterialTheme.shapes.large) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("记得避开这些忌口", style = MaterialTheme.typography.titleMedium)
                    Text(profile.dislikes, color = Muted)
                }
            }
        }

        Text(
            "说明：热量与营养目标由 Mifflin-St Jeor 和规则计算，AI 只辅助识别食物，不替代你的个人健康判断。如有疾病、孕期或进食困扰，请咨询专业人员。",
            style = MaterialTheme.typography.bodyMedium,
            color = Muted
        )
    }
}

@Composable
private fun Metric(label: String, value: String, unit: String, modifier: Modifier, color: Color) {
    Surface(modifier = modifier, shape = MaterialTheme.shapes.medium, color = color.copy(alpha = 0.55f)) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = Muted)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(value, style = MaterialTheme.typography.titleLarge, color = RoseDark)
                Text(" $unit", style = MaterialTheme.typography.bodyMedium, color = Muted)
            }
        }
    }
}

@Composable
private fun MealRatio(label: String, percent: String, calories: Double, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(color = color.copy(alpha = 0.35f), shape = MaterialTheme.shapes.small) {
            Text(label, modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp), style = MaterialTheme.typography.labelLarge)
        }
        Text(percent, modifier = Modifier.padding(start = 12.dp).weight(1f), color = Muted)
        Text("${calories.toInt()} kcal", fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
    }
}
