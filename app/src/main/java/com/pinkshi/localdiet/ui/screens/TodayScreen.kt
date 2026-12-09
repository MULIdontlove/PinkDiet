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
import androidx.compose.ui.graphics.drawscope.Stroke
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
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun TodayScreen(
    state: AppState,
    onAddMeal: (MealType) -> Unit
) {
    val profile = state.profile
    val plan = remember(profile) { profile?.let { NutritionCalculator.calculate(it) } }
    val calories = state.todayMeals.sumOf { it.totalCalories }
    val protein = state.todayMeals.sumOf { it.totalProtein }
    val carbs = state.todayMeals.sumOf { it.totalCarbs }
    val fat = state.todayMeals.sumOf { it.totalFat }
    val dateText = remember {
        SimpleDateFormat("M月d日 · EEEE", Locale.CHINA).format(Date())
    }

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

        Text("今天吃了什么", style = MaterialTheme.typography.titleLarge)
        MealType.entries.forEach { type ->
            val meals = state.todayMeals.filter { it.mealType == type }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onAddMeal(type) },
                color = if (type == MealType.LUNCH) YellowLight.copy(alpha = 0.45f) else White,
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
                            if (meals.isEmpty()) "还没记录，点一下记一餐" else meals.joinToString(" · ") { "${it.totalCalories.toInt()} kcal" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Muted
                        )
                    }
                    IconButton(onClick = { onAddMeal(type) }) {
                        Icon(Icons.Default.Add, contentDescription = "记${type.label}", tint = Rose)
                    }
                }
            }
        }

        WeekStrip(state)
        WeightTrendCard(state)
        StageProgressCard(state)
        Spacer(modifier = Modifier.height(8.dp))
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

@Composable
private fun WeekStrip(state: AppState) {
    val days = remember(state.recentMeals) {
        (0..6).map { offset ->
            val time = DateUtils.daysAgo(6 - offset)
            val key = DateUtils.dayKey(time)
            val calories = state.recentMeals.filter { DateUtils.dayKey(it.recordedAt) == key }.sumOf { it.totalCalories }
            DaySummary(
                time = time,
                label = SimpleDateFormat("E", Locale.CHINA).format(Date(time)),
                calories = calories
            )
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("这一周的小贴纸", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            Text("坚持就是甜", color = Rose, style = MaterialTheme.typography.labelLarge)
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(days) { day ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (day.calories > 0) YellowLight else CreamDark,
                    shadowElevation = 2.dp,
                    modifier = Modifier.width(78.dp)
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
private fun WeightTrendCard(state: AppState) {
    val points = remember(state.weights) {
        state.weights
            .filter { it.recordedAt >= DateUtils.startOfDay(DateUtils.daysAgo(6)) }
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
                points.lastOrNull()?.let { "${it.value} kg" } ?: "暂无记录",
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
        coordinates.forEach { drawCircle(RoseLight, radius = 7f, center = it); drawCircle(Rose, radius = 4f, center = it) }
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
