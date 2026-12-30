package com.example.yurag.core

/** 生の加速度の10秒平均から、端末の固定がずれたかを調べる。 */
class MountShiftDetector(private val up: Vec3) {
    private val samples = ArrayDeque<Pair<Long, Vec3>>()
    private var sum = Vec3.ZERO
    private var startNs: Long? = null

    fun update(a: Vec3, timestampNs: Long): Boolean {
        val start = startNs ?: timestampNs.also { startNs = it }
        samples.addLast(timestampNs to a)
        sum += a
        while (timestampNs - samples.first().first > WINDOW_NS) {
            sum -= samples.removeFirst().second
        }
        return timestampNs - start >= WINDOW_NS && sum.angleDegTo(up) > MAX_ANGLE_DEG
    }

    fun reset() {
        samples.clear()
        sum = Vec3.ZERO
        startNs = null
    }

    companion object {
        const val WINDOW_NS = 10_000_000_000L
        const val MAX_ANGLE_DEG = 15.0
    }
}
