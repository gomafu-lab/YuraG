package com.example.yurag.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ComfortJudgeTest {
    private val judge = ComfortJudge()
    private var now = 0L

    /** [g] を [ms] ミリ秒続けたあとの状態 */
    private fun hold(g: Double, ms: Int = 600): Comfort {
        repeat(ms / 20) {
            now += STEP_NS
            judge.update(g, Thresholds.DEFAULT, now)
        }
        return judge.state
    }

    @Test fun hysteresis() {
        assertEquals(Comfort.SMOOTH, hold(0.19))
        assertEquals(Comfort.CAUTION, hold(0.20))
        assertEquals(Comfort.CAUTION, hold(0.19))
        assertEquals(Comfort.CAUTION, hold(0.18))
        assertEquals(Comfort.SMOOTH, hold(0.17))
        assertEquals(Comfort.STRONG, hold(0.30))
        assertEquals(Comfort.STRONG, hold(0.28))
        assertEquals(Comfort.CAUTION, hold(0.27))
        assertEquals(Comfort.STRONG, hold(0.50))
        assertEquals(Comfort.SMOOTH, hold(0.0))
    }

    @Test fun risesAtOnceAndFallsAfterHold() {
        assertEquals(Comfort.STRONG, hold(0.35, ms = 20))
        assertEquals(Comfort.STRONG, hold(0.10, ms = 400))
        assertEquals(Comfort.STRONG, hold(0.35, ms = 20))
        assertEquals(Comfort.STRONG, hold(0.10, ms = 400)) // 途中で戻ったので数え直し
        assertEquals(Comfort.SMOOTH, hold(0.10, ms = 200))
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
