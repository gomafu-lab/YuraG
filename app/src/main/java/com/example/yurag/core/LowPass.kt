package com.example.yurag.core

/** 1次ローパスフィルタ。dt はセンサーイベントの timestamp から求める。 */
class LowPass(var cutoffHz: Double) {
    private var value: Vec3? = null
    private var lastNs = 0L

    fun update(input: Vec3, timestampNs: Long): Vec3 {
        val prev = value
        val next = when {
            prev == null -> input
            timestampNs <= lastNs -> return prev
            else -> {
                val dt = (timestampNs - lastNs) / 1e9
                val rc = 1.0 / (2.0 * Math.PI * cutoffHz)
                prev + (input - prev) * (dt / (rc + dt))
            }
        }
        value = next
        lastNs = timestampNs
        return next
    }

    fun reset() {
        value = null
    }
}
