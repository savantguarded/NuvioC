package com.nuvio.tv.ui.screens.player

import androidx.media3.common.text.Cue

internal fun PlayerRuntimeController.presentExoCues(cues: List<Cue>): List<Cue> =
    styledSubtitles.present(cues, canStyleExoSubtitles()).let(::nuvioCDimFileColors131).let(::nuvioCDimEmoji138)

/**
 * [fork] round 131 HDR_FILE_COLORS_131: Android's own subtitle view draws a file's colours as they are, so they are dimmed here.
 * Styled subtitles are left without text cues at this point and take fileColorBrightness instead.
 */
private fun PlayerRuntimeController.nuvioCDimFileColors131(cues: List<Cue>): List<Cue> {
    if (!com.nuvio.tv.NuvioCFeatures.HDR_FILE_COLORS_131 || !com.nuvio.tv.NuvioCFeatures.HDR_DIM || nuvioCFileDim131 >= 1f) return cues
    return cues.map { cue ->
        val text = cue.text as? android.text.Spanned ?: return@map cue
        val spans = text.getSpans(0, text.length, android.text.style.ForegroundColorSpan::class.java)
        if (spans.isEmpty()) return@map cue
        val out = android.text.SpannableStringBuilder(text)
        spans.forEach { s ->
            val from = text.getSpanStart(s); val to = text.getSpanEnd(s); val flags = text.getSpanFlags(s)
            out.removeSpan(s)
            out.setSpan(android.text.style.ForegroundColorSpan(NuvioCHdrDim.dimArgb(s.foregroundColor, nuvioCFileDim131)), from, to, flags)
        }
        cue.buildUpon().setText(out).build()
    }
}

/** [fork] round 138 EMOJI_DIM_138: an emoji is a colour picture in the font, the dimmed text colour doesn't reach it; a filter does. */
private class NuvioCEmojiDim138(factor: Float) : android.text.style.CharacterStyle() {
    private val filter = android.graphics.ColorMatrixColorFilter(android.graphics.ColorMatrix().apply { setScale(factor, factor, factor, 1f) })
    override fun updateDrawState(tp: android.text.TextPaint) { tp.colorFilter = filter }
}

private fun PlayerRuntimeController.nuvioCDimEmoji138(cues: List<Cue>): List<Cue> {
    val factor = nuvioCFileDim131
    if (!com.nuvio.tv.NuvioCFeatures.EMOJI_DIM_138 || !com.nuvio.tv.NuvioCFeatures.HDR_DIM || factor >= 1f) return cues
    if (cues.none { c -> c.text?.let { com.nuvio.tv.core.nuvioc.NuvioCRound138Rules.emoji(it).isNotEmpty() } == true }) return cues
    return cues.map { cue ->
        val text = cue.text ?: return@map cue
        val at = com.nuvio.tv.core.nuvioc.NuvioCRound138Rules.emoji(text)
        if (at.isEmpty()) return@map cue
        val out = android.text.SpannableStringBuilder(text)
        at.forEach { out.setSpan(NuvioCEmojiDim138(factor), it.first, it.last + 1, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE) }
        cue.buildUpon().setText(out).build()
    }
}

internal fun PlayerRuntimeController.refreshStyledSubtitles() {
    if (isUsingMpvEngine()) {
        syncMpvStyledSubtitles()
        return
    }
    val routed = styledSubtitles.refresh(canStyleExoSubtitles())
    exoSubtitleViewRef?.get()?.setCues(nuvioCDimEmoji138(nuvioCDimFileColors131(routed)))
}

internal fun PlayerRuntimeController.syncMpvStyledSubtitles() {
    val view = mpvView ?: return
    styledSubtitles.showMpvText(view.syncStyledSubtitles(_uiState.value.subtitleStyle.usesStyledRenderer))
}

private fun PlayerRuntimeController.canStyleExoSubtitles(): Boolean =
    _uiState.value.subtitleStyle.usesStyledRenderer &&
        !PlayerSubtitleUtils.isAssOrSsaSelected(
            tracks = _exoPlayer?.currentTracks,
            sidecarKey = activeSidecarSubtitleKey,
            hasExternalLibassTrack = activeLibassExternalSubtitleKey != null
        )
