package com.nuvio.tv.ui.screens.settings

// [fork] Nuvio C round 69 OSD_BUTTONS_V69 (boards 13a, 13b): Settings › Playback › Player buttons as the player's real
// bottom row at 1:1, for the style that's picked (each style keeps its own order).
// - Modern: Left (358 dp), the fixed centre (Start over · Play · Next), Right (358 dp), and the More tray under them,
//   each group with "room for N". Default: its one row of 48 dp buttons and the More tray under it.
// - OK lifts a button (a dashed landing outline), Left / Right move it inside its group, Up / Down move it to the
//   other groups it may sit in, OK drops it (saved), Back cancels. A full group pushes its last button into More, as
//   the player does when a side runs out of room. Nothing scrolls; nothing is cut.

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Text
import com.nuvio.tv.ui.screens.player.NuvioCCleanOrder
import com.nuvio.tv.ui.screens.player.NuvioCCleanSlot
import com.nuvio.tv.ui.screens.player.NuvioCCleanZone
import com.nuvio.tv.ui.screens.player.NuvioCOsdButton
import com.nuvio.tv.ui.screens.player.NuvioCOsdOrder
import com.nuvio.tv.ui.screens.player.NuvioCOsdSlot
import com.nuvio.tv.ui.screens.player.cleanZones
import com.nuvio.tv.ui.screens.player.nuvioCLabel

/** Pure move rules of the editor, for the tests. */
internal object NuvioCButtonsEditor69 {
    /** Buttons a group shows before the player moves the rest into More. */
    fun capacity(zone: NuvioCCleanZone): Int = when (zone) {
        NuvioCCleanZone.LEFT -> 4
        NuvioCCleanZone.RIGHT -> 8
        NuvioCCleanZone.CENTRE -> 2
        NuvioCCleanZone.MORE -> Int.MAX_VALUE
    }
    const val DEFAULT_ROW_CAPACITY = 12

    /** Left / Right inside the button's own zone. */
    fun cleanWithin(slots: List<NuvioCCleanSlot>, button: NuvioCOsdButton, delta: Int): List<NuvioCCleanSlot> {
        val i = slots.indexOfFirst { it.button == button }
        val t = i + delta
        if (i < 0 || t !in slots.indices || slots[t].zone != slots[i].zone) return slots
        return slots.toMutableList().apply { add(t, removeAt(i)) }
    }

    /** Up / Down to the previous / next zone the button may sit in; it goes last there; a full zone pushes its last other button into More. */
    fun cleanZone(slots: List<NuvioCCleanSlot>, button: NuvioCOsdButton, delta: Int): List<NuvioCCleanSlot> {
        val s = slots.firstOrNull { it.button == button } ?: return slots
        val allowed = button.cleanZones().sortedBy { it.ordinal }
        val next = if (delta > 0) allowed.firstOrNull { it.ordinal > s.zone.ordinal } else allowed.lastOrNull { it.ordinal < s.zone.ordinal }
        next ?: return slots
        val rest = slots.filter { it.button != button }.toMutableList()
        val at = rest.indexOfLast { it.zone.ordinal <= next.ordinal } + 1
        rest.add(at, s.copy(zone = next))
        val inZone = rest.filter { it.zone == next }
        if (inZone.size > capacity(next)) {
            val pushed = inZone.lastOrNull { it.button != button && NuvioCCleanZone.MORE in it.button.cleanZones() }
            if (pushed != null) {
                rest.remove(pushed)
                rest.add(pushed.copy(zone = NuvioCCleanZone.MORE))
            }
        }
        return NuvioCCleanOrder.sortedByZone(rest)
    }

    /** Default style, Left / Right inside its row (main row or More tray). */
    fun defaultWithin(slots: List<NuvioCOsdSlot>, button: NuvioCOsdButton, delta: Int): List<NuvioCOsdSlot> {
        val i = slots.indexOfFirst { it.button == button }
        if (i < 0) return slots
        val row = slots[i].inMore
        var t = i + delta
        while (t in slots.indices && slots[t].inMore != row) t += delta
        if (t !in slots.indices) return slots
        return slots.toMutableList().apply { val a = this[i]; this[i] = this[t]; this[t] = a }
    }

    /** Default style, Down into More / Up back to the row (Play never leaves the row); a full row pushes its last button into More. */
    fun defaultRow(slots: List<NuvioCOsdSlot>, button: NuvioCOsdButton, down: Boolean): List<NuvioCOsdSlot> {
        val s = slots.firstOrNull { it.button == button } ?: return slots
        if (button.mainOnly || s.inMore == down) return slots
        val out = slots.map { if (it.button == button) it.copy(inMore = down) else it }.toMutableList()
        if (!down && out.count { !it.inMore } > DEFAULT_ROW_CAPACITY) {
            val last = out.lastOrNull { !it.inMore && it.button != button && !it.button.mainOnly }
            if (last != null) out[out.indexOf(last)] = last.copy(inMore = true)
        }
        return out
    }
}

private val CHIP_H = 32.dp
private val ACCENT = Color(0xFF4AA3FF)
private const val LOOK_ICON = 0 // round icon button (centre, right, Default row)
private const val LOOK_TEXT = 1 // text pill (Modern left side)
private const val LOOK_BOTH = 2 // icon and name (More tray)

/** The Modern player's own icon for a button (the editor shows the row as it looks); null = drawn as text. */
private fun NuvioCOsdButton.icon69(): Int? = when (this) {
    NuvioCOsdButton.SUBTITLES -> com.nuvio.tv.R.drawable.nuvio_c_ic_clean_subtitles
    NuvioCOsdButton.AUDIO -> com.nuvio.tv.R.drawable.nuvio_c_ic_clean_audio
    NuvioCOsdButton.SOURCES -> com.nuvio.tv.R.drawable.nuvio_c_ic_clean_sources
    NuvioCOsdButton.EPISODES -> com.nuvio.tv.R.drawable.nuvio_c_ic_clean_episodes
    NuvioCOsdButton.START_OVER -> com.nuvio.tv.R.drawable.nuvio_c_ic_clean_start_over
    NuvioCOsdButton.NEXT -> com.nuvio.tv.R.drawable.nuvio_c_ic_clean_next
    NuvioCOsdButton.CAST -> com.nuvio.tv.R.drawable.nuvio_c_ic_clean_details
    NuvioCOsdButton.INFO -> com.nuvio.tv.R.drawable.nuvio_c_ic_clean_stream_info
    NuvioCOsdButton.CHAPTERS -> com.nuvio.tv.R.drawable.nuvio_c_ic_clean_chapters
    NuvioCOsdButton.SPEED -> com.nuvio.tv.R.drawable.nuvio_c_ic_clean_speed
    NuvioCOsdButton.ASPECT -> com.nuvio.tv.R.drawable.nuvio_c_ic_clean_aspect
    NuvioCOsdButton.ENGINE -> com.nuvio.tv.R.drawable.nuvio_c_ic_clean_engine
    NuvioCOsdButton.EXTERNAL -> com.nuvio.tv.R.drawable.nuvio_c_ic_clean_external
    NuvioCOsdButton.AUTO_SKIP -> com.nuvio.tv.R.drawable.nuvio_c_ic_clean_auto_skip
    NuvioCOsdButton.PARTY -> com.nuvio.tv.R.drawable.nuvio_c_ic_clean_party
    NuvioCOsdButton.PLAY -> com.nuvio.tv.R.drawable.nuvio_c_ic_clean_play
    else -> null
}

@Composable
internal fun NuvioCButtonsEditor69Dialog(modern: Boolean, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val clean = NuvioCCleanOrder
    val def = NuvioCOsdOrder
    remember { clean.load(context); def.load(context) }
    var cleanSlots by remember { mutableStateOf(clean.slots.value) }
    var defSlots by remember { mutableStateOf(def.slots.value) }
    var lifted by remember { mutableStateOf<NuvioCOsdButton?>(null) }
    var focused by remember { mutableStateOf<NuvioCOsdButton?>(null) }
    var snapshotClean by remember { mutableStateOf(cleanSlots) }
    var snapshotDef by remember { mutableStateOf(defSlots) }
    val requesters = remember { HashMap<NuvioCOsdButton, FocusRequester>() }
    fun req(b: NuvioCOsdButton) = requesters.getOrPut(b) { FocusRequester() }
    var focusAfter by remember { mutableStateOf<NuvioCOsdButton?>(null) }
    LaunchedEffect(focusAfter) {
        val b = focusAfter ?: return@LaunchedEffect
        androidx.compose.runtime.withFrameNanos { }
        runCatching { req(b).requestFocus() }
        focusAfter = null
    }
    LaunchedEffect(Unit) {
        val first = if (modern) cleanSlots.firstOrNull()?.button else defSlots.firstOrNull { !it.button.mainOnly }?.button
        first?.let { focusAfter = it }
    }

    fun keys(b: NuvioCOsdButton): (Key) -> Boolean = { key ->
        if (lifted == b) {
            when (key) {
                Key.DirectionLeft, Key.DirectionRight -> {
                    val d = if (key == Key.DirectionLeft) -1 else 1
                    if (modern) cleanSlots = NuvioCButtonsEditor69.cleanWithin(cleanSlots, b, d) else defSlots = NuvioCButtonsEditor69.defaultWithin(defSlots, b, d)
                    focusAfter = b; true
                }
                Key.DirectionUp, Key.DirectionDown -> {
                    val down = key == Key.DirectionDown
                    if (modern) cleanSlots = NuvioCButtonsEditor69.cleanZone(cleanSlots, b, if (down) 1 else -1) else defSlots = NuvioCButtonsEditor69.defaultRow(defSlots, b, down)
                    focusAfter = b; true
                }
                Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                    lifted = null
                    if (modern) clean.save(context, cleanSlots) else def.save(context, defSlots)
                    true
                }
                Key.Back, Key.Escape -> { lifted = null; cleanSlots = snapshotClean; defSlots = snapshotDef; focusAfter = b; true }
                else -> true
            }
        } else when (key) {
            Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                if (!b.mainOnly) { snapshotClean = cleanSlots; snapshotDef = defSlots; lifted = b }
                true
            }
            else -> false
        }
    }
    val chip: @Composable (NuvioCOsdButton, Int) -> Unit = { b, look ->
        EditorButton(b, look, lifted == b, req(b), keys(b)) { if (it) focused = b }
    }

    Dialog(onDismissRequest = { if (lifted == null) onDismiss() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color(0xF20B0B0E))) {
            Column(Modifier.align(Alignment.TopStart).padding(start = 48.dp, top = 36.dp, end = 48.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(com.nuvio.tv.R.string.nuvio_c_osd_buttons), fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                Text(if (modern) "Modern controls at real size. OK lifts a button · Left / Right move it in its group · Up / Down to another group · OK drops it · Back cancels."
                    else "Default controls at real size. OK lifts a button · Left / Right move it · Down into More, Up back · OK drops it · Back cancels.",
                    fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f))
            }
            // what the focused button is, and where it sits (the row itself shows icons, as in the player)
            val where = focused?.let { b ->
                val zone = if (modern) cleanSlots.firstOrNull { it.button == b }?.zone?.name?.lowercase()?.replaceFirstChar { it.uppercase() }
                else if (defSlots.firstOrNull { it.button == b }?.inMore == true) "More" else "Row"
                stringResource(b.nuvioCLabel()) + (zone?.let { " · $it" } ?: "") + if (lifted == b) " · moving" else ""
            }
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 48.dp, vertical = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(where ?: " ", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = if (lifted != null) ACCENT else Color.White, modifier = Modifier.align(Alignment.CenterHorizontally))
                if (modern) {
                    val cap = { z: NuvioCCleanZone -> (NuvioCButtonsEditor69.capacity(z) - cleanSlots.count { it.zone == z }).coerceAtLeast(0) }
                    // the real row: Left 358 dp from the left edge, the centre exactly in the middle, Right 358 dp from the right edge
                    Box(Modifier.fillMaxWidth().height(74.dp)) {
                        Column(Modifier.align(Alignment.BottomStart).width(358.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            GroupLabel("Left", cap(NuvioCCleanZone.LEFT))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(40.dp)) {
                                cleanSlots.filter { it.zone == NuvioCCleanZone.LEFT }.forEach { chip(it.button, LOOK_TEXT) }
                                if (cleanSlots.none { it.zone == NuvioCCleanZone.LEFT }) EmptySlot()
                            }
                        }
                        Column(Modifier.align(Alignment.BottomCenter), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            GroupLabel("Centre", cap(NuvioCCleanZone.CENTRE))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(40.dp)) {
                                val centre = cleanSlots.filter { it.zone == NuvioCCleanZone.CENTRE }.map { it.button }
                                centre.filter { it == NuvioCOsdButton.START_OVER }.forEach { chip(it, LOOK_ICON) }
                                PlayStatic()
                                centre.filter { it != NuvioCOsdButton.START_OVER }.forEach { chip(it, LOOK_ICON) }
                            }
                        }
                        Column(Modifier.align(Alignment.BottomEnd).width(358.dp), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            GroupLabel("Right", cap(NuvioCCleanZone.RIGHT))
                            Row(
                                Modifier.height(40.dp).background(Color.White.copy(alpha = 0.10f), RoundedCornerShape(50)).padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically
                            ) {
                                cleanSlots.filter { it.zone == NuvioCCleanZone.RIGHT }.forEach { chip(it.button, LOOK_ICON) }
                                Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) { // More, fixed last
                                    androidx.tv.material3.Icon(androidx.compose.ui.res.painterResource(com.nuvio.tv.R.drawable.nuvio_c_ic_clean_more), null, tint = Color.White.copy(alpha = 0.5f), modifier = Modifier.size(23.dp))
                                }
                            }
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        GroupLabel("More", null)
                        FlowChips(cleanSlots.filter { it.zone == NuvioCCleanZone.MORE }.map { it.button }) { chip(it, LOOK_BOTH) }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        GroupLabel("Row", (NuvioCButtonsEditor69.DEFAULT_ROW_CAPACITY - defSlots.count { !it.inMore }).coerceAtLeast(0))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(52.dp)) {
                            defSlots.filter { !it.inMore }.forEach { s -> if (s.button.mainOnly) PlayStatic(48.dp) else chip(s.button, LOOK_ICON) }
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        GroupLabel("More", null)
                        FlowChips(defSlots.filter { it.inMore }.map { it.button }) { chip(it, LOOK_BOTH) }
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupLabel(title: String, room: Int?) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title.uppercase(), fontSize = 10.sp, letterSpacing = 1.4.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.55f))
        room?.let { Text("room for $it", fontSize = 10.sp, color = Color.White.copy(alpha = 0.4f)) }
    }
}

@Composable
private fun PlayStatic(size: Dp = 40.dp) {
    Box(Modifier.size(size).background(Color.White.copy(alpha = 0.92f), androidx.compose.foundation.shape.CircleShape), contentAlignment = Alignment.Center) {
        androidx.tv.material3.Icon(androidx.compose.ui.res.painterResource(com.nuvio.tv.R.drawable.nuvio_c_ic_clean_play), null, tint = Color.Black, modifier = Modifier.size(size * 0.5f))
    }
}

@Composable
private fun EmptySlot() = Box(Modifier.height(CHIP_H).width(80.dp).dashed(Color.White.copy(alpha = 0.2f)))

/** The More tray: chips wrap onto a second line rather than scrolling or being cut. */
@Composable
private fun FlowChips(buttons: List<NuvioCOsdButton>, chip: @Composable (NuvioCOsdButton) -> Unit) {
    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(min = CHIP_H)) {
        buttons.forEach { chip(it) }
        if (buttons.isEmpty()) EmptySlot()
    }
}

/**
 * One button as the player draws it: a text pill (Modern left side, More tray: icon + name) or a 32 dp round icon
 * button (centre, right, Default row). Lifted = dashed accent outline, raised 4 dp.
 */
@Composable
private fun EditorButton(b: NuvioCOsdButton, look: Int, isLifted: Boolean, requester: FocusRequester, onKey: (Key) -> Boolean, onFocus: (Boolean) -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val icon = b.icon69()
    val text = look != LOOK_ICON
    val shape = RoundedCornerShape(50)
    val fg = if (focused && !isLifted) Color.Black else Color.White
    Box(
        Modifier
            .graphicsLayer { translationY = if (isLifted) -4.dp.toPx() else 0f }
            .then(if (text || icon == null) Modifier.height(CHIP_H).widthIn(min = 80.dp) else Modifier.size(32.dp))
            .focusRequester(requester)
            .onFocusChanged { focused = it.isFocused; onFocus(it.isFocused) }
            .onPreviewKeyEvent { e -> if (e.type == KeyEventType.KeyDown) onKey(e.key) else (isLifted || e.key == Key.DirectionCenter || e.key == Key.Enter) }
            .focusable()
            .background(when { isLifted -> ACCENT.copy(alpha = 0.28f); focused -> Color.White; text -> Color.White.copy(alpha = 0.14f); else -> Color.Transparent }, shape)
            .then(if (isLifted) Modifier.dashed(ACCENT) else Modifier)
            .padding(horizontal = if (text || icon == null) 12.dp else 0.dp),
        contentAlignment = Alignment.Center
    ) {
        if (text || icon == null) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (icon != null && look == LOOK_BOTH) androidx.tv.material3.Icon(androidx.compose.ui.res.painterResource(icon), null, tint = fg, modifier = Modifier.size(16.dp))
            Text(stringResource(b.nuvioCLabel()), fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, color = fg)
        } else androidx.tv.material3.Icon(androidx.compose.ui.res.painterResource(icon), stringResource(b.nuvioCLabel()), tint = fg, modifier = Modifier.size(23.dp))
    }
}

private fun Modifier.dashed(color: Color): Modifier = drawBehind {
    val r = size.height / 2f
    drawRoundRect(color, cornerRadius = CornerRadius(r, r), style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))))
}
