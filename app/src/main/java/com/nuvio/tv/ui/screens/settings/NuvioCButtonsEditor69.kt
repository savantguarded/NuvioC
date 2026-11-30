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

@Composable
internal fun NuvioCButtonsEditor69Dialog(modern: Boolean, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val clean = NuvioCCleanOrder
    val def = NuvioCOsdOrder
    remember { clean.load(context); def.load(context) }
    var cleanSlots by remember { mutableStateOf(clean.slots.value) }
    var defSlots by remember { mutableStateOf(def.slots.value) }
    var lifted by remember { mutableStateOf<NuvioCOsdButton?>(null) }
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
        val first = if (modern) cleanSlots.firstOrNull()?.button else defSlots.firstOrNull()?.button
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
                if (!(modern && b == NuvioCOsdButton.PLAY) && !(!modern && b.mainOnly)) {
                    snapshotClean = cleanSlots; snapshotDef = defSlots; lifted = b
                }
                true
            }
            else -> false
        }
    }

    Dialog(onDismissRequest = { if (lifted == null) onDismiss() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color(0xF00B0B0E))) {
            Column(Modifier.align(Alignment.TopStart).padding(start = 48.dp, top = 40.dp, end = 48.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(com.nuvio.tv.R.string.nuvio_c_osd_buttons), fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                Text(if (modern) "Modern controls, real size. OK lifts a button, Left / Right move it in its group, Up / Down to another group, OK drops it, Back cancels."
                    else "Default controls, real size. OK lifts a button, Left / Right move it, Down into More, Up back, OK drops it, Back cancels.",
                    fontSize = 13.sp, color = Color.White.copy(alpha = 0.65f))
            }
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 48.dp, vertical = 40.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (modern) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                        Group("Left", NuvioCCleanZone.LEFT, cleanSlots, Modifier.width(358.dp), lifted, ::req, ::keys)
                        Spacer(Modifier.weight(1f))
                        Group("Centre", NuvioCCleanZone.CENTRE, cleanSlots, Modifier, lifted, ::req, ::keys, play = true)
                        Spacer(Modifier.weight(1f))
                        Group("Right", NuvioCCleanZone.RIGHT, cleanSlots, Modifier.width(358.dp), lifted, ::req, ::keys, end = true)
                    }
                    Group("More", NuvioCCleanZone.MORE, cleanSlots, Modifier.fillMaxWidth(), lifted, ::req, ::keys, wrap = true)
                } else {
                    Labeled("Row", "room for ${(NuvioCButtonsEditor69.DEFAULT_ROW_CAPACITY - defSlots.count { !it.inMore }).coerceAtLeast(0)}") {
                        FlowChips(defSlots.filter { !it.inMore }.map { it.button }, lifted, ::req, ::keys, height = 48.dp)
                    }
                    Labeled("More", null) { FlowChips(defSlots.filter { it.inMore }.map { it.button }, lifted, ::req, ::keys) }
                }
            }
        }
    }
}

@Composable
private fun Labeled(title: String, room: String?, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title.uppercase(), fontSize = 10.sp, letterSpacing = 1.4.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.55f))
            room?.let { Text(it, fontSize = 10.sp, color = Color.White.copy(alpha = 0.4f)) }
        }
        content()
    }
}

@Composable
private fun Group(
    title: String, zone: NuvioCCleanZone, slots: List<NuvioCCleanSlot>, modifier: Modifier, lifted: NuvioCOsdButton?,
    req: (NuvioCOsdButton) -> FocusRequester, keys: (NuvioCOsdButton) -> (Key) -> Boolean,
    play: Boolean = false, end: Boolean = false, wrap: Boolean = false
) {
    val buttons = slots.filter { it.zone == zone }.map { it.button }
    val cap = NuvioCButtonsEditor69.capacity(zone)
    Column(modifier, horizontalAlignment = if (end) Alignment.End else if (play) Alignment.CenterHorizontally else Alignment.Start, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title.uppercase(), fontSize = 10.sp, letterSpacing = 1.4.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.55f))
            if (cap != Int.MAX_VALUE) Text("room for ${(cap - buttons.size).coerceAtLeast(0)}", fontSize = 10.sp, color = Color.White.copy(alpha = 0.4f))
        }
        if (wrap) FlowChips(buttons, lifted, req, keys)
        else Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (play) {
                buttons.firstOrNull { it == NuvioCOsdButton.START_OVER }?.let { Chip(it, lifted == it, req(it), keys(it)) }
                Box(Modifier.height(44.dp).widthIn(min = 44.dp).background(Color.White, RoundedCornerShape(50)).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                    Text("Play", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.Black)
                }
                buttons.filter { it != NuvioCOsdButton.START_OVER }.forEach { Chip(it, lifted == it, req(it), keys(it)) }
            } else buttons.forEach { Chip(it, lifted == it, req(it), keys(it)) }
            if (buttons.isEmpty() && !play) Box(Modifier.height(CHIP_H).width(80.dp).dashed(Color.White.copy(alpha = 0.2f)))
        }
    }
}

/** A wrapping row (More tray, Default row): chips flow onto a second line instead of scrolling or being cut. */
@Composable
private fun FlowChips(buttons: List<NuvioCOsdButton>, lifted: NuvioCOsdButton?, req: (NuvioCOsdButton) -> FocusRequester, keys: (NuvioCOsdButton) -> (Key) -> Boolean, height: Dp = CHIP_H) {
    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(min = height)) {
        buttons.forEach { Chip(it, lifted == it, req(it), keys(it), height) }
        if (buttons.isEmpty()) Box(Modifier.height(height).width(80.dp).dashed(Color.White.copy(alpha = 0.2f)))
    }
}

@Composable
private fun Chip(b: NuvioCOsdButton, isLifted: Boolean, requester: FocusRequester, onKey: (Key) -> Boolean, height: Dp = CHIP_H) {
    var focused by remember { mutableStateOf(false) }
    Box(
        Modifier
            .height(height)
            .focusRequester(requester)
            .onFocusChanged { focused = it.isFocused }
            .onPreviewKeyEvent { e -> if (e.type == KeyEventType.KeyDown) onKey(e.key) else (isLifted || e.key == Key.DirectionCenter || e.key == Key.Enter) }
            .focusable()
            .background(
                when { isLifted -> ACCENT.copy(alpha = 0.25f); focused -> Color.White; else -> Color.White.copy(alpha = 0.12f) },
                RoundedCornerShape(50)
            )
            .then(if (isLifted) Modifier.dashed(ACCENT) else if (focused) Modifier else Modifier.border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(50)))
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(stringResource(b.nuvioCLabel()), fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1,
            color = if (focused && !isLifted) Color.Black else Color.White)
    }
}

private fun Modifier.dashed(color: Color): Modifier = drawBehind {
    val r = size.height / 2f
    drawRoundRect(color, cornerRadius = CornerRadius(r, r), style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))))
}
