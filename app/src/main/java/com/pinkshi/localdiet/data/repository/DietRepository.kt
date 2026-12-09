package com.pinkshi.localdiet.data.repository

import com.pinkshi.localdiet.data.local.PinkDietDatabase
import com.pinkshi.localdiet.data.model.ActivityLevel
import com.pinkshi.localdiet.data.model.Food
import com.pinkshi.localdiet.data.model.Gender
import com.pinkshi.localdiet.data.model.MealItem
import com.pinkshi.localdiet.data.model.MealRecord
import com.pinkshi.localdiet.data.model.MealType
import com.pinkshi.localdiet.data.model.UserProfile
import com.pinkshi.localdiet.data.model.WeightRecord
import com.pinkshi.localdiet.data.seed.BuiltInFoods
import com.pinkshi.localdiet.util.DateUtils
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class DietRepository(private val db: PinkDietDatabase) {
    private val profileDao = db.userProfileDao()
    private val foodDao = db.foodDao()
    private val mealDao = db.mealRecordDao()
    private val weightDao = db.weightRecordDao()
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun ensureInitialized() {
        foodDao.insertAll(BuiltInFoods.foods)
        if (profileDao.getProfile() == null) {
            profileDao.saveProfile(
                UserProfile(
                    age = 28,
                    gender = Gender.FEMALE,
                    heightCm = 165.0,
                    currentWeightKg = 60.0,
                    targetWeightKg = 55.0,
                    activityLevel = ActivityLevel.LIGHT,
                    dislikes = ""
                )
            )
        }
    }

    fun observeProfile(): Flow<UserProfile?> = profileDao.observeProfile()
    fun observeFoods(): Flow<List<Food>> = foodDao.observeFoods()
    fun searchFoods(query: String): Flow<List<Food>> = foodDao.searchFoods(query)

    fun observeTodayMeals(): Flow<List<MealRecord>> = flow {
        while (currentCoroutineContext().isActive) {
            val now = System.currentTimeMillis()
            emitAll(
                mealDao.observeMealsBetween(
                    DateUtils.startOfDay(now),
                    DateUtils.endOfDay(now)
                )
            )
            delay(60_000)
        }
    }

    fun observeRecentMeals(): Flow<List<MealRecord>> = mealDao.observeRecentMeals()

    /** 最近 days 天（含今天）的全部记录，供历史页与统计使用。 */
    fun observeMealsInLastDays(days: Int): Flow<List<MealRecord>> =
        mealDao.observeMealsSince(DateUtils.startOfDay(DateUtils.daysAgo(days - 1)))

    /** 某一天的全部记录，按时间正序。 */
    fun observeMealsOfDay(dayTime: Long): Flow<List<MealRecord>> =
        mealDao.observeMealsBetween(DateUtils.startOfDay(dayTime), DateUtils.endOfDay(dayTime))

    suspend fun mealsOfDay(dayTime: Long): List<MealRecord> =
        mealDao.mealsBetween(DateUtils.startOfDay(dayTime), DateUtils.endOfDay(dayTime))

    suspend fun earliestRecordedAt(): Long? = mealDao.earliestRecordedAt()

    fun observeWeights(): Flow<List<WeightRecord>> = weightDao.observeWeights()
    fun observeLatestWeight(): Flow<WeightRecord?> = weightDao.observeLatestWeight()

    fun observeWeightsInLastDays(days: Int): Flow<List<WeightRecord>> =
        weightDao.observeWeightsBetween(
            DateUtils.startOfDay(DateUtils.daysAgo(days - 1)),
            DateUtils.endOfDay(System.currentTimeMillis())
        )

    fun observeWeightsOfDay(dayTime: Long): Flow<List<WeightRecord>> =
        weightDao.observeWeightsBetween(DateUtils.startOfDay(dayTime), DateUtils.endOfDay(dayTime))

    suspend fun weightsOfDay(dayTime: Long): List<WeightRecord> =
        weightDao.weightsBetween(DateUtils.startOfDay(dayTime), DateUtils.endOfDay(dayTime))

    suspend fun saveProfile(profile: UserProfile) = profileDao.saveProfile(profile)

    suspend fun addCustomFood(food: Food): Long {
        val insertedId = foodDao.insert(food)
        if (insertedId > 0) return insertedId
        return foodDao.findByName(food.name)?.id ?: -1L
    }

    suspend fun saveMeal(
        mealType: MealType,
        items: List<MealItem>,
        imagePath: String?,
        recordedAt: Long = System.currentTimeMillis()
    ): Long = mealDao.insert(
        MealRecord(
            mealType = mealType,
            totalCalories = items.sumOf { it.calories },
            totalProtein = items.sumOf { it.protein },
            totalCarbs = items.sumOf { it.carbs },
            totalFat = items.sumOf { it.fat },
            imagePath = imagePath,
            recordedAt = recordedAt,
            itemsJson = json.encodeToString(items)
        )
    )

    /**
     * 更新一条已有记录：换类型、换时间、换食物清单或换照片。
     * 营养合计由食物清单重算，避免合计与明细不一致。
     */
    suspend fun updateMeal(
        record: MealRecord,
        mealType: MealType,
        items: List<MealItem>,
        imagePath: String?,
        recordedAt: Long
    ) = mealDao.update(
        record.copy(
            mealType = mealType,
            totalCalories = items.sumOf { it.calories },
            totalProtein = items.sumOf { it.protein },
            totalCarbs = items.sumOf { it.carbs },
            totalFat = items.sumOf { it.fat },
            imagePath = imagePath,
            recordedAt = recordedAt,
            itemsJson = json.encodeToString(items)
        )
    )

    suspend fun findMeal(id: Long): MealRecord? = mealDao.findById(id)

    fun parseItems(record: MealRecord): List<MealItem> = runCatching {
        json.decodeFromString<List<MealItem>>(record.itemsJson)
    }.getOrDefault(emptyList())

    suspend fun deleteMeal(record: MealRecord) = mealDao.delete(record)

    suspend fun deleteMealById(id: Long) = mealDao.deleteById(id)

    suspend fun addWeight(weightKg: Double, recordedAt: Long = System.currentTimeMillis()) {
        weightDao.insert(WeightRecord(weightKg = weightKg, recordedAt = recordedAt))
        val profile = profileDao.getProfile() ?: return
        // 只有补录的是最近一条体重时才同步到档案，避免补录旧数据把当前体重改回过去
        val latest = weightDao.weightsBetween(0, Long.MAX_VALUE).maxByOrNull { it.recordedAt }
        if (latest == null || recordedAt >= latest.recordedAt) {
            profileDao.saveProfile(profile.copy(currentWeightKg = weightKg))
        }
    }

    suspend fun deleteWeight(id: Long) = weightDao.deleteById(id)
}
