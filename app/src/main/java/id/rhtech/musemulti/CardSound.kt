package id.rhtech.musemulti

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Efek bunyi "flick" kayu saat kartu deck digeser (ide umum dari
 * referensi; disintesis bersih di sini, tanpa aset audio): sapuan
 * sinus 420 -> 680 Hz selama 55 ms dengan peluruhan eksponensial,
 * PCM 16-bit mono 44100 Hz via AudioTrack. Diputar di thread
 * latar; semua kegagalan ditelan diam-diam (bunyi itu opsional).
 */
object CardSound {
    private const val SAMPLE_RATE = 44100
    private const val DURATION_MS = 55
    private const val FREQ_FROM = 420.0
    private const val FREQ_TO = 680.0

    @Volatile
    private var pcm: ShortArray? = null

    private fun build(): ShortArray {
        val count = SAMPLE_RATE * DURATION_MS / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = FREQ_FROM + (FREQ_TO - FREQ_FROM) * t
            phase += 2.0 * PI * freq / SAMPLE_RATE
            // Peluruhan cepat seperti ketukan kayu.
            val envelope = exp(-6.0 * t)
            out[i] = (sin(phase) * envelope * 0.5 * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    fun play() {
        Thread {
            runCatching {
                val data = pcm ?: build().also { pcm = it }
                val minBuf = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(data.size * 2)
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(SAMPLE_RATE)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(data, 0, data.size)
                track.play()
                // Beri waktu putar selesai, lalu bebaskan.
                Thread.sleep(DURATION_MS + 40L)
                track.stop()
                track.release()
            }
        }.start()
    }
}
