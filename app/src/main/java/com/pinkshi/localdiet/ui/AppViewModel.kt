package com.pinkshi.localdiet.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pinkshi.localdiet.PinkDietApplication
import com.pinkshi.localdiet.ai.AiSettings
import com.pinkshi.localdiet.ai.AiSettingsStore
import com.pinkshi.localdiet.ai.FoodRecognitionException
import com.pinkshi.localdiet.ai.FoodRecognizer
import com.pinkshi.localdiet.ai.OpenAiFoodRecognizer
import com.pinkshi.localdiet.data.model.Food
import com.pinkshi.localdiet.data.model.MealItem
import com.pinkshi.localdiet.data.model.MealRecord
import com.pinkshi.localdiet.data.model.MealType
import com.pinkshi.localdiet.data.model.UserProfile
import com.pinkshi.localdiet.data.model.WeightRecord
import com.pinkshi.localdiet.data.repository.DietRepository
import com.pinkshi.localdiet.util.DateUtils
import com.pinkshi.localdiet.util.DislikeFilter
import com.pinkshi.localdiet.util.MealImageStore
import com.pinkshi.localdiet.util.dayStartFlow
import com.pinkshi.localdiet.util.resolveRecordedAt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

data class AppState(
    val profile: UserProfile? = null,
    val todayMeals: List<MealRecord> = emptyList(),
    /** 全部历史记录（不限天数），按时间倒序。历史页可翻到任意日期。 */
    val recentMeals: List<MealRecord> = emptyList(),
    val weights: List<WeightRecord> = emptyList()
) {
    fun mealsOf(dayTime: Long): List<MealRecord> =
        recentMeals.filter { DateUtils.isSameDay(it.recordedAt, dayTime) }

    fun caloriesOf(dayTime: Long): Double = mealsOf(dayTime).sumOf { it.totalCalories }

    fun weightsOf(dayTime: Long): List<WeightRecord> =
        weights.filter { DateUtils.isSameDay(it.recordedAt, dayTime) }

    /** 有记录的所有日期，按时间倒序（去重）。 */
    val recordedDays: List<Long>
        get() = (recentMeals.map { DateUtils.startOfDay(it.recordedAt) } +
                weights.map { DateUtils.startOfDay(it.recordedAt) })
            .distinct()
            .sortedDescending()
}

data class DraftItem(
    val foodId: Long?,
    val name: String,
    val grams: Double,
    val calories: Double,
    val protein: Double,
    val carbs: Double,
    val fat: Double
)

/** 一次可撤销的删除。携带原对象，撤销时原样恢复（含 id 与图片路径）。 */
sealed class UndoEvent {
    data class Meal(val record: MealRecord, val label: String) : UndoEvent()
    data class Weight(val record: WeightRecord, val label: String) : UndoEvent()
}

class AppViewModel(
    application: Application,
    private val repository: DietRepository,
    private val settingsStore: AiSettingsStore,
    private val imageStore: MealImageStore,
    private val recognizer: FoodRecognizer
) : AndroidViewModel(application) {

    val state: StateFlow<AppState> = combine(
        repository.observeProfile(),
        repository.observeTodayMeals(),
        repository.observeAllMeals(),
        repository.observeWeights()
    ) { profile, meals, allMeals, weights -> AppState(profile, meals, allMeals, weights) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppState())

    private val _draftItems = MutableStateFlow<List<DraftItem>>(emptyList())
    val draftItems: StateFlow<List<DraftItem>> = _draftItems.asStateFlow()

    private val _mealType = MutableStateFlow(MealType.LUNCH)
    val mealType: StateFlow<MealType> = _mealType.asStateFlow()

    private val _imagePath = MutableStateFlow<String?>(null)
    val imagePath: StateFlow<String?> = _imagePath.asStateFlow()

    private val _recognizing = MutableStateFlow(false)
    val recognizing: StateFlow<Boolean> = _recognizing.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    /** 可撤销的删除事件：Snackbar 显示「撤销」按钮。餐食和体重各一种。 */
    private val _undoEvent = MutableStateFlow<UndoEvent?>(null)
    val undoEvent: StateFlow<UndoEvent?> = _undoEvent.asStateFlow()

    private val _searchResults = MutableStateFlow<List<Food>>(emptyList())
    val searchResults: StateFlow<List<Food>> = _searchResults.asStateFlow()
    private var searchJob: Job? = null

    /** 忌口关键词（由 profile.dislikes 解析而来），用于搜索排序和识别提示。 */
    private val _dislikeKeywords = MutableStateFlow<List<String>>(emptyList())
    val dislikeKeywords: StateFlow<List<String>> = _dislikeKeywords.asStateFlow()

    /** 最近一次 AI 识别里命中忌口的食物名 → 命中的关键词。 */
    private val _blockedFoods = MutableStateFlow<Map<String, String>>(emptyMap())
    val blockedFoods: StateFlow<Map<String, String>> = _blockedFoods.asStateFlow()

    private val _aiSettings = MutableStateFlow(settingsStore.load())
    val aiSettings: StateFlow<AiSettings> = _aiSettings.asStateFlow()

    /** 正在浏览的日期（当天 00:00）。历史页与「记一餐」共用。 */
    private val _selectedDay = MutableStateFlow(DateUtils.startOfDay(System.currentTimeMillis()))
    val selectedDay: StateFlow<Long> = _selectedDay.asStateFlow()

    /** 跟随系统时间的「今天」。跨零点后自动更新，让首页日期与数据同步翻页。 */
    private val _today = MutableStateFlow(DateUtils.startOfDay(System.currentTimeMillis()))
    val today: StateFlow<Long> = _today.asStateFlow()

    /** 非空表示正在编辑一条已有记录，而不是新建。 */
    private val _editingRecordId = MutableStateFlow<Long?>(null)
    val editingRecordId: StateFlow<Long?> = _editingRecordId.asStateFlow()

    /** 正在编辑的记录原始时间。用户不动日期就沿用，避免编辑一次时间就漂移。 */
    private var editingOriginalRecordedAt: Long? = null

    /** 用户是否在编辑态主动改过日期。 */
    private var editingDateChanged = false

    fun selectDay(dayTime: Long) {
        val newDay = DateUtils.startOfDay(dayTime)
        if (_editingRecordId.value != null && newDay != _selectedDay.value) {
            editingDateChanged = true
        }
        _selectedDay.value = newDay
    }

    fun setMealType(type: MealType) { _mealType.value = type }

    suspend fun createCameraFile(): File = imageStore.createCameraFile()

    suspend fun saveCameraImage(file: File) {
        _imagePath.value = imageStore.saveFromCamera(file)
    }

    suspend fun savePickedImage(uri: Uri) {
        try {
            _imagePath.value = imageStore.saveFromUri(uri)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw FoodRecognitionException("图片读取失败，请换一张试试", e)
        }
    }

    fun addFood(food: Food, grams: Double) {
        if (!grams.isFinite() || grams <= 0) return
        val factor = grams / 100.0
        _draftItems.value = _draftItems.value + DraftItem(
            foodId = food.id,
            name = food.name,
            grams = grams,
            calories = food.caloriesPer100g * factor,
            protein = food.proteinPer100g * factor,
            carbs = food.carbsPer100g * factor,
            fat = food.fatPer100g * factor
        )
    }

    fun addRecognizedItems(items: List<MealItem>) {
        val valid = items.filter {
            it.grams > 0 && it.grams.isFinite() &&
                it.calories >= 0 && it.protein >= 0 && it.carbs >= 0 && it.fat >= 0
        }
        _draftItems.value = _draftItems.value + valid.map {
            DraftItem(it.foodId, it.name, it.grams, it.calories, it.protein, it.carbs, it.fat)
        }
    }

    fun updateDraftGrams(index: Int, grams: Double) {
        val current = _draftItems.value.getOrNull(index) ?: return
        if (!grams.isFinite() || grams <= 0 || current.grams <= 0) return
        val perGramCalories = current.calories / current.grams
        val perGramProtein = current.protein / current.grams
        val perGramCarbs = current.carbs / current.grams
        val perGramFat = current.fat / current.grams
        _draftItems.value = _draftItems.value.toMutableList().apply {
            this[index] = current.copy(
                grams = grams,
                calories = perGramCalories * grams,
                protein = perGramProtein * grams,
                carbs = perGramCarbs * grams,
                fat = perGramFat * grams
            )
        }
    }

    fun removeDraft(index: Int) {
        _draftItems.value = _draftItems.value.filterIndexed { i, _ -> i != index }
    }

    fun clearDraft() {
        _draftItems.value = emptyList()
        _imagePath.value = null
        _editingRecordId.value = null
        _blockedFoods.value = emptyMap()
        editingOriginalRecordedAt = null
        editingDateChanged = false
    }

    /** 载入一条已有记录进入编辑态：食物清单、类型、照片、日期都还原。 */
    fun startEditing(record: MealRecord) {
        _editingRecordId.value = record.id
        _mealType.value = record.mealType
        _imagePath.value = record.imagePath
        editingOriginalRecordedAt = record.recordedAt
        editingDateChanged = false
        _selectedDay.value = DateUtils.startOfDay(record.recordedAt)
        _blockedFoods.value = emptyMap()
        _draftItems.value = repository.parseItems(record).map {
            DraftItem(it.foodId, it.name, it.grams, it.calories, it.protein, it.carbs, it.fat)
        }
    }

    fun isEditing(): Boolean = _editingRecordId.value != null

    init {
        // 档案里的忌口一变，就重新解析关键词
        viewModelScope.launch {
            repository.observeProfile().collect { profile ->
                _dislikeKeywords.value = DislikeFilter.parse(profile?.dislikes.orEmpty())
            }
        }
        // 跟随系统时间：跨零点自动把「今天」推进到新的一天
        viewModelScope.launch {
            var previousToday = _today.value
            dayStartFlow().collect { day ->
                if (day != previousToday) {
                    // 用户正停在「旧的那一天」时，跟随一起翻页；停在更早的历史日期则不动
                    if (_selectedDay.value == previousToday) {
                        _selectedDay.value = day
                    }
                    previousToday = day
                }
                _today.value = day
            }
        }
    }

    /** 食物名是否命中忌口；命中时返回命中的关键词。 */
    fun blockedReason(foodName: String): String? =
        DislikeFilter.match(foodName, _dislikeKeywords.value)

    /** 当前草稿里第一个命中忌口的食物 → 命中的关键词；没有则 null。 */
    fun blockedInDraft(): Pair<String, String>? {
        val keywords = _dislikeKeywords.value
        return _draftItems.value.firstNotNullOfOrNull { item ->
            DislikeFilter.match(item.name, keywords)?.let { hit -> item.name to hit }
        }
    }

    fun searchFoods(query: String) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            if (query.isBlank()) {
                _searchResults.value = emptyList()
                return@launch
            }
            val keywords = _dislikeKeywords.value
            val raw = repository.searchFoods(query.trim()).first()
            // 命中忌口的排到后面，其余保持原有顺序（自定义优先、名称升序）
            _searchResults.value = raw.sortedBy { food ->
                if (DislikeFilter.match(food.name, keywords) != null) 1 else 0
            }
        }
    }

    fun recognizeFood() {
        val path = _imagePath.value
        if (path == null) {
            _message.value = "请先拍照或从相册选择图片"
            return
        }
        viewModelScope.launch {
            _recognizing.value = true
            _blockedFoods.value = emptyMap()
            try {
                val result = recognizer.recognize(File(path), _aiSettings.value)
                val recognized = result.map {
                    MealItem(
                        name = it.name,
                        grams = it.grams,
                        calories = it.calories,
                        protein = it.protein,
                        carbs = it.carbs,
                        fat = it.fat
                    )
                }
                addRecognizedItems(recognized)

                // 识别结果里命中忌口的，单独提示；食物仍加进草稿，让用户自己决定删不删
                val keywords = _dislikeKeywords.value
                val blocked = recognized.mapNotNull { item ->
                    DislikeFilter.match(item.name, keywords)?.let { hit -> item.name to hit }
                }.toMap()
                _blockedFoods.value = blocked

                _message.value = if (blocked.isEmpty()) {
                    "识别完成，可修改重量后保存"
                } else {
                    "注意：${blocked.keys.joinToString("、")} 命中你的忌口（${blocked.values.distinct().joinToString("、")}），建议删掉再保存"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _message.value = e.message ?: "识别失败，请重试或手动搜索"
            } finally {
                _recognizing.value = false
            }
        }
    }

    /**
     * 保存草稿。编辑态走更新，新建态走插入。
     * 新建时时间落在「当前浏览日期」上：今天用此刻，过去某天沿用当前时分。
     */
    suspend fun saveMeal(): Boolean {
        if (_draftItems.value.isEmpty()) {
            _message.value = "请先添加食物"
            return false
        }
        val items = _draftItems.value.map {
            MealItem(it.foodId, it.name, it.grams, it.calories, it.protein, it.carbs, it.fat)
        }
        val day = _selectedDay.value
        val editingId = _editingRecordId.value

        // 忌口拦截：草稿里若有命中忌口的食物，拒绝直接保存，要求用户处理
        val keywords = _dislikeKeywords.value
        val blocked = items.firstNotNullOfOrNull { DislikeFilter.match(it.name, keywords)?.let { hit -> it.name to hit } }
        if (blocked != null && !allowSaveWithDislikedFood) {
            _message.value = "「${blocked.first}」命中忌口（${blocked.second}），请删掉后再保存"
            return false
        }
        allowSaveWithDislikedFood = false

        // 时间落点（纯函数，见 RecordTimeResolver，有单元测试锁定）：
        // - 编辑态且用户没改日期：沿用原始 recordedAt（保留时分秒）
        // - 编辑态改了日期 / 新建：今天用现在，过去沿用当前时分
        val original = if (editingId != null) editingOriginalRecordedAt else null
        val recordedAt = resolveRecordedAt(original, editingDateChanged, day, System.currentTimeMillis())

        return try {
            if (editingId != null) {
                val existing = repository.findMeal(editingId)
                if (existing == null) {
                    _message.value = "这条记录已不存在"
                    false
                } else {
                    repository.updateMeal(
                        record = existing,
                        mealType = _mealType.value,
                        items = items,
                        imagePath = _imagePath.value,
                        recordedAt = recordedAt
                    )
                    clearDraft()
                    _message.value = "已更新这条记录"
                    true
                }
            } else {
                repository.saveMeal(
                    mealType = _mealType.value,
                    items = items,
                    imagePath = _imagePath.value,
                    recordedAt = recordedAt
                )
                clearDraft()
                _message.value = if (DateUtils.isToday(day)) "已记下这一餐"
                else "已补记到 ${DateUtils.monthDay(day)}"
                true
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _message.value = "保存失败：${e.message}"
            false
        }
    }

    /** 用户明确选择「仍要保存」时，允许这一次放过忌口拦截。 */
    private var allowSaveWithDislikedFood = false
    fun saveAnyway() {
        if (_draftItems.value.isEmpty()) return
        allowSaveWithDislikedFood = true
        viewModelScope.launch { saveMeal() }
    }

    fun deleteMeal(record: MealRecord) {
        viewModelScope.launch {
            runCatching { repository.deleteMeal(record) }
                .onSuccess {
                    _message.value = "已删除「${record.mealType.label}」"
                    _undoEvent.value = UndoEvent.Meal(record, "已删除「${record.mealType.label}」")
                }
                .onFailure { _message.value = "删除失败：${it.message}" }
        }
    }

    fun saveProfile(profile: UserProfile) {
        viewModelScope.launch {
            val createdWeight = repository.saveProfile(profile, createWeightRecord = true)
            _message.value = if (createdWeight != null) {
                "个人资料已保存，并记下今天的体重 ${createdWeight.weightKg} kg"
            } else "个人资料已保存"
        }
    }

    /** 记录体重。dayTime 非空表示补录到某一天。 */
    fun addWeight(weight: Double, dayTime: Long? = null) {
        if (!weight.isFinite() || weight <= 0) return
        viewModelScope.launch {
            val at = dayTime?.let { DateUtils.withDateOf(it, System.currentTimeMillis()) }
                ?: System.currentTimeMillis()
            repository.addWeight(weight, at)
            _message.value = if (dayTime != null && !DateUtils.isToday(dayTime)) {
                "已补记 ${DateUtils.monthDay(dayTime)} 的体重"
            } else "体重已记录"
        }
    }

    fun deleteWeight(record: WeightRecord) {
        viewModelScope.launch {
            runCatching { repository.deleteWeight(record.id) }
                .onSuccess {
                    _message.value = "已删除 ${record.weightKg} kg 的记录"
                    _undoEvent.value = UndoEvent.Weight(record, "已删除 ${record.weightKg} kg 的记录")
                }
                .onFailure { _message.value = "删除失败：${it.message}" }
        }
    }

    /** 撤销最近一次删除。 */
    fun undoDelete() {
        val event = _undoEvent.value ?: return
        _undoEvent.value = null
        viewModelScope.launch {
            runCatching {
                when (event) {
                    is UndoEvent.Meal -> repository.restoreMeal(event.record)
                    is UndoEvent.Weight -> repository.restoreWeight(event.record)
                }
            }.onSuccess { _message.value = "已恢复" }
                .onFailure { _message.value = "恢复失败：${it.message}" }
        }
    }

    fun consumeUndoEvent() { _undoEvent.value = null }

    fun addCustomFood(food: Food, grams: Double = 100.0) {
        viewModelScope.launch {
            val id = repository.addCustomFood(food)
            addFood(food.copy(id = if (id > 0) id else 0), grams)
            _message.value = "自定义食物已添加"
        }
    }

    fun saveAiSettings(settings: AiSettings) {
        settingsStore.save(settings)
        _aiSettings.value = settings
        _message.value = "AI 设置已保存；识别时照片会上传至你配置的服务"
    }

    fun showMessage(message: String) { _message.value = message }
    fun clearMessage() { _message.value = null }

    companion object {
        fun factory(application: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val app = application as PinkDietApplication
                    return AppViewModel(
                        application,
                        app.repository,
                        AiSettingsStore(application),
                        MealImageStore(application),
                        OpenAiFoodRecognizer()
                    ) as T
                }
            }
    }
}
