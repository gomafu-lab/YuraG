package com.example.yurag.core

/** 保存する調整値。[forward] は車の前方向の単位ベクトル。 */
data class Calibration(val g0: Vec3, val forward: Vec3, val confirmed: Boolean) {
    companion object {
        fun provisional(g0: Vec3, rotation: ScreenRotation) = Calibration(
            g0 = g0,
            forward = ForwardEstimator.provisionalForward(g0.normalized(), rotation),
            confirmed = false,
        )
    }
}

/** 体が振られた向きごとの最大値(G) */
data class Peaks(
    val front: Double = 0.0,
    val back: Double = 0.0,
    val left: Double = 0.0,
    val right: Double = 0.0,
) {
    fun include(p: GPoint) = Peaks(
        front = maxOf(front, p.y),
        back = maxOf(back, -p.y),
        left = maxOf(left, -p.x),
        right = maxOf(right, p.x),
    )
}

data class TrailPoint(val point: GPoint, val timestampNs: Long)

/** 1回の描画に必要な値 */
data class MeterFrame(
    val point: GPoint = GPoint.ZERO,
    val comfort: Comfort = Comfort.SMOOTH,
    val peaks: Peaks = Peaks(),
    /** 古い順。最後が現在の点 */
    val trail: List<TrailPoint> = emptyList(),
    val mountShifted: Boolean = false,
)

/** センサー値を受け取り、表示する値を組み立てる。スレッドセーフではない。 */
class MeterEngine(calibration: Calibration, var thresholds: Thresholds, cutoffHz: Double) {
    var calibration = calibration
        private set

    private val calculator = GCalculator(calibration.g0, calibration.forward)
    private val filter = LowPass(cutoffHz)
    private val estimator =
        if (calibration.confirmed) null else ForwardEstimator(calibration.forward)
    private val judge = ComfortJudge()
    private val shiftDetector = MountShiftDetector(calculator.up)
    private val trail = ArrayDeque<TrailPoint>()
    private var peaks = Peaks()
    private var yawRate = 0.0
    private var yawRateNs: Long? = null

    var cutoffHz: Double by filter::cutoffHz

    fun onGyro(gyro: Vec3, timestampNs: Long) {
        yawRate = gyro.dot(calculator.up)
        yawRateNs = timestampNs
    }

    fun onAccel(a: Vec3, timestampNs: Long): MeterFrame {
        val hf = filter.update(calculator.horizontal(a), timestampNs)
        if (!calibration.confirmed) {
            estimator?.update(hf, freshYawRate(timestampNs), timestampNs)?.let(::confirmForward)
        }

        val point = calculator.point(hf)
        trail.addLast(TrailPoint(point, timestampNs))
        while (timestampNs - trail.first().timestampNs > TRAIL_NS) trail.removeFirst()
        peaks = peaks.include(point)
        return MeterFrame(
            point = point,
            comfort = judge.update(point.total, thresholds, timestampNs),
            peaks = peaks,
            trail = trail.toList(),
            mountShifted = shiftDetector.update(a, timestampNs),
        )
    }

    fun resetPeaks() {
        peaks = Peaks()
    }

    /** 画面に復帰したとき用。最大値と前方向の判定の進み具合は残す。 */
    fun resetTransient() {
        filter.reset()
        judge.reset()
        shiftDetector.reset()
        estimator?.resetSegment()
        trail.clear()
        yawRateNs = null
    }

    private fun confirmForward(forward: Vec3) {
        calibration = calibration.copy(forward = forward, confirmed = true)
        calculator.forward = forward
        // 仮の前方向で分解した値は、確定後の軸と混ぜられない
        trail.clear()
        peaks = Peaks()
    }

    private fun freshYawRate(nowNs: Long): Double? =
        yawRateNs?.let { if (nowNs - it <= GYRO_TIMEOUT_NS) yawRate else null }

    companion object {
        const val TRAIL_NS = 2_000_000_000L
        private const val GYRO_TIMEOUT_NS = 200_000_000L
    }
}
