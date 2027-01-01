package com.nuvio.tv.core.nuvioc

import android.content.Context
import androidx.core.content.edit
import com.nuvio.tv.core.player.FrameRateUtils.FrameRateDetection

/** [fork] Nuvio C round 138 RATE_KEPT_138: frame rates of files seen before, by name and size, hashed. Call off the main thread. */
internal object NuvioCRates138 {
    private const val MAX = 300
    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("nuvio_c_rates", Context.MODE_PRIVATE)
    private fun hash(key: String): String = java.security.MessageDigest.getInstance("SHA-1").digest(key.toByteArray()).joinToString("") { "%02x".format(it) }

    fun read(context: Context, key: String): FrameRateDetection? =
        NuvioCRound138Rules.decode(prefs(context).getString(hash(key), null))?.let { FrameRateDetection(it.raw, it.snapped, it.width, it.height, it.interlaced) }

    @Synchronized fun keep(context: Context, key: String, d: FrameRateDetection) {
        val p = prefs(context)
        val old = NuvioCRound138Rules.tooMany(p.all.mapValues { (_, v) -> NuvioCRound138Rules.decode(v as? String)?.at ?: 0L }, MAX)
        p.edit {
            old.forEach { remove(it) }
            putString(hash(key), NuvioCRound138Rules.encode(NuvioCRound138Rules.Rate(d.raw, d.snapped, d.videoWidth, d.videoHeight, d.interlaced, System.currentTimeMillis())))
        }
    }
}
