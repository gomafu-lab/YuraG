package com.example.yurag.core

/** 円の外周が表すG。0.01G単位の整数で扱う。 */
object MeterScale {
    val RANGE = 20..60
    const val STEP = 5
    const val DEFAULT = 40

    /** これ以下なら、目盛りを0.1Gごとから0.05Gごとに細かくする */
    private const val FINE_GRID_MAX = 30

    /** 範囲内で最も近い0.05G刻みの値にそろえる。 */
    fun of(centiG: Int): Int = (centiG.coerceIn(RANGE) + STEP / 2) / STEP * STEP

    /** 外周より内側に描く目盛りの円 */
    fun gridRings(fullScaleCentiG: Int): List<Int> {
        val step = if (fullScaleCentiG <= FINE_GRID_MAX) 5 else 10
        return (step until fullScaleCentiG step step).toList()
    }
}
