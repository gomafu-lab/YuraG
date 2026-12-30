package com.example.yurag.core

import kotlin.math.sqrt

enum class CalibrationError { UNSTABLE, BAD_GRAVITY }

sealed interface CalibrationStatus {
    data class InProgress(val progress: Float) : CalibrationStatus
    data class Success(val g0: Vec3) : CalibrationStatus
    data class Failure(val error: CalibrationError) : CalibrationStatus
}

/**
 * 停車時の調整。2秒間の平均を g0 とする。
 *
 * ボタンを押した指の振動を平均に含めないよう、最初の [settleNs] は読み捨てる。
 */
class Calibrator(private val settleNs: Long = DEFAULT_SETTLE_NS) {
    private val samples = ArrayList<Vec3>()
    private var startNs: Long? = null

    fun add(a: Vec3, timestampNs: Long): CalibrationStatus {
        val start = startNs ?: timestampNs.also { startNs = it }
        val elapsed = timestampNs - start
        if (elapsed >= settleNs) samples += a
        val total = settleNs + DURATION_NS
        if (elapsed < total) {
            return CalibrationStatus.InProgress((elapsed.toFloat() / total).coerceIn(0f, 1f))
        }
        return evaluate(samples)
    }

    companion object {
        const val DURATION_NS = 2_000_000_000L
        const val DEFAULT_SETTLE_NS = 500_000_000L
        const val MAX_STD_DEV = 0.3
        const val MIN_GRAVITY = 9.3
        const val MAX_GRAVITY = 10.3

        /** これより少ないと平均とばらつきを信用できない(50Hzなら約100個集まる) */
        private const val MIN_SAMPLES = 20

        fun evaluate(samples: List<Vec3>): CalibrationStatus {
            if (samples.size < MIN_SAMPLES) {
                return CalibrationStatus.Failure(CalibrationError.UNSTABLE)
            }
            val mean = samples.fold(Vec3.ZERO, Vec3::plus) / samples.size.toDouble()
            fun stdDev(axis: (Vec3) -> Double): Double {
                val m = axis(mean)
                return sqrt(samples.sumOf { (axis(it) - m) * (axis(it) - m) } / samples.size)
            }
            return when {
                maxOf(stdDev(Vec3::x), stdDev(Vec3::y), stdDev(Vec3::z)) > MAX_STD_DEV ->
                    CalibrationStatus.Failure(CalibrationError.UNSTABLE)
                !isValidGravity(mean) -> CalibrationStatus.Failure(CalibrationError.BAD_GRAVITY)
                else -> CalibrationStatus.Success(mean)
            }
        }

        fun isValidGravity(g0: Vec3) = g0.norm in MIN_GRAVITY..MAX_GRAVITY
    }
}
