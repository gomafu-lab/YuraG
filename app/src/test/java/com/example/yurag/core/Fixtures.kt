package com.example.yurag.core

import kotlin.math.cos
import kotlin.math.sin

/** 画面を真後ろに向け、上端側を奥へ30度倒した横置き */
val G0 = Vec3(8.4928, 0.0, 4.9033)
val UP = G0.normalized()
val PROVISIONAL = ForwardEstimator.provisionalForward(UP, ScreenRotation.ROTATION_90)
const val STEP_NS = 20_000_000L

fun rotateAroundUp(v: Vec3, deg: Double): Vec3 {
    val r = Math.toRadians(deg)
    return v * cos(r) + UP.cross(v) * sin(r) + UP * (UP.dot(v) * (1 - cos(r)))
}
