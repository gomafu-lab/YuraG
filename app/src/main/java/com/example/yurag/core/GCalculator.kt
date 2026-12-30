package com.example.yurag.core

import kotlin.math.hypot

/** 体が振られる方向の点(G)。x は画面右、y は画面上が正。 */
data class GPoint(val x: Double, val y: Double) {
    val total: Double get() = hypot(x, y)

    /** 向きを保ったまま、大きさを [maxG] までに抑える。 */
    fun limitedTo(maxG: Double): GPoint =
        if (total <= maxG) this else GPoint(x * maxG / total, y * maxG / total)

    companion object {
        val ZERO = GPoint(0.0, 0.0)
    }
}

/** 加速度から水平成分と表示点を求める。 */
class GCalculator(private val g0: Vec3, forward: Vec3) {
    /** 上向きの単位ベクトル */
    val up: Vec3 = g0.normalized()

    /** 車の前方向の単位ベクトル */
    var forward: Vec3 = forward
        set(value) {
            field = value
            right = value.cross(up)
        }

    private var right: Vec3 = forward.cross(up)

    /** 車の加速度の水平成分(m/s2) */
    fun horizontal(a: Vec3): Vec3 = (a - g0).rejectFrom(up)

    /** 体は車の加速度と逆向きに振られる */
    fun point(hf: Vec3): GPoint = GPoint(
        x = -hf.dot(right) / STANDARD_GRAVITY,
        y = -hf.dot(forward) / STANDARD_GRAVITY,
    )
}
