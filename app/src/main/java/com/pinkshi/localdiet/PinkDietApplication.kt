package com.pinkshi.localdiet

import android.app.Application
import android.util.Log
import com.pinkshi.localdiet.data.local.PinkDietDatabase
import com.pinkshi.localdiet.data.repository.DietRepository
import com.pinkshi.localdiet.util.MealImageStore
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PinkDietApplication : Application() {
    val repository: DietRepository by lazy {
        DietRepository(PinkDietDatabase.get(this))
    }
    private val exceptionHandler = CoroutineExceptionHandler { _, error ->
        Log.e(TAG, "本地数据初始化失败", error)
    }
    private val applicationScope = CoroutineScope(
        SupervisorJob() + Dispatchers.IO + exceptionHandler
    )

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch {
            repository.ensureInitialized()
            // 清掉不在任何记录上的孤儿图片（编辑换图、异常退出、旧版本遗留）
            val removed = repository.cleanupOrphanImages(MealImageStore(this@PinkDietApplication).imageDirectory())
            if (removed > 0) Log.i(TAG, "已清理 $removed 张无主图片")
        }
    }

    private companion object { const val TAG = "PinkDiet" }
}
