package dev.wceng.sufei.util

import kotlin.random.Random

/**
 * 按权重进行无放回随机抽样。
 */
object WeightedRandomSelector {

    fun <T> select(
        items: List<T>,
        count: Int,
        random: Random = Random.Default,
        weight: (T) -> Int
    ): List<T> {
        if (count <= 0 || items.isEmpty()) return emptyList()
        val remaining = items.toMutableList()
        val result = ArrayList<T>(minOf(count, remaining.size))

        while (result.size < count && remaining.isNotEmpty()) {
            val weights = LongArray(remaining.size) { index ->
                weight(remaining[index]).coerceAtLeast(0).toLong()
            }
            val totalWeight = weights.sum()
            val chosenIndex = if (totalWeight <= 0L) {
                random.nextInt(remaining.size)
            } else {
                var target = random.nextLong(totalWeight)
                var index = remaining.lastIndex
                for (i in weights.indices) {
                    if (target < weights[i]) {
                        index = i
                        break
                    }
                    target -= weights[i]
                }
                index
            }
            result.add(remaining.removeAt(chosenIndex))
        }
        return result
    }
}
