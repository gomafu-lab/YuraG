package com.example.yurag.core

import org.junit.Assert.assertEquals
import org.junit.Test

class GCalculatorTest {
    private fun check(a: Vec3, x: Double, y: Double) {
        val calc = GCalculator(G0, PROVISIONAL)
        val p = calc.point(calc.horizontal(a))
        assertEquals(x, p.x, 0.01)
        assertEquals(y, p.y, 0.01)
    }

    @Test fun stopped() = check(Vec3(8.4928, 0.0, 4.9033), 0.0, 0.0)
    @Test fun braking() = check(Vec3(7.5121, 0.0, 6.6019), 0.0, 0.20)
    @Test fun accelerating() = check(Vec3(9.4735, 0.0, 3.2047), 0.0, -0.20)
    @Test fun rightCurve() = check(Vec3(8.4928, -1.9613, 4.9033), -0.20, 0.0)
    @Test fun leftCurve() = check(Vec3(8.4928, 1.9613, 4.9033), 0.20, 0.0)

    @Test fun verticalBumpIsIgnored() = check(G0 * 1.3, 0.0, 0.0)
}
