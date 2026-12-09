package com.pinkshi.localdiet.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.pinkshi.localdiet.ai.AiSettings
import com.pinkshi.localdiet.data.model.ActivityLevel
import com.pinkshi.localdiet.data.model.Gender
import com.pinkshi.localdiet.data.model.UserProfile
import com.pinkshi.localdiet.ui.AppState
import com.pinkshi.localdiet.ui.AppViewModel
import com.pinkshi.localdiet.ui.components.DashedLine
import com.pinkshi.localdiet.ui.components.StickerCard
import com.pinkshi.localdiet.ui.theme.Muted
import com.pinkshi.localdiet.ui.theme.RoseDark
import com.pinkshi.localdiet.ui.theme.RoseLight
import com.pinkshi.localdiet.ui.theme.White
import com.pinkshi.localdiet.ui.theme.Yellow
import com.pinkshi.localdiet.util.DateUtils

@Composable
fun ProfileScreen(state: AppState, viewModel: AppViewModel) {
    val profile = state.profile
    if (profile == null) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("正在整理你的手账…", color = RoseDark)
            Text("如果长时间没有加载，请重启应用并检查手机存储空间。", color = Muted)
        }
        return
    }
    val aiSettings by viewModel.aiSettings.collectAsState()
    var age by remember { mutableStateOf(profile.age.toString()) }
    var height by remember { mutableStateOf(profile.heightCm.toString()) }
    var currentWeight by remember { mutableStateOf(profile.currentWeightKg.toString()) }
    var targetWeight by remember { mutableStateOf(profile.targetWeightKg.toString()) }
    var gender by remember { mutableStateOf(profile.gender) }
    var activity by remember { mutableStateOf(profile.activityLevel) }
    var dislikes by remember { mutableStateOf(profile.dislikes) }
    var newWeight by remember { mutableStateOf("") }
    var backfillWeight by remember { mutableStateOf("") }
    var backfillDate by remember { mutableStateOf(DateUtils.addDays(System.currentTimeMillis(), -1)) }
    var baseUrl by remember { mutableStateOf(aiSettings.baseUrl) }
    var apiKey by remember { mutableStateOf(aiSettings.apiKey) }
    var model by remember { mutableStateOf(aiSettings.model) }
    var activityMenu by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        age = profile.age.toString()
        height = profile.heightCm.toString()
        currentWeight = profile.currentWeightKg.toString()
        targetWeight = profile.targetWeightKg.toString()
        gender = profile.gender
        activity = profile.activityLevel
        dislikes = profile.dislikes
        baseUrl = aiSettings.baseUrl
        apiKey = aiSettings.apiKey
        model = aiSettings.model
    }

    // 本页补录/删除体重会改变 profile.currentWeightKg。
    // 当输入框还停在「上一次的档案体重」（说明用户没手动改）时，跟着刷新；
    // 若用户正在手动输入别的值，就不覆盖。
    var lastSyncedWeight by remember { mutableStateOf(profile.currentWeightKg) }
    LaunchedEffect(profile.currentWeightKg) {
        val newValue = profile.currentWeightKg
        val fieldValue = currentWeight.toDoubleOrNull()
        if (fieldValue != null && kotlin.math.abs(fieldValue - lastSyncedWeight) <= 0.001) {
            currentWeight = newValue.toString()
        }
        lastSyncedWeight = newValue
    }

    val profileValid = (age.toIntOrNull() ?: 0) in 10..100 &&
        (height.toDoubleOrNull() ?: 0.0) in 100.0..230.0 &&
        (currentWeight.toDoubleOrNull() ?: 0.0) in 25.0..300.0 &&
        (targetWeight.toDoubleOrNull() ?: 0.0) in 25.0..300.0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text("我的", style = MaterialTheme.typography.headlineLarge, color = RoseDark)
        Text("把自己的节奏，调成喜欢的样子。", style = MaterialTheme.typography.bodyMedium, color = Muted)

        StickerCard(tapeColor = Yellow) {
            Text("个人资料", style = MaterialTheme.typography.titleLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Gender.entries.forEach { item ->
                    FilterChip(
                        selected = gender == item,
                        onClick = { gender = item },
                        label = { Text(if (item == Gender.FEMALE) "女生" else "男生") }
                    )
                }
            }
            NumberField(age, { age = it }, "年龄")
            NumberField(height, { height = it }, "身高（cm）")
            NumberField(currentWeight, { currentWeight = it }, "当前体重（kg）")
            NumberField(targetWeight, { targetWeight = it }, "目标体重（kg）")
            Box {
                OutlinedButton(onClick = { activityMenu = true }) {
                    Text("活动量：${activity.label}")
                }
                DropdownMenu(expanded = activityMenu, onDismissRequest = { activityMenu = false }) {
                    ActivityLevel.entries.forEach { item ->
                        DropdownMenuItem(
                            text = { Text(item.label) },
                            onClick = { activity = item; activityMenu = false }
                        )
                    }
                }
            }
            OutlinedTextField(
                value = dislikes,
                onValueChange = { dislikes = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("忌口（用逗号分隔）") },
                placeholder = { Text("如：香菜、海鲜、花生") }
            )
            Button(
                modifier = Modifier.fillMaxWidth(),
                enabled = profileValid,
                onClick = {
                    viewModel.saveProfile(
                        UserProfile(
                            age = age.toInt(),
                            gender = gender,
                            heightCm = height.toDouble(),
                            currentWeightKg = currentWeight.toDouble(),
                            targetWeightKg = targetWeight.toDouble(),
                            activityLevel = activity,
                            dislikes = dislikes.trim()
                        )
                    )
                }
            ) { Text("保存个人资料") }
        }

        StickerCard(tapeColor = RoseLight) {
            Text("记录体重", style = MaterialTheme.typography.titleLarge)
            Text("建议固定早晨、如厕后称重，看 7 日平均更有意义。", color = Muted)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = newWeight,
                    onValueChange = { newWeight = it },
                    modifier = Modifier.weight(1f),
                    label = { Text("体重（kg）") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                Button(
                    enabled = (newWeight.toDoubleOrNull() ?: 0.0) > 0,
                    onClick = {
                        newWeight.toDoubleOrNull()?.let { viewModel.addWeight(it) }
                        newWeight = ""
                    }
                ) { Text("记一下") }
            }
            DashedLine()
            Text("补录以前的体重", style = MaterialTheme.typography.titleMedium)
            Text("想补记前几天漏掉的称重，选个日期再填数字就行。", color = Muted, style = MaterialTheme.typography.bodyMedium)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { backfillDate = DateUtils.addDays(backfillDate, -1) }) {
                    Text("−1 天")
                }
                Surface(shape = MaterialTheme.shapes.small, color = White, modifier = Modifier.weight(1f)) {
                    Text(
                        "${DateUtils.monthDay(backfillDate)} ${DateUtils.weekday(backfillDate)}",
                        modifier = Modifier.padding(vertical = 10.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        color = RoseDark
                    )
                }
                OutlinedButton(
                    onClick = { backfillDate = DateUtils.addDays(backfillDate, 1) },
                    enabled = DateUtils.startOfDay(backfillDate) < DateUtils.startOfDay(System.currentTimeMillis())
                ) {
                    Text("+1 天")
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = backfillWeight,
                    onValueChange = { backfillWeight = it },
                    modifier = Modifier.weight(1f),
                    label = { Text("那天的体重（kg）") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                Button(
                    enabled = (backfillWeight.toDoubleOrNull() ?: 0.0) > 0,
                    onClick = {
                        backfillWeight.toDoubleOrNull()?.let { viewModel.addWeight(it, backfillDate) }
                        backfillWeight = ""
                    }
                ) { Text("补记") }
            }
            DashedLine()
            Text(
                "最近 ${state.weights.size} 次记录 · 当前 ${profile.currentWeightKg} kg · 目标 ${profile.targetWeightKg} kg",
                color = RoseDark
            )
        }

        StickerCard(tapeColor = Yellow) {
            Text("AI 识别设置", style = MaterialTheme.typography.titleLarge)
            Text(
                "填写到 /v1 即可（不要填完整 /chat/completions）。点击 AI 识别时，照片会上传至该服务；除识别外，饮食和体重记录只保存在本机。请使用 HTTPS，密钥加密保存在本机。",
                color = Muted
            )
            OutlinedTextField(
                value = baseUrl,
                onValueChange = { baseUrl = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Base URL") },
                placeholder = { Text("https://api.openai.com/v1") },
                singleLine = true
            )
            OutlinedTextField(
                value = apiKey,
                onValueChange = { apiKey = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("API Key") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true
            )
            OutlinedTextField(
                value = model,
                onValueChange = { model = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Model") },
                placeholder = { Text("gpt-4o-mini") },
                singleLine = true
            )
            Button(
                modifier = Modifier.fillMaxWidth(),
                enabled = baseUrl.isNotBlank() && apiKey.isNotBlank() && model.isNotBlank(),
                onClick = { viewModel.saveAiSettings(AiSettings(baseUrl, apiKey, model)) }
            ) { Text("安全保存 AI 设置") }
            Text(
                "也可以不配置 AI，手动搜索同样可以完整记录。云端实现可在 FoodRecognizer 接口处替换。",
                style = MaterialTheme.typography.bodyMedium,
                color = Muted
            )
        }

        Surface(color = White, shape = MaterialTheme.shapes.large) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("粉食记 · 单机私人版", style = MaterialTheme.typography.titleMedium)
                Text("除 AI 识别时上传至你配置的服务外，饮食、体重和图片仅保存在这台设备的内部存储中。卸载应用会删除数据。", color = Muted)
                Text("版本 1.3 · 为好好吃饭而生", color = RoseDark)
            }
        }
    }
}

@Composable
private fun NumberField(value: String, onChange: (String) -> Unit, label: String) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
    )
}
