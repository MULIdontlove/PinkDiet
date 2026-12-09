package com.pinkshi.localdiet.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pinkshi.localdiet.data.model.MealType
import com.pinkshi.localdiet.ui.AppState
import com.pinkshi.localdiet.ui.components.CalorieRing
import com.pinkshi.localdiet.ui.components.DashedLine
import com.pinkshi.localdiet.ui.components.LittleFlower
import com.pinkshi.localdiet.ui.components.StickerCard
import com.pinkshi.localdiet.ui.theme.CreamDark
import com.pinkshi.localdiet.ui.theme.Ink
import com.pinkshi.localdiet.ui.theme.Muted
import com.pinkshi.localdiet.ui.theme.Rose
import com.pinkshi.localdiet.ui.theme.RoseDark
import com.pinkshi.localdiet.ui.theme.RoseLight
import com.pinkshi.localdiet.ui.theme.White
import com.pinkshi.localdiet.ui.theme.Yellow
import com.pinkshi.localdiet.ui.theme.YellowLight
import com.pinkshi.localdiet.util.DateUtils
import com.pinkshi.localdiet.util.NutritionCalculator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TodayScreen(
    state: AppState,
    today: Long,
    onAddMeal: (MealType) -> Unit,
    onOpenHistory: () -> Unit = {}
) {
    val profile = state.profile
    val plan = remember(profile) { profile?.let { NutritionCalculator.calculate(it) } }
    val todayMeals = remember(state.todayMeals) { state.todayMeals }
    val calories = todayMeals.sumOf { it.totalCalories }
    val protein = todayMeals.sumOf { it.totalProtein }
    val carbs = todayMeals.sumOf { it.totalCarbs }
    val fat = todayMeals.sumOf { it.totalFat }
    // 日期文案跟随 today 变化，跨零点后自动刷新
    val dateText = remember(today) { DateUtils.fullDate(today) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("今日手账", style = MaterialTheme.typography.headlineLarge, color = RoseDark)
                Text(dateText, style = MaterialTheme.typography.bodyMedium, color = Muted)
            }
            LittleFlower()
        }

        StickerCard(tapeColor = Yellow) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CalorieRing(
                    consumed = calories,
                    target = plan?.targetCalories ?: 1800.0,
                    modifier = Modifier.weight(1f)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("今日营养", style = MaterialTheme.typography.titleMedium)
                    NutrientLine("蛋白质", "${protein.toInt()} / ${plan?.proteinTarget?.toInt() ?: 0} g", Rose)
                    NutrientLine("碳水", "${carbs.toInt()} g", Yellow)
                    NutrientLine("脂肪", "${fat.toInt()} g", Color(0xFFC7A6D8))
                    val remaining = ((plan?.targetCalories ?: 0.0) - calories).toInt()
                    Text(
                        if (remaining >= 0) "还可以吃 $remaining kcal" else "今天多吃了 ${-remaining} kcal",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (remaining >= 0) RoseDark else Muted
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("今天吃了什么", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            TextButtonLike(onClick = onOpenHistory, text = "看回顾")
        }

        // 早 / 午 / 晚
        listOf(MealType.BREAKFAST, MealType.LUNCH, MealType.DINNER).forEach { type ->
            MealSlotRow(
                type = type,
                meals = todayMeals.filter { it.mealType == type },
                highlight = type == MealType.LUNCH,
                onAdd = { onAddMeal(type) }
            )
        }

        // 零食 + 饮料 合并成一块，避免底部栏太挤
        Text("零食和饮料", style = MaterialTheme.typography.titleMedium, color = Muted)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(MealType.SNACK, MealType.DRINK).forEach { type ->
                val meals = todayMeals.filter { it.mealType == type }
                val kcal = meals.sumOf { it.totalCalories }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onAddMeal(type) },
                    color = when (type) {
                        MealType.SNACK -> YellowLight.copy(alpha = 0.7f)
                        else -> Color(0xFFDDF0E6)
                    },
                    shape = RoundedCornerShape(18.dp),
                    shadowElevation = 1.dp
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                type.label,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Default.Add, contentDescription = "记${type.label}", tint = Rose, modifier = Modifier.size(18.dp))
                        }
                        Text(
                            if (meals.isEmpty()) "还没记录" else "${meals.size} 条 · ${kcal.toInt()} kcal",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Muted
                        )
                        if (meals.isNotEmpty()) {
                            Text(
                                meals.joinToString("、") { record -> itemNamesOf(record) },
                                style = MaterialTheme.typography.bodySmall,
                                color = Ink,
                                maxLines = 2
                            )
                        }
                    }
                }
            }
        }

        WeekStrip(state, today, onOpenHistory)
        WeightTrendCard(state, today)
        StageProgressCard(state)
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun TextButtonLike(onClick: () -> Unit, text: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = RoseLight.copy(alpha = 0.5f),
        modifier = Modifier.clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text, style = MaterialTheme.typography.labelLarge, color = RoseDark)
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = RoseDark,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun MealSlotRow(
    type: MealType,
    meals: List<com.pinkshi.localdiet.data.model.MealRecord>,
    highlight: Boolean,
    onAdd: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { onAdd() },
        color = if (highlight) YellowLight.copy(alpha = 0.45f) else White,
        shape = RoundedCornerShape(18.dp),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(RoseLight.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center
            ) {
                Text(type.label.take(1), color = RoseDark, fontWeight = FontWeight.Bold)
            }
            Column(modifier = Modifier.padding(start = 12.dp).weight(1f)) {
                Text(type.label, style = MaterialTheme.typography.titleMedium)
                Text(
                    if (meals.isEmpty()) "还没记录，点一下记一餐"
                    else meals.joinToString(" · ") { "${it.totalCalories.toInt()} kcal" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Muted
                )
            }
            IconButton(onClick = onAdd) {
                Icon(Icons.Default.Add, contentDescription = "记${type.label}", tint = Rose)
            }
        }
    }
}

@Composable
private fun NutrientLine(label: String, value: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, modifier = Modifier.padding(start = 6.dp).weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

private data class DaySummary(val time: Long, val label: String, val calories: Double)

/** 单条记录里食物名的拼接，解析失败时退回热量文案。 */
private fun itemNamesOf(record: com.pinkshi.localdiet.data.model.MealRecord): String = runCatching {
    todayJson.decodeFromString<List<com.pinkshi.localdiet.data.model.MealItem>>(record.itemsJson)
        .joinToString("、") { it.name }
}.getOrNull().takeUnless { it.isNullOrBlank() } ?: "${record.totalCalories.toInt()} kcal"

private val todayJson = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }

@Composable
private fun WeekStrip(state: AppState, today: Long, onOpenHistory: () -> Unit) {
    // 锚点用传入的 today 而非实时系统时间，跨零点后跟着首页一起翻页
    val days = remember(state.recentMeals, today) {
        (0..6).map { offset ->
            val time = DateUtils.addDays(today, offset - 6)
            DaySummary(
                time = time,
                label = SimpleDateFormat("E", Locale.CHINA).format(Date(time)),
                calories = state.caloriesOf(time)
            )
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("这一周的小贴纸", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            TextButtonLike(onClick = onOpenHistory, text = "点日期看详情")
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(days) { day ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (day.calories > 0) YellowLight else CreamDark,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .width(78.dp)
                        .clickable { onOpenHistory() }
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(day.label, style = MaterialTheme.typography.bodyMedium, color = Muted)
                        Text(if (day.calories > 0) "✓" else "·", color = RoseDark, style = MaterialTheme.typography.titleLarge)
                        Text("${day.calories.toInt()}", style = MaterialTheme.typography.labelLarge)
                        Text("kcal", style = MaterialTheme.typography.bodyMedium, color = Muted)
                    }
                }
            }
        }
    }
}

private data class WeightPoint(val label: String, val value: Double)

@Composable
private fun WeightTrendCard(state: AppState, today: Long) {
    // 同样以 today 为锚点，避免跨零点后 7 日窗口与首页日期差一天
    val windowStart = DateUtils.addDays(today, -6)
    val points = remember(state.weights, today) {
        state.weights
            .filter { it.recordedAt >= DateUtils.startOfDay(windowStart) }
            .groupBy { DateUtils.dayKey(it.recordedAt) }
            .toSortedMap()
            .map { (key, records) ->
                WeightPoint(key.takeLast(2), records.map { it.weightKg }.average())
            }
    }
    StickerCard(tapeColor = RoseLight) {
        Row {
            Text("7日体重趋势", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            Text(
                points.lastOrNull()?.let { "%.1f kg".format(it.value) } ?: "暂无记录",
                color = RoseDark,
                fontWeight = FontWeight.Bold
            )
        }
        if (points.size >= 2) {
            WeightChart(points, Modifier.fillMaxWidth().height(112.dp))
            Text("按日平均 · 小幅波动很正常", style = MaterialTheme.typography.bodyMedium, color = Muted)
        } else {
            Text("在「我的」里记录体重，就能看到柔软的小曲线啦。", color = Muted)
        }
        DashedLine()
    }
}

@Composable
private fun WeightChart(points: List<WeightPoint>, modifier: Modifier) {
    Canvas(modifier = modifier) {
        val minValue = points.minOf { it.value } - 0.5
        val maxValue = points.maxOf { it.value } + 0.5
        val range = (maxValue - minValue).coerceAtLeast(1.0)
        val coordinates = points.mapIndexed { index, point ->
            Offset(
                x = 12f + (size.width - 24f) * index / (points.size - 1).coerceAtLeast(1),
                y = 12f + (size.height - 24f) * (1f - ((point.value - minValue) / range).toFloat())
            )
        }
        coordinates.zipWithNext().forEach { (a, b) ->
            drawLine(Rose, a, b, strokeWidth = 5f, cap = StrokeCap.Round)
        }
        coordinates.forEach {
            drawCircle(RoseLight, radius = 7f, center = it)
            drawCircle(Rose, radius = 4f, center = it)
        }
    }
}

@Composable
private fun StageProgressCard(state: AppState) {
    val profile = state.profile ?: return
    val oldest = state.weights.minByOrNull { it.recordedAt }?.weightKg ?: profile.currentWeightKg
    val progress = NutritionCalculator.stageProgress(profile.currentWeightKg, oldest, profile.targetWeightKg)
    Surface(shape = RoundedCornerShape(20.dp), color = RoseLight.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LittleFlower(modifier = Modifier.size(32.dp), color = Yellow)
                Column(modifier = Modifier.padding(start = 10.dp).weight(1f)) {
                    Text("阶段进度", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${oldest.toInt()} kg → ${profile.currentWeightKg.toInt()} kg → 目标 ${profile.targetWeightKg.toInt()} kg",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Muted
                    )
                }
                Text("${(progress * 100).toInt()}%", color = RoseDark, fontWeight = FontWeight.Bold)
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(10.dp)),
                color = Rose,
                trackColor = White
            )
            Text("慢慢来，把每一个小选择都算作进步。", style = MaterialTheme.typography.bodyMedium, color = RoseDark)
        }
    }
}
