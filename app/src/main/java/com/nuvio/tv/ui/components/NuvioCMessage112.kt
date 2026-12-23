package com.nuvio.tv.ui.components

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.core.content.res.ResourcesCompat
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.domain.model.AppFont

/**
 * [fork] Nuvio C round 112 MESSAGES_112: one look for every short message: a dark pill at the bottom, in the app's font, the
 * same as on Concierge and Live TV. Written like Android's Toast so the official lines only change their first word; it stays
 * a real Toast underneath, so it shows above dialogs too.
 */
object NuvioCMessage112 {
    /** The app's font, kept by the theme. */
    @Volatile var font: AppFont = AppFont.INTER
    private var cached: Pair<AppFont, Typeface?>? = null

    fun makeText(context: Context, @StringRes text: Int, duration: Int): Toast = makeText(context, context.getString(text), duration)

    @Suppress("DEPRECATION")
    fun makeText(context: Context, text: CharSequence?, duration: Int): Toast {
        if (!NuvioCFeatures.MESSAGES_112) return Toast.makeText(context, text, duration)
        return try {
            val m = context.resources.displayMetrics
            fun dp(v: Float) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, m).toInt()
            val view = TextView(context).apply {
                this.text = text
                setTextColor(0xFFFFFFFF.toInt())
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                typeface = face(context)
                maxLines = 3
                maxWidth = dp(560f)
                gravity = Gravity.CENTER
                setPadding(dp(18f), dp(9f), dp(18f), dp(9f))
                background = GradientDrawable().apply { setColor(0xF01C1C20.toInt()); cornerRadius = dp(19f).toFloat() }
            }
            Toast(context).apply {
                this.duration = duration
                this.view = view
                setGravity(Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL, 0, dp(26f))
            }
        } catch (e: Exception) {
            Toast.makeText(context, text, duration)
        }
    }

    private fun face(context: Context): Typeface? {
        val f = font
        cached?.takeIf { it.first == f }?.let { return it.second }
        val names = when (f) {
            AppFont.INTER -> listOf("inter_variable")
            AppFont.DM_SANS -> listOf("dm_sans_variable")
            AppFont.OPEN_SANS -> listOf("opensans_variable")
            else -> f.name.lowercase(java.util.Locale.ROOT).let { listOf("nuvio_c_$it", "nuvio_c_" + it.replace("_", "")) }
        }
        @Suppress("DiscouragedApi")
        val id = names.firstNotNullOfOrNull { n -> context.resources.getIdentifier(n, "font", context.packageName).takeIf { it != 0 } }
        val face = id?.let { runCatching { ResourcesCompat.getFont(context, it) }.getOrNull() }
        cached = f to face
        return face
    }
}
