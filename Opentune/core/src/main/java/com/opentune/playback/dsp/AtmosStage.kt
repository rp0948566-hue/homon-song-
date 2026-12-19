package com.opentune.playback.dsp

import kotlin.math.PI
import kotlin.math.exp

/**
 * The "Atmos" listening mode: an ordinary stereo song made to sound wide, tall and around you,
 * on any phone, headphones or speaker. It is not Dolby Atmos (that needs Dolby's decoder and
 * tracks mixed for it); it is an object-style render built from the cues the ear uses.
 *
 * The pipeline, per frame (stereo; anything else passes untouched):
 *
 * 1. Bass management: a complementary split at [CROSSOVER_HZ]. The low band is folded to mono and
 *    never widened or delayed, so the kick and bassline stay solid, in phase and centred, and
 *    can't cancel on a mono speaker. low + high add back to the input exactly.
 * 2. Mid/side on the high band only: the side (what differs between ears) is lifted by [WIDTH],
 *    the centre (vocals) left alone, so the stage opens without hollowing the voice.
 * 3. Height and surround: a few faint, alternating-sign early reflections of the high band, fed
 *    across to the opposite ear, put the sound in a room around the head instead of inside it.
 *    Their level is small and they carry no bass, so nothing gets muddy.
 * 4. A wet ramp over [RAMP_MS], so switching on or off glides instead of clicking.
 *
 * The tone lift (presence and air) is done by the biquad stages in [DspParams.stages], and the
 * headroom for all of it is taken off the input first ([DspParams.ATMOS_HEADROOM_DB]); the soft
 * limiter after this stage then only ever rounds a rare peak, so the bass can't crack.
 */
internal class AtmosStage(private val sampleRate: Int) {
    private val lowCoef = 1f - exp(-2.0 * PI * CROSSOVER_HZ / sampleRate).toFloat()
    private val rampStep = 1f / (RAMP_MS * sampleRate / 1000f)
    private val low = FloatArray(2)
    private val room = Array(2) { FloatArray(ROOM_SLOTS) }
    private var at = 0
    private val taps = TAPS_MS.map { (it * sampleRate / 1000f).toInt().coerceIn(1, ROOM_SLOTS - 1) }
    private var wet = 0f

    /** Still fading out: the processor keeps calling until this is false. */
    val active: Boolean get() = wet > 0f

    /** Processes [frame] (stereo, in place) one sample. [on] sets where the wet level is heading. */
    fun process(frame: FloatArray, on: Boolean) {
        wet = if (on) minOf(1f, wet + rampStep) else maxOf(0f, wet - rampStep)
        if (wet <= 0f) return
        val l = frame[0]
        val r = frame[1]
        low[0] += lowCoef * (l - low[0])
        low[1] += lowCoef * (r - low[1])
        val bass = (low[0] + low[1]) * 0.5f
        val hl = l - low[0]
        val hr = r - low[1]
        val mid = (hl + hr) * 0.5f
        val side = (hl - hr) * 0.5f * WIDTH
        var wl = mid + side
        var wr = mid - side
        // The room hears the widened highs; reflections go to the opposite ear with alternating sign.
        room[0][at] = wl
        room[1][at] = wr
        for (i in taps.indices) {
            val idx = (at - taps[i] + ROOM_SLOTS) % ROOM_SLOTS
            val g = TAP_GAIN[i]
            wl += room[1][idx] * g
            wr += room[0][idx] * g
        }
        at = (at + 1) % ROOM_SLOTS
        frame[0] = l + (bass + wl - l) * wet
        frame[1] = r + (bass + wr - r) * wet
    }

    companion object {
        const val CROSSOVER_HZ = 120.0
        const val WIDTH = 1.5f
        const val RAMP_MS = 60f
        private const val ROOM_SLOTS = 4096
        private val TAPS_MS = floatArrayOf(9f, 14f, 21f, 29f)
        private val TAP_GAIN = floatArrayOf(0.10f, -0.08f, 0.06f, -0.05f)
    }
}
