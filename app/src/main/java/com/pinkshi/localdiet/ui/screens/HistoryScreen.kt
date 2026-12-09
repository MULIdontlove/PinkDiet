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
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pinkshi.localdiet.data.model.MealItem
import com.pinkshi.localdiet.data.model.MealRecord
import com.pinkshi.localdiet.data.model.MealType
import com.pinkshi.localdiet.ui.AppState
import com.pinkshi.localdiet.ui.AppViewModel
import com.pinkshi.localdiet.ui.components.CalorieRing
import com.pinkshi.localdiet.ui.components.DashedLine
import com.pinkshi.localdiet.ui.components.LittleFlower
import com.pinkshi.localdiet.ui.components.StickerCard
import com.pinkshi.localdiet.ui.theme.CreamDark
import com.pinkshi.localdiet.ui.theme.Green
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
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val historyJson = Json { ignoreUnknownKeys = true }
private val clockFormat = SimpleDateFormat("HH:mm", Locale.CHINA)

private fun itemsOf(record: MealRecord): List<MealItem> = runCatching {
    historyJson.decodeFromString<List<MealItem>>(record.itemsJson)
}.getOrDefault(emptyList())

@Composable
fun HistoryScreen(
    state: AppState,
    viewModel: AppViewModel,
    selectedDay: Long,
    onEditMeal: (MealRecord) -> Unit,
    onAddMealForDay: (MealType) -> Unit
) {
    val profile = state.profile
    val plan = remember(profile) { profile?.let { NutritionCalculator.calculate(it) } }
    val dayMeals = remember(state.recentMeals, selectedDay) { state.mealsOf(selectedDay) }
    val dayWeights = remember(state.weights, selectedDay) { state.weightsOf(selectedDay) }
    val calories = dayMeals.sumOf { it.totalCalories }
    val protein = dayMeals.sumOf { it.totalProtein }
    val carbs = dayMeals.sumOf { it.totalCarbs }
    val fat = dayMeals.sumOf { it.totalFat }
    var pendingDelete by remember { mutableStateOf<MealRecord?>(null) }

    val today = DateUtils.startOfDay(System.currentTimeMillis())
    val canGoForward = selectedDay < today

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("回顾", style = MaterialTheme.typography.headlineLarge, color = RoseDark)
                Text("翻一翻以前的手账。", style = MaterialTheme.typography.bodyMedium, color = Muted)
            }
            LittleFlower(color = Yellow)
        }

        DaySwitcher(
            selectedDay = selectedDay,
            canGoForward = canGoForward,
            onPrevious = { viewModel.selectDay(DateUtils.addDays(selectedDay, -1)) },
            onNext = { viewModel.selectDay(DateUtils.addDays(selectedDay, 1)) }
        )

        val recorded = remember(state.recentMeals, state.weights) { state.recordedDays.take(14) }
        if (recorded.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("有记录的日子", style = MaterialTheme.typography.titleMedium, color = Muted)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(recorded) { day ->
                        val selected = DateUtils.isSameDay(day, selectedDay)
                        val kcal = state.caloriesOf(day)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) Rose else CreamDark,
                            modifier = Modifier
                                .width(68.dp)
                                .clickable { viewModel.selectDay(day) }
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 9.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    DateUtils.monthDay(day),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) White else Ink
                                )
                                Text(
                                    if (kcal > 0) "${kcal.toInt()}" else "—",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (selected) White else Muted
                                )
                            }
                        }
                    }
                }
            }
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
                    Text(
                        "${DateUtils.relativeLabel(selectedDay)}的营养",
                        style = MaterialTheme.typography.titleMedium
                    )
                    NutrientRow("蛋白质", "${protein.toInt()} g", Rose)
                    NutrientRow("碳水", "${carbs.toInt()} g", Yellow)
                    NutrientRow("脂肪", "${fat.toInt()} g", Color(0xFFC7A6D8))
                    val target = plan?.targetCalories ?: 0.0
                    val diff = calories - target
                    if (target > 0 && calories > 0) {
                        Text(
                            when {
                                diff > 100 -> "比目标多 ${diff.toInt()} kcal"
                                diff < -300 -> "比目标少 ${(-diff).toInt()} kcal"
                                else -> "和目标很接近"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (diff > 100) Muted else RoseDark
                        )
                    }
                }
            }
        }

        StickerCard(tapeColor = RoseLight) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("这天体重", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Text(
                    dayWeights.lastOrNull()?.let { "${it.weightKg} kg" } ?: "没有记录",
                    color = if (dayWeights.isEmpty()) Muted else RoseDark,
                    fontWeight = FontWeight.Bold
                )
            }
            if (dayWeights.isEmpty()) {
                Text("想补记的话，去「我的」里记录体重。", style = MaterialTheme.typography.bodyMedium, color = Muted)
            } else {
                DashedLine()
                dayWeights.forEach { record ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${record.weightKg} kg", modifier = Modifier.weight(1f), color = Ink)
                        Text(
                            clockFormat.format(Date(record.recordedAt)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Muted
                        )
                        IconButton(onClick = { viewModel.deleteWeight(record) }) {
                            Icon(Icons.Default.Delete, contentDescription = "删除体重记录", tint = Muted)
                        }
                    }
                }
            }
        }

        Text("这天的食谱", style = MaterialTheme.typography.titleLarge)
        if (dayMeals.isEmpty()) {
            Surface(shape = RoundedCornerShape(18.dp), color = CreamDark, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("这天还没有记录", style = MaterialTheme.typography.titleMedium, color = Ink)
                    Text("可以用下面的按钮补记这一天的餐食。", style = MaterialTheme.typography.bodyMedium, color = Muted)
                }
            }
        } else {
            MealType.entries.forEach { type ->
                val meals = dayMeals.filter { it.mealType == type }
                if (meals.isNotEmpty()) {
                    MealGroupCard(
                        type = type,
                        meals = meals,
                        onEdit = onEditMeal,
                        onDelete = { pendingDelete = it }
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = RoseLight.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    if (DateUtils.isToday(selectedDay)) "继续记今天" else "补记 ${DateUtils.monthDay(selectedDay)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = RoseDark
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MealType.entries.forEach { type ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = White,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onAddMealForDay(type) }
                        ) {
                            Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                Text(type.label, style = MaterialTheme.typography.labelLarge, color = RoseDark)
                            }
                        }
                    }
                }
            }
        }

        DailyCalorieChart(state, plan?.targetCalories ?: 1800.0, selectedDay)

        Spacer(modifier = Modifier.height(8.dp))
    }

    pendingDelete?.let { record ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("删除这条记录？") },
            text = { Text("${record.mealType.label} · ${record.totalCalories.toInt()} kcal\n删除后无法恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteMeal(record)
                    pendingDelete = null
                }) { Text("删除", color = RoseDark) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("取消") } }
        )
    }
}

@Composable
private fun DaySwitcher(
    selectedDay: Long,
    canGoForward: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = White,
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onPrevious) {
                Icon(Icons.Default.ChevronLeft, contentDescription = "前一天", tint = Rose)
            }
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    DateUtils.relativeLabel(selectedDay),
                    style = MaterialTheme.typography.titleMedium,
                    color = RoseDark
                )
                Text(
                    "${DateUtils.monthDay(selectedDay)} · ${DateUtils.weekday(selectedDay)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Muted
                )
            }
            IconButton(onClick = onNext, enabled = canGoForward) {
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = "后一天",
                    tint = if (canGoForward) Rose else RoseLight
                )
            }
        }
    }
}

@Composable
private fun NutrientRow(label: String, value: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, modifier = Modifier.padding(start = 6.dp).weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun MealGroupCard(
    type: MealType,
    meals: List<MealRecord>,
    onEdit: (MealRecord) -> Unit,
    onDelete: (MealRecord) -> Unit
) {
    val badgeColor = when (type) {
        MealType.BREAKFAST -> YellowLight
        MealType.LUNCH -> RoseLight
        MealType.DINNER -> Color(0xFFE7E0F4)
        MealType.SNACK -> Color(0xFFFBE9B8)
        MealType.DRINK -> Color(0xFFDDF0E6)
    }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = White,
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(10.dp), color = badgeColor) {
                    Text(
                        type.label,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = Ink
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    "${meals.sumOf { it.totalCalories }.toInt()} kcal",
                    style = MaterialTheme.typography.titleMedium,
                    color = RoseDark
                )
            }
            meals.forEach { record ->
                val items = remember(record.itemsJson) { itemsOf(record) }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            clockFormat.format(Date(record.recordedAt)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Muted
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        IconButton(onClick = { onEdit(record) }, modifier = Modifier.size(32.dp)) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = "编辑",
                                tint = Rose,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = { onDelete(record) }, modifier = Modifier.size(32.dp)) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "删除",
                                tint = Muted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (items.isEmpty()) {
                        Text("${record.totalCalories.toInt()} kcal", color = Ink)
                    } else {
                        Text(
                            items.joinToString("、") { it.name },
                            style = MaterialTheme.typography.bodyLarge,
                            color = Ink
                        )
                        Text(
                            "${record.totalCalories.toInt()} kcal · 蛋白 ${record.totalProtein.toInt()}g · 碳水 ${record.totalCarbs.toInt()}g · 脂肪 ${record.totalFat.toInt()}g",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Muted
                        )
                    }
                }
                DashedLine()
            }
        }
    }
}

@Composable
private fun DailyCalorieChart(state: AppState, target: Double, anchorDay: Long) {
    // 锚点用正在浏览的日期，翻到历史某天时图表跟着移动
    val days = remember(state.recentMeals, anchorDay) {
        (0..13).map { offset ->
            val time = DateUtils.addDays(anchorDay, offset - 13)
            time to state.caloriesOf(time)
        }
    }
    val maxValue = maxOf(days.maxOfOrNull { it.second } ?: 0.0, target, 1.0)
    StickerCard(tapeColor = Yellow) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("近 14 天热量", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            Text("目标 ${target.toInt()}", style = MaterialTheme.typography.bodyMedium, color = Muted)
        }
        Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
            val slot = size.width / days.size
            val barWidth = slot * 0.55f
            days.forEachIndexed { index, (_, kcal) ->
                val x = slot * index + (slot - barWidth) / 2
                val ratio = (kcal / maxValue).toFloat().coerceIn(0f, 1f)
                val barHeight = (size.height * ratio).coerceAtLeast(3f)
                drawRoundRect(
                    color = when {
                        kcal > target * 1.1 -> Rose
                        kcal > 0 -> Yellow
                        else -> CreamDark
                    },
                    topLeft = Offset(x, size.height - barHeight),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(barWidth / 2, barWidth / 2)
                )
            }
            val targetY = size.height * (1f - (target / maxValue).toFloat())
            drawLine(
                color = Green.copy(alpha = 0.7f),
                start = Offset(0f, targetY),
                end = Offset(size.width, targetY),
                strokeWidth = 3f,
                cap = StrokeCap.Round
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("13 天前", style = MaterialTheme.typography.bodySmall, color = Muted)
            Text("今天", style = MaterialTheme.typography.bodySmall, color = Muted)
        }
        Text(
            "绿色横线是每日目标；超过目标 10% 的日子用玫红标出。",
            style = MaterialTheme.typography.bodySmall,
            color = Muted
        )
    }
}
