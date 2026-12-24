package dev.wceng.sufei.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class WeightedRandomSelectorTest {

    private data class Item(val id: String, val weight: Int)

    @Test
    fun `empty input or non-positive count returns empty list`() {
        val items = listOf(Item("a", 1))
        assertTrue(WeightedRandomSelector.select(emptyList<Item>(), 3) { it.weight }.isEmpty())
        assertTrue(WeightedRandomSelector.select(items, 0) { it.weight }.isEmpty())
        assertTrue(WeightedRandomSelector.select(items, -1) { it.weight }.isEmpty())
    }

    @Test
    fun `selection has no duplicates and respects count`() {
        val items = (1..10).map { Item("$it", it) }
        val result = WeightedRandomSelector.select(items, 4, Random(42)) { it.weight }
        assertEquals(4, result.size)
        assertEquals(result.size, result.map { it.id }.distinct().size)
        assertTrue(result.all { it in items })
    }

    @Test
    fun `count larger than input returns all items`() {
        val items = listOf(Item("a", 1), Item("b", 2))
        val result = WeightedRandomSelector.select(items, 10, Random(1)) { it.weight }
        assertEquals(items.toSet(), result.toSet())
    }

    @Test
    fun `higher weight is selected more often`() {
        val items = listOf(
            Item("high", 10000),
            Item("low1", 1),
            Item("low2", 1)
        )
        val highCount = (0 until 300).count { seed ->
            WeightedRandomSelector.select(items, 1, Random(seed)) { it.weight }
                .single().id == "high"
        }
        assertTrue("高权重项命中次数不足: $highCount", highCount > 280)
    }

    @Test
    fun `zero or negative weights fall back to uniform selection`() {
        val items = listOf(Item("a", 0), Item("b", -5), Item("c", 0))
        val result = WeightedRandomSelector.select(items, 2, Random(7)) { it.weight }
        assertEquals(2, result.size)
        assertEquals(result.size, result.map { it.id }.distinct().size)
    }
}
