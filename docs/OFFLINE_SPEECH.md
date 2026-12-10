# Offline speech (Parakeet 110M)

Cadence can dictate with NVIDIA's Parakeet 110M model (English only) instead of Google's recogniser. It runs fully on the phone.

**What it takes**

1. The engine: [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx) (Apache 2.0). CI downloads `sherpa-onnx-2.0.3.aar` into `app/libs/sherpa-onnx.aar` before building. If that file is missing the app still builds, smaller, and Settings says the engine is not part of this build. To build locally with it, put the file there yourself. It adds roughly 25 to 30 MB to the APK (arm64-v8a and armeabi-v7a only).
2. The model: two files, `model.int8.onnx` (about 126 MB) and `tokens.txt`, from the `sherpa-onnx-nemo-parakeet_tdt_ctc_110m-en-36000-int8` model. Cadence never goes online, so you download them in a browser and pick them in Settings, Tasks, Voice input, Offline voice model.

The model is CC-BY-4.0 (NVIDIA). Files stay in the app's private storage and are removed with "Remove".

**How dictation behaves**: it records until you tap the mic again or stop talking for about a second and a half, then writes the text. It does not show words while you speak (the phone's own recogniser does).
