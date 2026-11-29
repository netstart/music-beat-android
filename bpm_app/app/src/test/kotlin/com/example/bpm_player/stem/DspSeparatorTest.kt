package com.example.bpm_player.stem

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class DspSeparatorTest {

    private val rate = 44_100

    /** Separa e devolve a energia de cada stem + a maior diferença entre a soma dos stems e o original. */
    private fun run(left: (Int) -> Double, right: (Int) -> Double, frames: Int): Pair<DoubleArray, Float> {
        val data = ShortArray(frames * 2) { i -> ((if (i % 2 == 0) left(i / 2) else right(i / 2)) * 32767).toInt().toShort() }
        val energy = DoubleArray(4)
        var t = 0
        var maxErr = 0f
        DspSeparator.separate(StereoPcm(data, frames, rate), { false }, {}) { f, n ->
            for (i in 0 until n) {
                for (c in 0 until 2) {
                    var sum = 0f
                    for (s in 0 until 4) { val v = f[i * 8 + s * 2 + c]; sum += v; energy[s] += (v * v).toDouble() }
                    maxErr = maxOf(maxErr, kotlin.math.abs(sum - data[t * 2 + c] / 32768f))
                }
                t++
            }
        }
        assertEquals("todos os quadros", frames, t)
        return energy to maxErr
    }

    @Test
    fun stemsAddBackToTheOriginal() {
        val rnd = java.util.Random(1)
        val noise = DoubleArray(30_000) { rnd.nextGaussian() * 0.2 }
        val (_, err) = run({ noise[it] }, { noise[(it + 7) % noise.size] * 0.5 }, noise.size)
        assertTrue("erro $err", err < 1e-3f)
    }

    @Test
    fun lowToneIsBassCenteredToneIsVoiceSideToneIsOther() {
        val n = 60_000
        val bass = run({ 0.5 * sin(2 * PI * 60 * it / rate) }, { 0.5 * sin(2 * PI * 60 * it / rate) }, n).first
        assertEquals(1, bass.indices.maxBy { bass[it] })
        val voice = run({ 0.5 * sin(2 * PI * 1000 * it / rate) }, { 0.5 * sin(2 * PI * 1000 * it / rate) }, n).first
        assertEquals(3, voice.indices.maxBy { voice[it] })
        val side = run({ 0.5 * sin(2 * PI * 1000 * it / rate) }, { 0.0 }, n).first
        assertEquals(2, side.indices.maxBy { side[it] })
    }

    @Test
    fun clicksAreDrums() {
        val e = run({ if (it % 11_025 < 3) 0.9 else 0.0 }, { if (it % 11_025 < 3) 0.9 else 0.0 }, 60_000).first
        assertEquals(0, e.indices.maxBy { e[it] })
    }
}
