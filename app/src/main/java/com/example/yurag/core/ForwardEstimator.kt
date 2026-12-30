package com.example.yurag.core

import kotlin.math.abs
import kotlin.math.cos

/** 画面の回転。値は android.view.Surface.ROTATION_* と同じ。 */
enum class ScreenRotation(val screenUp: Vec3) {
    ROTATION_0(Vec3(0.0, 1.0, 0.0)),
    ROTATION_90(Vec3(1.0, 0.0, 0.0)),
    ROTATION_180(Vec3(0.0, -1.0, 0.0)),
    ROTATION_270(Vec3(-1.0, 0.0, 0.0)),
}

/** 直進の加減速から車の前方向を判定する。 */
class ForwardEstimator(private val provisional: Vec3) {
    private class Sample(val hf: Vec3, val timestampNs: Long, val dtNs: Long)

    private val segment = ArrayList<Sample>()
    private var committed = 0
    private var sum = Vec3.ZERO
    private var sumNs = 0L

    /**
     * @param hf フィルタ後の水平加速度(m/s2)
     * @param yawRate 鉛直軸まわりの角速度(rad/s)。取得できていなければ null
     * @return 確定した瞬間だけ前方向の単位ベクトル、それ以外は null
     */
    fun update(hf: Vec3, yawRate: Double?, timestampNs: Long): Vec3? {
        val g = hf.norm / STANDARD_GRAVITY
        if (yawRate == null || abs(yawRate) >= MAX_YAW_RATE || g !in MIN_G..MAX_G) {
            resetSegment()
            return null
        }

        val dtNs = segment.lastOrNull()?.let { timestampNs - it.timestampNs } ?: 0L
        if (dtNs < 0 || dtNs > MAX_GAP_NS) {
            resetSegment()
            return null
        }
        segment += Sample(hf, timestampNs, dtNs)
        val mean = segment.fold(Vec3.ZERO) { acc, s -> acc + s.hf }
        if (segment.any { it.hf.angleDegTo(mean) > MAX_SPREAD_DEG }) {
            // 向きが変わったので、ここから新しい区間として数え直す
            resetSegment()
            segment += Sample(hf, timestampNs, 0L)
            return null
        }
        if (timestampNs - segment.first().timestampNs < MIN_SEGMENT_NS) return null

        // ブレーキと後退は逆向きなので、仮の前方向の側にそろえる
        val sign = if (mean.dot(provisional) < 0) -1.0 else 1.0
        if ((mean * sign).angleDegTo(provisional) > MAX_OFFSET_DEG) {
            resetSegment()
            return null
        }
        while (committed < segment.size) {
            val s = segment[committed++]
            sum += s.hf * sign
            sumNs += s.dtNs
        }
        return if (sumNs >= REQUIRED_NS) sum.normalized() else null
    }

    /** 判定中の区間だけを捨てる。採用済みの分は残す。 */
    fun resetSegment() {
        segment.clear()
        committed = 0
    }

    companion object {
        const val MIN_G = 0.08
        const val MAX_G = 0.40
        const val MAX_SPREAD_DEG = 10.0
        const val MAX_OFFSET_DEG = 60.0
        const val MIN_SEGMENT_NS = 1_000_000_000L
        const val REQUIRED_NS = 3_000_000_000L
        private const val MAX_GAP_NS = 200_000_000L
        private val MAX_YAW_RATE = Math.toRadians(3.0)
        private val FLAT_COS = cos(Math.toRadians(30.0))
        private val SCREEN_INWARD = Vec3(0.0, 0.0, -1.0)

        /** 仮の前方向。画面の奥向き、端末がほぼ水平なら画面の上方向を水平面に投影する。 */
        fun provisionalForward(up: Vec3, rotation: ScreenRotation): Vec3 {
            val isFlat = abs(SCREEN_INWARD.dot(up)) > FLAT_COS
            val base = if (isFlat) rotation.screenUp else SCREEN_INWARD
            return base.rejectFrom(up).normalized()
        }
    }
}
