package com.example.yurag.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MeterEngineTest {
    private var now = 0L

    private fun engine() = MeterEngine(
        Calibration.provisional(G0, ScreenRotation.ROTATION_90), Thresholds.DEFAULT, 3.0,
    )

    private fun MeterEngine.drive(a: Vec3, seconds: Double, gyro: Vec3? = Vec3.ZERO): MeterFrame {
        var frame = MeterFrame()
        repeat((seconds * 50).toInt()) {
            now += STEP_NS
            gyro?.let { onGyro(it, now) }
            frame = onAccel(a, now)
        }
        return frame
    }

    private fun accel(direction: Vec3, g: Double) = G0 + direction * (g * STANDARD_GRAVITY)

    @Test fun lowPassUsesTimestamps() {
        val rc = 1 / (2 * Math.PI * 3.0)
        val f = LowPass(3.0)
        f.update(Vec3.ZERO, 0)
        assertEquals(0.02 / (rc + 0.02), f.update(Vec3(1.0, 0.0, 0.0), 20_000_000).x, 1e-9)
        val slow = LowPass(3.0)
        slow.update(Vec3.ZERO, 0)
        assertEquals(0.1 / (rc + 0.1), slow.update(Vec3(1.0, 0.0, 0.0), 100_000_000).x, 1e-9)
    }

    @Test fun confirmsForwardAndRealignsAxes() {
        val truth = rotateAroundUp(PROVISIONAL, 30.0)
        val e = engine()
        e.drive(G0, 1.0)
        assertTrue(kotlin.math.abs(e.drive(accel(-truth, 0.2), 2.0).point.x) > 0.05)
        assertFalse(e.calibration.confirmed)
        val f = e.drive(accel(-truth, 0.2), 2.0)
        assertTrue(e.calibration.confirmed)
        assertEquals(0.0, f.point.x, 0.01)
        assertEquals(0.2, f.point.y, 0.01)
        assertEquals(0.0, f.peaks.left + f.peaks.right, 0.02)
        assertEquals(Comfort.CAUTION, f.comfort)
    }

    @Test fun staysProvisionalWithoutGyro() {
        val e = engine()
        e.drive(accel(PROVISIONAL, 0.2), 10.0, gyro = null)
        assertFalse(e.calibration.confirmed)
    }

    @Test fun trailKeepsTwoSeconds() {
        val f = engine().drive(G0, 5.0)
        assertEquals(101, f.trail.size)
        assertEquals(f.point, f.trail.last().point)
    }

    @Test fun peaksFollowBodyDirectionAndReset() {
        val e = engine()
        e.drive(G0, 0.1)
        val f = e.drive(accel(PROVISIONAL.cross(UP), 0.6), 3.0)
        assertEquals(0.6, f.peaks.left, 0.01) // 右カーブでは左に振られる
        assertEquals(0.0, f.peaks.right, 1e-9)
        e.resetPeaks()
        assertEquals(0.0, e.drive(G0, 5.0).point.total, 0.01)
    }

    @Test fun detectsMountShiftAfterTenSeconds() {
        val tilted = Vec3(8.4928, 3.5, 4.9033) // 約20度
        val e = engine()
        assertFalse(e.drive(tilted, 9.5).mountShifted)
        assertTrue(e.drive(tilted, 1.0).mountShifted)
        assertFalse(e.drive(G0, 11.0).mountShifted)
    }

    @Test fun resetTransientClearsFilterAndTrail() {
        val e = engine()
        e.drive(accel(PROVISIONAL, 0.3), 3.0)
        e.resetTransient()
        val f = e.drive(G0, 0.02)
        assertEquals(1, f.trail.size)
        assertEquals(0.0, f.point.total, 1e-9)
    }
}
