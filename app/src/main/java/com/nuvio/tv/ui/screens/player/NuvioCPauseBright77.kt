package com.nuvio.tv.ui.screens.player

import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

// [fork] Nuvio C round 77 PAUSE_BRIGHT_77 (canvas "Nuvio C: Round 77", Pause B): the pause screen's shade
// is stronger, with a corner shade under the clock and a soft text shadow; on a bright paused frame it
// gets stronger again. The frame is sampled once, as the screen opens: a 32 x 18 copy of the video
// surface (PixelCopy, read only, never touches the decoder). A failed copy (protected / HDR surface)
// keeps the normal level.

data class NuvioCPauseShade77(
    val all: Float,
    val left0: Float,
    val left1: Float,
    val left2: Float,
    val bottomStart: Float,
    val bottom: Float,
    val corner: Float,
    val kicker: Float,
    val meta: Float
)

object NuvioCPauseBright77 {
    /** Mean luminance (0..1) at or above this counts as a bright frame. */
    const val BRIGHT_AT = 0.45f

    val NORMAL = NuvioCPauseShade77(all = 0.42f, left0 = 0.72f, left1 = 0.34f, left2 = 0.05f, bottomStart = 0.62f, bottom = 0.60f, corner = 0.45f, kicker = 0.78f, meta = 0.85f)
    val BRIGHT = NuvioCPauseShade77(all = 0.50f, left0 = 0.82f, left1 = 0.48f, left2 = 0.12f, bottomStart = 0.58f, bottom = 0.70f, corner = 0.55f, kicker = 0.80f, meta = 0.88f)

    val textShadow = Shadow(color = Color.Black.copy(alpha = 0.55f), offset = Offset(0f, 1f), blurRadius = 10f)

    /** Shade between normal (t = 0) and bright (t = 1) (unit-tested). */
    fun shade(t: Float): NuvioCPauseShade77 {
        val k = t.coerceIn(0f, 1f)
        fun l(a: Float, b: Float) = a + (b - a) * k
        val a = NORMAL; val b = BRIGHT
        return NuvioCPauseShade77(l(a.all, b.all), l(a.left0, b.left0), l(a.left1, b.left1), l(a.left2, b.left2),
            l(a.bottomStart, b.bottomStart), l(a.bottom, b.bottom), l(a.corner, b.corner), l(a.kicker, b.kicker), l(a.meta, b.meta))
    }

    /** Mean Rec.709 luminance of ARGB pixels, 0..1 (unit-tested). */
    fun meanLuminance(pixels: IntArray): Float {
        if (pixels.isEmpty()) return 0f
        var sum = 0.0
        for (p in pixels) {
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            sum += 0.2126 * r + 0.7152 * g + 0.0722 * b
        }
        return (sum / pixels.size / 255.0).toFloat()
    }

    /** True when the paused video frame behind [anyView] is bright; false when it can't be read. */
    suspend fun isBright(anyView: View): Boolean {
        val surface = largestSurface(anyView.rootView) ?: return false
        if (surface.width <= 0 || surface.height <= 0 || !surface.holder.surface.isValid) return false
        val bmp = Bitmap.createBitmap(32, 18, Bitmap.Config.ARGB_8888)
        return try {
            val ok = withTimeoutOrNull(500L) {
                suspendCancellableCoroutine<Boolean> { cont ->
                    try {
                        PixelCopy.request(surface, bmp, { result -> if (cont.isActive) cont.resume(result == PixelCopy.SUCCESS) }, Handler(Looper.getMainLooper()))
                    } catch (t: Throwable) {
                        if (cont.isActive) cont.resume(false)
                    }
                }
            } ?: false
            if (!ok) return false
            val px = IntArray(bmp.width * bmp.height)
            bmp.getPixels(px, 0, bmp.width, 0, 0, bmp.width, bmp.height)
            meanLuminance(px) >= BRIGHT_AT
        } catch (t: Throwable) {
            false
        } finally {
            bmp.recycle()
        }
    }

    private fun largestSurface(root: View): SurfaceView? {
        var best: SurfaceView? = null
        var bestArea = 0
        fun walk(v: View) {
            if (v.visibility != View.VISIBLE) return
            if (v is SurfaceView) {
                val a = v.width * v.height
                if (a > bestArea) { bestArea = a; best = v }
            }
            if (v is ViewGroup) for (i in 0 until v.childCount) walk(v.getChildAt(i))
        }
        walk(root)
        return best
    }
}
