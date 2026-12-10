package com.bobby.cadence.voice

import java.io.File

/** This build does not contain the offline speech engine (app/libs/sherpa-onnx.aar was not present when it was built). */
object ParakeetEngine {
    const val bundled = false

    fun create(dir: File): OfflineTranscriber? = null
}
