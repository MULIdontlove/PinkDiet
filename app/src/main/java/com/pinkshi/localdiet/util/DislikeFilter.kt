package com.pinkshi.localdiet.util

/**
 * 忌口匹配。
 *
 * 用户在「我的」里用逗号/顿号/空格填忌口，例如「香菜、海鲜 花生」。
 * 这里把它拆成关键词，再和食物名做包含匹配。
 *
 * 只做单向包含（食物名包含关键词），不做反向，避免「鸡」这类短词误伤一片。
 * 想扩展同义词（比如「海鲜」→ 虾/蟹/贝），往 [ALIASES] 里加就行。
 */
object DislikeFilter {

    private val SEPARATORS = Regex("[,，、;；/|\\s]+")

    /** 关键词 → 一组同义词。命中原关键词时，这些词也算命中。 */
    private val ALIASES: Map<String, List<String>> = mapOf(
        "海鲜" to listOf("虾", "蟹", "贝", "蛤", "蚝", "鱿鱼", "章鱼", "海参", "扇贝", "生蚝"),
        "牛奶" to listOf("奶", "芝士", "奶酪", "黄油", "奶油"),
        "乳制品" to listOf("牛奶", "酸奶", "芝士", "奶酪", "黄油", "奶油"),
        "坚果" to listOf("花生", "核桃", "杏仁", "腰果", "瓜子", "开心果", "榛子", "松子"),
        "辣" to listOf("辣条", "辣椒", "麻辣", "香辣"),
        "内脏" to listOf("肝", "腰花", "肚", "肠", "心"),
        "牛肉" to listOf("牛", "牛排", "牛腩"),
        "羊肉" to listOf("羊", "羊排"),
        "猪肉" to listOf("猪", "里脊", "五花", "排骨"),
        "鸡蛋" to listOf("蛋", "鸡蛋", "蛋挞", "蛋糕")
    )

    /** 把忌口原文拆成去重后的关键词列表。 */
    fun parse(dislikes: String): List<String> {
        if (dislikes.isBlank()) return emptyList()
        return dislikes.split(SEPARATORS)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    }

    /** 展开同义词，得到实际参与匹配的词表。 */
    private fun expand(keywords: List<String>): List<String> {
        val result = linkedSetOf<String>()
        keywords.forEach { keyword ->
            result += keyword
            ALIASES[keyword]?.let { result += it }
        }
        return result.toList()
    }

    /**
     * 判断食物名是否命中忌口。
     * 命中返回命中的那个关键词（用于界面提示），否则返回 null。
     */
    fun match(foodName: String, keywords: List<String>): String? {
        val name = foodName.trim()
        if (name.isEmpty() || keywords.isEmpty()) return null
        return expand(keywords).firstOrNull { keyword ->
            keyword.isNotEmpty() && name.contains(keyword, ignoreCase = true)
        }
    }

    /** 直接吃忌口原文的便捷重载。 */
    fun match(foodName: String, dislikes: String): String? = match(foodName, parse(dislikes))
}
