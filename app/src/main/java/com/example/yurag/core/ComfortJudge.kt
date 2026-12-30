package com.example.yurag.core

enum class Comfort { SMOOTH, CAUTION, STRONG }

/**
 * 快適性のしきい値。浮動小数の誤差で境目がずれないよう、0.01G単位の整数で持つ。
 * 常に「caution + 0.05G <= strong」を満たす。
 */
class Thresholds private constructor(val cautionCentiG: Int, val strongCentiG: Int) {
    val cautionG: Double get() = cautionCentiG / 100.0
    val strongG: Double get() = strongCentiG / 100.0

    /** しきい値1を変える。間隔が足りなければしきい値2を追従させる。 */
    fun withCaution(centiG: Int): Thresholds {
        val c = centiG.coerceIn(CAUTION_RANGE)
        return Thresholds(c, maxOf(strongCentiG, c + MIN_GAP))
    }

    /** しきい値2を変える。間隔が足りなければしきい値1を追従させる。 */
    fun withStrong(centiG: Int): Thresholds {
        val s = centiG.coerceIn(STRONG_RANGE)
        return Thresholds(minOf(cautionCentiG, s - MIN_GAP), s)
    }

    override fun equals(other: Any?) = other is Thresholds &&
        cautionCentiG == other.cautionCentiG && strongCentiG == other.strongCentiG

    override fun hashCode() = 31 * cautionCentiG + strongCentiG

    override fun toString() = "Thresholds($cautionCentiG, $strongCentiG)"

    companion object {
        val CAUTION_RANGE = 5..45
        val STRONG_RANGE = 10..50
        const val MIN_GAP = 5
        val DEFAULT = Thresholds(20, 30)

        /** 保存値など、範囲や大小関係が保証されない値から作る。 */
        fun of(cautionCentiG: Int, strongCentiG: Int) =
            DEFAULT.withStrong(strongCentiG).withCaution(cautionCentiG)
    }
}

/** 合成Gから状態を決める。上がるときは即時、下がるときは余裕を持たせる。 */
class ComfortJudge {
    var state = Comfort.SMOOTH
        private set

    fun update(totalG: Double, t: Thresholds): Comfort {
        val rising = level(totalG, t, 0)
        val falling = level(totalG, t, HYSTERESIS)
        state = when {
            rising > state -> rising
            falling < state -> falling
            else -> state
        }
        return state
    }

    fun reset() {
        state = Comfort.SMOOTH
    }

    private fun level(g: Double, t: Thresholds, marginCentiG: Int) = when {
        g >= (t.strongCentiG - marginCentiG) / 100.0 -> Comfort.STRONG
        g >= (t.cautionCentiG - marginCentiG) / 100.0 -> Comfort.CAUTION
        else -> Comfort.SMOOTH
    }

    private companion object {
        const val HYSTERESIS = 2
    }
}
