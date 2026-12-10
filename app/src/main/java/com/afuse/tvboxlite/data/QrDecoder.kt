package com.afuse.tvboxlite.data

import android.graphics.Bitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatReader
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.RGBLuminanceSource

/** 二维码识别（从相册选图后调用） */
object QrDecoder {
    fun decode(bitmap: Bitmap): String? = runCatching {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val source = RGBLuminanceSource(w, h, pixels)
        val binary = HybridBinarizer(source)
        val result = MultiFormatReader().decode(com.google.zxing.BinaryBitmap(binary))
        result.text
    }.getOrNull()
}
