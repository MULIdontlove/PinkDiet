package com.pinkshi.localdiet.ai

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.net.URI
import java.util.concurrent.TimeUnit

@Serializable
private data class ImageUrl(val url: String)

@Serializable
private data class ContentPart(val type: String, val text: String? = null, val image_url: ImageUrl? = null)

@Serializable
private data class ChatMessage(val role: String, val content: List<ContentPart>)

@Serializable
private data class ChatRequest(
    val model: String,
    val messages: List<ChatMessage>,
    val temperature: Double,
    val response_format: JsonObject
)

class OpenAiFoodRecognizer(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()
) : FoodRecognizer {

    private val requestJson = Json { encodeDefaults = true }
    private val responseJson = Json { ignoreUnknownKeys = true }

    override suspend fun recognize(imageFile: File, settings: AiSettings): List<RecognizedFood> =
        withContext(Dispatchers.IO) {
            val apiKey = settings.apiKey.trim()
            val model = settings.model.trim()
            if (apiKey.isBlank() || model.isBlank()) {
                throw FoodRecognitionException("请先在「我的」中填写 API Key 和模型名称")
            }
            if (!imageFile.exists()) throw FoodRecognitionException("找不到图片文件")

            val baseUrl = normalizeBaseUrl(settings.baseUrl)
            val uri = URI(baseUrl)
            val host = uri.host.orEmpty().lowercase()
            val localHost = host == "localhost" || host == "127.0.0.1" || host == "10.0.2.2"
            if (uri.scheme == "http" && !localHost) {
                throw FoodRecognitionException("为了保证密钥和照片安全，请使用 HTTPS 地址")
            }

            val imageData = Base64.encodeToString(imageFile.readBytes(), Base64.NO_WRAP)
            val request = ChatRequest(
                model = model,
                messages = listOf(
                    ChatMessage(
                        role = "user",
                        content = listOf(
                            ContentPart(type = "text", text = PROMPT),
                            ContentPart(
                                type = "image_url",
                                image_url = ImageUrl("data:image/jpeg;base64,$imageData")
                            )
                        )
                    )
                ),
                temperature = 0.2,
                response_format = JsonObject(mapOf("type" to JsonPrimitive("json_object")))
            )
            val requestBody = requestJson.encodeToString(request)
                .toRequestBody("application/json; charset=utf-8".toMediaType())
            val endpoint = "$baseUrl/chat/completions"
            val httpRequest = Request.Builder()
                .url(endpoint)
                .header("Authorization", "Bearer $apiKey")
                .post(requestBody)
                .build()

            val response = runCatching { client.newCall(httpRequest).execute() }.getOrElse {
                throw FoodRecognitionException("网络连接失败，请检查 Base URL、HTTPS 与网络", it)
            }
            response.use {
                if (!it.isSuccessful) {
                    val detail = it.body?.string().orEmpty().take(300)
                    throw FoodRecognitionException(
                        "AI 服务返回 ${it.code}（$endpoint）${if (detail.isBlank()) "" else "：$detail"}"
                    )
                }
                parseResponse(it.body?.string().orEmpty())
            }
        }

    private fun normalizeBaseUrl(raw: String): String {
        var value = raw.trim().trimEnd('/')
        if (value.endsWith("/chat/completions")) {
            value = value.removeSuffix("/chat/completions").trimEnd('/')
        }
        val uri = runCatching { URI(value) }.getOrNull()
            ?: throw FoodRecognitionException("Base URL 格式不正确")
        if (uri.scheme !in listOf("http", "https") || uri.host.isNullOrBlank()) {
            throw FoodRecognitionException("Base URL 格式不正确，示例：https://api.example.com/v1")
        }
        if (!uri.userInfo.isNullOrBlank() || !uri.query.isNullOrBlank() || !uri.fragment.isNullOrBlank()) {
            throw FoodRecognitionException("Base URL 不应包含账号、查询参数或片段")
        }
        return value
    }

    private fun parseResponse(body: String): List<RecognizedFood> = runCatching {
        val root = responseJson.parseToJsonElement(body).jsonObject
        val content = root["choices"]!!.jsonArray.first().jsonObject["message"]!!
            .jsonObject["content"]!!.jsonPrimitive.content
        parseFoodArray(content)
    }.getOrElse {
        throw FoodRecognitionException("AI 返回内容无法解析，请重试或改用手动搜索", it)
    }

    private fun parseFoodArray(content: String): List<RecognizedFood> {
        val cleaned = content.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val foods = when (val element = responseJson.parseToJsonElement(cleaned)) {
            is JsonArray -> element
            is JsonObject -> element["foods"] as? JsonArray
                ?: throw IllegalArgumentException("缺少 foods 数组")
            else -> throw IllegalArgumentException("返回格式不是 JSON 对象")
        }
        if (foods.isEmpty()) throw IllegalArgumentException("没有识别到食物")
        return foods.map { element ->
            val obj = element.jsonObject
            fun number(key: String): Double = obj[key]?.jsonPrimitive?.doubleOrNull
                ?: throw IllegalArgumentException("$key 不是数字")
            val name = obj["name"]?.jsonPrimitive?.content?.trim().orEmpty()
            if (name.isBlank()) throw IllegalArgumentException("食物名称为空")
            RecognizedFood(
                name = name,
                grams = number("grams").takeIf { it > 0 && it.isFinite() }
                    ?: throw IllegalArgumentException("重量无效"),
                calories = number("calories").takeIf { it >= 0 && it.isFinite() }
                    ?: throw IllegalArgumentException("热量无效"),
                protein = number("protein").takeIf { it >= 0 && it.isFinite() }
                    ?: throw IllegalArgumentException("蛋白质无效"),
                carbs = number("carbs").takeIf { it >= 0 && it.isFinite() }
                    ?: throw IllegalArgumentException("碳水无效"),
                fat = number("fat").takeIf { it >= 0 && it.isFinite() }
                    ?: throw IllegalArgumentException("脂肪无效")
            )
        }
    }

    private companion object {
        val PROMPT = """
            你是食物营养识别助手。识别图片中的所有食物，按可食部分估算每项重量（克）和营养总量。
            只返回严格 JSON 对象，不要 Markdown，不要解释。格式必须是：
            {"foods":[{"name":"食物名称","grams":100,"calories":120,"protein":5,"carbs":20,"fat":2}]}
            calories/protein/carbs/fat 均指该重量下的总量，不是每100g。无法确认时给出最合理的中文常见食物名称和保守估计。
        """.trimIndent()
    }
}
