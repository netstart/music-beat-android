package com.example.bpm_player.stem

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Separação sem IA, por filtros clássicos no espectro (STFT 4096, hop 1024):
 * - bateria = parte percussiva do HPSS (mediana no tempo × mediana na frequência);
 * - baixo = resto abaixo de ~120–250 Hz;
 * - voz = resto harmônico no centro do estéreo, na faixa da voz;
 * - outros = o que sobra.
 * As máscaras somam 1, então os 4 stems somados devolvem o original. Rápido, mas vaza mais que a IA.
 */
object DspSeparator {

    private const val N = 4096
    private const val HOP = N / 4
    private const val BINS = N / 2 + 1
    private const val TIME_MED = 17 // ~0,4 s de mediana no tempo
    private const val FREQ_MED = 17
    private const val DELAY = TIME_MED / 2
    private const val CH = StemMixer.STEMS * 2

    /** Emite quadros intercalados [t][8 canais] (drums, bass, other, vocals × L/R), na taxa de [pcm]. */
    fun separate(pcm: StereoPcm, isCancelled: () -> Boolean, progress: (Int) -> Unit, emit: (FloatArray, Int) -> Unit) {
        val total = pcm.frames
        val rate = pcm.sampleRate
        val window = FloatArray(N) { (0.5 - 0.5 * cos(2 * PI * it / N)).toFloat() } // Hann periódica: Σw² = 1,5 com hop N/4
        val cosT = FloatArray(N / 2) { cos(-2 * PI * it / N).toFloat() }
        val sinT = FloatArray(N / 2) { sin(-2 * PI * it / N).toFloat() }
        val binHz = rate.toFloat() / N
        val low = FloatArray(BINS) { ramp(it * binHz, 250f, 120f) }
        val voiceBand = FloatArray(BINS) { val f = it * binHz; ramp(f, 150f, 300f) * ramp(f, 10_000f, 6_000f) }

        // Anel com os últimos TIME_MED quadros: espectro de l + i·r, magnitude e "quanto está no centro"
        val zRe = Array(TIME_MED) { FloatArray(N) }
        val zIm = Array(TIME_MED) { FloatArray(N) }
        val mag = Array(TIME_MED) { FloatArray(BINS) }
        val center = Array(TIME_MED) { FloatArray(BINS) }

        val frames = (total + N - HOP + HOP - 1) / HOP // quadro f começa em f·HOP − (N − HOP)
        val acc = Array(CH) { FloatArray(N) }
        val col = FloatArray(TIME_MED)
        val row = FloatArray(FREQ_MED)
        val masks = Array(StemMixer.STEMS) { FloatArray(BINS) }
        val re = FloatArray(N)
        val im = FloatArray(N)
        val out = FloatArray(HOP * CH)
        var lastPct = -1

        for (a in 0 until frames + DELAY) {
            if (isCancelled()) throw InterruptedException()
            // Análise do quadro a (fora da música = silêncio)
            val slot = a % TIME_MED
            val start = a * HOP - (N - HOP)
            val r0 = zRe[slot]; val i0 = zIm[slot]
            for (t in 0 until N) {
                val i = start + t
                val inside = a < frames && i in 0 until total
                r0[t] = if (inside) pcm.data[i * 2] / 32768f * window[t] else 0f
                i0[t] = if (inside) pcm.data[i * 2 + 1] / 32768f * window[t] else 0f
            }
            fft(r0, i0, cosT, sinT, false)
            val m0 = mag[slot]; val c0 = center[slot]
            for (k in 0 until BINS) {
                val nk = (N - k) % N
                // L = (Z[k] + conj Z[N−k]) / 2 ; R = (Z[k] − conj Z[N−k]) / 2i
                val lr = (r0[k] + r0[nk]) / 2; val li = (i0[k] - i0[nk]) / 2
                val rr = (i0[k] + i0[nk]) / 2; val ri = (r0[nk] - r0[k]) / 2
                val el = lr * lr + li * li
                val er = rr * rr + ri * ri
                m0[k] = sqrt(el + er)
                val cross = sqrt(el * er) // |L·R*|
                val psi = if (el + er > 1e-12f) 2 * cross / (el + er) else 0f
                c0[k] = psi * psi * psi * psi * psi * psi
            }

            // Síntese do quadro f = a − DELAY (já tem os 8 vizinhos de cada lado para a mediana no tempo)
            val f = a - DELAY
            if (f < 0) continue
            val fs = f % TIME_MED
            val mf = mag[fs]; val cf = center[fs]
            for (k in 0 until BINS) {
                for (j in 0 until TIME_MED) col[j] = mag[j][k]
                val h = median(col)
                for (j in 0 until FREQ_MED) row[j] = mf[(k + j - FREQ_MED / 2).coerceIn(0, BINS - 1)]
                val p = median(row)
                val drums = if (h + p > 1e-9f) p * p / (h * h + p * p) else 0f
                val rest = 1f - drums
                val bass = rest * low[k]
                val voc = rest * (1f - low[k]) * voiceBand[k] * cf[k]
                masks[0][k] = drums; masks[1][k] = bass; masks[3][k] = voc
                masks[2][k] = 1f - drums - bass - voc
            }
            for (s in 0 until StemMixer.STEMS) {
                // Máscara real e simétrica: IFFT(m·Z) = m·L + i·m·R, um IFFT por stem
                val m = masks[s]
                for (k in 0 until N) {
                    val g = m[if (k < BINS) k else N - k]
                    re[k] = zRe[fs][k] * g; im[k] = zIm[fs][k] * g
                }
                fft(re, im, cosT, sinT, true)
                val al = acc[s * 2]; val ar = acc[s * 2 + 1]
                for (t in 0 until N) { al[t] += re[t] * window[t] / 1.5f; ar[t] += im[t] * window[t] / 1.5f }
            }
            // Os primeiros HOP quadros do acumulador já não mudam
            val outStart = f * HOP - (N - HOP)
            var n = 0
            for (t in 0 until HOP) {
                val i = outStart + t
                if (i < 0 || i >= total) continue
                for (c in 0 until CH) out[n * CH + c] = acc[c][t]
                n++
            }
            if (n > 0) emit(out, n)
            for (c in 0 until CH) {
                System.arraycopy(acc[c], HOP, acc[c], 0, N - HOP)
                java.util.Arrays.fill(acc[c], N - HOP, N, 0f)
            }
            val pct = (f + 1) * 100 / frames
            if (pct != lastPct) { lastPct = pct; progress(pct) }
        }
    }

    /** 0 em [zero], 1 em [one], linear entre eles (vale nos dois sentidos). */
    private fun ramp(x: Float, zero: Float, one: Float): Float = ((x - zero) / (one - zero)).coerceIn(0f, 1f)

    /** Mediana por ordenação por inserção (17 valores; o array é bagunçado). */
    private fun median(v: FloatArray): Float {
        for (i in 1 until v.size) {
            val x = v[i]; var j = i - 1
            while (j >= 0 && v[j] > x) { v[j + 1] = v[j]; j-- }
            v[j + 1] = x
        }
        return v[v.size / 2]
    }

    /** FFT radix-2 in-place com tabela; [inverse] já divide por N. */
    private fun fft(re: FloatArray, im: FloatArray, cosT: FloatArray, sinT: FloatArray, inverse: Boolean) {
        val n = re.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) { j = j xor bit; bit = bit shr 1 }
            j = j xor bit
            if (i < j) {
                var t = re[i]; re[i] = re[j]; re[j] = t
                t = im[i]; im[i] = im[j]; im[j] = t
            }
        }
        val sign = if (inverse) -1f else 1f
        var len = 2
        while (len <= n) {
            val step = n / len
            var i = 0
            while (i < n) {
                for (k in 0 until len / 2) {
                    val wr = cosT[k * step]; val wi = sign * sinT[k * step]
                    val a = i + k; val b = a + len / 2
                    val xr = re[b] * wr - im[b] * wi
                    val xi = re[b] * wi + im[b] * wr
                    re[b] = re[a] - xr; im[b] = im[a] - xi
                    re[a] += xr; im[a] += xi
                }
                i += len
            }
            len = len shl 1
        }
        if (inverse) for (i in 0 until n) { re[i] /= n; im[i] /= n }
    }
}
