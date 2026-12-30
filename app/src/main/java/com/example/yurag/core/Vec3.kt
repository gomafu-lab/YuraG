package com.example.yurag.core

import kotlin.math.acos
import kotlin.math.sqrt

/** 標準重力加速度(m/s2) */
const val STANDARD_GRAVITY = 9.80665

/** 端末座標(センサーの生の軸)の3次元ベクトル */
data class Vec3(val x: Double, val y: Double, val z: Double) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(k: Double) = Vec3(x * k, y * k, z * k)
    operator fun div(k: Double) = Vec3(x / k, y / k, z / k)
    operator fun unaryMinus() = Vec3(-x, -y, -z)

    fun dot(o: Vec3) = x * o.x + y * o.y + z * o.z

    fun cross(o: Vec3) = Vec3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x,
    )

    val norm: Double get() = sqrt(dot(this))

    fun normalized(): Vec3 = this / norm

    /** 単位ベクトル [unit] に垂直な成分 */
    fun rejectFrom(unit: Vec3): Vec3 = this - unit * dot(unit)

    /** [o] とのなす角(度) */
    fun angleDegTo(o: Vec3): Double {
        val n = norm * o.norm
        if (n == 0.0) return 0.0
        return Math.toDegrees(acos((dot(o) / n).coerceIn(-1.0, 1.0)))
    }

    companion object {
        val ZERO = Vec3(0.0, 0.0, 0.0)
    }
}
