package com.midaw.app

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

class ToneEngine {
    @Volatile private var running = false
    private var thread: Thread? = null

    fun start() {
        if (running) return
        running = true
        thread = Thread {
            val sampleRate = 44100
            val bufferSize = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
            val buffer = ShortArray(512)
            var phase = 0.0
            val step = 2.0 * PI * 440.0 / sampleRate
            track.play()
            while (running) {
                for (i in buffer.indices) {
                    buffer[i] = (sin(phase) * 8000).toInt().toShort()
                    phase += step
                    if (phase > 2.0 * PI) phase -= 2.0 * PI
                }
                track.write(buffer, 0, buffer.size)
            }
            track.stop()
            track.release()
        }
        thread?.start()
    }

    fun stop() {
        running = false
    }
}

class MainActivity : ComponentActivity() {
    private val engine = ToneEngine()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                var playing by remember { mutableStateOf(false) }
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("MiDAW, versión 0.1")
                    Button(
                        onClick = {
                            playing = !playing
                            if (playing) engine.start() else engine.stop()
                        },
                        modifier = Modifier
                            .padding(top = 24.dp)
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .semantics {
                                contentDescription = if (playing) "Detener tono" else "Reproducir tono"
                                stateDescription = if (playing) "Sonando" else "Detenido"
                            }
                    ) {
                        Text(if (playing) "Detener tono" else "Reproducir tono")
                    }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        engine.stop()
    }
}
