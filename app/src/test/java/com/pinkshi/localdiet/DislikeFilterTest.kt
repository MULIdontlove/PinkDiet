package com.pinkshi.localdiet

import com.pinkshi.localdiet.util.DislikeFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DislikeFilterTest {

    @Test
    fun parse_splits_on_mixed_separators_and_dedupes() {
        val keywords = DislikeFilter.parse("香菜、海鲜 花生,花生;  香菜")
        assertEquals(listOf("香菜", "海鲜", "花生"), keywords)
    }

    @Test
    fun parse_returns_empty_for_blank_input() {
        assertTrue(DislikeFilter.parse("").isEmpty())
        assertTrue(DislikeFilter.parse("   ").isEmpty())
        assertTrue(DislikeFilter.parse("、、,").isEmpty())
    }

    @Test
    fun match_finds_direct_keyword_in_food_name() {
        val keywords = DislikeFilter.parse("香菜,花生")
        assertEquals("香菜", DislikeFilter.match("香菜拌牛肉", keywords))
        assertEquals("花生", DislikeFilter.match("花生", keywords))
        assertNull(DislikeFilter.match("鸡胸肉", keywords))
    }

    @Test
    fun match_expands_aliases() {
        // 填「海鲜」应该命中虾、蟹、贝这些具体食物
        val keywords = DislikeFilter.parse("海鲜")
        assertEquals("虾", DislikeFilter.match("虾仁", keywords))
        assertEquals("蟹", DislikeFilter.match("帝王蟹", keywords))
        assertEquals("贝", DislikeFilter.match("扇贝", keywords))
        assertNull(DislikeFilter.match("鸡胸肉", keywords))
    }

    @Test
    fun match_handles_nuts_alias() {
        val keywords = DislikeFilter.parse("坚果")
        assertEquals("花生", DislikeFilter.match("花生", keywords))
        assertEquals("核桃", DislikeFilter.match("核桃仁", keywords))
        assertEquals("瓜子", DislikeFilter.match("瓜子（葵花籽）", keywords))
        assertNull(DislikeFilter.match("米饭（熟）", keywords))
    }

    @Test
    fun match_is_case_insensitive_for_latin_names() {
        val keywords = DislikeFilter.parse("Milk")
        assertEquals("Milk", DislikeFilter.match("whole MILK 250ml", keywords))
    }

    @Test
    fun match_returns_null_when_no_keywords() {
        assertNull(DislikeFilter.match("花生", emptyList()))
        assertNull(DislikeFilter.match("花生", ""))
    }

    @Test
    fun sorting_puts_blocked_foods_last() {
        val keywords = DislikeFilter.parse("花生")
        val foods = listOf("花生", "鸡胸肉", "花生酱", "米饭（熟）")
        val sorted = foods.sortedBy { if (DislikeFilter.match(it, keywords) != null) 1 else 0 }
        // 未命中忌口的排前面，且保持原相对顺序
        assertEquals(listOf("鸡胸肉", "米饭（熟）", "花生", "花生酱"), sorted)
    }
}
