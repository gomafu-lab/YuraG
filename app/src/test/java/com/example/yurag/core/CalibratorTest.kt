package com.example.yurag.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalibratorTest {
    private fun run(sample: (Int) -> Vec3): CalibrationStatus {
        val c = Calibrator()
        var i = 0
        while (true) {
            val r = c.add(sample(i), 1_000L + i * STEP_NS)
            if (r !is CalibrationStatus.InProgress) {
                assertEquals(125, i) // 静定0.5秒 + 計測2秒
                return r
            }
            i++
        }
    }

    @Test fun averagesStillSamples() {
        val r = run { G0 + Vec3(if (it % 2 == 0) 0.1 else -0.1, 0.0, 0.0) } as CalibrationStatus.Success
        assertTrue(r.g0.angleDegTo(G0) < 0.1)
    }

    @Test fun ignoresShakeFromButtonPress() {
        assertTrue(run { if (it < 20) G0 * 1.5 else G0 } is CalibrationStatus.Success)
    }

    @Test fun rejectsVibration() = assertEquals(
        CalibrationStatus.Failure(CalibrationError.UNSTABLE),
        run { G0 + Vec3(0.0, if (it % 2 == 0) 0.35 else -0.35, 0.0) },
    )

    @Test fun rejectsBadGravity() {
        val expected = CalibrationStatus.Failure(CalibrationError.BAD_GRAVITY)
        assertEquals(expected, run { UP * 9.2 })
        assertEquals(expected, run { UP * 10.4 })
    }
}
