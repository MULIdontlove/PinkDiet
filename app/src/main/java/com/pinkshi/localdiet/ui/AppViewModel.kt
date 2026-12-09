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
import com.pinkshi.localdiet.util.MealImageStore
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
    val recentMeals: List<MealRecord> = emptyList(),
    val weights: List<WeightRecord> = emptyList()
)

data class DraftItem(
    val foodId: Long?,
    val name: String,
    val grams: Double,
    val calories: Double,
    val protein: Double,
    val carbs: Double,
    val fat: Double
)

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
        repository.observeRecentMeals(),
        repository.observeWeights()
    ) { profile, meals, recentMeals, weights -> AppState(profile, meals, recentMeals, weights) }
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

    private val _searchResults = MutableStateFlow<List<Food>>(emptyList())
    val searchResults: StateFlow<List<Food>> = _searchResults.asStateFlow()
    private var searchJob: Job? = null

    private val _aiSettings = MutableStateFlow(settingsStore.load())
    val aiSettings: StateFlow<AiSettings> = _aiSettings.asStateFlow()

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
    }

    fun searchFoods(query: String) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _searchResults.value = if (query.isBlank()) emptyList()
            else repository.searchFoods(query.trim()).first()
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
            try {
                val result = recognizer.recognize(File(path), _aiSettings.value)
                addRecognizedItems(result.map {
                    MealItem(
                        name = it.name,
                        grams = it.grams,
                        calories = it.calories,
                        protein = it.protein,
                        carbs = it.carbs,
                        fat = it.fat
                    )
                })
                _message.value = "识别完成，可修改重量后保存"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _message.value = e.message ?: "识别失败，请重试或手动搜索"
            } finally {
                _recognizing.value = false
            }
        }
    }

    suspend fun saveMeal(): Boolean {
        if (_draftItems.value.isEmpty()) {
            _message.value = "请先添加食物"
            return false
        }
        return try {
            repository.saveMeal(
                mealType = _mealType.value,
                items = _draftItems.value.map {
                    MealItem(it.foodId, it.name, it.grams, it.calories, it.protein, it.carbs, it.fat)
                },
                imagePath = _imagePath.value
            )
            clearDraft()
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _message.value = "保存失败：${e.message}"
            false
        }
    }

    fun saveProfile(profile: UserProfile) {
        viewModelScope.launch {
            repository.saveProfile(profile)
            _message.value = "个人资料已保存"
        }
    }

    fun addWeight(weight: Double) {
        if (!weight.isFinite() || weight <= 0) return
        viewModelScope.launch {
            repository.addWeight(weight)
            _message.value = "体重已记录"
        }
    }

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
