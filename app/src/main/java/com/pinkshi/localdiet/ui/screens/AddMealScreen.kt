package com.pinkshi.localdiet.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.pinkshi.localdiet.data.model.Food
import com.pinkshi.localdiet.data.model.MealType
import com.pinkshi.localdiet.ui.AppViewModel
import com.pinkshi.localdiet.ui.components.DashedLine
import com.pinkshi.localdiet.ui.components.StickerCard
import com.pinkshi.localdiet.ui.theme.CreamDark
import com.pinkshi.localdiet.ui.theme.Muted
import com.pinkshi.localdiet.ui.theme.Rose
import com.pinkshi.localdiet.ui.theme.RoseDark
import com.pinkshi.localdiet.ui.theme.RoseLight
import com.pinkshi.localdiet.ui.theme.White
import com.pinkshi.localdiet.util.DateUtils
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun AddMealScreen(viewModel: AppViewModel, initialMealType: MealType, onSaved: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val mealType by viewModel.mealType.collectAsState()
    val imagePath by viewModel.imagePath.collectAsState()
    val items by viewModel.draftItems.collectAsState()
    val results by viewModel.searchResults.collectAsState()
    val recognizing by viewModel.recognizing.collectAsState()
    val selectedDay by viewModel.selectedDay.collectAsState()
    val editingId by viewModel.editingRecordId.collectAsState()
    var query by remember { mutableStateOf("") }
    var cameraPath by rememberSaveable { mutableStateOf<String?>(null) }
    var foodToAdd by remember { mutableStateOf<Food?>(null) }
    var showCustomDialog by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var pendingBlockedSave by remember { mutableStateOf<Pair<String, String>?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) {
            scope.launch {
                runCatching { cameraPath?.let { viewModel.saveCameraImage(File(it)) } }
                    .onFailure { viewModel.showMessage("相机图片处理失败") }
            }
        }
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching { viewModel.savePickedImage(uri) }
                    .onFailure { viewModel.showMessage(it.message ?: "图片读取失败") }
            }
        }
    }

    // 只在新建态（非编辑）时套用入口带来的类型，避免覆盖正在编辑的记录
    LaunchedEffect(initialMealType, editingId) {
        if (editingId == null) viewModel.setMealType(initialMealType)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            if (editingId != null) "编辑记录" else "记一餐",
            style = MaterialTheme.typography.headlineLarge,
            color = RoseDark
        )
        Text(
            if (editingId != null) "改完点保存，会覆盖原来那条记录。"
            else if (DateUtils.isToday(selectedDay)) "拍下来，或搜一搜。每一餐都值得被记住。"
            else "正在补记 ${DateUtils.monthDay(selectedDay)}（${DateUtils.weekday(selectedDay)}）的记录。",
            style = MaterialTheme.typography.bodyMedium,
            color = Muted
        )

        // 记录类型：早/午/晚/零食/饮料
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("记到哪一类", style = MaterialTheme.typography.labelLarge, color = Muted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MealType.entries.forEach { type ->
                    FilterChip(
                        selected = mealType == type,
                        onClick = { viewModel.setMealType(type) },
                        label = { Text(type.label) }
                    )
                }
            }
        }

        StickerCard(tapeColor = RoseLight) {
            if (imagePath == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(CreamDark),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = Rose, modifier = Modifier.size(42.dp))
                        Text("给这餐拍张照吧", modifier = Modifier.padding(top = 8.dp), color = Muted)
                    }
                }
            } else {
                AsyncImage(
                    model = File(imagePath!!),
                    contentDescription = "餐食图片",
                    modifier = Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(18.dp)),
                    contentScale = ContentScale.Crop
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    modifier = Modifier.weight(1f),
                    onClick = {
                        scope.launch {
                            runCatching {
                                val file = viewModel.createCameraFile()
                                cameraPath = file.absolutePath
                                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                cameraLauncher.launch(uri)
                            }.onFailure { viewModel.showMessage("无法打开相机，请改用相册") }
                        }
                    }
                ) {
                    Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("拍照", modifier = Modifier.padding(start = 5.dp))
                }
                OutlinedButton(
                    modifier = Modifier.weight(1f),
                    onClick = {
                        runCatching { galleryLauncher.launch("image/*") }
                            .onFailure { viewModel.showMessage("无法打开相册") }
                    }
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("相册", modifier = Modifier.padding(start = 5.dp))
                }
            }
            Button(
                onClick = { viewModel.recognizeFood() },
                enabled = imagePath != null && !recognizing,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (recognizing) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = White)
                    Text("AI 正在看…", modifier = Modifier.padding(start = 8.dp))
                } else {
                    Text("用 AI 识别这餐")
                }
            }
            Text(
                "点击识别即表示同意将这张照片上传至你在「我的」中配置的 AI 服务；其他记录默认只存本机。识别失败可以手动搜索和修正。",
                style = MaterialTheme.typography.bodySmall,
                color = Muted
            )
        }

        OutlinedTextField(
            value = query,
            onValueChange = {
                query = it
                viewModel.searchFoods(it)
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("搜索食物，如：鸡胸肉、薯片、奶茶") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                TextButton(onClick = { showCustomDialog = true }) { Text("自定义") }
            },
            singleLine = true
        )

        if (results.isNotEmpty()) {
            Surface(shape = RoundedCornerShape(16.dp), color = White, shadowElevation = 1.dp) {
                Column {
                    results.take(8).forEach { food ->
                        val blockedBy = viewModel.blockedReason(food.name)
                        val dimmed = blockedBy != null
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !dimmed) {
                                    if (dimmed) {
                                        viewModel.showMessage("${food.name} 命中你的忌口（$blockedBy）")
                                    } else {
                                        foodToAdd = food
                                    }
                                }
                                .padding(14.dp)
                                .alpha(if (dimmed) 0.45f else 1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        food.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (dimmed) Muted else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (dimmed) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = CreamDark,
                                            modifier = Modifier.padding(start = 6.dp)
                                        ) {
                                            Text(
                                                "忌口·$blockedBy",
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Muted
                                            )
                                        }
                                    }
                                }
                                Text(
                                    "${food.caloriesPer100g.toInt()} kcal / 100g · 蛋白 ${food.proteinPer100g.toInt()}g",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Muted
                                )
                            }
                            Icon(
                                Icons.Default.Add,
                                contentDescription = if (dimmed) "${food.name}（忌口）" else "添加${food.name}",
                                tint = if (dimmed) CreamDark else Rose
                            )
                        }
                        DashedLine()
                    }
                }
            }
        }

        if (items.isNotEmpty()) {
            Text("这餐的食物", style = MaterialTheme.typography.titleLarge)
            items.forEachIndexed { index, item ->
                val blockedBy = viewModel.blockedReason(item.name)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (blockedBy != null) Color(0xFFFFF0F0) else White,
                    shadowElevation = 1.dp
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${item.calories.toInt()} kcal · 蛋白 ${item.protein.toInt()}g · 碳水 ${item.carbs.toInt()}g · 脂肪 ${item.fat.toInt()}g",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Muted
                                )
                            }
                            WeightField(
                                grams = item.grams,
                                onChange = { viewModel.updateDraftGrams(index, it) },
                                modifier = Modifier.width(88.dp)
                            )
                            IconButton(onClick = { viewModel.removeDraft(index) }) {
                                Icon(Icons.Default.Delete, contentDescription = "删除${item.name}", tint = Muted)
                            }
                        }
                        if (blockedBy != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFFFE0E0))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = Color(0xFFB3413E),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    "命中忌口「$blockedBy」，不建议食用",
                                    modifier = Modifier.padding(start = 6.dp).weight(1f),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFB3413E)
                                )
                                TextButton(onClick = { viewModel.removeDraft(index) }) {
                                    Text("删掉", color = Color(0xFFB3413E))
                                }
                            }
                        }
                    }
                }
            }
        }

        val totalCalories = items.sumOf { it.calories }
        Surface(shape = RoundedCornerShape(18.dp), color = RoseLight.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("本餐合计", color = Muted, style = MaterialTheme.typography.bodyMedium)
                    Text("${totalCalories.toInt()} kcal", style = MaterialTheme.typography.titleLarge, color = RoseDark)
                }
                if (editingId != null) {
                    TextButton(onClick = { viewModel.clearDraft() }) { Text("取消编辑") }
                }
                Button(
                    enabled = items.isNotEmpty() && !saving,
                    onClick = {
                        val blocked = viewModel.blockedInDraft()
                        if (blocked != null) {
                            pendingBlockedSave = blocked
                        } else {
                            scope.launch {
                                saving = true
                                if (viewModel.saveMeal()) onSaved()
                                saving = false
                            }
                        }
                    }
                ) {
                    Text(
                        when {
                            saving -> "保存中…"
                            editingId != null -> "保存修改"
                            else -> "保存这餐"
                        }
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
    }

    foodToAdd?.let { food ->
        GramsDialog(
            food = food,
            onDismiss = { foodToAdd = null },
            onConfirm = { grams ->
                viewModel.addFood(food, grams)
                foodToAdd = null
            }
        )
    }

    if (showCustomDialog) {
        CustomFoodDialog(
            onDismiss = { showCustomDialog = false },
            onSave = { food, grams ->
                viewModel.addCustomFood(food, grams)
                showCustomDialog = false
            }
        )
    }

    pendingBlockedSave?.let { (foodName, keyword) ->
        AlertDialog(
            onDismissRequest = { pendingBlockedSave = null },
            title = { Text("含有忌口食物") },
            text = {
                Text("「$foodName」命中你设置的忌口「$keyword」。仍然要保存这一餐吗？")
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingBlockedSave = null
                    scope.launch {
                        saving = true
                        viewModel.saveAnyway()
                        saving = false
                        onSaved()
                    }
                }) { Text("仍要保存", color = Color(0xFFB3413E)) }
            },
            dismissButton = { TextButton(onClick = { pendingBlockedSave = null }) { Text("回去修改") } }
        )
    }
}

@Composable
private fun WeightField(grams: Double, onChange: (Double) -> Unit, modifier: Modifier = Modifier) {
    var text by remember { mutableStateOf(formatGrams(grams)) }
    LaunchedEffect(grams) {
        val current = text.toDoubleOrNull()
        if (current == null || kotlin.math.abs(current - grams) > 0.001) {
            text = formatGrams(grams)
        }
    }
    OutlinedTextField(
        value = text,
        onValueChange = { value ->
            text = value
            value.toDoubleOrNull()?.takeIf { it > 0 && it.isFinite() }?.let(onChange)
        },
        label = { Text("克") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier
    )
}

private fun formatGrams(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()

@Composable
private fun GramsDialog(food: Food, onDismiss: () -> Unit, onConfirm: (Double) -> Unit) {
    var grams by remember { mutableStateOf("100") }
    val parsed = grams.toDoubleOrNull() ?: 0.0
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("添加 ${food.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = grams,
                    onValueChange = { grams = it },
                    label = { Text("食用重量（克）") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                Text("预计 ${(food.caloriesPer100g * parsed / 100).toInt()} kcal", color = RoseDark)
            }
        },
        confirmButton = { Button(onClick = { if (parsed > 0) onConfirm(parsed) }, enabled = parsed > 0) { Text("添加") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

@Composable
private fun CustomFoodDialog(onDismiss: () -> Unit, onSave: (Food, Double) -> Unit) {
    var name by remember { mutableStateOf("") }
    var grams by remember { mutableStateOf("100") }
    var calories by remember { mutableStateOf("") }
    var protein by remember { mutableStateOf("") }
    var carbs by remember { mutableStateOf("") }
    var fat by remember { mutableStateOf("") }
    val valid = name.isNotBlank() &&
        (grams.toDoubleOrNull() ?: -1.0) > 0 &&
        listOf(calories, protein, carbs, fat).all {
            (it.toDoubleOrNull() ?: -1.0) >= 0
        }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("自定义食物（每100g）") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("食物名称") }, singleLine = true)
                OutlinedTextField(value = grams, onValueChange = { grams = it }, label = { Text("这次吃了多少克") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                OutlinedTextField(value = calories, onValueChange = { calories = it }, label = { Text("热量 kcal") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                OutlinedTextField(value = protein, onValueChange = { protein = it }, label = { Text("蛋白质 g") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                OutlinedTextField(value = carbs, onValueChange = { carbs = it }, label = { Text("碳水 g") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                OutlinedTextField(value = fat, onValueChange = { fat = it }, label = { Text("脂肪 g") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
            }
        },
        confirmButton = {
            Button(
                enabled = valid,
                onClick = {
                    onSave(
                        Food(
                            name = name.trim(),
                            caloriesPer100g = calories.toDouble(),
                            proteinPer100g = protein.toDouble(),
                            carbsPer100g = carbs.toDouble(),
                            fatPer100g = fat.toDouble(),
                            isCustom = true
                        ),
                        grams.toDouble()
                    )
                }
            ) { Text("保存并添加") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}
