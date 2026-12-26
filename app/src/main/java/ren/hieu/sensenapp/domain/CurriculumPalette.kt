package ren.hieu.sensenapp.domain

object CurriculumPalette {
    const val SIZE = 18

    fun hashString(str: String): Int {
        var hash = 0
        for (ch in str) {
            hash = ch.code + ((hash shl 5) - hash)
        }
        return kotlin.math.abs(hash)
    }

    /**
     * 为每门课分配与主题无关的色号。键一般为「课程名|教师」，同名同师同色；
     * 按名称排序后依次取色，尽量让不同课使用不同色相。
     */
    fun indicesForCourses(keys: Collection<String>): Map<String, Int> {
        val size = SIZE
        val distinct = keys.map { it.trim() }.filter { it.isNotEmpty() }.distinct().sorted()
        if (distinct.isEmpty()) return emptyMap()

        val usageCount = IntArray(size)
        return buildMap {
            for ((index, key) in distinct.withIndex()) {
                var idx = if (index < size) index else hashString(key).mod(size)
                if (usageCount[idx] > 0) {
                    var best = idx
                    var minUse = usageCount[best]
                    for (candidate in 0 until size) {
                        if (usageCount[candidate] < minUse) {
                            best = candidate
                            minUse = usageCount[candidate]
                        }
                    }
                    idx = best
                }
                usageCount[idx]++
                put(key, idx)
            }
        }
    }
}
