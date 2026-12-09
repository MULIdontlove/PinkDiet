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
import com.pinkshi.localdiet.util.dayStartFlow
import com.pinkshi.localdiet.util.windowStartFlow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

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

    /**
     * 今日记录。日期边界跟随系统时间，跨零点后自动翻到新的一天。
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeTodayMeals(): Flow<List<MealRecord>> = dayStartFlow().flatMapLatest { today ->
        mealDao.observeMealsBetween(today, DateUtils.endOfDay(today))
    }

    fun observeRecentMeals(): Flow<List<MealRecord>> = mealDao.observeRecentMeals()

    /** 全部历史记录，不设天数上限。个人应用数据量小，历史页需要能翻到任意日期。 */
    fun observeAllMeals(): Flow<List<MealRecord>> = mealDao.observeAllMeals()

    /** 最近 days 天（含今天）的记录，窗口起点跟随系统时间。保留给统计卡片使用。 */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeMealsInLastDays(days: Int): Flow<List<MealRecord>> =
        windowStartFlow(days).flatMapLatest { from ->
            mealDao.observeMealsSince(from)
        }

    /** 某一天的全部记录，按时间正序。 */
    fun observeMealsOfDay(dayTime: Long): Flow<List<MealRecord>> =
        mealDao.observeMealsBetween(DateUtils.startOfDay(dayTime), DateUtils.endOfDay(dayTime))

    suspend fun mealsOfDay(dayTime: Long): List<MealRecord> =
        mealDao.mealsBetween(DateUtils.startOfDay(dayTime), DateUtils.endOfDay(dayTime))

    suspend fun earliestRecordedAt(): Long? = mealDao.earliestRecordedAt()

    fun observeWeights(): Flow<List<WeightRecord>> = weightDao.observeWeights()
    fun observeLatestWeight(): Flow<WeightRecord?> = weightDao.observeLatestWeight()

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeWeightsInLastDays(days: Int): Flow<List<WeightRecord>> =
        windowStartFlow(days).flatMapLatest { from ->
            weightDao.observeWeightsBetween(from, DateUtils.endOfDay(System.currentTimeMillis()))
        }

    fun observeWeightsOfDay(dayTime: Long): Flow<List<WeightRecord>> =
        weightDao.observeWeightsBetween(DateUtils.startOfDay(dayTime), DateUtils.endOfDay(dayTime))

    suspend fun weightsOfDay(dayTime: Long): List<WeightRecord> =
        weightDao.weightsBetween(DateUtils.startOfDay(dayTime), DateUtils.endOfDay(dayTime))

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
     * 如果换了照片，旧照片会被删掉，不留孤儿文件。
     */
    suspend fun updateMeal(
        record: MealRecord,
        mealType: MealType,
        items: List<MealItem>,
        imagePath: String?,
        recordedAt: Long
    ) {
        val previousImage = record.imagePath
        mealDao.update(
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
        // 换了图或清空了图，旧文件就没用了
        if (previousImage != null && previousImage != imagePath) {
            deleteImageFile(previousImage)
        }
    }

    suspend fun findMeal(id: Long): MealRecord? = mealDao.findById(id)

    fun parseItems(record: MealRecord): List<MealItem> = runCatching {
        json.decodeFromString<List<MealItem>>(record.itemsJson)
    }.getOrDefault(emptyList())

    /**
     * 删除记录。图片文件先不删，留给下次启动的孤儿清理兜底。
     * 这样 Snackbar 撤销时能原样恢复（含照片）；不撤销的图片会在下次启动被清掉。
     */
    suspend fun deleteMeal(record: MealRecord) {
        mealDao.delete(record)
    }

    suspend fun deleteMealById(id: Long) = mealDao.deleteById(id)

    /** 撤销删除：把原记录（含 id 和图片路径）原样插回。 */
    suspend fun restoreMeal(record: MealRecord) {
        mealDao.restore(record)
    }

    /**
     * 启动时清理孤儿图片：meal_images 目录里不在任何记录 imagePath 上的文件都删掉。
     * 覆盖编辑换图、异常退出、旧版本遗留等各种情况。
     *
     * @param imageDir 图片目录（通常是 filesDir/meal_images）
     * @return 删除的文件数
     */
    suspend fun cleanupOrphanImages(imageDir: File): Int =
        ImageCleaner.cleanup(imageDir, mealDao.allImagePaths())

    private fun deleteImageFile(path: String) {
        runCatching {
            val file = File(path)
            if (file.exists()) file.delete()
        }
    }

    suspend fun addWeight(weightKg: Double, recordedAt: Long = System.currentTimeMillis()) {
        val existing = weightDao.weightsBetween(0, Long.MAX_VALUE)
        weightDao.insert(WeightRecord(weightKg = weightKg, recordedAt = recordedAt))
        if (WeightSync.shouldSyncOnAdd(existing, recordedAt)) {
            profileDao.getProfile()?.let { profile ->
                if (kotlin.math.abs(profile.currentWeightKg - weightKg) > 0.001) {
                    profileDao.saveProfile(profile.copy(currentWeightKg = weightKg))
                }
            }
        }
    }

    /**
     * 保存个人资料。如果当前体重被改动，自动生成一条今天的体重记录，
     * 让「我的」里的当前体重和体重趋势图保持同源。
     *
     * @return 若生成了体重记录返回它，否则返回 null
     */
    suspend fun saveProfile(profile: UserProfile, createWeightRecord: Boolean = false): WeightRecord? {
        val old = profileDao.getProfile()
        profileDao.saveProfile(profile)
        if (!createWeightRecord) return null
        val changed = old == null || kotlin.math.abs(old.currentWeightKg - profile.currentWeightKg) > 0.001
        if (!changed) return null
        // 避免与「今天」已有的记录重复：同一天且数值相同就不新增
        val todayStart = DateUtils.startOfDay(System.currentTimeMillis())
        val todayEnd = DateUtils.endOfDay(System.currentTimeMillis())
        val existingToday = weightDao.weightsBetween(todayStart, todayEnd)
        if (existingToday.any { kotlin.math.abs(it.weightKg - profile.currentWeightKg) <= 0.001 }) return null
        val record = WeightRecord(weightKg = profile.currentWeightKg, recordedAt = System.currentTimeMillis())
        weightDao.insert(record)
        return record
    }

    /** 删除体重，并把档案当前体重回退到剩下记录里最新的一条。 */
    suspend fun deleteWeight(id: Long) {
        weightDao.deleteById(id)
        syncProfileToLatestWeight()
    }

    suspend fun restoreWeight(record: WeightRecord) {
        weightDao.restore(record)
        syncProfileToLatestWeight()
    }

    /** 把 user_profile.currentWeightKg 同步成体重流里最新的一条；没有记录了就保持不变。 */
    private suspend fun syncProfileToLatestWeight() {
        val profile = profileDao.getProfile() ?: return
        val remaining = weightDao.weightsBetween(0, Long.MAX_VALUE)
        if (remaining.isEmpty()) return
        val target = WeightSync.currentAfterDelete(remaining, profile.currentWeightKg)
        if (kotlin.math.abs(profile.currentWeightKg - target) > 0.001) {
            profileDao.saveProfile(profile.copy(currentWeightKg = target))
        }
    }
}
