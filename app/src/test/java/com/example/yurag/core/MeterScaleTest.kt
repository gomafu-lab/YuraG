package com.example.yurag.core

import org.junit.Assert.assertEquals
import org.junit.Test

class MeterScaleTest {
    @Test fun snapsToStepWithinRange() {
        assertEquals(20, MeterScale.of(-5))
        assertEquals(60, MeterScale.of(99))
        assertEquals(40, MeterScale.of(42))
        assertEquals(45, MeterScale.of(43))
        for (v in MeterScale.RANGE step MeterScale.STEP) assertEquals(v, MeterScale.of(v))
    }

    @Test fun gridGetsFinerWhenZoomed() {
        assertEquals(listOf(10, 20, 30), MeterScale.gridRings(40))
        assertEquals(listOf(10, 20, 30, 40), MeterScale.gridRings(45))
        assertEquals(listOf(5, 10, 15, 20, 25), MeterScale.gridRings(30))
    }

    @Test fun pointStopsAtRimKeepingDirection() {
        val p = GPoint(0.3, 0.4).limitedTo(0.25)
        assertEquals(0.15, p.x, 1e-9)
        assertEquals(0.20, p.y, 1e-9)
        assertEquals(GPoint(0.1, -0.1), GPoint(0.1, -0.1).limitedTo(0.25))
    }
}
