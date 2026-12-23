package com.opentune.playback.dsp

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import org.junit.Test
import org.junit.Assert.assertTrue

class AtmosStageTest {
    private fun run(freq: Double, amp: Float, seconds: Double = 1.0): Float {
        val fs = 48_000
        val s = AtmosStage(fs)
        val f = FloatArray(2)
        var peak = 0f
        for (n in 0 until (fs * seconds).toInt()) {
            val x = (amp * sin(2 * PI * freq * n / fs)).toFloat()
            f[0] = x; f[1] = x
            s.process(f, true)
            if (n > fs / 2) peak = maxOf(peak, abs(f[0]), abs(f[1]))
        }
        return peak
    }

    @Test fun monoBassStaysSolid() {
        // A mono 60 Hz tone must keep its level: no cancellation, no boost.
        val p = run(60.0, 0.5f)
        assertTrue("bass peak $p", p in 0.45f..0.55f)
    }

    @Test fun neverFarAboveInput() {
        val p = run(3_000.0, 0.5f)
        assertTrue("mid peak $p", p < 0.5f * 1.4f)
    }
}
