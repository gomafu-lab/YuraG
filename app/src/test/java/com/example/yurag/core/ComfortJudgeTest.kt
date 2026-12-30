package com.example.yurag.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ComfortJudgeTest {
    @Test fun hysteresis() {
        val j = ComfortJudge()
        val t = Thresholds.DEFAULT
        assertEquals(Comfort.SMOOTH, j.update(0.19, t))
        assertEquals(Comfort.CAUTION, j.update(0.20, t))
        assertEquals(Comfort.CAUTION, j.update(0.19, t))
        assertEquals(Comfort.CAUTION, j.update(0.18, t))
        assertEquals(Comfort.SMOOTH, j.update(0.17, t))
        assertEquals(Comfort.STRONG, j.update(0.30, t))
        assertEquals(Comfort.STRONG, j.update(0.28, t))
        assertEquals(Comfort.CAUTION, j.update(0.27, t))
        assertEquals(Comfort.STRONG, j.update(0.50, t))
        assertEquals(Comfort.CAUTION, j.update(0.19, t))
        assertEquals(Comfort.STRONG, j.update(0.50, t))
        assertEquals(Comfort.SMOOTH, j.update(0.0, t))
    }

    private fun assertValid(t: Thresholds) {
        assertTrue("$t", t.cautionCentiG in 5..45 && t.strongCentiG in 10..50)
        assertTrue("$t", t.strongCentiG >= t.cautionCentiG + 5)
    }

    @Test fun thresholdsStayOrderedForAnyOperation() {
        for (c in -5..60) for (s in -5..60) {
            val t = Thresholds.of(c, s)
            assertValid(t)
            for (v in -5..60) {
                assertValid(t.withCaution(v))
                assertValid(t.withStrong(v))
            }
        }
    }

    @Test fun otherThresholdFollows() {
        assertEquals(Thresholds.of(28, 33), Thresholds.DEFAULT.withCaution(28))
        assertEquals(Thresholds.of(13, 18), Thresholds.DEFAULT.withStrong(18))
        assertEquals(30, Thresholds.DEFAULT.withCaution(25).strongCentiG)
    }
}
