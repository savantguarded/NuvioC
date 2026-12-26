package com.nuvio.tv.ui.components

import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import com.nuvio.tv.NuvioCFeatures

/**
 * [fork] round 125 SIDEBAR_RETURN_125: the item that had the highlight when the sidebar opened, and the way back to it.
 *
 * Home, Search, Concierge and Live TV tell the sidebar where to return (LocalContentFocusRequester). Library, Explore, Activity,
 * Calendar, Insights, Add-ons and Settings do not, so the whole page was asked and its first item, a top tab, took the highlight.
 * Every focusable item says in the accessibility tree whether it is focused and can be asked to take the focus, so one place
 * covers every page. The tree is read only as the sidebar opens and closes.
 */
internal class NuvioCReturn125(private val view: View) {
    private var id: Int? = null

    /** Call before the sidebar takes the focus. */
    fun leave() {
        id = if (!NuvioCFeatures.SIDEBAR_RETURN_125) null else find { it.config.getOrNull(SemanticsProperties.Focused) == true && it.config.getOrNull(SemanticsActions.RequestFocus) != null }?.id
    }

    /** True when the item is still there and took the highlight. */
    fun back(): Boolean {
        val was = id ?: return false
        id = null
        return runCatching { find { it.id == was }?.config?.getOrNull(SemanticsActions.RequestFocus)?.action?.invoke() == true }.getOrDefault(false)
    }

    private fun find(match: (SemanticsNode) -> Boolean): SemanticsNode? = runCatching {
        val left = ArrayDeque<SemanticsNode>()
        (view as? RootForTest)?.semanticsOwner?.unmergedRootSemanticsNode?.let(left::add)
        while (left.isNotEmpty()) {
            val n = left.removeLast()
            if (match(n)) return@runCatching n
            left.addAll(n.children)
        }
        null
    }.getOrNull()
}

@Composable
internal fun rememberNuvioCReturn125(): NuvioCReturn125 { val view = LocalView.current; return remember(view) { NuvioCReturn125(view) } }
