package com.bobby.cadence.voice

import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineNemoEncDecCtcModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import java.io.File

/** The real engine: sherpa-onnx (https://github.com/k2-fsa/sherpa-onnx, Apache 2.0) running the NeMo CTC branch of Parakeet 110M. */
object ParakeetEngine {
    const val bundled = true

    fun create(dir: File): OfflineTranscriber? = try {
        val config = OfflineRecognizerConfig(
            modelConfig = OfflineModelConfig(
                nemo = OfflineNemoEncDecCtcModelConfig(model = File(dir, ParakeetModel.MODEL_FILE).absolutePath),
                tokens = File(dir, ParakeetModel.TOKENS_FILE).absolutePath,
                numThreads = 2,
                provider = "cpu",
            ),
            decodingMethod = "greedy_search",
        )
        val recognizer = OfflineRecognizer(config = config)
        object : OfflineTranscriber {
            override fun transcribe(samples: FloatArray, sampleRate: Int): String {
                val stream = recognizer.createStream()
                try {
                    stream.acceptWaveform(samples, sampleRate)
                    recognizer.decode(stream)
                    return recognizer.getResult(stream).text.trim()
                } finally {
                    stream.release()
                }
            }

            override fun release() { recognizer.release() }
        }
    } catch (t: Throwable) {
        null
    }
}
