# 粉食记 · PinkDiet

> 一个给女朋友私人使用的**减肥饮食手账** Android App。
> 粉色甜美贴纸风，单机运行，不需要账号、不需要服务器；拍照识餐、热量估算、饮食行动指南、体重与进度记录，
> 零食与饮料单独归类，历史食谱、热量和体重变化随时可回看；填了忌口后，搜索和 AI 识别都会主动避开。

<p>
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin&logoColor=white">
  <img alt="Jetpack Compose" src="https://img.shields.io/badge/Jetpack%20Compose-BOM%202024.10.01-4285F4?logo=jetpackcompose&logoColor=white">
  <img alt="minSdk" src="https://img.shields.io/badge/minSdk-26-3DDC84?logo=android&logoColor=white">
  <img alt="targetSdk" src="https://img.shields.io/badge/targetSdk-35-3DDC84?logo=android&logoColor=white">
  <img alt="License" src="https://img.shields.io/badge/License-MIT-E77D98">
</p>

---

## 这是什么

粉食记是一个**完全离线**的个人饮食记录工具。数据只存在手机本地的 Room 数据库里，不联网也能正常使用。

只有一项功能需要网络：**AI 拍照识餐**。你可以自己填任意 OpenAI 兼容服务的 `Base URL` / `API Key` / 支持图片输入的模型名；不填也能用，手动搜索食物、输入克重一样算热量。

## 功能

| 页面 | 能力 |
|---|---|
| **今日手账** | 当天三餐汇总、热量/蛋白质/碳水/脂肪进度、一周记录条带、体重趋势折线、目标进度条 |
| **记一餐** | 拍照 / 相册 → AI 识餐 → 逐项改重量（营养随比例重算）→ 保存；支持**早餐 / 午餐 / 晚餐 / 零食 / 饮料**五类；也可手动搜索内置食物或自定义食物 |
| **回顾** | 按天翻看历史：任意一天的食谱、摄入热量与三大营养素、当天体重，以及近 14 天热量柱状图；可补记、编辑、删除过去的记录 |
| **行动指南** | 按 Mifflin-St Jeor 算 BMR → ×活动系数得 TDEE → 给出每日热量目标与三餐+零食+饮料配比、蛋白质目标 |
| **我的** | 身高/体重/年龄/目标体重/活动量、体重记录与补录、忌口、AI 设置 |

## 技术栈

- **Kotlin 2.0.21** + **Jetpack Compose**（BOM 2024.10.01）+ Material 3
- **Room 2.6.1**（KSP 编译期生成 DAO），本地库 `pink_diet.db`
- **Navigation Compose** 单 Activity 四 Tab
- **OkHttp 4.12** + **kotlinx.serialization 1.7.3** 调 OpenAI 兼容的 `/chat/completions` 多模态接口
- **EncryptedSharedPreferences**（AES256_GCM）保存 API Key，失败时降级到普通 SharedPreferences
- **Coil** 加载餐食图片；图片存 App 私有目录 `files/meal_images`，长边压到 1280、JPEG 85、按 EXIF 自动纠偏
- AGP 8.7.3 / Gradle 8.9 / JDK 17 / compileSdk 35

## 目录结构

```
.
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/pinkshi/localdiet/
│       │   │   ├── MainActivity.kt              # 单 Activity 入口
│       │   │   ├── PinkDietApplication.kt       # 应用级容器 + 启动初始化
│       │   │   ├── ai/                          # 识餐抽象、OpenAI 兼容实现、密钥存储
│       │   │   ├── data/
│       │   │   │   ├── local/                   # Room Database / DAO
│       │   │   │   ├── model/                   # UserProfile / Food / MealRecord / WeightRecord
│       │   │   │   ├── repository/              # DietRepository
│       │   │   │   └── seed/                    # 40 种内置食物营养表
│       │   │   ├── ui/
│       │   │   │   ├── AppViewModel.kt          # 唯一 ViewModel，StateFlow 驱动
│       │   │   │   ├── navigation/              # NavHost + 底部导航
│       │   │   │   ├── screens/                 # 五个页面（今日/记一餐/回顾/指南/我的）
│       │   │   │   ├── components/              # 通用粉色贴纸组件
│       │   │   │   └── theme/                   # 配色与字体
│       │   │   └── util/                        # 营养计算、图片存储、日期工具
│       │   └── res/
│       └── test/                                # 营养计算与内置食物单测
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── gradle/wrapper/
├── gradlew / gradlew.bat
└── 一键构建.bat                                  # Windows 双击打包
```

## 构建

### 方式一：命令行（推荐，跨平台）

需要 **JDK 17** 和 **Android SDK 35**（`ANDROID_HOME` 指向 SDK 根目录，或写进 `local.properties` 的 `sdk.dir`）。

```bash
git clone <你的仓库地址> PinkDiet
cd PinkDiet

# Windows
gradlew.bat :app:assembleRelease
gradlew.bat :app:testDebugUnitTest

# macOS / Linux
chmod +x gradlew
./gradlew :app:assembleRelease
./gradlew :app:testDebugUnitTest
```

产物：`app/build/outputs/apk/release/app-release.apk`（当前 v1.3）

### 方式二：Windows 一键打包

```
双击 一键构建.bat
```

脚本会依次：写好 `local.properties` → 调 Gradle 打 release 包 → 把产物复制到根目录 `PinkDiet-v1.0.apk`。

> ⚠️ 这个脚本默认使用 `tools/` 下项目自带的 JDK / Gradle / SDK（**未纳入版本库**）。如果你 clone 下来没有 `tools/`，请改用「方式一」，或自己补齐 `tools/` 目录。

## 安装

把 APK 传到手机（Android 8.0 及以上）用文件管理器打开安装，首次需允许「安装未知来源应用」。

> release 包目前使用 **debug 签名**，可直接侧载，但不适合上架应用商店。要正式分发请自行生成 keystore 并配置 `signingConfigs`。

## AI 识餐配置

「我的 → AI 设置」填写三项：

| 字段 | 说明 | 示例 |
|---|---|---|
| Base URL | 填到 `/v1`，不含 `/chat/completions` | `https://api.openai.com/v1` |
| API Key | 你的密钥，用 EncryptedSharedPreferences 加密存储 | `sk-...` |
| 模型名 | 必须支持图片输入 | `gpt-4o-mini` |

**安全约束（代码里已强制）**：

- 非 `localhost` / `127.0.0.1` / `10.0.2.2` 的地址必须是 `https://`，明文 HTTP 直接拒绝
- Base URL 不允许带账号、查询参数、片段
- 照片以 base64 内联上传到你配置的服务；**不经过任何第三方中转**

## 数据模型与迁移

Room 数据库 `pink_diet.db`，当前 **version 2**：

| 表 | 说明 |
|---|---|
| `user_profile` | 单行，身高体重年龄目标活动量 |
| `foods` | 食物营养表，含 `alcoholPer100g`（酒类热量来自乙醇 7 kcal/g，不属于三大营养素） |
| `meal_records` | 每条记录 = 一次进食，`mealType` 为 `BREAKFAST`/`LUNCH`/`DINNER`/`SNACK`/`DRINK`，食物明细以 JSON 存 `itemsJson` |
| `weight_records` | 体重流水，可补录到过去的日期 |

v1 → v2 的迁移是 `ALTER TABLE foods ADD COLUMN alcoholPer100g REAL NOT NULL DEFAULT 0`，已有饮食、体重、档案数据全部保留。

## 营养算法

`util/NutritionCalculator.kt`：

```
BMR  = 10×体重kg + 6.25×身高cm − 5×年龄 + (男 5 / 女 −161)   // Mifflin-St Jeor
TDEE = BMR × 活动系数                                        // 1.2 / 1.375 / 1.55 / 1.725
目标 = TDEE × 0.85，且不低于 max(BMR, 女性 1200 kcal)
```

只有「当前体重 > 目标体重」且「BMI ≥ 18.5」时才启用热量缺口，否则按维持热量给。热量估算值仅供参考，不替代医生或营养师建议。

## 版本记录

### v1.3

修复 9 个现有功能缺陷：

1. **编辑记录不再漂移时间**：编辑旧记录不动日期时沿用原始时分秒；只有主动改日期才重算
2. **删除最新体重后档案回退**：`currentWeightKg` 同步成剩余记录里最新的一条
3. **历史无天数上限**：改为全量读取，可翻到任意日期，不再有「超过 90 天看不见」的静默丢失
4. **修正「今天跟随时间」的死代码**：用上一次的 today 值判断，用户停在今天时才跟随翻页
5. **忌口保存拦截**：草稿含忌口食物时拒绝保存并弹「仍要保存 / 回去修改」确认
6. **7/14 天窗口锚点跟随 today**：首页周贴纸、体重趋势、历史热量图都以当前浏览日期为锚点
7. **补录体重后输入框刷新**：本页改了档案体重时，未被手动编辑的输入框自动同步
8. **改当前体重生成体重记录**：个人资料里的体重变化会记一条当天的体重，趋势图与档案同源
9. **删除支持撤销**：餐食和体重删除后 Snackbar 显示「撤销」，原样恢复（含 id 与图片路径）；图片延迟到下次启动清理

新增 12 个单元测试（时间落点 6 / 体重同步 6），总计 **52 个**。

### v1.2

- **忌口生效**：搜索时命中忌口的食物排到最后并置灰、不可点选；AI 识别结果里命中的食物在草稿里高亮红条提示「不建议食用」并给出一键删除
- 忌口支持同义词展开：填「海鲜」能命中虾/蟹/贝，填「坚果」能命中花生/核桃/瓜子等
- **「今天」跟随系统时间**：日期边界改成 `StateFlow` + `flatMapLatest`，跨零点自动翻页，不用重启；顺带修掉了原来 `emitAll` 导致 `delay` 成死代码的问题
- **图片不再堆积**：删除记录时同步删掉照片；编辑换图时删掉旧图；启动时扫描 `meal_images` 清理所有孤儿文件
- 新增 22 个单元测试（忌口 8 / 日期边界 6 / 图片清理 8），总计 40 个

### v1.1

- 新增**零食**与**饮料**两类记录，与三餐并列；内置食物库从 40 条扩到 73 条（含 18 条零食、16 条饮料）
- 新增**回顾**页：按天翻看历史食谱、当天热量与三大营养素、当天体重，以及近 14 天热量柱状图
- 支持**补记**过去某天的餐食与体重，支持**编辑 / 删除**已有记录
- 首页「零食和饮料」合并成一块，一周贴纸可点进回顾页
- 数据库升到 v2（`foods` 增加 `alcoholPer100g`），带迁移，升级不丢数据

### v1.0

- 首个版本：四个 Tab、Room 本地库、40 种内置食物、OpenAI 兼容识餐、规则化饮食计划

## 隐私

- 无账号、无埋点、无第三方 SDK 上报
- 数据库、图片、AI 密钥全部留在本机
- `android:allowBackup="false"`，不参与系统云备份
- 只申请 `INTERNET` 一个权限；拍照走系统相机 Intent + FileProvider，不申请相机/存储权限

## License

[MIT](LICENSE)
