package com.mirageshots.app.ai

/**
 * JNI bridge to Cactus Compute's native C engine (libcactus.so).
 *
 * When mirage.cact (21.6 MB 2-bit quantized weights) is placed in app/src/main/assets/
 * and libcactus.so is placed in app/src/main/jniLibs/arm64-v8a/, this bridge calls:
 *   - cactus_load("mirage.cact")
 *   - cactus_describe(rgbPixels, width, height, optionsJson)
 *
 * If the native binary is not bundled yet, MirageVisionEngine gracefully falls back
 * to an on-device pixel/metadata analyzer so the app remains 100% runnable.
 */
object MirageNativeBridge {
    val isNativeLoaded: Boolean = try {
        System.loadLibrary("cactus")
        true
    } catch (_: UnsatisfiedLinkError) {
        false
    }

    external fun nativeLoadModel(modelPath: String): Long

    external fun nativeDescribeRgb(
        handle: Long,
        rgbBytes: ByteArray,
        width: Int,
        height: Int,
        optionsJson: String
    ): String

    external fun nativeUnloadModel(handle: Long)
}
