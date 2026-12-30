@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.components

// [fork] Nuvio C round 134 POPUP_WIDTH_134: pop-ups look as they always did, but the highlighted button keeps the width of the others.
// The TV library's Button grows by a tenth when highlighted, and other windows by 2 or 5 percent, so a wide one ran over the margins.
// The dialogs take [PopupButton134] for the library's Button by their import; outside a pop-up it is that Button.

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonBorder
import androidx.tv.material3.ButtonColors
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ButtonGlow
import androidx.tv.material3.ButtonScale
import androidx.tv.material3.ButtonShape
import androidx.tv.material3.ExperimentalTvMaterial3Api
import com.nuvio.tv.NuvioCFeatures

/** True inside any pop-up window. */
@Composable
internal fun inPopup134(): Boolean = NuvioCFeatures.POPUP_WIDTH_134 && LocalView.current.parent is DialogWindowProvider

/** How much a highlighted row of a pop-up grows: not at all, or [theirs] without the switch. */
internal fun popupGrow134(theirs: Float): Float = if (NuvioCFeatures.POPUP_WIDTH_134) 1f else theirs

@Composable
fun PopupButton134(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    scale: ButtonScale = ButtonDefaults.scale(),
    glow: ButtonGlow = ButtonDefaults.glow(),
    shape: ButtonShape = ButtonDefaults.shape(),
    colors: ButtonColors = ButtonDefaults.colors(),
    border: ButtonBorder = ButtonDefaults.border(),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit
) = Button(
    onClick = onClick, modifier = modifier, onLongClick = onLongClick, enabled = enabled, glow = glow, shape = shape, colors = colors, border = border,
    scale = if (inPopup134()) ButtonDefaults.scale(focusedScale = 1f, pressedScale = 1f) else scale, contentPadding = contentPadding, content = content
)
