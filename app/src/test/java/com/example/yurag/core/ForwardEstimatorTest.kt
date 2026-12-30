package com.example.yurag.core

import java.util.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ForwardEstimatorTest {
    private var now = 0L

    /** [direction] へ [g] で [seconds] 秒加速する。確定したら前方向を返す。 */
    private fun ForwardEstimator.drive(
        direction: Vec3,
        g: Double,
        seconds: Double,
        yawDegPerSec: Double? = 0.0,
        noise: Double = 0.0,
    ): Vec3? {
        val rnd = Random(1)
        var result: Vec3? = null
        repeat((seconds * 50).toInt()) {
            now += STEP_NS
            val n = Vec3(rnd.nextGaussian(), rnd.nextGaussian(), rnd.nextGaussian()) * noise
            val hf = direction * (g * STANDARD_GRAVITY) + n.rejectFrom(UP)
            val r = update(hf, yawDegPerSec?.let(Math::toRadians), now)
            if (result == null) result = r
        }
        return result
    }

    @Test fun findsForwardWhenDeviceIsTurned30Degrees() {
        for (deg in listOf(-30.0, 30.0)) {
            val truth = rotateAroundUp(PROVISIONAL, deg)
            val e = ForwardEstimator(PROVISIONAL)
            assertNull(e.drive(truth, 0.15, 2.0, noise = 0.05))
            assertNull(e.drive(truth, 0.0, 1.0))
            val f = e.drive(-truth, 0.2, 2.0, noise = 0.05)
            assertNotNull(f)
            assertTrue(f!!.angleDegTo(truth) < 3.0)
            assertEquals(1.0, f.norm, 1e-9)
        }
    }

    @Test fun reverseDoesNotFlipForward() {
        val f = ForwardEstimator(PROVISIONAL).drive(-PROVISIONAL, 0.15, 4.0)
        assertTrue(f!!.angleDegTo(PROVISIONAL) < 3.0)
    }

    @Test fun ignoresTurning() {
        val e = ForwardEstimator(PROVISIONAL)
        assertNull(e.drive(PROVISIONAL.cross(UP), 0.2, 10.0, yawDegPerSec = 15.0))
        assertNull(e.drive(PROVISIONAL, 0.2, 10.0, yawDegPerSec = -3.5))
    }

    @Test fun ignoresDirectionsOver60Degrees() {
        assertNull(ForwardEstimator(PROVISIONAL).drive(rotateAroundUp(PROVISIONAL, 65.0), 0.2, 10.0))
    }

    @Test fun ignoresWeakStrongAndMissingGyro() {
        val e = ForwardEstimator(PROVISIONAL)
        assertNull(e.drive(PROVISIONAL, 0.07, 10.0))
        assertNull(e.drive(PROVISIONAL, 0.41, 10.0))
        assertNull(e.drive(PROVISIONAL, 0.2, 10.0, yawDegPerSec = null))
    }

    @Test fun shortSegmentsDoNotCount() {
        val e = ForwardEstimator(PROVISIONAL)
        repeat(10) {
            assertNull(e.drive(PROVISIONAL, 0.2, 0.9))
            assertNull(e.drive(PROVISIONAL, 0.0, 0.5))
        }
    }

    @Test fun wanderingDirectionDoesNotCount() {
        val e = ForwardEstimator(PROVISIONAL)
        repeat(20) {
            assertNull(e.drive(rotateAroundUp(PROVISIONAL, if (it % 2 == 0) 15.0 else -15.0), 0.2, 0.5))
        }
    }

    @Test fun flatDeviceUsesScreenUp() {
        val up = Vec3(0.2, 0.0, 0.98).normalized()
        val f90 = ForwardEstimator.provisionalForward(up, ScreenRotation.ROTATION_90)
        val f270 = ForwardEstimator.provisionalForward(up, ScreenRotation.ROTATION_270)
        assertTrue(f90.x > 0.9)
        assertTrue(f270.x < -0.9)
        assertEquals(0.0, f90.dot(up), 1e-9)
    }
}
