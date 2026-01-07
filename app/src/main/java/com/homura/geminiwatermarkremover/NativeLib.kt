package com.homura.geminiwatermarkremover

import android.graphics.Bitmap

object NativeLib {
    init {
        System.loadLibrary("gemini_watermark")
    }

    external fun initAlphaMaps(alpha48: ByteArray, alpha96: ByteArray)
    external fun removeWatermark(bitmap: Bitmap)
}

