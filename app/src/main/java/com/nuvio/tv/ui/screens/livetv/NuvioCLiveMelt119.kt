package com.nuvio.tv.ui.screens.livetv

// [fork] Nuvio C round 119 LIVE_BACKDROP_LIGHT_119: the band's picture is cut to its place and faded out at its edges once, as it
// loads. Drawing it is then one plain picture, where the fade used to be worked out again on every frame.

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Shader
import coil3.size.Size
import coil3.transform.Transformation

/** [width] x [height] px is the band; [lift] is how far up the cut sits: 0 the picture's top, 0.5 its middle. */
internal class LiveMelt119(private val width: Int, private val height: Int, private val lift: Float) : Transformation() {
    override val cacheKey = "nuvio_c_live_melt119_${width}x${height}_$lift"

    override suspend fun transform(input: Bitmap, size: Size): Bitmap {
        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val k = maxOf(width / input.width.toFloat(), height / input.height.toFloat())
        val place = Matrix().apply { setScale(k, k); postTranslate((width - input.width * k) / 2f, (height - input.height * k) * lift) }
        canvas.drawBitmap(input, place, Paint(Paint.FILTER_BITMAP_FLAG))
        fun fade(x: Float, y: Float, alphas: FloatArray, stops: FloatArray) = canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), Paint(Paint.DITHER_FLAG).apply {
            shader = LinearGradient(0f, 0f, x, y, IntArray(alphas.size) { (alphas[it] * 255).toInt() shl 24 }, stops, Shader.TileMode.CLAMP)
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        })
        fade(width.toFloat(), 0f, floatArrayOf(0f, 0.55f, 0.88f, 0.80f), floatArrayOf(0f, 0.40f, 0.80f, 1f))
        fade(0f, height.toFloat(), floatArrayOf(0.45f, 1f, 1f, 0f), floatArrayOf(0f, 0.30f, 0.52f, 1f))
        return out
    }
}
